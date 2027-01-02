package eternia.race;

import eternia.artisans.PlayerPoints;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * What Dragonkind is born as. Half are the half-dragons everybody knows; the others have another dragon's body.
 * The journal's race stays "dragon" for all of them, as it stays "demon" for every {@link DemonKind}; the birth is a key
 * of its own. Humans who ate their way to wings are always plain half-dragons.
 *
 * PROVISIONAL: the kinds are Claude's proposal (2 Jan 2027), and every number is a first playtest value.
 */
public enum DragonKind {
    PLAIN("Half-dragon", 0, 0xff146664, 3, 0, 4, .5, .12, 0, true, true, "**Thick scales, more health** and wings you learn to fly with", "",
        "dragon_eye", "dragon_claw", "dragon_wings", "dragon_breath", "dragons_presence", "dragon_tail", DragonForm.ID),
    DRAKE("Drake", 10, 0xffa8552f, 5, 2, 2, 0, .15, 0, false, false, "**Toughest hide of all**, and a charge that runs foes down", "No wings",
        "dragon_eye", "dragon_claw", "dragon_breath", "dragons_presence", "dragon_tail", "dragon_charge", DragonForm.ID),
    WYVERN("Wyvern", 10, 0xff6f9a4a, 2, 0, -2, .5, .05, .05, true, true, "**Flies from the first day**, and has a venomous tail", "No breath, and 1 heart fewer than a human",
        "dragon_eye", "dragon_claw", "dragon_wings", "dragons_presence", "dragon_venom", DragonForm.ID),
    SERPENT("Sea serpent", 10, 0xff3d7fa6, 3, 0, 4, .5, .08, -.08, false, false, "**Breathes water**, swims fast, hits harder in it and drags foes under", "Slow on land, no wings",
        "dragon_eye", "dragon_claw", "dragon_breath", "dragons_presence", "dragon_tail", "dragon_undertow", DragonForm.ID),
    KOBOLD("Kobold", 10, 0xffc79a45, 2, 0, -4, 0, -.35, .1, false, false, "**Small and quick**, digs fast, sets snares, and hits harder beside friends", "2 hearts fewer than a human, weaker in sunlight, no wings",
        "dragon_eye", "dragon_claw", "dragon_breath", "dragon_snare", DragonForm.ID),
    FAERIE("Faerie dragon", 10, 0xffc77fb0, 0, 0, -6, -.5, -.45, .05, true, true, "**Tiny and winged**, and can vanish for 8 seconds", "3 hearts fewer than a human, weak hits",
        "dragon_eye", "dragon_wings", "dragon_breath", "dragon_vanish", DragonForm.ID),
    HYDRA("Hydra", 1, 0xffffd75a, 5, 2, 8, 1, .15, 0, false, false, "**Grows back from a killing blow** every 10 minutes, and breathes with three heads", "Fire hurts half as much again, no wings",
        "dragon_eye", "dragon_claw", "dragon_breath", "dragons_presence", "dragon_tail", "dragon_heads", DragonForm.ID),
    LUNG("Lung", 1, 0xff57b5a8, 1, 0, 4, .5, .1, 0, false, true, "**Flies without wings** from the first day, and calls lightning", "Thin hide",
        "dragon_eye", "dragon_claw", "dragon_wings", "dragon_breath", "dragons_presence", "dragon_storm", DragonForm.ID),
    BASILISK("Basilisk", 1, 0xff8a8f5a, 4, 2, 4, 1, .1, -.05, false, false, "**A stare that turns foes to stone** for a while", "A raised shield throws the stare back, no wings",
        "dragon_eye", "dragon_claw", "dragon_breath", "dragons_presence", "dragon_tail", "dragon_gaze", DragonForm.ID);

    /** Journal keys: what they were born as, and the roll that waits in the White Room. */
    static final String KIND = "dragonBirth", OFFER = "dragonOffer";
    /** What a kobold gains for each friend near it, and how many count. */
    static final double PACK = .08, NEAR = 10;
    static final int FRIENDS = 3;

