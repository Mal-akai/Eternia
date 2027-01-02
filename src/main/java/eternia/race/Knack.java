package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * One small thing for the quiet hours that only this birth can do. None of them wins a fight; they are there so that a
 * group is glad to have a kobold along. Forms that somebody turns into have their own way of living instead
 * ({@link Vampire}, {@link Undeath}, {@link DragonBlood}, {@link Demon}), except a lycan, who shares the wolves with the werewolf.
 *
 * PROVISIONAL: all of them are Claude's pick (2 Jan 2027, "get creative we can always change or remove it later"), every number a first playtest value.
 */
public final class Knack {
    private Knack() {}
    /** What each birth is told about it, for {@link Emphasis}. */
    static final Map<String, String> ALL = new java.util.LinkedHashMap<>();
    static {
        ALL.put("human", "**Friends come easy:** people like you {+a little more} after every chat, gift and favour");
        ALL.put("elf", "**Green hands:** sneak and touch a crop or sapling with a bare hand and {+it grows}. Costs 12 Mana");
        ALL.put("halfling", "**Second breakfast:** every meal {+fills you twice}");
        ALL.put("dhampir", "**Smells the dead:** sneak for 2 seconds and every undead within 32 blocks {+glows}");
        ALL.put("seer", "**Reads the sky:** sneak for 2 seconds under open sky to {+know when the weather turns}");
        ALL.put("aasimar", "**Healing hands:** sneak and touch somebody with a bare hand. 2 of your hearts become {+3 of theirs}");
        ALL.put("berserker", "**Bare fists break stone**, and the blocks drop");
        ALL.put("polymorph", "**A friend's face:** while you look like somebody from a city, {+people sell to you for 10% less}");
        ALL.put("nullborn", "**No magic, no echo:** {+sculk can't hear you}");
        ALL.put("half-dragon", "**Living furnace:** sneak and touch a furnace with a bare hand. {+It burns for 8 items} and costs 15 Mana");
        ALL.put("drake", "**Hot feet:** {+magma and campfires} don't hurt you");
        ALL.put("wyvern", "**Bottled venom:** sneak and use an empty bottle for a {+splash potion of poison}. Costs 30 Stamina");
        ALL.put("serpent", "**Old blood of the sea:** {+drowned and guardians} leave you alone until you hurt them");
        ALL.put("kobold", "**Nose for ore:** sneak for 2 seconds to {+smell the best ore} within 8 blocks");
        ALL.put("faerie", "**Rides on friends:** sneak and touch a player with a bare hand to {+sit on their head}");
        ALL.put("hydra", "**Many mouths:** you {+eat three times as fast}");
        ALL.put("lung", "**Rain caller:** sneak for 2 seconds and look straight up. Rain {+comes or goes}, once a day");
        ALL.put("basilisk", "**Nobody out-stares you:** {+endermen} don't mind your eyes");
        ALL.put("werewolf", "**Of the pack:** wolves never hunt you. Sneak and touch a wild one with a bare hand and {+it is yours}");
        ALL.put("lycan", ALL.get("werewolf"));
        ALL.put("merfolk", "**Quick hands:** {+catch fish} with a bare hand");
        ALL.put("catfolk", "**Hiss:** {+creepers and phantoms} keep away from you until you hurt them");
        ALL.put("bearfolk", "**Friend of the hive:** {+bees are never angry} at you");
        ALL.put("hawkfolk", "**Keen eyes:** sneak for 2 seconds 20 blocks above the ground to {+see where the cities lie}");
        ALL.put("foxfolk", "**Berry thief:** berry bushes don't scratch you and {+give 2 berries more}");
        ALL.put("rabbitfolk", "**Light feet, sharp teeth:** you never trample a field, and {+carrots heal 2 hearts}");
        ALL.put("minotaur", "**Never lost:** sneak for 2 seconds underground and you {+know the way out}");
    }
    /** The line about it for a race id such as "elf" or "beast:0:catfolk", or nothing. */
    public static String about(String race) {
        String base = Lineage.base(race);
        String id = base.equals("dragon") || base.equals(BeastKind.RACE) ? (race + ":0:").split(":", -1)[2] : base;
        if (base.equals("dragon") && id.isEmpty()) id = "half-dragon";
        return ALL.getOrDefault(id, "");
    }
    static String of(ServerPlayer p) {
        String race = Physiology.race(p);
        if (race.equals("dragon")) { var k = DragonKind.of(p); return k == DragonKind.PLAIN ? "half-dragon" : k.id(); }
        var beast = BeastKind.of(p);
        return beast != null ? beast.id() : race;
    }
    static boolean is(ServerPlayer p, String id) { return of(p).equals(id); }
    private static boolean wolfish(ServerPlayer p) { return is(p, "werewolf") || is(p, "lycan"); }
    /** People warm to a plain human a little faster. */
    public static boolean friendly(ServerPlayer p) { return is(p, "human"); }
    /** A polymorph behind the face of somebody who lives here pays what a neighbour pays. */
    public static boolean neighbour(ServerPlayer p) { var f = Face.on(p); return f != null && f.who().isEmpty(); }

