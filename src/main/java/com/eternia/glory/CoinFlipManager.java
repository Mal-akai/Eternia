package com.eternia.glory;

import eternia.text.Voice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

public final class CoinFlipManager {
   public static final int FLIP_TICKS = 24;
   private static final String LEGACY_IN_FLIGHT_TAG = "eternia_glory_physical_toss_pending";
   private static final List<CoinFlipManager.Pending> PENDING = new ArrayList<>();
   private static MinecraftServer currentServer;

   private CoinFlipManager() {
   }

   private static void switchServer(MinecraftServer server) {
      if (currentServer != server) {
         cleanupAll();
         currentServer = server;
      }
   }

   private static void cleanupAll() {
      for (CoinFlipManager.Pending old : PENDING) {
         dispose(old);
      }

      PENDING.clear();
   }

   public static boolean start(ServerPlayer player, InteractionHand hand) {
      if (player.getCooldowns().isOnCooldown(new ItemStack(GloryMod.GOD_COIN.get()))) {
         return false;
      } else {
         ItemStack handStack = player.getItemInHand(hand);
         if (handStack.is((Item)GloryMod.GOD_COIN.get()) && !handStack.isEmpty()) {
            MinecraftServer server = player.level().getServer();
            if (server == null) {
               return false;
            } else {
               switchServer(server);
               boolean heads = GloryMath.LUCK.nextBoolean();   // players bet on these too
               boolean divine = player.getRandom().nextInt(256) == 0;
               ServerLevel level = player.level();
               CoinFlipManager.TossSpace space = locate(player, PENDING.stream().filter(f -> f.playerId.equals(player.getUUID())).count());
               ItemDisplay visual = null;
               UUID pendingId = UUID.randomUUID();
               boolean reserved = false;
               boolean consumed = false;
               ItemStack before = handStack.copy();

               try {
                  visual = createDisplay(level, space.origin(), player.getYRot());
                  if (visual == null) {
                     return false;
                  } else {
                     GloryLedger ledger = GloryLedger.get(server);
                     ledger.queuePhysicalCoin(
                        new GloryLedger.PendingPhysicalCoin(
                           pendingId, player.getUUID(), level.dimension().identifier().toString(), space.landing().x, space.landing().y, space.landing().z
                        )
                     );
                     reserved = true;
                     handStack.shrink(1);
                     consumed = true;
                     player.getInventory().setChanged();
                     player.inventoryMenu.broadcastChanges();
                     PENDING.add(
                        new CoinFlipManager.Pending(
                           player.getUUID(),
                           server.getTickCount(),
                           heads,
                           divine,
                           space.origin(),
                           space.landing(),
                           level,
                           player.getYRot(),
                           visual,
                           pendingId,
                           null
                        )
                     );
                     player.getCooldowns().addCooldown(new ItemStack(GloryMod.GOD_COIN.get()), 24);
                     launchEffects(level, space.origin());
                     return true;
                  }
               } catch (RuntimeException var14) {
                  GloryMod.LOGGER.error("God Coin toss failed to initialize; restoring held coin", var14);
                  if (consumed) {
                     player.setItemInHand(hand, before);
                     player.getInventory().setChanged();
                     player.inventoryMenu.broadcastChanges();
                  }

                  if (reserved) {
                     GloryLedger.get(server).finishPhysicalCoin(pendingId);
                  }

                  PENDING.removeIf(pending -> pendingId.equals(pending.pendingCoinId));
                  if (visual != null && !visual.isRemoved()) {
                     visual.discard();
                  }

                  return false;
               }
            }
         } else {
            return false;
         }
      }
   }