    public final String title, power, weakness;
    /** Out of 100, how often it is born; 0 is the common birth, which gets what is left. See {@link Births}. */
    final int weight;
    public final int color;
    final double armor, toughness, health, strength, speed;
    public final double size;
    /** Whether wings show, and whether it can learn to fly. */
    public final boolean wings, flies;
    /** The racial skills it can unlock. */
    final List<String> skills;
    /** The skill only this birth has; a half-dragon's is the breath. */
    String own() { return skills.stream().filter(x -> !PLAIN.skills.contains(x)).findFirst().orElse("dragon_breath"); }
    DragonKind(String title, int weight, int color, double armor, double toughness, double health, double strength, double size, double speed, boolean wings, boolean flies, String power, String weakness, String... skills) {
        this.title = title; this.weight = weight; this.color = color; this.armor = armor; this.toughness = toughness; this.health = health; this.strength = strength;
        this.size = size; this.speed = speed; this.wings = wings; this.flies = flies; this.power = power; this.weakness = weakness; this.skills = List.of(skills);
    }
    /** Born knowing all the flying a half-dragon has to train for. */
    boolean flier() { return this == WYVERN || this == LUNG; }
    /** One in a hundred, announced to everybody. */
    boolean legend() { return weight == 1; }

    public String id() { return this == PLAIN ? "" : name().toLowerCase(Locale.ROOT); }
    /** "a wyvern", for sentences. */
    public String named() { return "a " + title.toLowerCase(Locale.ROOT); }
    /** What sets it apart, for {@link eternia.text.Emphasis}. */
    public String traits() { return power + "\n" + (weakness.isEmpty() ? "" : "{-" + weakness + "}\n") + HumanKind.active(own()) + "\n"; }

    public static DragonKind of(String id) {
        for (var k : values()) if (k.id().equals(id)) return k;
        return PLAIN;
    }
    public static DragonKind of(ServerPlayer p) { return Physiology.race(p).equals("dragon") ? of(PlayerPoints.journal(p).getStringOr(KIND, "")) : PLAIN; }

    // ---- birth -------------------------------------------------------------------------------------------------

    /** What this soul would be if it chose Dragonkind, rolled once and kept until a reroll. */
    public static DragonKind offered(ServerPlayer p) {
        String o = PlayerPoints.journal(p).getStringOr(OFFER, "");
        return o.isEmpty() ? reroll(p) : of(o);
    }
    public static DragonKind reroll(ServerPlayer p) {
        var k = of(Births.roll("dragon", p.getRandom()));
        offer(p, k);
        return k;
    }
    static void offer(ServerPlayer p, DragonKind k) { PlayerPoints.journal(p).putString(OFFER, k == PLAIN ? "plain" : k.id()); PlayerPoints.save(p); }

    /** Seals a birth into a new Dragonkind soul, or changes the birth of one who is alive. */
    public static void give(ServerPlayer p, DragonKind k) {
        DragonForm.end(p);
        if (Physiology.wings(p)) Physiology.setWings(p, false);
        var j = PlayerPoints.journal(p);
        j.putString("race", "dragon");
        j.putString(KIND, k.id());
        var others = new java.util.HashSet<String>();
        for (var x : values()) others.addAll(x.skills);
        others.removeAll(k.skills);
        j.putString("skills", String.join(",", PlayerPoints.skills(p).stream().filter(s -> !others.contains(s)).toList()));
        if (k.flier()) PlayerPoints.learn(p, "dragon_wings");
        Demon.body(p);
        PlayerPoints.fill(p);
        if (k.legend()) eternia.text.Voice.WORLD.say("One in a hundred", "**" + p.getScoreboardName() + "** is born " + k.named().replaceFirst(" (.*)", " **$1**") + ".").toAll(p.level().getServer());
    }
    /** Whether they were born Dragonkind, and not turned by hearts. */
    public static boolean born(ServerPlayer p) { return Physiology.race(p).equals("dragon") && PlayerPoints.journal(p).getStringOr(Birth.AS, "").isEmpty(); }

    /** The race id with its birth ("dragon:0:drake"); a plain half-dragon is only "dragon". */
    public String shown() { return this == PLAIN ? "dragon" : "dragon:0:" + id(); }

    /** The odds in words, for the White Room and the reroll page. */
    public static String odds() { return Births.odds("dragon"); }

    // ---- living in this body -----------------------------------------------------------------------------------

    private static final net.minecraft.resources.Identifier SWIM = Physiology.id("dragon_kind_swim"), LUNGS = Physiology.id("dragon_kind_lungs"), DEPTHS = Physiology.id("dragon_kind_depths"),
        DIG = Physiology.id("dragon_kind_dig"), PACKED = Physiology.id("dragon_kind_pack"), DAZZLED = Physiology.id("dragon_kind_sun");