    /** What people take them for at a glance, "catfolk", "drake" or "human", and "beast_out" for a wolf on two legs. A borrowed face fools them. */
    public static String seen(ServerPlayer p) {
        var f = Face.on(p);
        String look = f != null ? f.race() : p.getData(RaceLook.TYPE);
        if (look.startsWith("beast:")) return look.equals("beast:werewolf:form") ? "beast_out" : look.split(":")[1];
        if (f != null) return look.isEmpty() ? "human" : look;
        String id = of(p);
        return id.equals("half-dragon") ? "dragon" : Birth.humankind(id) && !id.equals(Birth.ELF) && !id.equals(Birth.HALFLING) || id.equals(Lycan.LYCAN) ? "human" : id;
    }
    /** What they are, for somebody they tell it to: as {@link #seen}, but no human-looking birth stays hidden. */
    public static String told(ServerPlayer p) { String id = of(p); return Face.on(p) != null && !id.equals("polymorph") ? seen(p) : id.equals("half-dragon") ? "dragon" : id; }
    private static void say(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text), true); }
    private static void show(ServerPlayer p, Vec3 at, SimpleParticleType what, int n, SoundEvent sound, float pitch) {
        var l = (ServerLevel) p.level();
        l.sendParticles(what, at.x, at.y, at.z, n, .3, .3, .3, .02);
        l.playSound(null, BlockPos.containing(at), sound, SoundSource.PLAYERS, .7f, pitch);
    }

    // ---- sneaking for a while ----------------------------------------------------------------------------------

    /** Half seconds somebody has sneaked without moving, and when the next answer may come. */
    private static final Map<UUID, Integer> STILL = new HashMap<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Identifier FISTS = Physiology.id("knack_fists");
    private static final String SKY = "eternia_last_sky", SKY_IN = "eternia_last_sky_in", RAIN = "lungRain";

    static void tick(ServerPlayer p) {
        if (!PERCHED.isEmpty() && perched(p)) { if (!p.isPassenger()) PERCHED.remove(p.getUUID()); else if (!p.isShiftKeyDown()) PERCHED.put(p.getUUID(), true); }
        if (p.tickCount % 10 != 0) return;
        String id = of(p);
        Physiology.mod(p, Attributes.BLOCK_BREAK_SPEED, FISTS, id.equals("berserker") && p.getMainHandItem().isEmpty() ? 2 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (p.getVehicle() instanceof ServerPlayer host && perched(p) && (host.isShiftKeyDown() || !id.equals("faerie") || host.isSpectator())) p.stopRiding();
        if (id.equals("minotaur") && p.tickCount % 20 == 0 && open(p)) {
            Physiology.d(p).putLong(SKY, p.blockPosition().asLong()); Physiology.d(p).putString(SKY_IN, p.level().dimension().identifier().toString());
        }
        boolean still = p.isShiftKeyDown() && p.onGround() && !p.isSpectator() && p.getKnownMovement().horizontalDistanceSqr() < 1e-3;
        int n = still ? STILL.merge(p.getUUID(), 1, Integer::sum) : 0;
        if (!still) STILL.remove(p.getUUID());
        if (n == 4 && p.level().getGameTime() >= NEXT.getOrDefault(p.getUUID(), 0L) && sense(p, id)) NEXT.put(p.getUUID(), p.level().getGameTime() + 200);
    }

    /** What somebody learns by standing still. True if it was something. */
    static boolean sense(ServerPlayer p, String id) {
        var l = (ServerLevel) p.level();
        switch (id) {
            case "dhampir" -> {
                var dead = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), t -> t != p && t.isAlive() && Undeath.is(t));
                dead.forEach(t -> t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false), p));
                say(p, dead.isEmpty() ? "Nothing dead walks near you." : "You smell **" + dead.size() + "** of the {-undead}.");
            }
            case "seer" -> {
                if (!open(p)) return false;
                var w = l.getWeatherData();
                int dry = w.getClearWeatherTime() > 0 ? w.getClearWeatherTime() : w.getRainTime();
                say(p, l.isRaining() ? "The {-rain} ends in " + minutes(w.getRainTime()) + "." : "It stays {+dry} for " + minutes(dry) + ".");
            }
            case "kobold" -> {
                var ore = ore(p);
                if (ore == null) say(p, "No ore within 8 blocks.");
                else {
                    say(p, "You smell **" + l.getBlockState(ore).getBlock().getName().getString() + "**, " + way(p, ore) + ".");
                    p.level().playSound(null, p.blockPosition(), SoundEvents.FOX_SNIFF, SoundSource.PLAYERS, .7f, 1.3f);
                }
            }
            case "minotaur" -> {
                if (open(p)) return false;
                if (!Physiology.d(p).getStringOr(SKY_IN, "").equals(l.dimension().identifier().toString())) { say(p, "You came in without seeing the sky. {-No way out to remember.}"); return true; }
                var out = BlockPos.of(Physiology.d(p).getLongOr(SKY, 0));
                say(p, "The way out is " + way(p, out) + ".");
                var to = Vec3.atCenterOf(out).subtract(p.getEyePosition()).normalize();
                for (int i = 1; i < 9; i++) { var at = p.getEyePosition().add(to.scale(i * .8)); l.sendParticles(p, ParticleTypes.END_ROD, false, false, at.x, at.y - .3, at.z, 2, .03, .03, .03, 0); }
            }
            case "hawkfolk" -> {
                int ground = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX() + 12, p.getBlockZ()), other = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX() - 12, p.getBlockZ());
                if (!open(p) || p.getBlockY() - Math.min(ground, other) < 20) return false;
                var cities = eternia.city.town.Town.standing(l);
                if (cities.isEmpty()) return false;
                var at = p.blockPosition();
                say(p, String.join(", ", cities.entrySet().stream().sorted(java.util.Comparator.comparingDouble(e -> e.getValue().atY(0).distSqr(at.atY(0)))).limit(3)
                    .map(e -> "**" + e.getKey() + "** " + far(at, e.getValue()) + " " + eternia.world.Disasters.compass(at, e.getValue())).toList()));
                p.level().playSound(null, at, SoundEvents.PHANTOM_AMBIENT, SoundSource.PLAYERS, .5f, 1.6f);
            }
            case "lung" -> {
                if (p.getXRot() > -75 || !open(p)) return false;
                var j = PlayerPoints.journal(p);
                long now = l.getServer().overworld().getGameTime(), last = j.getLongOr(RAIN, -24000);
                if (now >= last && now - last < 24000) { say(p, "{-The clouds are tired.} Ask them again in " + minutes((int) (24000 - now + last)) + "."); return true; }
                j.putLong(RAIN, now); PlayerPoints.save(p);
                boolean wet = l.getWeatherData().isRaining();
                l.getServer().setWeatherParameters(wet ? 6000 : 0, wet ? 0 : 6000, !wet, false);
                show(p, p.position().add(0, 2, 0), wet ? ParticleTypes.END_ROD : ParticleTypes.SPLASH, 40, SoundEvents.ENDER_DRAGON_GROWL, 1.8f);
                eternia.text.Voice.WORLD.line("**" + p.getScoreboardName() + "** " + (wet ? "sent the rain away." : "called the rain.")).toAll(l.getServer());
            }
            default -> { return false; }
        }
        return true;
    }
    /** Nothing between them and the sky, not even leaves. */
    private static boolean open(ServerPlayer p) { return p.getBlockY() >= p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()); }
    private static String minutes(int ticks) { int n = Math.max(1, Math.round(ticks / 1200f)); return "about **" + n + (n == 1 ? " minute**" : " minutes**"); }
    private static String far(BlockPos a, BlockPos b) { return Math.round(Math.sqrt(a.atY(0).distSqr(b.atY(0)))) + " blocks"; }
    /** "**12 blocks** north-east, 5 down". */
    private static String way(ServerPlayer p, BlockPos to) {
        var at = p.blockPosition(); int up = to.getY() - at.getY(), dx = to.getX() - at.getX(), dz = to.getZ() - at.getZ();
        String flat = dx == 0 && dz == 0 ? "" : "**" + far(at, to) + "** " + eternia.world.Disasters.compass(at, to), high = up == 0 ? "" : "**" + Math.abs(up) + (up > 0 ? "** up" : "** down");
        return flat.isEmpty() && high.isEmpty() ? "right here" : flat + (flat.isEmpty() || high.isEmpty() ? "" : ", ") + high;
    }
    /** The most precious kind nearby, and of that the nearest: coal never hides a diamond. */
    private static BlockPos ore(ServerPlayer p) {
        BlockPos best = null; double most = -1;
        for (var b : BlockPos.betweenClosed(p.blockPosition().offset(-8, -8, -8), p.blockPosition().offset(8, 8, 8))) {
            var s = p.level().getBlockState(b);
            if (!s.is(Tags.Blocks.ORES)) continue;
            double worth = (s.is(Blocks.ANCIENT_DEBRIS) ? 4 : s.is(BlockTags.NEEDS_IRON_TOOL) ? 3 : s.is(BlockTags.NEEDS_STONE_TOOL) ? 2 : 1) * 1000 - b.distSqr(p.blockPosition());
            if (worth > most) { most = worth; best = b.immutable(); }
        }
        return best;
    }

    // ---- riding on friends -------------------------------------------------------------------------------------

    /** Who sits on somebody, and whether they have let go of the sneak key since: it got them up there and gets them down. */
    private static final Map<UUID, Boolean> PERCHED = new HashMap<>();
    /** Whether this player sits on another one's head, or is about to. */
    public static boolean perched(ServerPlayer p) { return PERCHED.containsKey(p.getUUID()); }
    /** The carrier's own client is never told about its passengers otherwise. */
    private static void carry(ServerPlayer host) { host.connection.send(new ClientboundSetPassengersPacket(host)); }
    /** For the client: a dragon on somebody's head, and no demon inside them. */
    public static boolean rides(LivingEntity who) { return who.getData(DragonLook.TYPE).stage() > 0; }
    static boolean perch(ServerPlayer p, ServerPlayer on) {
        if (on.isSpectator() || on.isVehicle() || p.isPassenger() || on.getVehicle() == p || on.isShiftKeyDown()) return false;
        PERCHED.put(p.getUUID(), false);
        if (!p.startRiding(on, true, false)) { PERCHED.remove(p.getUUID()); return false; }
        carry(on);
        say(p, "You sit on **" + on.getScoreboardName() + "**. Sneak to get off."); say(on, "**" + p.getScoreboardName() + "** sits on your head. Sneak to shake them off.");
        return true;
    }

    // ---- touching things ---------------------------------------------------------------------------------------

    private static final Map<net.minecraft.world.entity.EntityType<?>, Item> FISH = Map.of(EntityTypes.COD, Items.COD, EntityTypes.SALMON, Items.SALMON, EntityTypes.TROPICAL_FISH, Items.TROPICAL_FISH, EntityTypes.PUFFERFISH, Items.PUFFERFISH);

    /** A bare hand on somebody. True if something came of it. */
    static boolean touch(ServerPlayer p, Entity t, boolean sneaking) {
        String id = of(p);
        if (id.equals("merfolk") && FISH.get(t.getType()) instanceof Item fish && t.isAlive()) {
            show(p, t.position(), ParticleTypes.SPLASH, 12, SoundEvents.PLAYER_SPLASH, 1.4f);
            t.discard();
            eternia.rewards.Rewards.give(p, new ItemStack(fish));
            return true;
        }
        if (!sneaking) return false;
        if (id.equals("faerie") && t instanceof ServerPlayer on) return perch(p, on);
        if (wolfish(p) && t instanceof Wolf w && !w.isTame() && !w.isBaby()) {
            w.tame(p); w.setTarget(null); w.level().broadcastEntityEvent(w, (byte) 7);
            say(p, "{+The wolf follows you now.}");
            return true;
        }
        if (id.equals("aasimar") && t instanceof LivingEntity who && who.isAlive() && !(who instanceof Enemy) && who.getHealth() < who.getMaxHealth()) {
            if (p.getHealth() <= 6) { say(p, "{-You are too hurt yourself.}"); return true; }
            p.setHealth(p.getHealth() - 4); who.heal(6);
            show(p, who.position().add(0, who.getBbHeight() * .8, 0), ParticleTypes.HEART, 5, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
            return true;
        }
        return false;
    }
    /** A bare hand on a block, while sneaking. */
    static boolean touch(ServerPlayer p, BlockPos at) {
        var l = (ServerLevel) p.level(); var s = l.getBlockState(at); String id = of(p);
        if (id.equals("elf") && (s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS)) && s.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock b && b.isValidBonemealTarget(l, at, s, net.minecraft.world.level.block.BonemealSource.INTERACTION)) {
            if (!p.isCreative() && !PlayerPoints.payMana(p, 12)) { say(p, "{-Not enough Mana.}"); return true; }
            BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), l, at, p);
            show(p, Vec3.atCenterOf(at), ParticleTypes.HAPPY_VILLAGER, 10, SoundEvents.BONE_MEAL_USE, 1.2f);
            return true;
        }
        if (id.equals("half-dragon") && s.getBlock() instanceof AbstractFurnaceBlock && l.getBlockEntity(at) instanceof AbstractFurnaceBlockEntity oven) {
            var t = oven.saveCustomOnly(l.registryAccess());
            if (t.getIntOr("lit_time_remaining", 0) > 200) { say(p, "It burns well already."); return true; }
            if (!p.isCreative() && !PlayerPoints.payMana(p, 15)) { say(p, "{-Not enough Mana.}"); return true; }
            t.putInt("lit_time_remaining", 1600); t.putInt("lit_total_time", 1600);
            oven.loadCustomOnly(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess(), t));
            l.setBlockAndUpdate(at, s.setValue(AbstractFurnaceBlock.LIT, true)); oven.setChanged();
            show(p, Vec3.atCenterOf(at), ParticleTypes.FLAME, 20, SoundEvents.FIRECHARGE_USE, 1.3f);
            return true;
        }
        return false;
    }
    static boolean bottle(ServerPlayer p, ItemStack held) {
        if (!is(p, "wyvern") || !held.is(Items.GLASS_BOTTLE)) return false;
        if (!p.isCreative() && !PlayerPoints.payStamina(p, 30)) { say(p, "{-Not enough Stamina.}"); return true; }
        held.consume(1, p);
        eternia.rewards.Rewards.give(p, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.POISON));
        show(p, p.position().add(0, .8, 0), ParticleTypes.ITEM_SLIME, 8, SoundEvents.BOTTLE_FILL, .9f);
        return true;
    }

    // ---- what the world does -----------------------------------------------------------------------------------

    /** Creatures that leave this birth in peace until it hurts them. */
    static boolean peace(ServerPlayer p, LivingEntity m) {
        if (m.getLastHurtByMob() == p || Demon.boss(m)) return false;
        var kind = m.getType();
        return switch (of(p)) {
            case "serpent" -> kind == EntityTypes.DROWNED || kind == EntityTypes.GUARDIAN;
            case "basilisk" -> kind == EntityTypes.ENDERMAN;
            case "werewolf", "lycan" -> kind == EntityTypes.WOLF;
            case "catfolk" -> kind == EntityTypes.CREEPER || kind == EntityTypes.PHANTOM;
            case "bearfolk" -> kind == EntityTypes.BEE;
            default -> false;
        };
    }
    private static void done(ICancellableEvent e, PlayerInteractEvent i) { e.setCanceled(true); if (i instanceof PlayerInteractEvent.EntityInteract x) x.setCancellationResult(InteractionResult.SUCCESS); else if (i instanceof PlayerInteractEvent.RightClickBlock x) x.setCancellationResult(InteractionResult.SUCCESS); else if (i instanceof PlayerInteractEvent.RightClickItem x) x.setCancellationResult(InteractionResult.SUCCESS); i.getEntity().swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true); }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((LivingChangeTargetEvent e) -> { if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && peace(p, e.getEntity())) e.setCanceled(true); });
        bus.addListener((net.neoforged.neoforge.event.entity.living.EndermanAngerEvent e) -> { if (e.getPlayer() instanceof ServerPlayer p && is(p, "basilisk")) e.setCanceled(true); });
        bus.addListener((net.neoforged.neoforge.event.entity.EntityMountEvent e) -> {
            if (!(e.getEntityMounting() instanceof ServerPlayer p) || !(e.getEntityBeingMounted() instanceof ServerPlayer host) || !e.isDismounting() || !perched(p)) return;
            if (!PERCHED.get(p.getUUID()) && p.isShiftKeyDown() && p.isAlive() && !p.hasDisconnected() && host.isAlive() && !host.hasDisconnected() && !host.isShiftKeyDown() && is(p, "faerie")) e.setCanceled(true);
            else host.level().getServer().execute(() -> carry(host));
        });
        bus.addListener((VanillaGameEvent e) -> { if (e.getCause() instanceof ServerPlayer p && is(p, "nullborn")) e.setCanceled(true); });
        bus.addListener((LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            var s = e.getSource();
            if ((s.is(DamageTypes.HOT_FLOOR) || s.is(DamageTypes.CAMPFIRE)) && is(p, "drake") || s.is(DamageTypes.SWEET_BERRY_BUSH) && is(p, "foxfolk")) e.setCanceled(true);
        });
        bus.addListener((BlockEvent.FarmlandTrampleEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && is(p, "rabbitfolk")) e.setCanceled(true); });
        bus.addListener((PlayerEvent.HarvestCheck e) -> {
            if (e.canHarvest() || !(e.getEntity() instanceof ServerPlayer p) || !p.getMainHandItem().isEmpty() || !is(p, "berserker")) return;
            var b = e.getTargetBlock();
            if (b.is(BlockTags.MINEABLE_WITH_PICKAXE) && Stream.of(BlockTags.NEEDS_STONE_TOOL, BlockTags.NEEDS_IRON_TOOL, BlockTags.NEEDS_DIAMOND_TOOL).noneMatch(b::is)) e.setCanHarvest(true);
        });
        bus.addListener((LivingEntityUseItemEvent.Start e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getItem().has(DataComponents.FOOD) && is(p, "hydra")) e.setDuration(Math.max(4, e.getDuration() / 3)); });
        bus.addListener((LivingEntityUseItemEvent.Finish e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            if (is(p, "halfling") && e.getItem().get(DataComponents.FOOD) instanceof net.minecraft.world.food.FoodProperties f) p.getFoodData().eat(f);
            if (is(p, "rabbitfolk") && (e.getItem().is(Items.CARROT) || e.getItem().is(Items.GOLDEN_CARROT))) p.heal(4);
        });
        // Last, and never where something else had a reason to say no: cities and claims stay protected.
        // Players come before the dap ({@link eternia.artisans.Daps}), which wants the same crouch and hand.
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteract e) -> {
            if (e.getTarget() instanceof ServerPlayer && e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p && !p.isSpectator() && e.getItemStack().isEmpty() && touch(p, e.getTarget(), p.isShiftKeyDown())) done(e, e);
        });
        bus.addListener(EventPriority.LOWEST, (PlayerInteractEvent.EntityInteract e) -> {
            if (!(e.getTarget() instanceof ServerPlayer) && e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p && !p.isSpectator() && e.getItemStack().isEmpty() && touch(p, e.getTarget(), p.isShiftKeyDown())) done(e, e);
        });
        bus.addListener(EventPriority.LOWEST, (PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
            if (p.isShiftKeyDown() && e.getItemStack().isEmpty() && touch(p, e.getPos())) { done(e, e); return; }
            var s = p.level().getBlockState(e.getPos());
            if (s.getBlock() instanceof SweetBerryBushBlock && s.getValue(SweetBerryBushBlock.AGE) > 1 && !e.getItemStack().is(Items.BONE_MEAL) && !p.isShiftKeyDown() && is(p, "foxfolk"))
                Block.popResource(p.level(), e.getPos(), new ItemStack(Items.SWEET_BERRIES, 2));
        });
        bus.addListener(EventPriority.LOWEST, (PlayerInteractEvent.RightClickItem e) -> {
            if (e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p && p.isShiftKeyDown() && !p.isSpectator() && bottle(p, e.getItemStack())) done(e, e);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { var id = e.getEntity().getUUID(); STILL.remove(id); NEXT.remove(id); PERCHED.remove(id); });
    }
}