   public static void startChallenge(ServerPlayer challenger, ServerPlayer challengee, boolean heads, UUID wagerId) {
      MinecraftServer server = challenger.level().getServer();
      if (server == null) {
         throw new IllegalStateException("Server is unavailable");
      } else {
         switchServer(server);
         List<ServerPlayer> observers = new ArrayList<>();
         observers.add(challengee);
         if (challengee.level() != challenger.level() || challengee.distanceToSqr(challenger) > 256.0) {
            observers.add(challenger);
         }

         for (ServerPlayer player : observers) {
            CoinFlipManager.TossSpace space = locate(player, 0L);
            ItemDisplay visual = createDisplay(player.level(), space.origin(), player.getYRot());
            PENDING.add(
               new CoinFlipManager.Pending(
                  player.getUUID(),
                  server.getTickCount(),
                  heads,
                  false,
                  space.origin(),
                  space.landing(),
                  player.level(),
                  player.getYRot(),
                  visual,
                  null,
                  wagerId
               )
            );
            launchEffects(player.level(), space.origin());
         }
      }
   }

   private static CoinFlipManager.TossSpace locate(ServerPlayer player, long previous) {
      Vec3 look = player.getLookAngle();
      Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
      if (horizontal.lengthSqr() < 0.001) {
         double yaw = Math.toRadians(player.getYRot());
         horizontal = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
      }

      Vec3 forward = horizontal.normalize();

      double sideways = switch ((int)(previous % 3L)) {
         case 1 -> 0.37;
         case 2 -> -0.37;
         default -> 0.0;
      };
      Vec3 right = new Vec3(forward.z, 0.0, -forward.x);
      Vec3 origin = player.position().add(forward.scale(1.1)).add(right.scale(sideways)).add(0.0, player.getEyeHeight() * 0.67, 0.0);
      return new CoinFlipManager.TossSpace(origin, findLanding(player.level(), player, origin));
   }

