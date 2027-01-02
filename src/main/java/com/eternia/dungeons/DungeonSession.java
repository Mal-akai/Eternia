package com.eternia.dungeons;

import com.eternia.dungeons.layout.DungeonPlan;
import com.eternia.dungeons.layout.DungeonSlotAllocator;
import com.eternia.dungeons.layout.LabyrinthLayout;
import com.eternia.dungeons.layout.RoomGeometry;
import com.eternia.dungeons.layout.StairPath;
import com.eternia.dungeons.stats.ClearCreditRules;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent.Detonate;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonSession {
   public final UUID id = UUID.randomUUID();
   public final UUID owner;
   public final int slotIndex;
   public final int originX;
   public final int originZ;
   public final DungeonPortal portal;
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   public static final ResourceKey<Level> DIMENSION = ResourceKey.create(
      Registries.DIMENSION, Identifier.fromNamespaceAndPath("eternia_dungeons", "dungeon")
   );
   private static final ResourceKey<Level> LEGACY_DIMENSION = ResourceKey.create(
      Registries.DIMENSION, Identifier.fromNamespaceAndPath("eternia_dungeons", "labyrinth")
   );
   private static final int TILE = 21;
   private static final int HEIGHT = 12;
   private static final int PITCH = 12;
   private static final int MAX_GRID = 4;
   private static final int MAX_FLOORS = 10;
   private static final int TOP_Y = 128;
   private static final int WORK_PER_TICK = 1600;
   private static final int ABANDON_SECONDS = 600;
   private static final int MONSTER_CAP = 96;
   private static final String DUNGEON_ENTITY_TAG = "eternia_dungeons_summoned";
   private static final ResourceKey<DamageType> COLLAPSE_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("eternia_dungeons", "dungeon_collapse")
   );
   private static final ResourceKey<DamageType> LABYRINTH_COLLAPSE_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("eternia_dungeons", "labyrinth_collapse")
   );
   private final Map<UUID, DungeonSession.ReturnPoint> collapseRespawns = new HashMap<>();
   private final Set<UUID> dungeonMobs = new HashSet<>();
   private boolean collapseFailed = false;
   private long collapseClearAfter = -1L;
   private DungeonSession.Phase phase = DungeonSession.Phase.IDLE;
   private DungeonPlan plan;
   private int cursor = 0;
   private int generatedChests = 0;
   private UUID bossId;
   private boolean bossSpawned = false;
   private boolean bossDefeated = false;
   private boolean adminOverrideVictory = false;
   private final Set<UUID> countedClears = new HashSet<>();
   private long tickNumber = 0L;
   private long readyTick = -1L;
   private long firstEntryTick = -1L;
   private long lastInsideTick = -1L;
   private long collapseDeadline = -1L;
   private DungeonRarity rarity = DungeonRarity.COMMON;
   private DungeonModifier modifier = DungeonModifier.NONE;
   private DungeonTheme theme = DungeonTheme.CRYPT;
   private DungeonContent.Theme contentTheme;
   private DungeonEncounterKind encounterKind = DungeonEncounterKind.DUNGEON;
   private String ownerTier = "Not recorded";
   private boolean guardianPhaseTwo = false;
   private long guardianAttackAt = -1L;
   private Vec3 guardianAttackTarget = Vec3.ZERO;
   private final Map<Long, List<ItemStack>> ownerLoot = new HashMap<>();
   private String currentBoss = "Not encountered";
   private final Set<UUID> sanctuaryNotified = new HashSet<>();
   private final Map<UUID, DungeonSession.ReturnPoint> returns = new HashMap<>();
   private final Map<UUID, Long> portalCooldowns = new HashMap<>();
   private final Set<String> enteredRooms = new HashSet<>();
   private final Set<String> runeObjectives = new HashSet<>();
   private final Set<String> runeDiscovered = new HashSet<>();
   private final Map<String, Integer> runeProgress = new HashMap<>();
   /** The rune each player stands on. Only stepping onto one counts: a friend who waits on the first must not start it over for everyone. */
   private final Map<UUID, String> runeStood = new HashMap<>();
   private boolean bonusCachePlaced = false;
   private final Set<BlockPos> oreNodes = new HashSet<>();
   private final Set<BlockPos> oreCrystals = new HashSet<>();
   private final Map<BlockPos, Integer> crystalGrowthCharges = new HashMap<>();
   private final Set<BlockPos> traps = new HashSet<>();
   private final ServerBossEvent generationBar = new ServerBossEvent(java.util.UUID.randomUUID(),Component.literal("DUNGEON • PREPARING"), BossBarColor.BLUE, BossBarOverlay.PROGRESS);
   private long hideGenerationBarAt = -1L;
   private boolean progressBarEnabled = false;
   private int trapsTriggered = 0;

   public DungeonSession(UUID owner, DungeonSlotAllocator.Slot slot, DungeonRarity startingRarity) {
      this.owner = owner;
      this.slotIndex = slot.index();
      this.originX = slot.originX();
      this.originZ = slot.originZ();
      this.portal = new DungeonPortal(startingRarity, this.id);
   }

   public boolean contains(BlockPos pos) {
      return pos.getX() >= this.originX
         && pos.getX() < this.originX + 84
         && pos.getZ() >= this.originZ
         && pos.getZ() < this.originZ + 84
         && pos.getY() >= 18
         && pos.getY() <= 143;
   }

   public boolean hasPlayer(UUID uuid) {
      return this.returns.containsKey(uuid) || this.collapseRespawns.containsKey(uuid);
   }

   public boolean canForget() {
      return this.phase == DungeonSession.Phase.IDLE && this.collapseRespawns.isEmpty();
   }

   public boolean isPhaseReady() {
      return this.phase == DungeonSession.Phase.READY;
   }

   public int activeMobCount() {
      return this.dungeonMobs.size();
   }

   public boolean building() {
      return this.phase == DungeonSession.Phase.BUILDING
         || this.phase == DungeonSession.Phase.CLEARING_FOR_GENERATION
         || this.phase == DungeonSession.Phase.CLEARING_FOR_RESET;
   }

   public DungeonSession.Snapshot snapshot() {
      if (this.plan == null) {
         return new DungeonSession.Snapshot(
            this.phase,
            null,
            0,
            this.cursor,
            this.returns.size(),
            "—",
            this.bossSpawned,
            this.bossDefeated,
            this.portal.active() != null,
            this.rarity.displayName,
            this.remainingSeconds(),
            "—",
            this.currentBoss,
            this.generatedChests,
            0,
            this.theme.title
         );
      } else {
         LabyrinthLayout sanctuary = this.plan.floor(this.plan.sanctuaryFloor());
         return new DungeonSession.Snapshot(
            this.phase,
            this.plan.seed(),
            this.plan.roomCount(),
            this.cursor,
            this.returns.size(),
            "Floor " + (this.plan.sanctuaryFloor() + 1) + " (" + sanctuary.safe().x() + "," + sanctuary.safe().z() + ")",
            this.bossSpawned,
            this.bossDefeated,
            this.portal.active() != null,
            this.rarity.displayName,
            this.remainingSeconds(),
            this.plan.floor(0).forkPositions().toString(),
            this.currentBoss,
            this.generatedChests,
            this.plan.floorCount(),
            this.contentTheme == null ? this.theme.title : this.contentTheme.title() + " [" + this.encounterKind.name() + "]"
         );
      }
   }

   public long seed() {
      return this.plan == null ? 0L : this.plan.seed();
   }

   public DungeonRarity rarity() {
      return this.rarity;
   }

   public boolean ready() {
      return this.phase == DungeonSession.Phase.READY && !this.collapseFailed;
   }

   /** Whether it fell in on whoever was still inside. Nothing is left to go back to. */
   public boolean collapsed() {
      return this.collapseFailed;
   }

   public boolean active() {
      return this.phase != DungeonSession.Phase.IDLE;
   }

   public int remainingSeconds() {
      return this.phase == DungeonSession.Phase.READY && this.collapseDeadline > 0L
         ? (int)Math.max(0L, (this.collapseDeadline - this.tickNumber + 19L) / 20L)
         : 0;
   }

   private int collapseDuration() {
      int base = this.modifier == DungeonModifier.UNSTABLE ? Math.max(30, this.rarity.collapseSeconds * 3 / 4) : this.rarity.collapseSeconds;
      return this.plan == null ? base : DungeonKeyShaping.collapse(this.plan.seed(), base);
   }

   public int maxSeconds() {
      return this.collapseDeadline > 0L ? this.collapseDuration() : 1;
   }

   private int inactiveSeconds() {
      long last = this.firstEntryTick < 0L ? this.readyTick : this.lastInsideTick;
      return last < 0L ? 600 : (int)Math.max(0L, (last + 12000L - this.tickNumber + 19L) / 20L);
   }

   private int floorBase(int floor) {
      return 128 - 12 * floor;
   }

   private boolean isDungeon(ServerPlayer player) {
      return player.level().dimension().equals(DIMENSION) && this.contains(player.blockPosition());
   }

   public String generate(MinecraftServer server, int size, long seed) {
      return this.generate(server, size, seed, DungeonRarity.COMMON);
   }

   public String generate(MinecraftServer server, int size, long seed, DungeonRarity chosen) {
      return this.generate(server, size, seed, chosen, null);
   }

   public String generate(MinecraftServer server, int size, long seed, DungeonRarity chosen, String selectedThemeId) {
      if (this.active()) {
         return "This session is already in use.";
      } else if (server.getLevel(DIMENSION) == null) {
         return "Dungeon dimension is not available.";
      } else {
         try {
            DungeonRoomLibrary.ensureLoaded(server);
            this.contentTheme = selectedThemeId == null ? DungeonContent.choose(server, seed, chosen) : DungeonContent.resolve(server, selectedThemeId);
            if (this.contentTheme == null) {
               return "Theme no longer exists: " + selectedThemeId + ". Restore that theme JSON or use another key.";
            }
         } catch (IOException var11) {
            LOG.error("Dungeon content file error", var11);
            return "Dungeon content JSON is invalid; ask an admin to validate/reload it.";
         }

         if (!this.contentTheme.availableFor(chosen)) {
            return "This encounter no longer supports this key rarity.";
         } else {
            this.encounterKind = this.contentTheme.encounterKind();
            if (this.encounterKind == DungeonEncounterKind.LABYRINTH && chosen != DungeonRarity.LEGENDARY) {
               return "Labyrinth encounters require a Legendary key.";
            } else {
               try {
                  this.plan = this.encounterKind.isArena() ? DungeonPlan.singleArena(seed) : DungeonPlan.generate(size, seed, chosen.floors());
               } catch (RuntimeException var10) {
                  LOG.error("Generation failed", var10);
                  return "Invalid layout: " + var10.getMessage();
               }

               this.rarity = chosen;
               this.modifier = DungeonKeyShaping.modifier(seed, chosen.ordinal());
               this.theme = this.contentTheme.visual();
               this.bossId = null;
               this.bossSpawned = false;
               this.bossDefeated = false;
               this.ownerTier = "Not recorded";
               this.guardianPhaseTwo = false;
               this.guardianAttackAt = -1L;
               this.ownerLoot.clear();
               ServerPlayer activatingPlayer = server.getPlayerList().getPlayer(this.owner);
               if (activatingPlayer != null) {
                  this.ownerTier = DungeonApotheosisCompat.getPlayerTier(activatingPlayer);

                  try {
                     this.prepareOwnerLoot(server, activatingPlayer);
                  } catch (RuntimeException var9) {
                     LOG.error("Owner-aware loot roll failed; key not activated", var9);
                     return "Owner loot could not be generated safely; ask an admin to inspect the server log.";
                  }
               }

               this.adminOverrideVictory = false;
               this.countedClears.clear();
               this.currentBoss = "Not encountered";
               this.readyTick = -1L;
               this.firstEntryTick = -1L;
               this.lastInsideTick = -1L;
               this.collapseDeadline = -1L;
               this.generatedChests = 0;
               this.enteredRooms.clear();
               this.runeObjectives.clear();
               this.runeDiscovered.clear();
      this.runeProgress.clear();
      this.runeStood.clear();
               this.bonusCachePlaced = false;
               this.oreNodes.clear();
               this.sanctuaryNotified.clear();
               this.cursor = 0;
               this.phase = DungeonSession.Phase.CLEARING_FOR_GENERATION;
               this.collapseFailed = false;
               this.collapseClearAfter = -1L;
               this.dungeonMobs.clear();
               this.oreCrystals.clear();
               this.crystalGrowthCharges.clear();
               this.traps.clear();
               this.trapsTriggered = 0;
               this.generationBar.removeAllPlayers();
               this.generationBar.setVisible(false);
               this.hideGenerationBarAt = -1L;
               this.progressBarEnabled = false;
               LOG.info(
                  "Generating {} {} theme={} floors={} rooms={} seed={} ownerTier={}",
                  new Object[]{
                     this.rarity.displayName,
                     this.encounterKind,
                     this.contentTheme.title(),
                     this.plan.floorCount(),
                     this.plan.roomCount(),
                     seed,
                     this.ownerTier
                  }
               );
               return "Queued generation";
            }
         }
      }
   }

   public void watchGeneration(ServerPlayer owner) {
      if (this.phase != DungeonSession.Phase.IDLE) {
         this.generationBar
            .setName(Component.literal(this.rarity.worldName() + " • PREPARING 0%").withStyle(new ChatFormatting[]{this.rarity.color, ChatFormatting.BOLD}));
         this.generationBar.setColor(this.rarity.bossbarColor);
         this.generationBar.setProgress(0.0F);
         this.generationBar.setVisible(true);
         this.generationBar.addPlayer(owner);

         for (ServerPlayer p : owner.level().getServer().getPlayerList().getPlayers()) {
            if (p != owner && p.level() == owner.level() && p.distanceToSqr(owner) < 576.0) {
               this.generationBar.addPlayer(p);
            }
         }

         this.progressBarEnabled = true;
      }
   }

   public String enter(ServerPlayer player) {
      return this.enter(player, null);
   }

   public String enter(ServerPlayer player, DungeonPortal.Gate gate) {
      if (!this.ready()) {
         return "Dungeon isn't ready";
      } else if (this.isDungeon(player)) {
         return "Already inside";
      } else {
         if (this.progressBarEnabled) {
            this.generationBar.removeAllPlayers();
            this.generationBar.setVisible(false);
            this.progressBarEnabled = false;
            this.hideGenerationBarAt = -1L;
         }

         ServerLevel level = player.level().getServer().getLevel(DIMENSION);
         if (level == null) {
            return "Dungeon dimension unavailable";
         } else {
            Vec3 original = gate == null ? player.position() : new Vec3(gate.outsideX(), gate.outsideY(), gate.outsideZ());

            try {
               DungeonRecoveryJournal.recordReturn(player.level().getServer(), player, player.level().dimension(), original, player.getYRot(), player.getXRot());
            } catch (IOException var6) {
               LOG.error("Dungeon entry refused: unsafe return journal", var6);
               return "Dungeon entry paused: unable to save your return location. Tell an admin.";
            }

            this.returns.put(player.getUUID(), new DungeonSession.ReturnPoint(player.level().dimension(), original, player.getYRot(), player.getXRot()));
            LabyrinthLayout.Cell spawn = this.plan.floor(0).spawn();
            player.teleportTo(
               level,
               this.encounterKind.isArena() ? this.originX + 31.5 : this.originX + spawn.x() * 21 + 10.5,
               this.floorBase(0) + 3.2,
               this.encounterKind.isArena() ? this.originZ + 46.5 : this.originZ + spawn.z() * 21 + 10.5,
               Set.of(),
               player.getYRot(),
               player.getXRot(),false
            );
            this.portalCooldowns.put(player.getUUID(), this.tickNumber + 50L);
            if (this.firstEntryTick < 0L) {
               this.firstEntryTick = this.tickNumber;
            }

            this.lastInsideTick = this.tickNumber;
            this.title(
               player,
               Component.literal(this.rarity.displayName.toUpperCase() + " " + this.rarity.worldName())
                  .withStyle(new ChatFormatting[]{this.rarity.color, ChatFormatting.BOLD}),
               Component.literal(this.contentTheme.title() + "  •  " + (this.encounterKind.isArena() ? "Defeat the guardian" : "Descend to the guardian"))
                  .withStyle(ChatFormatting.GRAY)
            );
            this.sendHud(player, true);
            return "Entered test dungeon";
         }
      }
   }

   public String rescue(ServerPlayer player) {
      if (!this.isDungeon(player) && !player.level().dimension().equals(LEGACY_DIMENSION)) {
         return "Not inside dungeon";
      } else {
         this.extract(player);
         return "Emergency extraction completed";
      }
   }

   private void extract(ServerPlayer player) {
      DungeonSession.ReturnPoint r = this.returns.remove(player.getUUID());
      ServerLevel level = r == null ? null : player.level().getServer().getLevel(r.dimension());
      if (level == null) {
         level = player.level().getServer().overworld();
         BlockPos p = level.getRespawnData().pos();
         player.teleportTo(level, p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(),false);
      } else {
         player.teleportTo(level, r.position().x, r.position().y, r.position().z, Set.of(), r.yaw(), r.pitch(),false);
      }

      this.portalCooldowns.put(player.getUUID(), this.tickNumber + 60L);

      try {
         DungeonRecoveryJournal.removeReturn(player.level().getServer(), player.getUUID());
      } catch (IOException var5) {
         LOG.error("Dungeon return journal cleanup failed", var5);
      }

      PacketDistributor.sendToPlayer(player, new DungeonHudPayload(false, this.rarity.ordinal(), 0, 1, 0, 0, false), new CustomPacketPayload[0]);
      this.title(
         player,
         Component.literal("EXTRACTION COMPLETE").withStyle(new ChatFormatting[]{ChatFormatting.GREEN, ChatFormatting.BOLD}),
         Component.literal("You escaped the dungeon").withStyle(ChatFormatting.GRAY)
      );
   }

   private void extractFinal(ServerPlayer player) {
      this.extract(player);
      if (ClearCreditRules.eligible(
         true,
         this.bossDefeated,
         this.adminOverrideVictory,
         this.collapseFailed,
         this.countedClears.contains(player.getUUID()),
         player.isCreative() || player.isSpectator(),
         !player.level().dimension().equals(DIMENSION)
      )) {
         try {
            int n = DungeonClearLedger.record(player.level().getServer(), player, this.rarity);
            this.countedClears.add(player.getUUID());
            eternia.progress.Ascension.dungeon(player, this.rarity);
            eternia.hunt.Bounties.cleared(player, this.rarity.ordinal());
            DungeonMessages.playerNotice(
               player,
               "Dungeon cleared!",
               "**" + this.rarity.worldName() + "**, " + this.rarity.displayName + ". Our books say that makes {+" + n + "} of that kind for you.",
               ChatFormatting.GREEN
            );
         } catch (IOException var3) {
            LOG.error("Unable to record dungeon victory for {}", player.getUUID(), var3);
            DungeonMessages.playerNotice(player, "Our books are damaged", "{-This clear was not written down.} Please tell the **staff**.", ChatFormatting.RED);
         }
      }
   }

   public String reset(MinecraftServer server) {
      return this.reset(server, true);
   }

   private String reset(MinecraftServer server, boolean emergencyRescue) {
      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (this.isDungeon(p) && emergencyRescue) {
            this.extract(p);
         }
      }

      this.cullEscapedDungeonMobs(server);
      this.portal.remove(server);
      this.sanctuaryNotified.clear();
      this.generationBar.removeAllPlayers();
      this.generationBar.setVisible(false);
      this.hideGenerationBarAt = -1L;
      this.progressBarEnabled = false;
      ServerLevel level = server.getLevel(DIMENSION);
      if (level != null) {
         AABB all = new AABB(this.originX - 1, 18.0, this.originZ - 1, this.originX + 84 + 1, 143.0, this.originZ + 84 + 1);

         for (Entity e : level.getEntitiesOfClass(Entity.class, all, entity -> !(entity instanceof ServerPlayer))) {
            e.discard();
         }
      }

      if (this.plan == null) {
         this.plan = DungeonPlan.generate(4, 0L, 10);
      }

      this.bossId = null;
      this.bossSpawned = false;
      this.bossDefeated = false;
      this.collapseDeadline = -1L;
      this.firstEntryTick = -1L;
      this.readyTick = -1L;
      this.lastInsideTick = -1L;
      this.generatedChests = 0;
      this.oreNodes.clear();
      this.oreCrystals.clear();
      this.crystalGrowthCharges.clear();
      this.traps.clear();
      this.enteredRooms.clear();
      this.runeObjectives.clear();
      this.runeDiscovered.clear();
      this.runeProgress.clear();
      this.runeStood.clear();
      this.bonusCachePlaced = false;
      this.dungeonMobs.clear();
      this.collapseFailed = false;
      this.collapseClearAfter = -1L;
      this.cursor = 0;
      this.phase = DungeonSession.Phase.CLEARING_FOR_RESET;
      this.adminOverrideVictory = false;
      this.countedClears.clear();
      this.ownerLoot.clear();
      this.guardianAttackAt = -1L;
      LOG.info("Dungeon reset queued");
      return "Reset queued";
   }

   public boolean suppressNativeBossDrops(Entity entity) {
      return this.bossId != null
         && this.bossId.equals(entity.getUUID())
         && entity instanceof Mob mob
         && this.nativeTensuraBoss(mob)
         && (this.contentTheme == null || !this.contentTheme.allowNativeDrops());
   }

   public void onDeath(LivingDeathEvent event) {
      if (this.phase == DungeonSession.Phase.READY && this.bossSpawned && !this.bossDefeated && this.bossId != null) {
         if (event.getEntity().getUUID().equals(this.bossId)) {
            if (event.getEntity().level() instanceof ServerLevel level && level.dimension().equals(DIMENSION)) {
               this.bossDefeated = true;
               this.collapseDeadline = this.tickNumber + this.collapseDuration() * 20L;
               this.openFinalGate(level);
               if (this.encounterKind.isArena()) {
                  this.generateArenaRewards(level);
               } else {
                  this.grantObjectiveBonus(level);
               }

               for (ServerPlayer p : level.players()) {
                  this.title(
                     p,
                     Component.literal("GUARDIAN DEFEATED").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}),
                     Component.literal("The dungeon is collapsing. Find an exit!").withStyle(ChatFormatting.RED)
                  );
               }

               LOG.info("Guardian defeated: extraction now open");
            }
         }
      }
   }

   public String debugDefeat(MinecraftServer server) {
      if (!this.ready()) {
         return "Dungeon not ready";
      } else {
         ServerLevel level = server.getLevel(DIMENSION);
         if (level == null) {
            return "Dungeon dimension unavailable";
         } else {
            this.bossDefeated = true;
            this.adminOverrideVictory = true;
            this.collapseDeadline = this.tickNumber + this.collapseDuration() * 20L;
            this.openFinalGate(level);
            return "Final extraction unlocked; collapse timer started (OP test)";
         }
      }
   }

   private void openFinalGate(ServerLevel level) {
      if (this.plan != null) {
         int base = this.floorBase(this.plan.floorCount() - 1);
         BlockPos portalPos = new BlockPos((int)Math.floor(this.exitX()), base + 3, (int)Math.floor(this.exitZ()));

         for (int row = 0; row < 2; row++) {
            level.setBlock(portalPos.above(1 - row), DungeonPortal.surface(this.rarity, Direction.NORTH, row), 3);
         }
      }
   }

   private double exitX() {
      return this.plan.isArena() ? this.originX + 31.5 : this.originX + this.plan.boss().x() * 21 + 10.5;
   }

   private double exitZ() {
      return this.plan.isArena() ? this.originZ + 52.5 : this.originZ + this.plan.boss().z() * 21 + 13.5;
   }

   private boolean nativeTensuraBoss(Mob boss) {
      Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
      if (id == null) {
         return false;
      } else {
         String namespace = id.getNamespace();
         return namespace.equals("tensura")
            || namespace.equals("tensura_neb")
            || namespace.equals("trnightmare")
            || namespace.equals("tensuramoreskills")
            || namespace.equals("blensura");
      }
   }

   private void spawnBoss(ServerLevel level) {
      if (!this.bossSpawned && this.plan != null && this.phase == DungeonSession.Phase.READY) {
         LabyrinthLayout.Cell c = this.plan.boss();
         int f = this.plan.floorCount() - 1;
         Mob boss = this.contentTheme != null ? this.contentTheme.createBoss(level) : (Mob)this.theme.boss().create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
         if (boss != null) {
            this.currentBoss = (this.rarity == DungeonRarity.LEGENDARY ? "Labyrinth Overlord" : this.rarity.displayName + " Guardian")
               + " • "
               + (this.contentTheme == null ? this.theme.boss() : this.contentTheme.boss()).getDescription().getString();
            boss.setCustomName(Component.literal(this.currentBoss).withStyle(new ChatFormatting[]{this.rarity.color, ChatFormatting.BOLD}));
            boss.setCustomNameVisible(true);
            boss.setPersistenceRequired();
            boss.addTag("eternia_dungeons_summoned");
            boolean nativeBoss = this.nativeTensuraBoss(boss);
            if (!nativeBoss) {
               AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
               if (hp != null) {
                  hp.setBaseValue(this.rarity.bossHealth);
               }

               boss.setHealth((float)this.rarity.bossHealth);
               AttributeInstance attack = boss.getAttribute(Attributes.ATTACK_DAMAGE);
               if (attack != null) {
                  attack.setBaseValue(this.rarity.bossDamage * DungeonV2Balance.current().guardianMelee());
               }

               AttributeInstance scale = boss.getAttribute(Attributes.SCALE);
               if (scale != null) {
                  scale.setBaseValue(this.encounterKind.isArena() ? 1.65 : (this.rarity == DungeonRarity.LEGENDARY ? 2.6 : 1.5 + this.rarity.ordinal() * 0.18));
               }
            }

            if (this.rarity == DungeonRarity.LEGENDARY && !nativeBoss) {
               AttributeInstance armor = boss.getAttribute(Attributes.ARMOR);
               if (armor != null) {
                  armor.setBaseValue(30.0);
               }

               AttributeInstance toughness = boss.getAttribute(Attributes.ARMOR_TOUGHNESS);
               if (toughness != null) {
                  toughness.setBaseValue(20.0);
               }

               AttributeInstance resist = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
               if (resist != null) {
                  resist.setBaseValue(0.95);
               }

               AttributeInstance speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
               if (speed != null) {
                  speed.setBaseValue(0.35);
               }
            }

            boss.snapTo(
               this.encounterKind.isArena() ? this.originX + 31.5 : this.originX + c.x() * 21 + 10.5,
               this.floorBase(f) + 3.2,
               this.encounterKind.isArena() ? this.originZ + 21.5 : this.originZ + c.z() * 21 + 6.5,
               0.0F,
               0.0F
            );
            if (level.addFreshEntity(boss)) {
               double desiredEP = DungeonV2Balance.current().guardianEp(this.rarity.ordinal());
               if (this.encounterKind.isArena()) {
                  desiredEP *= this.encounterKind == DungeonEncounterKind.MONSTER_LAIR ? 8.0 : 4.0;
               }

               DungeonTensuraBridge.applyNativeEP(boss, desiredEP);
               this.bossId = boss.getUUID();
               this.bossSpawned = true;

               for (ServerPlayer p : level.players()) {
                  this.title(
                     p,
                     Component.literal("GUARDIAN AWAKENED").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}),
                     Component.literal(this.currentBoss).withStyle(this.rarity.color)
                  );
               }
            }
         }
      }
   }

   private void pruneEnemies(MinecraftServer server) {
      ServerLevel level = server.getLevel(DIMENSION);
      if (level != null) {
         Iterator<UUID> iterator = this.dungeonMobs.iterator();

         while (iterator.hasNext()) {
            UUID id = iterator.next();
            Entity mob = level.getEntity(id);
            if (mob != null && mob.isAlive()) {
               boolean nearby = false;

               for (ServerPlayer player : level.players()) {
                  if (player.distanceToSqr(mob) < 2025.0) {
                     nearby = true;
                     break;
                  }
               }

               if (!nearby) {
                  mob.discard();
                  iterator.remove();
               }
            } else {
               iterator.remove();
            }
         }
      }
   }

   private void spawnRoomEnemies(ServerLevel level, DungeonSession.Position at) {
      if (this.plan != null && !this.encounterKind.isArena()) {
         LabyrinthLayout.Cell c = at.cell();
         int f = at.floor();
         LabyrinthLayout layer = this.plan.floor(f);
         if (f != 0 || c != layer.spawn()) {
            if (f != this.plan.sanctuaryFloor() || c != this.plan.sanctuary()) {
               if (f != this.plan.floorCount() - 1 || c != this.plan.boss()) {
                  if (f >= this.plan.floorCount() - 1 || c != layer.goal()) {
                     String key = f + ":" + c.x() + ":" + c.z();
                     if (this.enteredRooms.add(key)) {
                        Random r = new Random(this.plan.seed() ^ (long)f << 40 ^ (long)c.x() << 20 ^ c.z());
                        int unscaled = Math.min(
                           DungeonV2Balance.current().roomCap(),
                           8 + this.rarity.ordinal() * 4 + r.nextInt(5) + (this.modifier == DungeonModifier.CURSED_ENEMIES ? 4 : 0) + DungeonKeyShaping.extraFoes(this.plan.seed())
                        );
                        int amount = Math.max(1, (int)Math.ceil(unscaled * DungeonV2Balance.current().mobCount()));
                        amount = Math.min(amount, Math.max(0, 96 - this.dungeonMobs.size()));
                        amount = Math.min(amount, DungeonRuntime.remainingGlobalMobBudget());

                        for (int i = 0; i < amount; i++) {
                           Mob mob = this.contentTheme != null
                              ? (r.nextInt(3) == 0 ? this.contentTheme.createMinion(level) : this.contentTheme.createBoss(level))
                              : (Mob)(r.nextInt(3) == 0 ? this.theme.minion() : this.theme.boss()).create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                           if (mob != null) {
                              mob.snapTo(
                                 this.originX + c.x() * 21 + 6 + r.nextInt(9),
                                 this.floorBase(f) + 3.2,
                                 this.originZ + c.z() * 21 + 6 + r.nextInt(9),
                                 r.nextInt(360),
                                 0.0F
                              );
                              AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
                              if (health != null) {
                                 health.setBaseValue(
                                    new double[]{24.0, 40.0, 70.0, 110.0, 180.0}[this.rarity.ordinal()]
                                       * (this.modifier == DungeonModifier.CURSED_ENEMIES ? 1.25 : 1.0)
                                       * DungeonKeyShaping.healthScale(this.plan.seed())
                                 );
                                 mob.setHealth((float)health.getBaseValue());
                              }
                              DungeonKeyShaping.empower(mob, this.plan.seed());

                              if (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                                 AttributeInstance attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
                                 attack.setBaseValue(
                                    new double[]{5.0, 7.0, 10.0, 14.0, 20.0}[this.rarity.ordinal()] * DungeonV2Balance.current().ordinaryMelee()
                                 );
                              }

                              if (mob.getAttribute(Attributes.ARMOR) != null) {
                                 mob.getAttribute(Attributes.ARMOR).setBaseValue(new double[]{0.0, 2.0, 5.0, 8.0, 12.0}[this.rarity.ordinal()]);
                              }

                              mob.addTag("eternia_dungeons_summoned");
                              if (level.addFreshEntity(mob)) {
                                 DungeonTensuraBridge.applyNativeEP(mob, DungeonV2Balance.current().ordinaryEp(this.rarity.ordinal()));
                                 this.dungeonMobs.add(mob.getUUID());
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void title(ServerPlayer p, Component main, Component subtitle) {
      p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 46, 12));
      p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
      p.connection.send(new ClientboundSetTitleTextPacket(main));
   }

   private void sendHud(ServerPlayer player, boolean active) {
      if (this.plan != null) {
         DungeonSession.Position pos = this.cellOf(player);
         boolean collapsing = this.collapseDeadline > 0L;
         PacketDistributor.sendToPlayer(
            player,
            new DungeonHudPayload(
               active,
               this.rarity.ordinal(),
               collapsing ? this.remainingSeconds() : 0,
               collapsing ? this.maxSeconds() : 1,
               pos == null ? 1 : pos.floor() + 1,
               this.plan.floorCount(),
               collapsing
            ),
            new CustomPacketPayload[0]
         );
      }
   }

   private List<BlockPos> rewardPositions() {
      if (this.plan == null) {
         return List.of();
      } else if (this.encounterKind.isArena()) {
         int y = this.floorBase(0) + 3;
         return List.of(
            new BlockPos(this.originX + 19, y, this.originZ + 31),
            new BlockPos(this.originX + 43, y, this.originZ + 31),
            new BlockPos(this.originX + 31, y, this.originZ + 17),
            new BlockPos(this.originX + 31, y, this.originZ + 43)
         );
      } else {
         List<DungeonSession.Position> candidates = new ArrayList<>();

         for (int f = 0; f < this.plan.floorCount(); f++) {
            LabyrinthLayout l = this.plan.floor(f);

            for (LabyrinthLayout.Cell c : l.all()) {
               if (c != l.spawn() && c != l.goal() && (f != this.plan.sanctuaryFloor() || c != this.plan.sanctuary())) {
                  candidates.add(new DungeonSession.Position(f, c));
               }
            }
         }

         Collections.shuffle(candidates, new Random(this.plan.seed() ^ 1173487L));
         int target = this.rarity.chestCount * this.plan.floorCount();
         if (this.modifier == DungeonModifier.TREASURE_HUNTER || this.modifier == DungeonModifier.UNSTABLE) {
            target = (target * 5 + 3) / 4;
         }
         target = DungeonKeyShaping.chests(this.plan.seed(), target);

         ArrayList<BlockPos> positions = new ArrayList<>();

         for (int i = 0; i < Math.min(candidates.size(), target); i++) {
            DungeonSession.Position a = candidates.get(i);
            LabyrinthLayout.Cell cx = a.cell();
            positions.add(new BlockPos(this.originX + cx.x() * 21 + 10, this.floorBase(a.floor()) + 3, this.originZ + cx.z() * 21 + 7));
         }

         return positions;
      }
   }

   private void prepareOwnerLoot(MinecraftServer server, ServerPlayer player) {
      ServerLevel dungeon = server.getLevel(DIMENSION);
      if (dungeon != null) {
         int i = 0;

         for (BlockPos pos : this.rewardPositions()) {
            ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(this.contentTheme.chest(this.rarity)));
            List<ItemStack> rolled = DungeonPlayerLoot.roll(dungeon, key, player, pos, this.plan.seed() + i * 193L, 27);
            this.ownerLoot.put(pos.asLong(), rolled);
            i++;
         }

         LOG.info(
            "Snapshotted {} owner-attributed chest rolls for player {} Apotheosis tier {}",
            new Object[]{this.ownerLoot.size(), player.getGameProfile().name(), this.ownerTier}
         );
      }
   }

   private void putRewardChest(ServerLevel level, BlockPos pos, int index) {
      level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
      if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity box) {
         List<ItemStack> allocated = this.ownerLoot.remove(pos.asLong());
         if (allocated != null) {
            for (int slot = 0; slot < Math.min(box.getContainerSize(), allocated.size()); slot++) {
               box.setItem(slot, allocated.get(slot).copy());
            }
         } else {
            box.setLootTable(
               ResourceKey.create(
                  Registries.LOOT_TABLE, Identifier.parse(this.contentTheme == null ? this.rarity.lootTable : this.contentTheme.chest(this.rarity))
               )
            );
            box.setLootTableSeed(this.plan.seed() + index * 193L);
         }

         box.setChanged();
         this.generatedChests++;
      }
   }

   private void generateArenaRewards(ServerLevel level) {
      if (this.encounterKind.isArena() && this.bossDefeated) {
         int index = 0;

         for (BlockPos chest : this.rewardPositions()) {
            this.putRewardChest(level, chest, index++);
         }

         LOG.info("Unlocked {} arena treasure chests after actual guardian death", this.generatedChests);
      }
   }

   private void generateLoot(ServerLevel level) {
      if (this.plan != null && !this.encounterKind.isArena()) {
         List<DungeonSession.Position> candidates = new ArrayList<>();

         for (int f = 0; f < this.plan.floorCount(); f++) {
            LabyrinthLayout l = this.plan.floor(f);

            for (LabyrinthLayout.Cell c : l.all()) {
               if (c != l.spawn() && c != l.goal() && (f != this.plan.sanctuaryFloor() || c != this.plan.sanctuary())) {
                  candidates.add(new DungeonSession.Position(f, c));
               }
            }
         }

         Collections.shuffle(candidates, new Random(this.plan.seed() ^ 1173487L));
         int index = 0;

         for (BlockPos pos : this.rewardPositions()) {
            this.putRewardChest(level, pos, index++);
         }

         for (DungeonSession.Position at : candidates) {
            LabyrinthLayout.Cell cx = at.cell();
            int bx = this.originX + cx.x() * 21;
            int bz = this.originZ + cx.z() * 21;
            int y = this.floorBase(at.floor()) + 4;
            Random rng = new Random(this.plan.seed() ^ (long)at.floor() << 24 ^ (long)cx.x() << 12 ^ cx.z());
            int nodes = (this.modifier == DungeonModifier.ABUNDANT_ORES ? 4 : 2) + rng.nextInt(3);
            List<Integer> slots = new ArrayList<>();

            for (int side = 0; side < 4; side++) {
               for (int z : new int[]{5, 7, 13, 15}) {
                  slots.add(side * 20 + z);
               }
            }

            Collections.shuffle(slots, rng);

            for (int i = 0; i < nodes; i++) {
               int code = slots.get(i);
               int side = code / 20;
               int offset = code % 20;
               int x = side == 0 ? 2 : (side == 1 ? 18 : offset);
               int z = side == 2 ? 2 : (side == 3 ? 18 : offset);

               Direction out = switch (side) {
                  case 0 -> Direction.EAST;
                  case 1 -> Direction.WEST;
                  case 2 -> Direction.SOUTH;
                  default -> Direction.NORTH;
               };
               BlockPos node = new BlockPos(bx + x, y, bz + z);
               BlockPos crystal = node.relative(out);
               if (level.getBlockState(crystal).isAir()) {
                  level.setBlock(node, ((DungeonCrystalNodeBlock)DungeonBlocks.CRYSTAL_NODE.get()).defaultBlockState(), 3);
                  BlockState spike = (BlockState)((DungeonCrystalBlock)DungeonBlocks.ORE_CRYSTAL.get())
                     .defaultBlockState()
                     .setValue(DungeonCrystalBlock.FACING, out);
                  level.setBlock(crystal, spike, 3);
                  this.oreNodes.add(node);
                  this.oreCrystals.add(crystal);
                  this.crystalGrowthCharges.put(node, this.modifier == DungeonModifier.ABUNDANT_ORES ? 3 : 2);
               }
            }

            // Distinct trap bands: the edge lanes are always walkable; markings are visible.
            int trapCount = 4 + rng.nextInt(3) + (this.rarity.ordinal() >= 3 ? 2 : 0);

            for (int i = 0; i < trapCount; i++) {
               int pattern = Math.floorMod(cx.x() + 3 * cx.z() + at.floor(), 3);
               int tx = pattern == 0 ? 7 + i % 7 : 5 + rng.nextInt(11);
               int tz = pattern == 0 ? 7 : pattern == 1 ? 7 + (i % 2) * 6 : 5 + rng.nextInt(11);
               BlockPos plate = new BlockPos(bx + tx, this.floorBase(at.floor()) + 3, bz + tz);
               if (level.getBlockState(plate).isAir()) {
                  level.setBlock(plate, Blocks.CARPET.red().defaultBlockState(), 3);
                  this.traps.add(plate);
               }
            }
         }

         LOG.info(
            "Generated {} chests, {} budding nodes, {} white clusters and {} traps",
            new Object[]{this.generatedChests, this.oreNodes.size(), this.oreCrystals.size(), this.traps.size()}
         );
      }
   }

   public boolean mayRegrowCrystal(ServerLevel level, BlockPos node) {
      return this.ready() && level.dimension().equals(DIMENSION) && this.oreNodes.contains(node) && this.crystalGrowthCharges.getOrDefault(node, 0) > 0;
   }

   public void registerCrystalGrowth(BlockPos node, BlockPos crystal) {
      if (this.crystalGrowthCharges.getOrDefault(node, 0) > 0) {
         this.crystalGrowthCharges.computeIfPresent(node, (p, n) -> n - 1);
         this.oreCrystals.add(crystal);
      }
   }

   public boolean consumeOreCrystal(BlockPos pos) {
      return this.ready() && this.oreCrystals.remove(pos);
   }

   private void checkTraps(ServerLevel level, ServerPlayer player) {
      BlockPos feet = player.blockPosition();
      BlockPos plate = this.traps.contains(feet) ? feet : feet.below();
      if (this.traps.remove(plate)) {
         if (level.getBlockState(plate).getBlock() == Blocks.CARPET.red()) {
            level.setBlock(plate, Blocks.AIR.defaultBlockState(), 3);
            this.trapsTriggered++;
            int kind = Math.floorMod(plate.hashCode() ^ this.trapsTriggered ^ this.rarity.ordinal(), 8);
            switch (kind) {
               case 0:
                  for (Direction d : Plane.HORIZONTAL) {
                     BlockPos spot = player.blockPosition().relative(d);
                     if (level.getBlockState(spot).isAir()) {
                        level.setBlock(spot, Blocks.COBWEB.defaultBlockState(), 3);
                     }
                  }

                  player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100 + this.rarity.ordinal() * 30, 1));
                  player.sendSystemMessage(Component.literal("SNARE TRAP! Cut through the webs!").withStyle(ChatFormatting.RED), true);
                  break;
               case 1:
                  player.addEffect(new MobEffectInstance(MobEffects.POISON, 100 + this.rarity.ordinal() * 30, this.rarity.ordinal() >= 3 ? 1 : 0));
                  player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40 + this.rarity.ordinal() * 15, 0));
                  player.sendSystemMessage(Component.literal("POISON DARTS! Your vision blurs!").withStyle(ChatFormatting.RED), true);
                  break;
               case 2:
                  player.hurt(level.damageSources().magic(), 7.0F + this.rarity.ordinal() * 5);
                  level.sendParticles(ParticleTypes.EXPLOSION, plate.getX() + 0.5, plate.getY() + 1, plate.getZ() + 0.5, 4, 0.5, 0.3, 0.5, 0.01);
                  player.sendSystemMessage(Component.literal("RUNE DETONATION! Find cover!").withStyle(ChatFormatting.RED), true);
                  break;
               case 6:
                  player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100 + this.rarity.ordinal() * 20, 1));
                  player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 100, 1));
                  player.sendSystemMessage(Component.literal("HEX PLATE! Your strength falters!").withStyle(ChatFormatting.RED), true);
                  break;
               case 7:
                  player.setDeltaMovement(player.getDeltaMovement().add(0, 0.8, 0));
                  player.needsSync = true;
                  player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
                  player.sendSystemMessage(Component.literal("SPRING RUNE! Watch your landing!").withStyle(ChatFormatting.RED), true);
                  break;
               case 3:
               default:
                  Random random = new Random(plate.asLong() ^ this.tickNumber);
                  int ambushCount = Math.max(1, (int)Math.ceil((3 + this.rarity.ordinal()) * DungeonV2Balance.current().ambushCount()));

                  for (int i = 0; i < ambushCount && this.dungeonMobs.size() < 96 && DungeonRuntime.remainingGlobalMobBudget() > 0; i++) {
                     Mob enemy = this.contentTheme != null ? this.contentTheme.createMinion(level) : (Mob)this.theme.minion().create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                     if (enemy != null) {
                        enemy.snapTo(
                           plate.getX() + (random.nextDouble() * 6.0 - 3.0), plate.getY() + 1, plate.getZ() + (random.nextDouble() * 6.0 - 3.0), 0.0F, 0.0F
                        );
                        AttributeInstance ambushAttack = enemy.getAttribute(Attributes.ATTACK_DAMAGE);
                        if (ambushAttack != null) {
                           ambushAttack.setBaseValue(
                              new double[]{5.0, 7.0, 10.0, 14.0, 20.0}[this.rarity.ordinal()] * DungeonV2Balance.current().ordinaryMelee()
                           );
                        }

                        enemy.addTag("eternia_dungeons_summoned");
                        if (level.addFreshEntity(enemy)) {
                           DungeonTensuraBridge.applyNativeEP(enemy, DungeonV2Balance.current().ordinaryEp(this.rarity.ordinal()));
                           this.dungeonMobs.add(enemy.getUUID());
                        }
                     }
                  }

                  player.sendSystemMessage(Component.literal("AMBUSH! The dungeon stirs!").withStyle(ChatFormatting.RED), true);
                  break;
               case 4:
                  player.hurt(level.damageSources().magic(), 14.0F + this.rarity.ordinal() * 10);
                  level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, plate.getX() + 0.5, plate.getY() + 1.1, plate.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
                  player.sendSystemMessage(Component.literal("FUSE RUNE! The floor detonates!").withStyle(ChatFormatting.RED), true);
                  break;
               case 5:
                  player.setRemainingFireTicks(Math.max(player.getRemainingFireTicks(), 90));
                  player.hurt(level.damageSources().lava(), 12.0F + this.rarity.ordinal() * 6);
                  level.sendParticles(ParticleTypes.LAVA, plate.getX() + 0.5, plate.getY() + 1.2, plate.getZ() + 0.5, 28, 0.7, 0.6, 0.7, 0.07);
                  player.sendSystemMessage(Component.literal("MAGMA GEYSER! Retreat!").withStyle(ChatFormatting.GOLD), true);
            }

            level.sendParticles(ParticleTypes.SMOKE, plate.getX() + 0.5, plate.getY() + 0.8, plate.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.03);
         }
      }
   }

   public void onBreak(BreakBlockEvent event) {
      if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION)) {
         if (event.getState().getBlock() != DungeonBlocks.ORE_CRYSTAL.get() && event.getState().getBlock() != Blocks.COBWEB) {
            event.setCanceled(true);
         }
      }
   }

   public void onPlace(EntityPlaceEvent event) {
      if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION)) {
         if (event.getEntity() instanceof Player) {
            event.setCanceled(true);
         }
      }
   }

   public void onExplosion(Detonate event) {
      if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION)) {
         event.getAffectedBlocks().clear();
      }
   }

   public void onEntityTravel(EntityTravelToDimensionEvent event) {
      if (event.getEntity().entityTags().contains("eternia_dungeons_summoned") && !event.getDimension().equals(DIMENSION)) {
         event.setCanceled(true);
         LOG.warn("Blocked dungeon mob leaving instance dimension: {}", event.getEntity().getUUID());
      }
   }

   public void onEntityJoin(EntityJoinLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel world
         && !world.dimension().equals(DIMENSION)
         && event.getEntity().entityTags().contains("eternia_dungeons_summoned")) {
         event.setCanceled(true);
         LOG.warn("Denied escaped dungeon entity in {}: {}", world.dimension().identifier(), event.getEntity().getUUID());
      }
   }

   private void cullEscapedDungeonMobs(MinecraftServer server) {
      for (ServerLevel world : server.getAllLevels()) {
         if (!world.dimension().equals(DIMENSION)) {
            for (UUID id : this.dungeonMobs) {
               Entity entity = world.getEntity(id);
               if (entity != null && entity.entityTags().contains("eternia_dungeons_summoned")) {
                  entity.discard();
               }
            }

            if (this.bossId != null) {
               Entity escapedBoss = world.getEntity(this.bossId);
               if (escapedBoss != null && escapedBoss.entityTags().contains("eternia_dungeons_summoned")) {
                  escapedBoss.discard();
               }
            }
         }
      }
   }

   private void rejectExpiredEntrants(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         if (this.isDungeon(player)
            && (this.phase != DungeonSession.Phase.READY || this.collapseFailed || !this.returns.containsKey(player.getUUID()))
            && !this.collapseRespawns.containsKey(player.getUUID())) {
            ServerLevel safe = server.overworld();
            BlockPos spawn = safe.getRespawnData().pos();
            player.teleportTo(safe, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(),false);
            PacketDistributor.sendToPlayer(player, new DungeonHudPayload(false, this.rarity.ordinal(), 0, 1, 0, 0, false), new CustomPacketPayload[0]);
            this.title(
               player,
               Component.literal("DUNGEON SEALED").withStyle(ChatFormatting.RED),
               Component.literal("That instance no longer exists").withStyle(ChatFormatting.GRAY)
            );
            LOG.warn("Rejected stale dungeon return for {}", player.getGameProfile().name());
         }
      }
   }

   public void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         if (this.collapseRespawns.containsKey(p.getUUID())) {
            this.finishCollapseRespawn(p);
         } else {
            if (p.level().dimension().equals(LEGACY_DIMENSION)) {
               LOG.warn("Rescuing player {} from legacy dimension", p.getGameProfile().name());
               this.extract(p);
            } else if (!this.isDungeon(p) || this.phase == DungeonSession.Phase.READY && this.returns.containsKey(p.getUUID())) {
               if (this.isDungeon(p)) {
                  this.sendHud(p, true);
               }
            } else {
               this.rejectExpiredEntrants(p.level().getServer());
            }
         }
      }
   }

   public void onRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         this.finishCollapseRespawn(player);
      }
   }

   private void finishCollapseRespawn(ServerPlayer player) {
      DungeonSession.ReturnPoint point = this.collapseRespawns.remove(player.getUUID());
      if (point != null) {
         ServerLevel destination = player.level().getServer().getLevel(point.dimension());
         if (destination == null) {
            destination = player.level().getServer().overworld();
         }

         if (destination != null) {
            if (destination.dimension().equals(point.dimension())) {
               player.teleportTo(destination, point.position().x(), point.position().y(), point.position().z(), Set.of(), point.yaw(), point.pitch(),false);
            } else {
               BlockPos spawn = destination.getRespawnData().pos();
               player.teleportTo(destination, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(),false);
            }
         }

         try {
            DungeonRecoveryJournal.removeReturn(player.level().getServer(), player.getUUID());
         } catch (IOException var5) {
            LOG.error("Dungeon collapse journal cleanup failed", var5);
         }

         PacketDistributor.sendToPlayer(player, new DungeonHudPayload(false, this.rarity.ordinal(), 0, 1, 0, 0, false), new CustomPacketPayload[0]);
         this.title(
            player,
            Component.literal("THE DUNGEON CLAIMED YOU").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}),
            Component.literal("You failed to escape the collapse").withStyle(ChatFormatting.GRAY)
         );
      }
   }

   private void failCollapse(MinecraftServer server) {
      if (!this.collapseFailed) {
         this.collapseFailed = true;
         this.collapseClearAfter = this.tickNumber + 100L;
         this.portal.remove(server);

         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (this.isDungeon(player) && player.isAlive()) {
               DungeonSession.ReturnPoint rp = this.returns.remove(player.getUUID());
               if (rp == null) {
                  ServerLevel spawn = server.overworld();
                  BlockPos pos = spawn.getRespawnData().pos();
                  rp = new DungeonSession.ReturnPoint(spawn.dimension(), new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5), 0.0F, 0.0F);
               }

               this.collapseRespawns.put(player.getUUID(), rp);
               PacketDistributor.sendToPlayer(player, new DungeonHudPayload(false, this.rarity.ordinal(), 0, 1, 0, 0, false), new CustomPacketPayload[0]);
               this.title(
                  player,
                  Component.literal("DUNGEON COLLAPSE").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD}),
                  Component.literal("You failed to escape").withStyle(ChatFormatting.RED)
               );
               DamageSource source = player.damageSources().source(this.rarity == DungeonRarity.LEGENDARY ? LABYRINTH_COLLAPSE_DAMAGE : COLLAPSE_DAMAGE);
               player.hurt(source, Float.MAX_VALUE);
               if (player.isAlive()) {
                  player.setHealth(0.0F);
                  player.die(source);
               }
            }
         }

         LOG.warn("Dungeon collapsed: trapped players were killed; waiting for death handling before reset");
      }
   }

   public void tick(MinecraftServer server, int workBudget) {
      this.tickNumber++;
      this.rejectExpiredEntrants(server);
      if (this.tickNumber % 80L == 0L) {
         this.cullEscapedDungeonMobs(server);
      }

      this.portal.advanceConstruction(server);
      if (this.portal.active() != null
         && (this.phase == DungeonSession.Phase.BUILDING || this.phase == DungeonSession.Phase.CLEARING_FOR_GENERATION)
         && this.tickNumber % 10L == 0L) {
         DungeonPortal.Gate gate = this.portal.active();
         ServerLevel portalLevel = server.getLevel(gate.dimension());
         if (portalLevel != null) {
            this.portal.particles(portalLevel, gate);
         }
      }

      if (this.progressBarEnabled && this.tickNumber % 5L == 0L) {
         if (this.phase != DungeonSession.Phase.CLEARING_FOR_GENERATION && this.phase != DungeonSession.Phase.BUILDING) {
            if (this.phase == DungeonSession.Phase.READY) {
               this.generationBar.setProgress(1.0F);
               this.generationBar
                  .setName(
                     Component.literal(this.rarity.worldName() + " READY • ENTER THE PORTAL")
                        .withStyle(new ChatFormatting[]{ChatFormatting.GREEN, ChatFormatting.BOLD})
                  );
               if (this.hideGenerationBarAt < 0L) {
                  this.hideGenerationBarAt = this.tickNumber + 100L;
               }

               if (this.tickNumber >= this.hideGenerationBarAt) {
                  this.generationBar.removeAllPlayers();
                  this.generationBar.setVisible(false);
                  this.progressBarEnabled = false;
                  this.hideGenerationBarAt = -1L;
               }
            }
         } else {
            int width = (this.phase == DungeonSession.Phase.BUILDING ? this.plan.gridSize() : 4) * 21;
            int floors = this.phase == DungeonSession.Phase.BUILDING ? this.plan.floorCount() : 10;
            int volume = width * width * floors * 12;
            float segment = Math.min(1.0F, Math.max(0.0F, (float)this.cursor / Math.max(1, volume)));
            float progress = this.phase == DungeonSession.Phase.BUILDING ? 0.35F + 0.65F * segment : 0.35F * segment;
            this.generationBar.setProgress(progress);
            this.generationBar.setName(Component.literal(this.rarity.worldName() + " • GENERATING " + Math.round(progress * 100.0F) + "%"));
         }
      }

      if (this.phase == DungeonSession.Phase.CLEARING_FOR_GENERATION
         || this.phase == DungeonSession.Phase.BUILDING
         || this.phase == DungeonSession.Phase.CLEARING_FOR_RESET) {
         this.buildBatch(server, workBudget);
      } else if (this.phase == DungeonSession.Phase.READY && this.plan != null) {
         if (this.tickNumber % 20L == 0L) {
            int inside = 0;

            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               if (this.isDungeon(p)) {
                  inside++;
                  this.sendHud(p, true);
               }
            }

            if (inside > 0) {
               this.lastInsideTick = this.tickNumber;
            }

            if (this.collapseDeadline > 0L) {
               int remaining = this.remainingSeconds();
               if (remaining == 60 && inside > 0) {
                  for (ServerPlayer px : server.getPlayerList().getPlayers()) {
                     if (this.isDungeon(px)) {
                        this.title(
                           px,
                           Component.literal("ONE MINUTE REMAINS").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}),
                           Component.literal("Escape the dungeon").withStyle(ChatFormatting.GOLD)
                        );
                     }
                  }
               }

               if (remaining <= 0) {
                  this.failCollapse(server);
                  if (this.tickNumber >= this.collapseClearAfter) {
                     this.reset(server, false);
                  }

                  return;
               }
            } else if (inside == 0 && this.inactiveSeconds() <= 0) {
               LOG.info("Abandoned dungeon expired; cleanup");
               this.reset(server);
               return;
            }
         }

         if (!this.collapseFailed) {
            if (this.tickNumber % 10L == 0L) {
               this.tickGuardianAbilities(server);
            }

            if (this.tickNumber % 80L == 0L) {
               this.pruneEnemies(server);
            }

            this.checkPlayers(server);
            if (this.phase == DungeonSession.Phase.READY) {
               if (this.bossDefeated && this.collapseDeadline > 0L) {
                  boolean playersInside = false;

                  for (ServerPlayer pxx : server.getPlayerList().getPlayers()) {
                     if (this.isDungeon(pxx)) {
                        playersInside = true;
                        break;
                     }
                  }

                  if (!playersInside) {
                     LOG.info("All players extracted after guardian clear; closing portal");
                     this.reset(server);
                     return;
                  }
               }

               if (this.tickNumber % 12L == 0L) {
                  this.renderPortals(server);
               }
            }
         }
      }
   }

   private void tickGuardianAbilities(MinecraftServer server) {
      if (this.encounterKind.isArena() && this.bossSpawned && !this.bossDefeated && this.bossId != null) {
         ServerLevel level = server.getLevel(DIMENSION);
         if (level != null) {
            if (level.getEntity(this.bossId) instanceof Mob boss && boss.isAlive() && !this.nativeTensuraBoss(boss)) {
               if (!this.guardianPhaseTwo && boss.getMaxHealth() > 0.0F && boss.getHealth() <= boss.getMaxHealth() * 0.5F) {
                  this.guardianPhaseTwo = true;
                  boss.addEffect(new MobEffectInstance(MobEffects.SPEED, 2400, 1));

                  for (ServerPlayer player : level.players()) {
                     if (this.isDungeon(player)) {
                        this.title(
                           player,
                           Component.literal("GUARDIAN • SECOND PHASE").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}),
                           Component.literal("Watch the ground when the guardian charges").withStyle(ChatFormatting.GOLD)
                        );
                     }
                  }
               }

               if (this.guardianAttackAt > 0L && this.tickNumber >= this.guardianAttackAt) {
                  this.guardianAttackAt = -1L;
                  level.sendParticles(
                     ParticleTypes.EXPLOSION, this.guardianAttackTarget.x, this.guardianAttackTarget.y, this.guardianAttackTarget.z, 2, 0.5, 0.1, 0.5, 0.0
                  );

                  for (ServerPlayer playerx : level.players()) {
                     if (this.isDungeon(playerx) && !(playerx.distanceToSqr(this.guardianAttackTarget) > 36.0)) {
                        playerx.hurt(
                           level.damageSources().mobAttack(boss),
                           (float)Math.min(250.0, this.rarity.bossDamage * DungeonV2Balance.current().guardianMelee() * 0.5)
                        );
                     }
                  }
               }

               if (this.guardianAttackAt < 0L && this.tickNumber % 200L == 0L) {
                  ServerPlayer nearest = null;
                  double best = 576.0;

                  for (ServerPlayer playerxx : level.players()) {
                     if (this.isDungeon(playerxx)) {
                        double distance = playerxx.distanceToSqr(boss);
                        if (distance < best) {
                           best = distance;
                           nearest = playerxx;
                        }
                     }
                  }

                  if (nearest != null) {
                     this.guardianAttackTarget = nearest.position();
                     this.guardianAttackAt = this.tickNumber + 40L;

                     for (ServerPlayer p : level.players()) {
                        if (this.isDungeon(p)) {
                           DungeonMessages.playerNotice(p, "The guardian raises its arms", "{-A shockwave is coming.} **Leave the marked area!**", ChatFormatting.RED);
                        }
                     }

                     level.sendParticles(
                        ParticleTypes.FLAME,
                        this.guardianAttackTarget.x,
                        this.guardianAttackTarget.y + 0.1,
                        this.guardianAttackTarget.z,
                        24,
                        2.0,
                        0.05,
                        2.0,
                        0.05
                     );
                  }
               }
            }
         }
      }
   }

   private void checkPlayers(MinecraftServer server) {
      DungeonPortal.Gate gate = this.portal.active();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (this.portalCooldowns.getOrDefault(p.getUUID(), 0L) <= this.tickNumber) {
            if (this.isDungeon(p)) {
               DungeonSession.Position at = this.cellOf(p);
               if (at != null) {
                  this.checkTraps((ServerLevel)p.level(), p);
                  int f = at.floor();
                  LabyrinthLayout.Cell c = at.cell();
                  this.discoverRune(p, f, c);
                  if ((this.encounterKind.isArena() || f == this.plan.floorCount() - 1 && c == this.plan.boss()) && !this.bossDefeated && !this.bossSpawned) {
                     this.spawnBoss((ServerLevel)p.level());
                  } else {
                     this.spawnRoomEnemies((ServerLevel)p.level(), at);
                  }

                  if (!this.encounterKind.isArena() && f == this.plan.sanctuaryFloor() && c == this.plan.sanctuary() && this.sanctuaryNotified.add(p.getUUID())
                     )
                   {
                     this.title(
                        p,
                        Component.literal("SANCTUARY DISCOVERED").withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.BOLD}),
                        Component.literal("Enter the vortex to retreat safely").withStyle(ChatFormatting.WHITE)
                     );
                  }

                  if (!this.encounterKind.isArena() && f == this.plan.sanctuaryFloor() && c == this.plan.sanctuary() && this.insideRoomPortal(p, c, f)) {
                     this.extract(p);
                  } else if (this.bossDefeated
                     && (this.encounterKind.isArena() || f == this.plan.floorCount() - 1 && c == this.plan.boss())
                     && this.insideRoomPortal(p, c, f)) {
                     this.extractFinal(p);
                  }
               }
            } else if (gate != null && gate.contains(p) && this.ready()) {
               this.enter(p, gate);
            }
         }
      }
   }

   private DungeonSession.Position cellOf(ServerPlayer p) {
      if (this.plan != null && this.isDungeon(p)) {
         int x = (int)Math.floor(p.getX() - this.originX);
         int z = (int)Math.floor(p.getZ() - this.originZ);
         if (x >= 0 && z >= 0 && x < this.plan.gridSize() * 21 && z < this.plan.gridSize() * 21) {
            int floor = (int)Math.round((131.2 - p.getY()) / 12.0);
            floor = Math.max(0, Math.min(this.plan.floorCount() - 1, floor));
            return new DungeonSession.Position(floor, this.plan.floor(floor).cell(x / 21, z / 21));
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private boolean insideRoomPortal(ServerPlayer p, LabyrinthLayout.Cell c, int floor) {
      double x = this.encounterKind.isArena() ? this.exitX() : this.originX + c.x() * 21 + 10.5;
      double z = this.encounterKind.isArena() ? this.exitZ() : this.originZ + c.z() * 21 + 13.5;
      return Math.abs(p.getX() - x) < 0.65
         && Math.abs(p.getZ() - z) < 0.65
         && p.getY() >= this.floorBase(floor) + 2.7
         && p.getY() < this.floorBase(floor) + 5.1;
   }

   private void renderPortals(MinecraftServer server) {
      DungeonPortal.Gate entrance = this.portal.active();
      if (entrance != null) {
         ServerLevel level = server.getLevel(entrance.dimension());
         if (level != null) {
            this.portal.particles(level, entrance);
         }
      }

      ServerLevel level = server.getLevel(DIMENSION);
      if (level != null) {
         if (!this.encounterKind.isArena()) {
            this.renderRoomPortal(level, this.plan.sanctuary(), this.plan.sanctuaryFloor(), false);
         }

         if (this.bossDefeated) {
            this.renderRoomPortal(level, this.plan.boss(), this.plan.floorCount() - 1, true);
         }
      }
   }

   private void renderRoomPortal(ServerLevel level, LabyrinthLayout.Cell c, int floor, boolean victory) {
      level.sendParticles(
         victory ? ParticleTypes.END_ROD : ParticleTypes.REVERSE_PORTAL,
         this.encounterKind.isArena() ? this.exitX() : this.originX + c.x() * 21 + 10.5,
         this.floorBase(floor) + 4.2,
         this.encounterKind.isArena() ? this.exitZ() : this.originZ + c.z() * 21 + 13.5,
         2,
         0.8,
         0.9,
         0.1,
         0.025
      );
   }

   public String objectiveStatus() {
      return this.phase != DungeonSession.Phase.READY
         ? "No active dungeon objectives."
         : "Ancient seals: "
            + this.runeDiscovered.size()
            + "/"
            + this.runeObjectives.size()
            + (this.runeObjectives.isEmpty() ? " (no side seals on this layout)" : " | Step on copper, iron, then amethyst in marked side rooms for a guardian cache.");
   }

   private void placeRuneObjectives(ServerLevel level) {
      this.runeObjectives.clear();
      this.runeDiscovered.clear();
      this.runeProgress.clear();
      this.runeStood.clear();
      this.bonusCachePlaced = false;
      if (!this.encounterKind.isArena()) {
         List<DungeonSession.Position> options = new ArrayList<>();

         for (int f = 0; f < this.plan.floorCount(); f++) {
            LabyrinthLayout layout = this.plan.floor(f);

            for (LabyrinthLayout.Cell c : layout.all()) {
               if (c != layout.spawn()
                  && c != layout.goal()
                  && (f != this.plan.sanctuaryFloor() || c != this.plan.sanctuary())
                  && (f != this.plan.floorCount() - 1 || c != this.plan.boss())
                  && !layout.mainRoute().contains(c)
                  && RoomGeometry.style(layout, c, this.plan.seed(), f) == RoomGeometry.Style.CHAMBER) {
                  options.add(new DungeonSession.Position(f, c));
               }
            }
         }

         Collections.shuffle(options, new Random(this.plan.seed() ^ 47761006314L));
         int desired = Math.min(options.size(), Math.max(1, this.rarity.ordinal() + 1));

         for (int i = 0; i < desired; i++) {
            DungeonSession.Position at = options.get(i);
            LabyrinthLayout.Cell cx = at.cell();
            int f = at.floor();
            String key = f + ":" + cx.x() + ":" + cx.z();
            this.runeObjectives.add(key);
            // A three-rune floor sequence. Make the route through the central cross readable.
            for (int step = 0; step < 3; step++) {
               BlockPos rune = new BlockPos(this.originX + cx.x() * 21 + 7 + step * 3, this.floorBase(f) + 2, this.originZ + cx.z() * 21 + 10);
               level.setBlock(rune, switch (step) { case 0 -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("copper_block")).defaultBlockState(); case 1 -> Blocks.IRON_BLOCK.defaultBlockState(); default -> Blocks.AMETHYST_BLOCK.defaultBlockState(); }, 3);
               for (int h = 1; h <= 2; h++) {
                  BlockPos air = rune.above(h);
                  this.traps.remove(air);
                  level.setBlock(air, Blocks.AIR.defaultBlockState(), 18);
               }
            }
         }
      }
   }

   private void discoverRune(ServerPlayer player, int floor, LabyrinthLayout.Cell c) {
      if (this.phase == DungeonSession.Phase.READY) {
         String key = floor + ":" + c.x() + ":" + c.z();
         if (!this.runeObjectives.contains(key) || this.runeDiscovered.contains(key)) return;
         // Share progress for the whole party, so one cache can never be duplicated.
         int next = this.runeProgress.getOrDefault(key, 0);
         int x = player.blockPosition().getX() - this.originX - c.x() * 21;
         int z = player.blockPosition().getZ() - this.originZ - c.z() * 21;
         int step = z != 10 || player.blockPosition().getY() != this.floorBase(floor) + 3 ? -1 : x == 7 ? 0 : x == 10 ? 1 : x == 13 ? 2 : -1;
         if (step < 0) { this.runeStood.remove(player.getUUID()); return; }
         if ((key + ":" + step).equals(this.runeStood.put(player.getUUID(), key + ":" + step))) return;
         if (step != next) {
            // Holding a just-completed tile does not reset the sequence.
            if (step != next - 1) {
               this.runeProgress.put(key, step == 0 ? 1 : 0);
               player.sendSystemMessage(Component.literal("Rune order: copper, iron, amethyst.").withStyle(ChatFormatting.YELLOW), true);
            }
            return;
         }
         this.runeProgress.put(key, next + 1);
         if (next < 2) {
            player.sendSystemMessage(Component.literal("Seal " + (next + 1) + "/3 • copper → iron → amethyst").withStyle(ChatFormatting.AQUA), true);
            return;
         }
         if (this.runeDiscovered.add(key)) {
            for (ServerPlayer p : player.level().getServer().getPlayerList().getPlayers()) {
               if (this.isDungeon(p)) {
                  p.sendSystemMessage(
                     Component.literal("Ancient seal recovered • " + this.runeDiscovered.size() + "/" + this.runeObjectives.size())
                        .withStyle(ChatFormatting.AQUA),
                     true
                  );
               }
            }
         }
      }
   }

   private void grantObjectiveBonus(ServerLevel level) {
      if (!this.bonusCachePlaced && !this.runeObjectives.isEmpty() && this.runeDiscovered.size() >= this.runeObjectives.size()) {
         if (this.plan != null) {
            LabyrinthLayout.Cell goal = this.plan.boss();
            int f = this.plan.floorCount() - 1;
            BlockPos cache = new BlockPos(this.originX + goal.x() * 21 + 12, this.floorBase(f) + 3, this.originZ + goal.z() * 21 + 10);
            if (level.getBlockState(cache).isAir()) {
               level.setBlock(cache, Blocks.CHEST.defaultBlockState(), 3);
               if (level.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity chest) {
                  String table = this.contentTheme == null ? this.rarity.lootTable : this.contentTheme.chest(this.rarity);
                  chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(table)));
                  chest.setLootTableSeed(this.plan.seed() ^ 5020209L);
                  chest.setChanged();
                  this.bonusCachePlaced = true;

                  for (ServerPlayer p : level.players()) {
                     if (this.isDungeon(p)) {
                        DungeonMessages.playerNotice(
                           p, "A hidden cache opens", "You found {+every ancient seal}. **Take the bonus chest** before you leave.", ChatFormatting.GOLD
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private void buildBatch(MinecraftServer server, int workBudget) {
      ServerLevel level = server.getLevel(DIMENSION);
      if (level != null && this.plan != null) {
         boolean building = this.phase == DungeonSession.Phase.BUILDING;
         int size = building ? this.plan.gridSize() : 4;
         int floors = building ? this.plan.floorCount() : 10;
         int width = size * 21;
         int volume = width * width * floors * 12;
         int steps = 0;

         while (this.cursor < volume && steps++ < workBudget) {
            int x = this.cursor % width;
            int z = this.cursor / width % width;
            int y = this.cursor / (width * width);
            this.cursor++;
            int f = floors - 1 - y / 12;
            int localY = y % 12;
            BlockPos pos = new BlockPos(this.originX + x, this.floorBase(f) + localY, this.originZ + z);
            if (building) {
               BlockState state = this.getTileState(x, localY, z, f);
               if (!state.isAir()) {
                  level.setBlock(pos, state, 18);
               }
            } else if (!level.getBlockState(pos).isAir()) {
               level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
            }
         }

         if (this.cursor >= volume) {
            this.cursor = 0;
            if (this.phase == DungeonSession.Phase.CLEARING_FOR_GENERATION) {
               this.phase = DungeonSession.Phase.BUILDING;
            } else if (this.phase == DungeonSession.Phase.BUILDING) {
               if (this.encounterKind.isArena()) {
                  DungeonArenaBuilder.decorateLarge(level, this.originX, this.floorBase(0), this.originZ, this.contentTheme.arena());
               } else {
                  this.buildStairways(level);
                  this.decorateRooms(level);
                  LabyrinthLayout.Cell bossCell = this.plan.boss();
                  int bossFloor = this.plan.floorCount() - 1;
                  DungeonArenaBuilder.decorate(
                     level,
                     this.originX + bossCell.x() * 21,
                     this.floorBase(bossFloor),
                     this.originZ + bossCell.z() * 21,
                     this.contentTheme == null ? DungeonArenaStyle.defaultFor(this.theme) : this.contentTheme.arena()
                  );
                  DungeonRoomLibrary.decorate(level, this.plan, this.theme, this.originX, this.originZ, 128, 12, this.rarity.ordinal());
                  this.buildStairways(level); // again, so no decoration is left standing on the steps
                  this.generateLoot(level);
                  this.placeRuneObjectives(level);
               }

               this.readyTick = this.tickNumber;
               this.phase = DungeonSession.Phase.READY;
               LOG.info("Dungeon READY: theme={} floors={} rooms={}", new Object[]{this.theme.title, this.plan.floorCount(), this.plan.roomCount()});
            } else {
               this.purgeLoadedEntities(level);
               this.phase = DungeonSession.Phase.IDLE;
               this.plan = null;
               this.returns.clear();
               this.portalCooldowns.clear();
               this.ownerLoot.clear();
               this.currentBoss = "Not encountered";
               LOG.info("Dungeon slot #{} cleaned; coordinates permanently retired", this.slotIndex);
            }
         }
      }
   }

   private void purgeLoadedEntities(ServerLevel level) {
      AABB bounds = new AABB(this.originX - 1, 18.0, this.originZ - 1, this.originX + 84 + 1, 143.0, this.originZ + 84 + 1);

      for (Entity entity : level.getEntitiesOfClass(Entity.class, bounds, e -> !(e instanceof ServerPlayer))) {
         entity.discard();
      }
   }

   private void decorateRooms(ServerLevel level) {
      if (!this.encounterKind.isArena()) {
         for (int f = 0; f < this.plan.floorCount(); f++) {
            for (LabyrinthLayout.Cell c : this.plan.floor(f).all()) {
               int bx = this.originX + c.x() * 21;
               int bz = this.originZ + c.z() * 21;
               int base = this.floorBase(f);
               Random r = new Random(this.plan.seed() ^ f * 7919L ^ c.x() * 19219L ^ c.z() * 41617L);

               for (int x : new int[]{4, 16}) {
                  for (int z : new int[]{4, 16}) {
                     level.setBlock(new BlockPos(bx + x, base + 2, bz + z), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 3);
                     if (r.nextBoolean()) {
                        level.setBlock(new BlockPos(bx + x, base + 8, bz + z), Blocks.IRON_CHAIN.defaultBlockState(), 3);
                     }
                  }
               }

               if (this.theme != DungeonTheme.WEBBED_DEPTHS) {
                  for (int i = 0; i < 2; i++) {
                     int x = 5 + r.nextInt(11);
                     int zx = 5 + r.nextInt(11);
                     BlockPos tile = new BlockPos(bx + x, base + 3, bz + zx);
                     if (level.getBlockState(tile).isAir()) {
                        level.setBlock(tile, Blocks.MOSS_CARPET.defaultBlockState(), 3);
                     }
                  }
               } else {
                  boolean navigational = f == 0 && c == this.plan.floor(0).spawn()
                     || f == this.plan.sanctuaryFloor() && c == this.plan.sanctuary()
                     || f == this.plan.floorCount() - 1 && c == this.plan.boss()
                     || f < this.plan.floorCount() - 1 && c == this.plan.floor(f).goal();
                  int count = navigational ? 3 : 18 + r.nextInt(15);
                  if (!navigational) {
                     for (LabyrinthLayout.Direction doorway : c.doors()) {
                        for (int across = 9; across <= 11; across++) {
                           for (int h = 3; h <= 5; h++) {
                              if (h <= 3 || r.nextInt(100) >= 35) {
                                 int webX = doorway == LabyrinthLayout.Direction.WEST ? 4 : (doorway == LabyrinthLayout.Direction.EAST ? 16 : across);
                                 int webZ = doorway == LabyrinthLayout.Direction.NORTH ? 4 : (doorway == LabyrinthLayout.Direction.SOUTH ? 16 : across);
                                 BlockPos choke = new BlockPos(bx + webX, base + h, bz + webZ);
                                 if (level.getBlockState(choke).isAir()) {
                                    level.setBlock(choke, Blocks.COBWEB.defaultBlockState(), 3);
                                 }
                              }
                           }
                        }
                     }
                  }

                  for (int ix = 0; ix < count; ix++) {
                     int x = 4 + r.nextInt(13);
                     int zx = 4 + r.nextInt(13);
                     int y = 3 + r.nextInt(5);
                     BlockPos cob = new BlockPos(bx + x, base + y, bz + zx);
                     if (level.getBlockState(cob).isAir()) {
                        level.setBlock(cob, Blocks.COBWEB.defaultBlockState(), 3);
                     }
                  }
               }

               int variation = c.variation();

               for (int x : new int[]{5, 15}) {
                  for (int zx : new int[]{5, 15}) {
                     if (r.nextInt(3) == 0) {
                        BlockPos site = new BlockPos(bx + x, base + 3, bz + zx);
                        if (level.getBlockState(site).isAir()) {
                           level.setBlock(site, (variation == 2 ? Blocks.MOSS_BLOCK : Blocks.STONE_BRICK_SLAB).defaultBlockState(), 3);
                        }
                     }
                  }
               }

               if (variation == 1) {
                  for (int x = 4; x <= 16; x++) {
                     for (int zxx = 4; zxx <= 16; zxx++) {
                        int radius = (x - 10) * (x - 10) + (zxx - 10) * (zxx - 10);
                        if (radius >= 33 && radius <= 43 && r.nextInt(3) == 0 && (x < 9 || x > 11) && (zxx < 9 || zxx > 11)) {
                           BlockPos ring = new BlockPos(bx + x, base + 3, bz + zxx);
                           if (level.getBlockState(ring).isAir()) {
                              level.setBlock(ring, Blocks.MOSSY_STONE_BRICK_SLAB.defaultBlockState(), 3);
                           }
                        }
                     }
                  }
               }

               if ((f != 0 || c != this.plan.floor(0).spawn()) && (f != this.plan.sanctuaryFloor() || c != this.plan.sanctuary())) {
                  for (int ixx = 0; ixx < 2 + r.nextInt(3); ixx++) {
                     int x = r.nextBoolean() ? 5 : 15;
                     int zxxx = 5 + r.nextInt(11);
                     BlockPos prop = new BlockPos(bx + x, base + 3, bz + zxxx);
                     if (level.getBlockState(prop).isAir()) {
                        if (this.theme == DungeonTheme.OSSUARY && r.nextBoolean()) {
                           level.setBlock(prop, Blocks.SKELETON_SKULL.defaultBlockState(), 3);
                        } else if (r.nextBoolean()) {
                           level.setBlock(prop, Blocks.BARREL.defaultBlockState(), 3);
                           if (level.getBlockEntity(prop) instanceof RandomizableContainerBlockEntity barrel) {
                              String barrelLoot = this.contentTheme == null ? "minecraft:chests/abandoned_mineshaft" : this.contentTheme.barrel(this.rarity);
                              if (r.nextInt(5) == 0) {
                                 barrelLoot = this.contentTheme == null ? this.rarity.lootTable : this.contentTheme.chest(this.rarity);
                              }

                              barrel.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(barrelLoot)));
                              barrel.setLootTableSeed(this.plan.seed() ^ prop.asLong());
                              barrel.setChanged();
                           }
                        } else {
                           level.setBlock(prop, Blocks.MOSS_BLOCK.defaultBlockState(), 3);
                        }
                     }
                  }
               }

               for (int ixxx = 0; ixxx < (this.theme == DungeonTheme.LUSH_GROTTO ? 10 : 4); ixxx++) {
                  int x = 4 + r.nextInt(13);
                  int zxxx = 4 + r.nextInt(13);
                  BlockPos ceiling = new BlockPos(bx + x, base + 8, bz + zxxx);
                  if (level.getBlockState(ceiling).isAir()) {
                     level.setBlock(ceiling, Blocks.CAVE_VINES.defaultBlockState(), 3);
                  }
               }

               this.decorateCornerSetpieces(level, c, f, bx, bz, base, r);
               this.roomFurniture(level, c, f, bx, bz, base);
            }
         }
      }
   }

   /** Three original, seed-stable combat layouts. Central cross and door mouths stay open.
    * Only ordinary chambers get props; no boss, stair, entrance, sanctuary or winding hall changes. */
   private void roomFurniture(ServerLevel level, LabyrinthLayout.Cell c, int f, int bx, int bz, int base) {
      var layout = this.plan.floor(f);
      if (c == layout.spawn() || c == layout.goal() || c == layout.safe()
         || f == this.plan.sanctuaryFloor() && c == this.plan.sanctuary()
         || f == this.plan.floorCount() - 1 && c == this.plan.boss()
         || RoomGeometry.style(layout, c, this.plan.seed(), f) != RoomGeometry.Style.CHAMBER) return;
      int style = Math.floorMod(this.plan.seed() ^ f * 7919L ^ c.x() * 19219L ^ c.z() * 41617L, 3);
      for (int side : new int[]{-1, 1}) {
         int x = 10 + side * 5;
         for (int z : new int[]{6, 14}) {
            if (style == 0) { // column court: line-of-sight blockers
               for (int h = 3; h <= 5; h++) this.roomProp(level, bx+x, base+h, bz+z, Blocks.CHISELED_STONE_BRICKS);
            } else if (style == 1) { // broken library: two short parallel shelves
               for (int j = -1; j <= 1; j++) this.roomProp(level, bx+x, base+3, bz+z+j, Blocks.BOOKSHELF);
            } else { // rings of low barricades, for ranged combat and flanking
               for (int j = -1; j <= 1; j++) this.roomProp(level, bx+x+j, base+3, bz+z, Blocks.STONE_BRICK_SLAB);
               this.roomProp(level, bx+x, base+4, bz+z, Blocks.LANTERN);
            }
         }
      }
   }

   private void roomProp(ServerLevel l, int x, int y, int z, net.minecraft.world.level.block.Block block) {
      BlockPos p = new BlockPos(x, y, z);
      if (l.getBlockState(p).isAir()) l.setBlock(p, block.defaultBlockState(), 3);
   }

   private void decorateCornerSetpieces(ServerLevel level, LabyrinthLayout.Cell c, int floor, int bx, int bz, int base, Random r) {
      boolean protectedRoom = floor == 0 && c == this.plan.floor(0).spawn()
         || floor == this.plan.sanctuaryFloor() && c == this.plan.sanctuary()
         || floor == this.plan.floorCount() - 1 && c == this.plan.boss()
         || floor < this.plan.floorCount() - 1 && c == this.plan.floor(floor).goal();
      int setpieces = protectedRoom ? 1 : 2 + (c.degree() == 1 ? 1 : 0);
      int[][] corners = new int[][]{{6, 6}, {14, 14}, {6, 14}, {14, 6}};

      for (int i = 0; i < setpieces; i++) {
         int[] corner = corners[(i + r.nextInt(4)) % 4];
         int x = bx + corner[0];
         int z = bz + corner[1];
         BlockPos footing = new BlockPos(x, base + 3, z);
         if (level.getBlockState(footing).isAir()) {
            BlockState support = switch (this.theme) {
               case CRYPT -> Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
               case OSSUARY -> Blocks.BONE_BLOCK.defaultBlockState();
               case WEBBED_DEPTHS -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
               case LUSH_GROTTO -> Blocks.MOSS_BLOCK.defaultBlockState();
            };
            level.setBlock(footing, support, 3);
            BlockPos above = footing.above();
            if (level.getBlockState(above).isAir()) {
               level.setBlock(above, support, 3);
            }

            BlockPos ornament = footing.above(2);
            if (level.getBlockState(ornament).isAir()) {
               switch (this.theme) {
                  case CRYPT:
                     level.setBlock(ornament, r.nextBoolean() ? Blocks.SOUL_LANTERN.defaultBlockState() : Blocks.SKELETON_SKULL.defaultBlockState(), 3);
                     break;
                  case OSSUARY:
                     level.setBlock(ornament, r.nextBoolean() ? Blocks.SOUL_LANTERN.defaultBlockState() : Blocks.SKELETON_SKULL.defaultBlockState(), 3);
                     break;
                  case WEBBED_DEPTHS:
                     level.setBlock(ornament, Blocks.COBWEB.defaultBlockState(), 3);

                     for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                           if (r.nextInt(3) == 0) {
                              BlockPos web = ornament.offset(dx, 1, dz);
                              if (level.getBlockState(web).isAir()) {
                                 level.setBlock(web, Blocks.COBWEB.defaultBlockState(), 3);
                              }
                           }
                        }
                     }
                     break;
                  case LUSH_GROTTO:
                     level.setBlock(ornament, r.nextBoolean() ? Blocks.FLOWERING_AZALEA.defaultBlockState() : Blocks.AZALEA.defaultBlockState(), 3);
               }
            }
         }
      }

      if (this.theme == DungeonTheme.LUSH_GROTTO && !protectedRoom) {
         for (int ix = 0; ix < 3; ix++) {
            int x = bx + (r.nextBoolean() ? 7 : 13);
            int z = bz + (r.nextBoolean() ? 7 : 13);
            BlockPos top = new BlockPos(x, base + 8, z);
            if (level.getBlockState(top).isAir()) {
               level.setBlock(top, r.nextInt(4) == 0 ? Blocks.SPORE_BLOSSOM.defaultBlockState() : Blocks.HANGING_ROOTS.defaultBlockState(), 3);
            }
         }
      }
   }

   private void buildStairways(ServerLevel level) {
      for (int f = 0; f < this.plan.floorCount() - 1; f++) {
         LabyrinthLayout.Cell c = this.plan.floor(f).goal();
         int bx = this.originX + c.x() * 21;
         int bz = this.originZ + c.z() * 21;
         int top = this.floorBase(f);
         StairPath.Style pattern = StairPath.choose(this.plan.seed(), f);
         StairPath.Step[] steps = StairPath.steps(pattern);

         List<StairPath.Tread> treads = StairPath.treads(steps);
         BlockState stair = switch (this.theme) {
            case CRYPT -> Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState();
            case OSSUARY -> Blocks.STONE_BRICK_STAIRS.defaultBlockState();
            case WEBBED_DEPTHS -> Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState();
            case LUSH_GROTTO -> Blocks.MOSSY_STONE_BRICK_STAIRS.defaultBlockState();
         };

         for (StairPath.Tread tread : treads) {
            for (int air = 1; air <= 4; air++) {
               level.setBlock(new BlockPos(bx + tread.x(), top + 1 - tread.down() + air, bz + tread.z()), Blocks.AIR.defaultBlockState(), 18);
            }
         }

         for (StairPath.Tread tread : treads) {
            // A stair faces its tall side: back the way you came down.
            Direction facing = tread.dx() == 1 ? Direction.WEST : (tread.dx() == -1 ? Direction.EAST : (tread.dz() == 1 ? Direction.NORTH : Direction.SOUTH));
            level.setBlock(new BlockPos(bx + tread.x(), top + 1 - tread.down(), bz + tread.z()), (BlockState)stair.setValue(StairBlock.FACING, facing), 3);
         }

         // In the ceiling above the top step, clear of the way down.
         level.setBlock(new BlockPos(bx + 5, top + 8, bz + 10), Blocks.SEA_LANTERN.defaultBlockState(), 3);
      }
   }

   private BlockState getTileState(int x, int y, int z, int floor) {
      if (this.encounterKind.isArena()) {
         return this.getArenaTile(x, y, z, floor);
      } else {
         LabyrinthLayout l = this.plan.floor(floor);
         LabyrinthLayout.Cell c = l.cell(x / 21, z / 21);
         int tx = x % 21;
         int tz = z % 21;
         int width = this.plan.gridSize() * 21;
         if (x == 0 || z == 0 || x == width - 1 || z == width - 1 || y == 0 || y == 11) {
            return Blocks.BEDROCK.defaultBlockState();
         } else if (y <= 2) {
            if (y == 2 && tx == 10 && tz == 10) {
               if (floor == 0 && c == this.plan.floor(0).spawn()) {
                  return Blocks.EMERALD_BLOCK.defaultBlockState();
               }

               if (floor == this.plan.sanctuaryFloor() && c == this.plan.sanctuary()) {
                  return Blocks.LAPIS_BLOCK.defaultBlockState();
               }

               if (floor == this.plan.floorCount() - 1 && c == this.plan.boss()) {
                  return Blocks.GOLD_BLOCK.defaultBlockState();
               }
            }

            return this.stone(x, y, z, floor);
         } else if (y >= 9) {
            return this.stone(x, y, z, floor);
         } else {
            boolean edge = tx < 3 || tz < 3 || tx >= 18 || tz >= 18;
            if (edge) {
               int across = tx >= 3 && tx < 18 ? tx : tz;
               LabyrinthLayout.Direction face = tz < 3
                  ? LabyrinthLayout.Direction.NORTH
                  : (tz >= 18 ? LabyrinthLayout.Direction.SOUTH : (tx < 3 ? LabyrinthLayout.Direction.WEST : LabyrinthLayout.Direction.EAST));
               boolean joined = RoomGeometry.join(l, c, face, this.plan.seed(), floor, this.rarity.ordinal());
               boolean open = c.doors().contains(face) && y <= (joined ? 8 : 6) && across >= (joined ? 5 : 9) && across <= (joined ? 15 : 11);
               return open ? Blocks.AIR.defaultBlockState() : this.stone(x, y, z, floor);
            } else if (y >= 3 && y <= 7 && RoomGeometry.interiorWall(l, c, this.plan.seed(), floor, tx, tz)) {
               return this.stone(x, y, z, floor);
            } else {
               if (tz == 13 && tx == 10 && y >= 3 && y <= 4) {
                  if (floor == this.plan.sanctuaryFloor() && c == this.plan.sanctuary()) {
                     return DungeonPortal.surface(this.rarity, Direction.NORTH, 4 - y);
                  }

                  if (floor == this.plan.floorCount() - 1 && c == this.plan.boss()) {
                     return Blocks.IRON_BARS.defaultBlockState();
                  }
               }

               if ((tx == 3 || tx == 17) && (tz == 3 || tz == 17) && y <= 7) {
                  return this.stone(x, y, z, floor);
               } else if (tx == 10 && tz == 10 && y == 8) {
                  return Blocks.SEA_LANTERN.defaultBlockState();
               } else {
                  return this.theme != DungeonTheme.WEBBED_DEPTHS || y != 8 || (tx != 4 || tz != 5) && (tx != 16 || tz != 15)
                     ? Blocks.AIR.defaultBlockState()
                     : Blocks.COBWEB.defaultBlockState();
               }
            }
         }
      }
   }

   private BlockState getArenaTile(int x, int y, int z, int floor) {
      int dx = x - 31;
      int dz = z - 31;
      int r = dx * dx + dz * dz;
      if (x == 0 || z == 0 || x == 62 || z == 62 || y == 0 || y == 11) {
         return Blocks.BEDROCK.defaultBlockState();
      } else if (y <= 2) {
         return this.stone(x, y, z, floor);
      } else if (r >= 841) {
         return this.stone(x, y, z, floor);
      } else if (r >= 676 && y <= 6) {
         return this.stone(x, y, z, floor);
      } else if (r >= 576 && y <= 4) {
         return this.stone(x, y, z, floor);
      } else if (y == 10 && r > 576) {
         return this.stone(x, y, z, floor);
      } else if (y == 9 && this.contentTheme != null && this.contentTheme.arena() == DungeonArenaStyle.DOME && r >= 289 && r <= 324) {
         return Blocks.STAINED_GLASS.lightBlue().defaultBlockState();
      } else {
         return y == 10 && r == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.AIR.defaultBlockState();
      }
   }

   private BlockState stone(int x, int y, int z, int f) {
      long h = this.plan.seed() ^ x * 2654435769L ^ z * 2246822519L ^ (y + f * 12) * 3266489917L;
      h ^= h >>> 33;
      h *= -49064778989728563L;
      h ^= h >>> 33;
      int n = Math.floorMod(h, 100);
      if (this.contentTheme != null) {
         return this.contentTheme.structuralState(n);
      } else if (n < 9) {
         return this.theme.primary.defaultBlockState();
      } else if (n < 20) {
         return this.theme.secondary.defaultBlockState();
      } else {
         return n < 23 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
      }
   }

   public static enum Phase {
      IDLE,
      CLEARING_FOR_GENERATION,
      BUILDING,
      READY,
      CLEARING_FOR_RESET;
   }

   private record Position(int floor, LabyrinthLayout.Cell cell) {
   }

   private record ReturnPoint(ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch) {
   }

   public record Snapshot(
      DungeonSession.Phase phase,
      Long seed,
      int rooms,
      int checkedBlocks,
      int players,
      String safeRoom,
      boolean bossSpawned,
      boolean bossDefeated,
      boolean worldPortal,
      String rarityName,
      int remainingSeconds,
      String forks,
      String bossName,
      int chests,
      int floors,
      String theme
   ) {
   }
}