    /** Every second: what depends on where they stand. Takes it all away again from anyone who is no longer that kind. */
    static void second(ServerPlayer p) {
        var k = of(p);
        var add = AttributeModifier.Operation.ADD_VALUE;
        boolean serpent = k == SERPENT, kobold = k == KOBOLD;
        Physiology.mod(p, Attributes.WATER_MOVEMENT_EFFICIENCY, SWIM, serpent ? 1 : 0, add);
        Physiology.mod(p, Attributes.SUBMERGED_MINING_SPEED, LUNGS, serpent ? .8 : 0, add);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, DEPTHS, serpent && p.isInWater() ? 2 : 0, add);
        if (serpent) p.setAirSupply(p.getMaxAirSupply());
        Physiology.mod(p, Attributes.BLOCK_BREAK_SPEED, DIG, kobold ? .3 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, PACKED, kobold ? PACK * friends(p) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, DAZZLED, kobold && dazzled(p) ? -1 : 0, add);
    }
    /** Players on their side and their own pets, close by. */
    static int friends(ServerPlayer p) {
        return Math.min(FRIENDS, p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(NEAR), e -> e != p && e.isAlive() && !e.isSpectator()
            && (e instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p) || e instanceof ServerPlayer o && friend(p, o) || p.isAlliedTo(e))).size());
    }
    private static boolean dazzled(ServerPlayer p) {
        return p.level().isBrightOutside() && p.level().canSeeSky(p.blockPosition().above()) && p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty();
    }

    // ---- their own skills --------------------------------------------------------------------------------------

    /**
     * Whether a skill that helps friends helps this player. Most servers have no teams, so anybody counts who has not
     * fought them for 5 seconds: two players who walk together are friends without telling anyone.
     */
    static boolean friend(ServerPlayer p, ServerPlayer o) {
        return o != p && o.isAlive() && !o.isSpectator() && (p.isAlliedTo(o) || !p.canHarmPlayer(o) || !fought(p, o) && !fought(o, p));
    }
    private static boolean fought(ServerPlayer hurt, ServerPlayer by) { return hurt.getLastHurtByMob() == by; }

    /** Whether their eyes rest on this body, head to foot, give or take a hand's width. */
    static boolean looksAt(ServerPlayer p, LivingEntity t, double reach) {
        var from = p.getEyePosition(); var box = t.getBoundingBox().inflate(.3);
        return box.contains(from) || box.clip(from, from.add(p.getLookAngle().scale(reach))).isPresent();
    }
    /** Everyone this player may hurt within reach. */
    static List<LivingEntity> foes(ServerPlayer p, double reach) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), t -> t != p && t.isAlive() && !t.isSpectator() && t.distanceToSqr(p) <= reach * reach
            && !p.isAlliedTo(t) && p.hasLineOfSight(t) && !(t instanceof ServerPlayer other && !p.canHarmPlayer(other))
            && !(t instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p)));
    }

    private static final java.util.Map<java.util.UUID, Charge> CHARGES = new java.util.HashMap<>();
    private record Charge(long until, Vec3 way, java.util.Set<Integer> hit) {}
    /** A snare on the ground, and when it rots away. */
    record Snare(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> world, Vec3 at, long until) {}
    static final java.util.Map<java.util.UUID, java.util.ArrayDeque<Snare>> SNARES = new java.util.HashMap<>();
    static final int MOST_SNARES = 3;

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getSource().is(DamageTypeTags.IS_FIRE) && of(p) == HYDRA) e.setAmount(e.getAmount() * 1.5f); });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && regrow(p)) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { CHARGES.remove(e.getEntity().getUUID()); SNARES.remove(e.getEntity().getUUID()); });
    }

    private static final String REGROWN = "hydraRegrown";
    /** How long until the next head can grow back: 10 minutes, kept through death and logging out. */
    static final long REGROW = 12000;
    /** A hydra's killing blow takes only a head. */
    private static boolean regrow(ServerPlayer p) {
        if (of(p) != HYDRA) return false;
        var j = PlayerPoints.journal(p);
        long now = p.level().getGameTime(), last = j.getLongOr(REGROWN, -REGROW);
        if (now - last < REGROW) return false;
        j.putLong(REGROWN, now);
        PlayerPoints.save(p);
        p.setHealth(p.getMaxHealth() * .4f);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.4, p.getZ(), 40, .5, .7, .5, .1);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, .8f, 1.3f);
        eternia.text.Voice.SOUL.say("You lost a head", "{+Another one grows.} {-Not again for 10 minutes.}").to(p);
        return true;
    }

    private static void push(ServerPlayer p) { p.needsSync = true; p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p)); }

    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 == 0) second(p);
        var charge = CHARGES.get(p.getUUID());
        if (charge != null) run(p, charge);
        if (p.tickCount % 4 == 0 && SNARES.containsKey(p.getUUID())) snares(p);
    }

    /** Casts one of the skills above for the kind it belongs to. */
    static void act(ServerPlayer p, String what) {
        var l = (ServerLevel) p.level();
        switch (what) {
            case "charge" -> {
                if (of(p) != DRAKE) return;
                var way = Vec3.directionFromRotation(0, p.getYRot());
                CHARGES.put(p.getUUID(), new Charge(l.getGameTime() + 14, way, new java.util.HashSet<>()));
                l.playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, .8f, 1.3f);
            }
            case "heads" -> {
                if (of(p) != HYDRA) return;
                var near = foes(p, 5).stream().sorted(java.util.Comparator.comparingDouble(t -> t.distanceToSqr(p))).limit(3).toList();
                // Three bites whatever the number of foes: one alone gets all of them in one blow.
                for (int i = 0; i < near.size(); i++) {
                    var t = near.get(i); int bites = 3 / near.size() + (i < 3 % near.size() ? 1 : 0);
                    if (t.hurtServer(l, p.damageSources().playerAttack(p), 5 * bites)) t.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), p);
                    l.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 8 * bites, .3, .4, .3, .1);
                }
                l.playSound(null, p.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 1f, .8f);
            }
            case "venom" -> {
                if (of(p) != WYVERN) return;
                NaturalWings.sweep(p);
                for (var t : foes(p, 3.5)) if (t.hurtServer(l, p.damageSources().playerAttack(p), 5)) t.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1), p);
                burst(l, p, ParticleTypes.ITEM_SLIME);
                p.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.2f);
            }
            case "undertow" -> {
                if (of(p) != SERPENT) return;
                for (var t : foes(p, 9)) {
                    boolean wet = t.isInWater();
                    if (!t.hurtServer(l, p.damageSources().indirectMagic(p, p), wet ? 9 : 4)) continue;
                    var pull = p.position().subtract(t.position());
                    pull = pull.lengthSqr() < 1e-4 ? Vec3.ZERO : pull.normalize().scale(wet ? 1.1 : .7 * (1 - t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
                    t.setDeltaMovement(pull.x, wet ? -.7 : .15, pull.z);
                    t.needsSync = true;
                    if (t instanceof ServerPlayer other) push(other);
                    t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, wet ? 80 : 40, 1), p);
                }
                burst(l, p, ParticleTypes.SPLASH);
                l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1f, .7f);
            }
            case "vanish" -> {
                if (of(p) != FAERIE) return;
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0, false, false));
                for (var m : l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(16), m -> m.getTarget() == p && !Demon.boss(m))) m.setTarget(null);
                burst(l, p, ParticleTypes.WITCH);
                l.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, .8f, 1.6f);
            }
            case "storm" -> {
                if (of(p) != LUNG) return;
                foes(p, 12).stream().sorted(java.util.Comparator.comparingDouble(t -> t.distanceToSqr(p))).limit(3).forEach(t -> {
                    var bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                    if (bolt != null) { bolt.setVisualOnly(true); bolt.snapTo(t.position()); l.addFreshEntity(bolt); }   // only for show: no fires, no charged creepers
                    var hit = p.damageSources().indirectMagic(p, p);
                    eternia.power.Hit.of(hit).element(eternia.power.Element.LIGHTNING);
                    t.hurtServer(l, hit, 9);
                });
            }
            case "gaze" -> {
                if (of(p) != BASILISK) return;
                var look = p.getLookAngle();
                var t = foes(p, 16).stream().filter(x -> looksAt(p, x, 16) || x.getEyePosition().subtract(p.getEyePosition()).normalize().dot(look) > .96)
                    .min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                if (t == null) { Demon.refuse(p, "{-Nobody meets your eyes.} Look straight at a foe within 16 blocks."); return; }
                if (t.isBlocking()) { stone(p, 50); p.sendSystemMessage(eternia.text.Emphasis.CHAT.of("{-Their shield threw your stare back!}"), true); return; }
                t.hurtServer(l, p.damageSources().indirectMagic(p, p), 5);
                stone(t, Demon.boss(t) ? 30 : 80);
            }
            case "snare" -> {
                if (of(p) != KOBOLD) return;
                var mine = SNARES.computeIfAbsent(p.getUUID(), k -> new java.util.ArrayDeque<>());
                if (mine.size() >= MOST_SNARES) mine.removeFirst();
                mine.add(new Snare(l.dimension(), p.position(), l.getGameTime() + 1800));
                l.playSound(null, p.blockPosition(), SoundEvents.TRIPWIRE_ATTACH, SoundSource.PLAYERS, .6f, .8f);
                p.sendSystemMessage(eternia.text.Emphasis.CHAT.of("**Snare set.** " + mine.size() + " of " + MOST_SNARES + ". Lure them over it."), true);
            }
            default -> { }
        }
    }
    /** Almost unable to move or strike, and harder to hurt, like stone. */
    private static void stone(LivingEntity who, int ticks) {
        who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 5));
        who.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2));
        who.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 0));
        var l = (ServerLevel) who.level();
        l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()), who.getX(), who.getY() + who.getBbHeight() / 2, who.getZ(), 40, .4, .6, .4, 0);
        l.playSound(null, who.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1f, .6f);
    }
    private static void burst(ServerLevel l, ServerPlayer p, SimpleParticleType what) { l.sendParticles(what, p.getX(), p.getY() + .7, p.getZ(), 30, 1.4, .3, 1.4, .05); }

    private static void run(ServerPlayer p, Charge c) {
        var l = (ServerLevel) p.level();
        if (l.getGameTime() > c.until || !p.isAlive() || p.isSpectator() || p.isPassenger() || of(p) != DRAKE) { CHARGES.remove(p.getUUID()); return; }
        p.setDeltaMovement(c.way.x * .85, Math.min(p.getDeltaMovement().y, .1), c.way.z * .85);
        push(p);
        for (var t : foes(p, 2)) if (c.hit.add(t.getId()) && t.hurtServer(l, p.damageSources().playerAttack(p), eternia.progress.Might.later(p, t, 9))) t.knockback(1.6, -c.way.x, -c.way.z, p.damageSources().playerAttack(p), 0f);
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .1, p.getZ(), 3, .3, .05, .3, .02);
    }

    private static void snares(ServerPlayer p) {
        var mine = SNARES.get(p.getUUID());
        var l = (ServerLevel) p.level();
        if (of(p) != KOBOLD) { SNARES.remove(p.getUUID()); return; }
        mine.removeIf(s -> {
            if (l.getGameTime() > s.until) return true;
            if (!l.dimension().equals(s.world) || !l.isLoaded(net.minecraft.core.BlockPos.containing(s.at))) return false;
            var box = net.minecraft.world.phys.AABB.ofSize(s.at.add(0, .5, 0), 1.6, 1.2, 1.6);
            for (var t : l.getEntitiesOfClass(LivingEntity.class, box, t -> t != p && t.isAlive() && !t.isSpectator() && !p.isAlliedTo(t)
                && (t instanceof ServerPlayer other ? p.canHarmPlayer(other) : t instanceof net.minecraft.world.entity.monster.Enemy))) {
                t.hurtServer(l, p.damageSources().indirectMagic(p, p), eternia.progress.Might.later(p, t, 7));
                t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 5), p);
                l.sendParticles(ParticleTypes.CRIT, s.at.x, s.at.y + .4, s.at.z, 24, .5, .3, .5, .2);
                l.playSound(null, net.minecraft.core.BlockPos.containing(s.at), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 1f, .7f);
                return true;
            }
            if (p.tickCount % 20 == 0) l.sendParticles(p, ParticleTypes.CRIT, false, false, s.at.x, s.at.y + .1, s.at.z, 2, .3, .02, .3, 0);   // only its owner sees where it lies
            return false;
        });
    }
}