   private static Vec3 findLanding(ServerLevel level, ServerPlayer player, Vec3 origin) {
      Vec3 from = origin.add(0.0, 0.35, 0.0);
      Vec3 to = origin.add(0.0, -5.0, 0.0);
      BlockHitResult hit = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, player));
      double floorY = hit.getType() == Type.BLOCK ? hit.getLocation().y : player.getY();
      return new Vec3(origin.x, floorY + 0.065, origin.z);
   }

   private static ItemDisplay createDisplay(ServerLevel level, Vec3 origin, float heading) {
      ItemDisplay display = new CoinFlipManager.TossDisplay(level);
      if (!display.getSlot(0).set(new ItemStack((ItemLike)GloryMod.GOD_COIN.get()))) {
         return null;
      } else {
         display.setNoGravity(true);
         display.setPermanentlyInvulnerable(true);
         display.addTag("eternia_glory_temporary_toss");
         display.setPos(origin.x, origin.y, origin.z);
         display.setYRot(heading);
         display.setXRot(0.0F);
         return level.addFreshEntity(display) ? display : null;
      }
   }

   private static void launchEffects(ServerLevel level, Vec3 at) {
      level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.95F, 1.42F);
      level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 26, 0.27, 0.25, 0.27, 0.075);
      level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 5, 0.2, 0.19, 0.2, 0.025);
   }

   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide() && event.loadedFromDisk()) {
         if (event.getEntity() instanceof ItemEntity coin && coin.entityTags().contains("eternia_glory_physical_toss_pending")) {
            coin.setInvisible(false);
            coin.setNoGravity(false);
            coin.setPermanentlyInvulnerable(false);
            coin.setPickUpDelay(0);
            coin.setTarget(null);
            coin.removeTag("eternia_glory_physical_toss_pending");
         }
      }
   }

   private static boolean dropReservedCoin(MinecraftServer server, UUID id, boolean showEffects) {
      GloryLedger ledger = GloryLedger.get(server);
      Optional<GloryLedger.PendingPhysicalCoin> optional = ledger.physicalCoin(id);
      if (optional.isEmpty()) {
         return true;
      } else {
         GloryLedger.PendingPhysicalCoin pending = optional.get();
         Identifier dimension = Identifier.tryParse(pending.dimension());
         if (dimension == null) {
            GloryMod.LOGGER.error("God Coin {} awaiting recovery: unknown dimension {}", id, pending.dimension());
            return false;
         } else {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
            if (level == null) {
               return false;
            } else {
               Vec3 at = new Vec3(pending.x(), pending.y(), pending.z());
               if (!eternia.world.Loaded.column(level, BlockPos.containing(at))) {
                  return false;
               } else if (level.getEntity(id) != null) {
                  ledger.finishPhysicalCoin(id);
                  return true;
               } else {
                  ItemEntity item = new ItemEntity(level, at.x, at.y + 0.11, at.z, new ItemStack((ItemLike)GloryMod.GOD_COIN.get()));
                  item.setUUID(id);
                  item.setDefaultPickUpDelay();
                  item.setDeltaMovement(0.0, 0.13, 0.0);
                  if (!level.addFreshEntity(item)) {
                     return false;
                  } else {
                     ledger.finishPhysicalCoin(id);
                     if (showEffects) {
                        level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 0.16, at.z, 16, 0.19, 0.12, 0.19, 0.035);
                        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.16, at.z, 5, 0.13, 0.12, 0.13, 0.012);
                        level.playSound(null, at.x, at.y, at.z, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.13F);
                     }

                     return true;
                  }
               }
            }
         }
      }
   }

   private static void recoverOrphanedCoins(MinecraftServer server) {
      Set<UUID> active = new HashSet<>();

      for (CoinFlipManager.Pending flip : PENDING) {
         if (flip.pendingCoinId != null) {
            active.add(flip.pendingCoinId);
         }
      }

      for (GloryLedger.PendingPhysicalCoin pending : GloryLedger.get(server).pendingPhysicalCoins()) {
         if (!active.contains(pending.id())) {
            dropReservedCoin(server, pending.id(), true);
         }
      }
   }

   public static void onStopping(ServerStoppingEvent event) {
      if (event.getServer() == currentServer) {
         cleanupAll();
         currentServer = null;
      }
   }

   public static void tick(Post event) {
      MinecraftServer server = event.getServer();
      switchServer(server);
      int tick = server.getTickCount();
      if (tick % 6 == 0) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            idleSparkle(player);
         }
      }

      if (tick % 20 == 0) {
         recoverOrphanedCoins(server);
      }

      Iterator<CoinFlipManager.Pending> it = PENDING.iterator();

      while (it.hasNext()) {
         CoinFlipManager.Pending flip = it.next();
         int age = tick - flip.startTick;
         if (age >= 0 && !TossMotion.visualComplete(age)) {
            if (age <= 22 && flip.visual != null && !flip.visual.isRemoved()) {
               flip.visual.setPos(flip.origin.x, TossMotion.yAt(age, flip.origin.y, flip.landing.y), flip.origin.z);
               flip.visual.setYRot(flip.heading);
               flip.visual.setXRot(TossMotion.rotation(age, flip.heads));
            }

            if (!flip.revealed && age >= 22) {
               flip.revealed = true;
               // The displayed result is bound to the same server-side roll as chat and the ledger.
               // Only the temporary display uses this model; the real coin and inventory animation remain unchanged.
               if (flip.visual != null && !flip.visual.isRemoved()) {
                  var resultStack = new ItemStack(GloryMod.GOD_COIN.get());
                  resultStack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                     new net.minecraft.world.item.component.CustomModelData(
                        List.of(flip.heads ? 1f : 2f), List.of(), List.of(), List.of()));
                  flip.visual.getSlot(0).set(resultStack);
               }
               if (flip.wagerId != null) {
                  ChallengeManager.onResult(server, flip.wagerId, false);
                  visualReveal(flip);
               } else {
                  GloryLedger.get(server).recordFlip(flip.heads);
                  manualReveal(server, flip);
               }
            }
         } else {
            dispose(flip);
            if (flip.pendingCoinId == null || age < 0 || TossMotion.physicalDropReady(age)) {
               if (flip.pendingCoinId != null) {
                  dropReservedCoin(server, flip.pendingCoinId, true);
               }

               it.remove();
            }
         }
      }
   }

   private static void dispose(CoinFlipManager.Pending flip) {
      if (flip.visual != null && !flip.visual.isRemoved()) {
         flip.visual.discard();
      }
   }

   private static void visualReveal(CoinFlipManager.Pending flip) {
      effects(flip.level, flip.landing, flip.heads, false);
   }

   private static void manualReveal(MinecraftServer server, CoinFlipManager.Pending flip) {
      ServerPlayer player = server.getPlayerList().getPlayer(flip.playerId);
      if (player != null) {
         Voice.COIN.say(flip.heads ? "Heads!" : "Tails!", "").from("The God Coin lands").to(player);
      }

      for (ServerPlayer viewer : flip.level.players()) {
         if (!viewer.getUUID().equals(flip.playerId) && viewer.distanceToSqr(flip.origin) <= 256.0) {
            viewer.sendSystemMessage(
               Component.literal("§6✦ §e" + GloryLedger.get(server).name(flip.playerId) + " flipped §6" + (flip.heads ? "HEADS" : "TAILS")), true
            );
         }
      }

      effects(flip.level, flip.landing, flip.heads, flip.divine);
      if (flip.divine && player != null) {
         player.sendSystemMessage(Component.literal("§d✦ Divine Gleam!"), true);
      }
   }

   private static void effects(ServerLevel level, Vec3 at, boolean heads, boolean divine) {
      level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.94F, heads ? 1.18F : 0.88F);
      level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 23, 0.38, 0.34, 0.38, 0.052);
      level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 11, 0.27, 0.28, 0.27, 0.024);
      if (divine) {
         level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 46, 0.62, 0.65, 0.62, 0.065);
      }
   }

   private static void idleSparkle(ServerPlayer player) {
      boolean main = player.getMainHandItem().is((Item)GloryMod.GOD_COIN.get());
      boolean off = player.getOffhandItem().is((Item)GloryMod.GOD_COIN.get());
      if (main || off) {
         Vec3 look = player.getLookAngle();
         Vec3 forward = new Vec3(look.x, 0.0, look.z);
         if (!(forward.lengthSqr() < 0.001)) {
            forward = forward.normalize();
            Vec3 right = new Vec3(forward.z, 0.0, -forward.x);
            Vec3 hand = player.position().add(forward.scale(0.48)).add(right.scale(main ? 0.3 : -0.3)).add(0.0, player.getEyeHeight() * 0.61, 0.0);
            player.level().sendParticles(ParticleTypes.WAX_ON, hand.x, hand.y, hand.z, 1, 0.075, 0.095, 0.075, 0.009);
         }
      }
   }

   private static final class Pending {
      final UUID playerId;
      final int startTick;
      final boolean heads;
      final boolean divine;
      final Vec3 origin;
      final Vec3 landing;
      final ServerLevel level;
      final float heading;
      final ItemDisplay visual;
      final UUID pendingCoinId;
      final UUID wagerId;
      boolean revealed;

      Pending(
         UUID playerId,
         int startTick,
         boolean heads,
         boolean divine,
         Vec3 origin,
         Vec3 landing,
         ServerLevel level,
         float heading,
         ItemDisplay visual,
         UUID pendingCoinId,
         UUID wagerId
      ) {
         this.playerId = playerId;
         this.startTick = startTick;
         this.heads = heads;
         this.divine = divine;
         this.origin = origin;
         this.landing = landing;
         this.level = level;
         this.heading = heading;
         this.visual = visual;
         this.pendingCoinId = pendingCoinId;
         this.wagerId = wagerId;
      }
   }

   private static final class TossDisplay extends ItemDisplay {
      TossDisplay(ServerLevel level) {
         super(net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY, level);
      }

      public boolean shouldBeSaved() {
         return false;
      }
   }

   private record TossSpace(Vec3 origin, Vec3 landing) {
   }
}
