package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What an ability's build means in a fight (rules by GOD/Noxys, 24 Dec 2026): where it is strong and weak, and how a
 * battery fills and spends. Nobody makes and stores the same thing: a battery never fills from its own skills, and a
 * teammate's generator fills it only with a compatible energy. Which rules an ability has is data
 * ({@code word_abilities.json}). PROVISIONAL: every number here.
 */
public final class Builds {
    private Builds() {}

    static final double STRONG = 1.5, WEAK = 0.6;
    /** Each evolution makes every skill of the ability this much stronger. */
    static final double EVOLVED = 1.25;
    /** A battery holds this much, spends at most a quarter of it on one skill, and hits this hard when empty or full. */
    static final int CAP = 100, SPEND = 25;
    static final double EMPTY_POWER = 0.6, FULL_POWER = 2.0;
    /** Part of a matching hit that a battery with room takes in instead of being hurt by it. */
    static final float SOAK = 0.25f;

    /** Something true of the caster and the place they stand in. */
    public enum Place {
        WET("in rain or water", Player::isInWaterOrRain),
        SUBMERGED("underwater", Player::isUnderWater),
        HOT("in hot places or beside fire and lava", Builds::hot),
        COLD("in freezing places", p -> !hot(p) && (p.level().getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition(), p.level().getSeaLevel()) || p.isFullyFrozen())),
        NO_HEAT("away from fire, lava and hot places", p -> !hot(p)),
        NO_WATER("with no water nearby", p -> !p.isInWaterOrRain() && !around(p, 5, s -> s.getFluidState().is(FluidTags.WATER))),
        SUNNY("in clear sunlight", Builds::sunny),
        DIM("in the dark", p -> p.level().getMaxLocalRawBrightness(p.blockPosition()) < 7),
        ROOFED("without open sky above you", p -> !p.level().canSeeSky(p.blockPosition())),
        LIGHTNING("near a storm, a lightning rod or live redstone", Builds::lightning),
        NO_LIGHTNING("away from storms, lightning rods and live redstone", p -> !lightning(p)),
        NO_PLANTS("where nothing grows nearby", p -> !around(p, 4, s -> s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.LOGS) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.SHORT_GRASS))),
        NO_MIRROR("with no water, glass, ice or metal nearby", p -> !around(p, 5, s -> s.getFluidState().is(FluidTags.WATER) || s.getSoundType() == SoundType.GLASS || s.getSoundType() == SoundType.METAL)),
        AIRBORNE("off the ground", p -> !p.onGround()),
        HURT("below half health", p -> p.getHealth() < p.getMaxHealth() / 2),
        BURNING("while you burn", Player::isOnFire),
        DISTURBED("just after you are hit", p -> p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 60),
        CROWD("against four or more enemies at once", p -> p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), e -> e instanceof Enemy && e.isAlive()).size() >= 4),
        ALONE("with no ally nearby", p -> p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12), e -> e != p && e.isAlive() && (e instanceof Player o && !o.isSpectator() || e instanceof TamableAnimal t && t.isOwnedBy(p))).isEmpty());

        public final String text; private final Predicate<ServerPlayer> test;
        Place(String text, Predicate<ServerPlayer> test) { this.text = text; this.test = test; }
        boolean at(ServerPlayer p) { return test.test(p); }
    }

    /** Something true of the creature being hit. */
    public enum Foe {
        WET("wet targets", (p, e) -> e.isInWaterOrRain()),
        FIREPROOF("creatures of fire", (p, e) -> e.fireImmune()),
        METAL("metal armour", (p, e) -> wears(e, "iron_", "golden_", "copper_", "chainmail_", "netherite_")),
        GOLD("gold armour", (p, e) -> wears(e, "golden_")),
        LEATHER("leather armour", (p, e) -> wears(e, "leather_")),
        UNARMOURED("targets with no armour", (p, e) -> e.getArmorValue() == 0),
        FLYING("anything off the ground", (p, e) -> !e.onGround()),
        LARGE("very strong creatures", (p, e) -> e.getMaxHealth() >= 100),
        STILL("targets that stand still", (p, e) -> e.getDeltaMovement().horizontalDistanceSqr() < 1e-4),
        CLOSE("targets within three blocks", (p, e) -> e.distanceToSqr(p) < 9),
        FAR("targets beyond eight blocks", (p, e) -> e.distanceToSqr(p) > 64),
        UNDEAD("the undead", (p, e) -> e.typeHolder().is(EntityTypeTags.UNDEAD)),
        ORDINARY("ordinary living creatures", (p, e) -> !(e instanceof Player) && !e.typeHolder().is(EntityTypeTags.UNDEAD) && e.getMaxHealth() < 100);

        public final String text; private final BiPredicate<ServerPlayer, LivingEntity> test;
        Foe(String text, BiPredicate<ServerPlayer, LivingEntity> test) { this.text = text; this.test = test; }
        boolean is(ServerPlayer p, LivingEntity e) { return test.test(p, e); }
    }

    /** What using the ability does to its user. */
    public enum Toll {
        SLOW("each use slows you for a moment", p -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1))),
        FRAIL("each use leaves your own strikes weak for a moment", p -> p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0))),
        ACHE("each use costs you half a heart", p -> { if (p.getHealth() > 2) p.setHealth(p.getHealth() - 1); }),
        IGNITE("beside fire or in hot places, each use sets you alight", p -> { if (hot(p)) p.igniteForSeconds(3); });

        public final String text; private final java.util.function.Consumer<ServerPlayer> pay;
        Toll(String text, java.util.function.Consumer<ServerPlayer> pay) { this.text = text; this.pay = pay; }
        void pay(ServerPlayer p) { if (!p.isCreative()) pay.accept(p); }
    }

    public enum Energy { FORCE, FIRE, WATER, ICE, WIND, EARTH, LIGHTNING, LIGHT, DARKNESS, SOUND, SPACE, MAGIC, LIFE }

    /**
     * One ability's rules. {@code energy} is what a generator makes (or null); {@code accepts} what a battery takes in,
     * {@code gain} how readily, {@code leak} what it loses each second, {@code teammates} whether an ally can fill it.
     * {@code varies}: each soul gets its own few energies out of {@code accepts}, and its own kind of tank ({@link Tanks}).
     * {@code own}: a rule or price that lives in the ability's own code ({@link eternia.unique}), in words.
     */
    public record Rules(List<Place> strong, List<Place> weak, List<Foe> against, List<Toll> toll, Energy energy,
                        List<Energy> accepts, double gain, double leak, boolean teammates, boolean varies, String filledBy, String own) {
        public static final Rules NONE = new Rules(List.of(), List.of(), List.of(), List.of(), null, List.of(), 0, 0, false, false, "", "");
        public boolean battery() { return !accepts.isEmpty(); }

        static Rules read(com.google.gson.JsonObject o) {
            double gain = o.has("gain") ? o.get("gain").getAsDouble() : 1, leak = o.has("leak") ? o.get("leak").getAsDouble() : 1.0 / 3;
            return new Rules(all(o, "strong", Place.class), all(o, "weak", Place.class), all(o, "against", Foe.class), all(o, "toll", Toll.class),
                o.has("energy") ? Energy.valueOf(o.get("energy").getAsString()) : null, all(o, "accepts", Energy.class), gain, leak,
                !o.has("teammates") || o.get("teammates").getAsBoolean(), o.has("varies") && o.get("varies").getAsBoolean(), o.has("filledBy") ? o.get("filledBy").getAsString() : "", o.has("own") ? o.get("own").getAsString() : "");
        }
        private static <T extends Enum<T>> List<T> all(com.google.gson.JsonObject o, String key, Class<T> type) {
            var out = new ArrayList<T>();
            if (o.has(key)) for (var el : o.getAsJsonArray(key)) out.add(Enum.valueOf(type, el.getAsString()));
            return List.copyOf(out);
        }

        /** The rules in words, one line each, so the game never claims a weakness it doesn't have. */
        public String text() {
            var out = new ArrayList<String>();
            if (battery()) out.add("Filled by: " + filledBy + ". Weak while empty; a long sleep empties it.");
            if (!strong.isEmpty()) out.add("Stronger: " + String.join("; ", strong.stream().map(x -> x.text).toList()) + ".");
            var bad = new ArrayList<String>();
            for (var x : weak) bad.add(x.text);
            for (var x : against) bad.add("against " + x.text);
            if (!bad.isEmpty()) out.add("Weaker: " + String.join("; ", bad) + ".");
            if (!toll.isEmpty()) out.add("Price: " + String.join("; ", toll.stream().map(x -> x.text).toList()) + ".");
            if (!own.isEmpty()) out.add(own);
            return String.join("\n", out);
        }
    }

    static void register() {
        // Energy from a separate tank keeps its element, so it must be tagged before resistances are worked out.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent e) -> {
            if (now == null || e.getSource().getEntity() != now.caster || now.spends == 0 || now.tank == null || e.getEntity() == now.caster) return;
            Hit.of(e.getSource()).element(Element.valueOf(now.tank.name()));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Builds::incoming);
        NeoForge.EVENT_BUS.addListener(Builds::dealt);
        NeoForge.EVENT_BUS.addListener((LivingHealEvent e) -> { if (now != null && !e.getEntity().level().isClientSide()) e.setAmount((float) (e.getAmount() * now.output())); });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) second(p); });
    }

    static Rules rules(ServerPlayer p) { var pack = Packages.owned(p); return pack == null ? Rules.NONE : pack.rules(); }

    // ---- casting ----

    /** The ability skill being used right now, and how hard it hits. {@code slow}: it recharges at half speed. */
    record Cast(ServerPlayer caster, Rules rules, double power, int spends, Energy tank, Place why, boolean slow) {
        // Boost immediate damage and healing only. Fade the bonus as charge pays for the cast,
        // preserving the full battery peak and the original duration of control effects.
        double output() { return power * (1 + .15 * (SPEND - spends) / SPEND); }
    }
    private static Cast now;

    /** Weighs the place and the battery before a skill of the player's own ability; null for any other skill. */
    static Cast begin(ServerPlayer p, String cast) {
        now = null;
        var pack = Packages.owned(p);
        if (pack == null || pack.skills().stream().noneMatch(s -> s.cast().equals(cast))) return null;
        var r = pack.rules();
        double power = Math.pow(EVOLVED, pack.form()); int spends = 0; Energy tank = null;
        if (r.battery()) {
            tank = Tanks.fullest(p);
            spends = Math.min(SPEND, (int) store(p));
            power *= EMPTY_POWER + (FULL_POWER - EMPTY_POWER) * spends / SPEND;
        }
        var bad = r.weak().stream().filter(x -> x.at(p)).findFirst().orElse(null);
        if (bad != null) power *= WEAK;
        else if (r.strong().stream().anyMatch(x -> x.at(p))) power *= STRONG;
        return now = new Cast(p, r, power, spends, tank, bad, bad != null);
    }

    static void end() { now = null; }
    /** How strong the ability skill being used right now is; 1 outside one. */
    public static double power() { return now == null ? 1 : now.power; }

    /** The skill went off: the battery pays, the user pays, and a teammate's battery may take some in. */
    static void done(Cast c) {
        var p = c.caster();
        if (c.spends() > 0) Tanks.set(p, c.tank(), store(p) - c.spends());
        for (var t : c.rules().toll()) t.pay(p);
        if (c.why() != null) p.sendOverlayMessage(Component.literal("Weakened " + c.why().text).withColor(0xffb0a0));
        if (c.rules().energy() != null) feed(p, c.rules().energy());
    }

    /** A generator fills the battery of the teammate it looks at, in a fight, if the energies match. */
    static boolean feed(ServerPlayer p, Energy energy) {
        for (var o : p.level().players()) {
            if (!(o instanceof ServerPlayer ally) || ally == p || ally.isSpectator() || ally.distanceToSqr(p) > 64) continue;
            if (p.getLookAngle().dot(ally.getEyePosition().subtract(p.getEyePosition()).normalize()) < 0.9 || !(fighting(p) || fighting(ally))) continue;
            if (!takes(rules(ally), energy) || !Tanks.takes(ally, energy)) continue;
            Tanks.add(ally, energy, 15 * rules(ally).gain());
            ally.sendOverlayMessage(Component.literal(p.getScoreboardName() + " charges you").withColor(0xffce71));
            p.sendOverlayMessage(Component.literal("You charge " + ally.getScoreboardName()).withColor(0xffce71));
            return true;
        }
        return false;
    }
    /** Whether a teammate making this energy can fill this battery. */
    static boolean takes(Rules battery, Energy energy) { return battery.teammates() && battery.accepts().contains(energy); }

    static boolean fighting(ServerPlayer p) {
        return p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 200
            || p.getLastHurtMob() != null && p.tickCount - p.getLastHurtMobTimestamp() < 200;
    }

    // ---- damage ----

    /** What a hit is made of. Untyped blows, falls and blasts are force; typed magic carries its element. */
    static Energy energy(DamageSource s) {
        var el = Hit.read(s).element();
        if (el != Element.NONE) return Energy.valueOf(el.name());
        if (s.is(DamageTypeTags.IS_FIRE)) return Energy.FIRE;
        if (s.is(DamageTypeTags.IS_FREEZING)) return Energy.ICE;
        if (s.is(DamageTypeTags.IS_LIGHTNING)) return Energy.LIGHTNING;
        if (s.is(DamageTypeTags.IS_DROWNING) || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || s.is(net.minecraft.world.damagesource.DamageTypes.STARVE)) return null;
        if (s.is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || s.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)) return Energy.MAGIC;
        if (s.is(net.minecraft.world.damagesource.DamageTypes.WITHER)) return null;
        return Energy.FORCE;
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        var victim = e.getEntity();
        if (victim.level().isClientSide()) return;
        if (now != null && e.getSource().getEntity() == now.caster && victim != now.caster) {
            double f = now.output();
            for (var foe : now.rules.against()) if (foe.is(now.caster, victim)) { f *= WEAK; break; }
            e.setAmount((float) (e.getAmount() * f));
        }
        if (!(victim instanceof ServerPlayer p) || e.getSource().getEntity() == p || p.damageCooldownTime > 10 || e.getAmount() <= 0) return;
        var r = rules(p);
        if (!r.battery()) return;
        var energy = energy(e.getSource());
        if (energy == null || !Tanks.takes(p, energy) || Tanks.full(p, energy)) return;
        Tanks.add(p, energy, e.getAmount() * 4 * r.gain());
        e.setAmount(e.getAmount() * (1 - SOAK));
    }

    /** A life battery drinks from living things it strikes by hand, never from its own skills. */
    private static void dealt(LivingDamageEvent.Post e) {
        if (now != null || !(e.getSource().getEntity() instanceof ServerPlayer p) || e.getSource().getDirectEntity() != p || e.getEntity() == p) return;
        var r = rules(p);
        if (r.accepts().contains(Energy.LIFE) && !e.getEntity().typeHolder().is(EntityTypeTags.UNDEAD)) store(p, store(p) + e.getHealthDamage() * 3 * r.gain());
    }

    // ---- the store ----

    /** What the next skill can draw on: the only tank, or the fullest one. */
    static double store(ServerPlayer p) { return Tanks.get(p, Tanks.fullest(p)); }
    static void store(ServerPlayer p, double amount) { Tanks.set(p, Tanks.fullest(p), amount); }

    /**
     * How a battery is built inside. Most have one tank. Energy Absorption differs from soul to soul (GOD/Noxys, 24 Dec
     * 2026): each is compatible with three energies, and either mixes them in one tank or keeps a smaller tank for each.
     * Mixed energy has no element; energy from its own tank keeps its element.
     */
    static final class Tanks {
        private Tanks() {}
        static final int COMPATIBLE = 3, SMALL = 50;

        /** The energies this soul can take in; rolled once for an ability that varies, and saved. */
        static List<Energy> accepts(ServerPlayer p) {
            var r = rules(p);
            if (!r.varies()) return r.accepts();
            var j = PlayerPoints.journal(p);
            String saved = j.getStringOr("tankEnergies", "");
            if (saved.isEmpty()) {
                var pool = new ArrayList<>(r.accepts());
                java.util.Collections.shuffle(pool);
                saved = String.join(",", pool.stream().limit(COMPATIBLE).map(Enum::name).toList());
                j.putString("tankEnergies", saved);
                j.putBoolean("tankMixed", java.util.concurrent.ThreadLocalRandom.current().nextBoolean());
                PlayerPoints.save(p);
            }
            return java.util.Arrays.stream(saved.split(",")).map(Energy::valueOf).toList();
        }
        static boolean separate(ServerPlayer p) { if (!rules(p).varies()) return false; accepts(p); return !PlayerPoints.journal(p).getBooleanOr("tankMixed", false); }
        static boolean takes(ServerPlayer p, Energy e) { return accepts(p).contains(e); }
        static int cap(ServerPlayer p) { return separate(p) ? SMALL : CAP; }
        private static String key(Energy tank) { return tank == null ? "buildStore" : "tank_" + tank; }
        /** The tank this energy goes into: null is the only tank. */
        private static Energy tank(ServerPlayer p, Energy e) { return separate(p) ? e : null; }
        static double get(ServerPlayer p, Energy tank) { return PlayerPoints.journal(p).getDoubleOr(key(tank), 0); }
        static void set(ServerPlayer p, Energy tank, double amount) { PlayerPoints.journal(p).putDouble(key(tank), Math.max(0, Math.min(cap(p), amount))); }
        static void add(ServerPlayer p, Energy e, double amount) { var t = tank(p, e); set(p, t, get(p, t) + amount); }
        static boolean full(ServerPlayer p, Energy e) { return get(p, tank(p, e)) >= cap(p); }
        static List<Energy> all(ServerPlayer p) { return separate(p) ? accepts(p) : java.util.Collections.singletonList(null); }
        static Energy fullest(ServerPlayer p) { return all(p).stream().filter(java.util.Objects::nonNull).max(java.util.Comparator.comparingDouble(t -> get(p, t))).orElse(null); }
        static void clear(ServerPlayer p) {
            var j = PlayerPoints.journal(p);
            for (var k : List.copyOf(j.keySet())) if (k.startsWith("tank") || k.equals("buildStore")) j.remove(k);
        }
    }

    /** Whether this energy is in the air around the player. Sound, force and space only come in blows. */
    static boolean ambient(ServerPlayer p, Energy e) {
        return switch (e) {
            case FIRE -> hot(p);
            case LIGHT -> sunny(p);
            case WATER -> p.isInWaterOrRain();
            case ICE -> Place.COLD.at(p) || around(p, 3, s -> s.is(BlockTags.ICE) || s.is(BlockTags.SNOW));
            case LIGHTNING -> lightning(p);
            case WIND -> p.getY() > p.level().getSeaLevel() + 60 && p.level().canSeeSky(p.blockPosition()) || p.isFallFlying();
            case EARTH -> p.getY() < p.level().getSeaLevel() - 8 && !p.level().canSeeSky(p.blockPosition());
            case DARKNESS -> p.level().getMaxLocalRawBrightness(p.blockPosition()) < 4;
            default -> false;
        };
    }

    private static final Map<UUID, BuildSync> SENT = new HashMap<>();
    /** Once a second: sunlight and heat fill, everything leaks, a long sleep empties. */
    static void second(ServerPlayer p) {
        var r = rules(p);
        var j = PlayerPoints.journal(p);
        // The tanks belong to one ability: a different ability starts empty, with its own energies.
        String id = r.battery() ? Packages.owned(p).id().split("@")[0] : "";
        if (!j.getStringOr("tankOf", "").equals(id)) { Tanks.clear(p); if (!id.isEmpty()) j.putString("tankOf", id); }
        if (r.battery()) {
            double before = store(p);
            for (var e : Tanks.accepts(p)) if ((r.varies() || r.accepts().size() == 1) && ambient(p, e)) Tanks.add(p, e, 2 + r.leak());
            boolean cold = r.accepts().equals(List.of(Energy.FIRE)) && (p.isInWaterOrRain() || Place.COLD.at(p));
            for (var t : Tanks.all(p)) Tanks.set(p, t, p.isSleepingLongEnough() ? 0 : Tanks.get(p, t) - r.leak() - (cold ? 3 : 0));
            if (p.tickCount % 200 == 0 && before > 0) PlayerPoints.save(p);
        }
        var m = BuildSync.NONE;
        if (r.battery()) m = new BuildSync(Packages.owned(p).name(), Tanks.cap(p),
            Tanks.all(p).stream().map(t -> t == null ? "" : t.name()).toList(), Tanks.all(p).stream().map(t -> (int) Tanks.get(p, t)).toList(),
            r.varies() ? String.join(", ", Tanks.accepts(p).stream().map(e -> e.name().toLowerCase(java.util.Locale.ROOT)).toList()) : "");
        if (!m.equals(SENT.put(p.getUUID(), m)) || p.tickCount % 200 == 0) PacketDistributor.sendToPlayer(p, m);
    }

    // ---- places ----

    static boolean sunny(Player p) { return p.level().canSeeSky(p.blockPosition()) && p.level().isBrightOutside() && !p.level().isRaining(); }
    static boolean hot(Player p) {
        return p.isOnFire() || p.isInLava() || p.level().getBiome(p.blockPosition()).value().getBaseTemperature() >= 1.5f
            || around(p, 3, s -> s.is(BlockTags.FIRE) || s.getFluidState().is(FluidTags.LAVA) || s.is(BlockTags.CAMPFIRES) && s.getValue(BlockStateProperties.LIT));
    }
    static boolean lightning(Player p) {
        return p.level().isThundering() && p.level().canSeeSky(p.blockPosition())
            || around(p, 6, s -> s.is(BlockTags.LIGHTNING_RODS) || s.is(Blocks.REDSTONE_BLOCK) || s.is(Blocks.REDSTONE_WIRE) && s.getValue(BlockStateProperties.POWER) > 0);
    }
    static boolean around(Player p, int r, Predicate<BlockState> what) {
        for (var q : BlockPos.betweenClosed(p.blockPosition().offset(-r, -r, -r), p.blockPosition().offset(r, r, r))) if (what.test(p.level().getBlockState(q))) return true;
        return false;
    }
    static boolean wears(LivingEntity e, String... kinds) {
        for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack worn = e.getItemBySlot(slot);
            if (worn.isEmpty()) continue;
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(worn.getItem()).getPath();
            for (String kind : kinds) if (id.startsWith(kind)) return true;
        }
        return false;
    }
}
