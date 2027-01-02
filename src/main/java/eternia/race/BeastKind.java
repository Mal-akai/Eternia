package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.progress.Progress;
import eternia.text.Emphasis;
import eternia.text.Voice;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * What Beastkind is born as: "half animal half human so like pure born wearwolves merfolk stuff like that" (GOD/Noxys,
 * 2 Jan 2027). The journal's race is "beast" for all of them, like "dragon" for every {@link DragonKind}; which animal
 * is a key of its own. There is no common birth: every animal has the same chance.
 *
 * PROVISIONAL: the list is Claude's ("ill let you make up the dragonkind and other stuff"), and every number is a first playtest value.
 */
public enum BeastKind {
    WEREWOLF("Werewolf", 0xff6c7078, 0, 2, 1, .05, .05, "**Turns into a beast at will**, and hits harder at night", "Golden weapons hurt twice as much", "beast_form", "beast_howl"),
    MERFOLK("Merfolk", 0xff3f9fa8, 0, 2, 0, 0, 0, "**Breathes water**, swims fast, and the water heals", "Dries out after 5 minutes without water or rain", "beast_song", "beast_wave"),
    CATFOLK("Catfolk", 0xffd98a3a, 0, -2, .5, -.08, .12, "**Sees in the dark**, and falls never hurt", "1 heart fewer than a human, weaker hits while wet", "beast_pounce", "beast_scratch"),
    BEARFOLK("Bearfolk", 0xff7a5535, 2, 8, 1.5, .18, -.06, "**4 more hearts** and heavy paws", "Slow, and gets hungry faster", "beast_hug", "beast_rest"),
    HAWKFOLK("Hawkfolk", 0xffe3c04a, 0, -6, 0, 0, .05, "**Flies from the first day**, and strikes from the sky", "3 hearts fewer than a human", "beast_wings", "beast_dive"),
    FOXFOLK("Foxfolk", 0xffe0702c, 0, -4, 0, -.06, .1, "**Fox fire** that finds its foes, and a double to fool them", "2 hearts fewer than a human", "beast_foxfire", "beast_decoy"),
    RABBITFOLK("Rabbitfolk", 0xffc9b79a, 0, -6, 0, -.12, .2, "**Fastest feet of all**, jumps 2 blocks high, and is lucky", "3 hearts fewer than a human", "beast_kick", "beast_hop"),
    MINOTAUR("Minotaur", 0xff8a3f2c, 2, 6, 2, .2, -.04, "**Hits 30% harder below half health**", "Arrows and other shots hurt a quarter more", "beast_gore", "beast_stomp");

    public static final String RACE = "beast";
    /** Journal keys: what they were born as, and the roll that waits in the White Room. */
    static final String KIND = "beastBirth", OFFER = "beastOffer";
    private static final String FORM = "eternia_beast_until", DRY = "eternia_dry", REST = "eternia_rest_until";
    /** How long the beast form lasts, and how many seconds merfolk can go without water. */
    static final int FORM_TICKS = 600, DRIES = 300;
    private static final String DECOY = "eternia_decoy";

    public final String title, power, weakness;
    public final int color;
    final double armor, health, strength, size, speed;
    final List<String> skills;
    BeastKind(String title, int color, double armor, double health, double strength, double size, double speed, String power, String weakness, String... skills) {
        this.title = title; this.color = color; this.armor = armor; this.health = health; this.strength = strength; this.size = size; this.speed = speed;
        this.power = power; this.weakness = weakness; this.skills = List.of(skills);
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    /** The race id with its birth, "beast:0:werewolf". */
    public String shown() { return RACE + ":0:" + id(); }
    public String named() { return this == MERFOLK || name().endsWith("FOLK") ? "one of the " + title.toLowerCase(Locale.ROOT) : "a " + title.toLowerCase(Locale.ROOT); }
    public String traits() { return power + "\n{-" + weakness + "}\n" + HumanKind.active(skills.getFirst()) + "\n"; }

    /** The birth with this id, or null. */
    public static BeastKind of(String id) { for (var k : values()) if (k.id().equals(id)) return k; return null; }
    /** What they are, or null for anyone who is not Beastkind. */
    public static BeastKind of(ServerPlayer p) {
        if (!Physiology.race(p).equals(RACE)) return null;
        var k = of(PlayerPoints.journal(p).getStringOr(KIND, ""));
        return k == null ? WEREWOLF : k;
    }

    // ---- birth -------------------------------------------------------------------------------------------------

    public static BeastKind offered(ServerPlayer p) { var k = of(PlayerPoints.journal(p).getStringOr(OFFER, "")); return k == null ? reroll(p) : k; }
    public static BeastKind reroll(ServerPlayer p) { var k = of(Births.roll(RACE, p.getRandom())); offer(p, k); return k; }
    static void offer(ServerPlayer p, BeastKind k) { PlayerPoints.journal(p).putString(OFFER, k.id()); PlayerPoints.save(p); }
    public static String odds() { return Births.odds(RACE); }

    /** Seals a birth into a new soul, or changes the birth of one who is alive. */
    public static void give(ServerPlayer p, BeastKind k) {
        if (Physiology.wings(p)) Physiology.setWings(p, false);
        end(p);
        var j = PlayerPoints.journal(p);
        j.putString("race", RACE);
        j.putString(KIND, k.id());
        j.remove(Birth.AS);   // born Beastkind: nothing human to go back to
        j.putString("skills", String.join(",", PlayerPoints.skills(p).stream().filter(s -> !skill(s) || k.skills.contains(s)).toList()));
        if (k == HAWKFOLK) PlayerPoints.learn(p, "beast_wings");
        for (String s : List.of(DRY, REST)) Physiology.d(p).remove(s);
        Demon.body(p);
        PlayerPoints.fill(p);
    }
    /** Whether this is a skill of some Beastkind birth. */
    static boolean skill(String id) { return id.startsWith("beast_"); }

    // ---- living in this body -----------------------------------------------------------------------------------

    /** Whether a werewolf has let the beast out. */
    static boolean form(ServerPlayer p) { return Physiology.d(p).getLongOr(FORM, 0) > p.level().getGameTime() && of(p) == WEREWOLF; }
    static void end(ServerPlayer p) { Physiology.d(p).remove(FORM); }
    /** What others see: "beast:werewolf", "beast:werewolf:form", "beast:hawkfolk:form" with open wings. */
    static String look(ServerPlayer p) { var k = of(p); return k == null ? "" : RACE + ":" + k.id() + (form(p) || Physiology.wings(p) ? ":form" : ""); }

    private static final Identifier JUMP = Physiology.id("beast_jump"), LAND = Physiology.id("beast_landing"), FALL = Physiology.id("beast_fall"), SWIM = Physiology.id("beast_swim"), LUNGS = Physiology.id("beast_lungs"),
        MIGHT = Physiology.id("beast_might"), RAGE = Physiology.id("beast_rage"), FORM_MIGHT = Physiology.id("beast_form_might"), FORM_SPEED = Physiology.id("beast_form_speed"),
        FORM_SIZE = Physiology.id("beast_form_size"), FORM_HIDE = Physiology.id("beast_form_hide"), LUCK = Physiology.id("beast_luck");

    /** Every half second: what depends on the hour, the water and their wounds. Takes it all away from anyone who is no longer that kind. */
    static void second(ServerPlayer p) {
        var k = of(p);
        var d = Physiology.d(p);
        var add = AttributeModifier.Operation.ADD_VALUE; var base = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
        boolean beast = k != null, wet = p.isInWaterOrRain(), fish = k == MERFOLK, form = form(p), dry = fish && d.getIntOr(DRY, 0) >= DRIES;
        Physiology.mod(p, Attributes.JUMP_STRENGTH, JUMP, k == RABBITFOLK ? .18 : beast ? .04 : 0, add);
        Physiology.mod(p, Attributes.SAFE_FALL_DISTANCE, LAND, k == RABBITFOLK ? 6 : beast ? 2.5 : 0, add);
        Physiology.mod(p, Attributes.FALL_DAMAGE_MULTIPLIER, FALL, k == CATFOLK ? -1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        Physiology.mod(p, Attributes.LUCK, LUCK, k == RABBITFOLK ? 2 : 0, add);
        Physiology.mod(p, Attributes.WATER_MOVEMENT_EFFICIENCY, SWIM, fish ? 1 : 0, add);
        Physiology.mod(p, Attributes.SUBMERGED_MINING_SPEED, LUNGS, fish ? .8 : 0, add);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, MIGHT, k == WEREWOLF && p.level().isDarkOutside() ? 1.5 : k == CATFOLK && wet ? -2 : dry ? -1.5 : 0, add);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, RAGE, k == MINOTAUR && p.getHealth() < p.getMaxHealth() / 2 ? .3 : 0, base);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, FORM_MIGHT, form ? 4 : 0, add);
        Physiology.mod(p, Attributes.MOVEMENT_SPEED, FORM_SPEED, form ? .2 : dry ? -.2 : 0, base);
        Physiology.mod(p, Attributes.SCALE, FORM_SIZE, form ? .15 : 0, base);
        Physiology.mod(p, Attributes.ARMOR, FORM_HIDE, form ? 5 : 0, add);
        if (!beast) return;
        boolean whole = p.tickCount % 20 == 0;
        if (k == CATFOLK && whole) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
        if (k == BEARFOLK && whole) p.causeFoodExhaustion(.02f);
        if (fish && whole) {
            p.setAirSupply(p.getMaxAirSupply());
            int had = d.getIntOr(DRY, 0), now = wet ? 0 : Math.min(DRIES, had + 1);
            if (now != had) d.putInt(DRY, now);
            if (now == DRIES && had < DRIES) Voice.SOUL.say("Your skin is dry", "{-Slower and weaker} until you touch **water or rain**.").to(p);
            if (p.isInWater() && p.tickCount % 80 == 0) p.heal(1);
        }
        if (whole && d.getLongOr(REST, 0) > p.level().getGameTime()) p.heal(p.getMaxHealth() * .08f);
        if (d.contains(FORM) && !form) { end(p); RaceLook.update(p, Physiology.race(p)); say(p, "The beast lies down."); }
    }
    private static void say(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text), true); }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            var k = of(p);
            if (k == WEREWOLF) {
                var with = e.getSource().getWeaponItem();
                if (with != null && !with.isEmpty() && BuiltInRegistries.ITEM.getKey(with.getItem()).getPath().startsWith("golden_")) e.setAmount(e.getAmount() * 2);
            }
            if (k == MINOTAUR && e.getSource().is(DamageTypeTags.IS_PROJECTILE)) e.setAmount(e.getAmount() * 1.25f);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { RUSHES.remove(e.getEntity().getUUID()); if (e.getEntity() instanceof ServerPlayer p) fade(p); });
        // A double never outlives the moment: one that was saved with the world is not let back in.
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity().entityTags().contains(DECOY)) e.setCanceled(true); });
    }

    // ---- their own skills --------------------------------------------------------------------------------------

    /** A leap, charge or dive that hits whoever it meets. {@code way} pushes on every tick, unless it is null. */
    private record Rush(long until, Vec3 way, double reach, float damage, double knock, boolean first, Set<Integer> hit) {}
    private static final Map<UUID, Rush> RUSHES = new HashMap<>();
    private record Double(LivingEntity body, long until) {}
    private static final Map<UUID, Double> DOUBLES = new HashMap<>();

    static void tick(ServerPlayer p) {
        if (p.tickCount % 10 == 0) second(p);
        var rush = RUSHES.get(p.getUUID());
        if (rush != null) run(p, rush);
        var twin = DOUBLES.get(p.getUUID());
        if (twin != null && (p.level().getGameTime() > twin.until || !twin.body.isAlive())) fade(p);
    }

    private static void run(ServerPlayer p, Rush r) {
        var l = (ServerLevel) p.level();
        if (l.getGameTime() > r.until || !p.isAlive() || p.isSpectator() || p.isPassenger() || of(p) == null) { RUSHES.remove(p.getUUID()); return; }
        if (r.way != null) { p.setDeltaMovement(r.way.x, r.way.y == 0 ? Math.min(p.getDeltaMovement().y, .1) : r.way.y, r.way.z); push(p); }
        p.resetFallDistance();
        for (var t : DragonKind.foes(p, r.reach)) {
            if (!r.hit.add(t.getId()) || !t.hurtServer(l, p.damageSources().playerAttack(p), eternia.progress.Might.later(p, t, r.damage))) continue;
            var way = r.way == null ? p.getLookAngle() : r.way;
            t.knockback(r.knock, -way.x, -way.z, p.damageSources().playerAttack(p), 0f);
            if (r.first) { RUSHES.remove(p.getUUID()); break; }
        }
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .1, p.getZ(), 2, .3, .05, .3, .02);
    }
    private static void rush(ServerPlayer p, int ticks, Vec3 way, double reach, float damage, double knock, boolean first) {
        RUSHES.put(p.getUUID(), new Rush(p.level().getGameTime() + ticks, way, reach, damage, knock, first, new HashSet<>()));
    }
    private static void push(Entity who) { who.needsSync = true; if (who instanceof ServerPlayer p) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p)); }
    private static void leap(ServerPlayer p, Vec3 way) { p.setDeltaMovement(way); push(p); }
    private static void show(ServerPlayer p, SimpleParticleType what, SoundEvent sound, float pitch) {
        var l = (ServerLevel) p.level();
        l.sendParticles(what, p.getX(), p.getY() + .8, p.getZ(), 24, 1, .5, 1, .05);
        l.playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, .9f, pitch);
    }
    private static void slow(LivingEntity t, int ticks, int level, ServerPlayer by) { t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, level), by); }

    /** Takes the double away in a puff. */
    private static void fade(ServerPlayer p) {
        var twin = DOUBLES.remove(p.getUUID());
        if (twin == null) return;
        if (twin.body.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.POOF, twin.body.getX(), twin.body.getY() + 1, twin.body.getZ(), 20, .3, .6, .3, .02);
        twin.body.discard();
    }

    /** Casts a skill, if it belongs to what they are. */
    static void act(ServerPlayer p, String what) {
        var k = of(p);
        if (k == null || !k.skills.contains("beast_" + what)) return;
        var l = (ServerLevel) p.level();
        var hit = p.damageSources().playerAttack(p);
        long now = l.getGameTime();
        switch (what) {
            case "form" -> {
                if (form(p)) { end(p); say(p, "The beast lies down."); }
                else {
                    Physiology.d(p).putLong(FORM, now + FORM_TICKS);
                    p.removeEffect(MobEffects.SLOWNESS);
                    show(p, ParticleTypes.POOF, SoundEvents.RAVAGER_ROAR, 1.2f);
                    say(p, "**The beast is out** for 30 seconds. Cast again to end it.");
                }
                second(p);
                RaceLook.update(p, RACE);
            }
            case "howl" -> {
                p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0));
                for (var friend : l.getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(16), o -> DragonKind.friend(p, o))) friend.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0), p);
                for (var t : DragonKind.foes(p, 10)) if (!(t instanceof ServerPlayer o && DragonKind.friend(p, o))) { slow(t, 80, 0, p); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), p); }
                show(p, ParticleTypes.SONIC_BOOM, SoundEvents.RAVAGER_ROAR, 1.6f);
            }
            case "song" -> {
                for (var t : DragonKind.foes(p, 10)) {
                    if (Demon.boss(t)) continue;
                    if (t instanceof Mob m) m.setTarget(null);
                    slow(t, 120, 1, p); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), p);
                    var to = p.position().subtract(t.position()).normalize().scale(.45);
                    t.setDeltaMovement(to.x, .1, to.z); push(t);
                }
                show(p, ParticleTypes.NOTE, SoundEvents.DOLPHIN_PLAY, .8f);
            }
            case "wave" -> {
                var look = p.getLookAngle();
                for (var t : DragonKind.foes(p, 7)) {
                    var to = t.position().subtract(p.position()).normalize();
                    if (to.dot(look.multiply(1, 0, 1).normalize()) < .5) continue;
                    var source = p.damageSources().indirectMagic(p, p);
                    eternia.power.Hit.of(source).element(eternia.power.Element.WATER);
                    if (t.hurtServer(l, source, p.isInWaterOrRain() ? 10 : 7)) t.knockback(1.5, -to.x, -to.z, source, 0f);
                    t.clearFire();
                }
                for (int i = 1; i < 7; i++) l.sendParticles(ParticleTypes.SPLASH, p.getX() + look.x * i, p.getY() + .4, p.getZ() + look.z * i, 30, .3 + i * .2, .4, .3 + i * .2, .1);
                p.clearFire();
                l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1f, .9f);
            }
            case "pounce" -> {
                var look = p.getLookAngle();
                leap(p, new Vec3(look.x * 1.15, Math.clamp(look.y * .8 + .4, .3, .9), look.z * 1.15));
                rush(p, 25, null, 2.2, 9, .6, true);
                show(p, ParticleTypes.CLOUD, SoundEvents.CAT_HISS_BABY.value(), .8f);
            }
            case "scratch" -> {
                for (var t : DragonKind.foes(p, 3)) if (t.hurtServer(l, hit, 5)) t.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), p);
                show(p, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f);
            }
            case "hug" -> {
                var t = DragonKind.foes(p, 3.5).stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                if (t == null) { Demon.refuse(p, "{-Nobody is close enough to hug.}"); return; }
                t.hurtServer(l, hit, 10);
                slow(t, Demon.boss(t) ? 20 : 60, 5, p); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1), p);
                show(p, ParticleTypes.CRIT, SoundEvents.POLAR_BEAR_WARNING, .9f);
            }
            case "rest" -> {
                Physiology.d(p).putLong(REST, now + 101);
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 4)); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 1));
                show(p, ParticleTypes.HAPPY_VILLAGER, SoundEvents.POLAR_BEAR_AMBIENT, .7f);
            }
            case "wings" -> Physiology.setWings(p, !Physiology.wings(p));
            case "dive" -> {
                var look = p.getLookAngle();
                boolean high = !p.onGround();
                rush(p, 14, look.scale(high ? 1.5 : .9), 2.4, high ? 12 : 7, 1, false);
                show(p, ParticleTypes.CLOUD, SoundEvents.PHANTOM_SWOOP, 1.4f);
            }
            case "foxfire" -> {
                DragonKind.foes(p, 12).stream().sorted(Comparator.comparingDouble(t -> t.distanceToSqr(p))).limit(3).forEach(t -> {
                    var from = p.getEyePosition(); var to = t.getBoundingBox().getCenter();
                    for (int i = 0; i <= 12; i++) { var at = from.lerp(to, i / 12.0); l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + Math.sin(i / 12.0 * Math.PI), at.z, 2, .05, .05, .05, .01); }
                    var source = p.damageSources().indirectMagic(p, p);
                    eternia.power.Hit.of(source).element(eternia.power.Element.FIRE);
                    if (t.hurtServer(l, source, 7)) t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 60));
                });
                l.playSound(null, p.blockPosition(), SoundEvents.FOX_SCREECH, SoundSource.PLAYERS, .8f, 1.2f);
            }
            case "decoy" -> {
                fade(p);
                var m = EntityTypes.MANNEQUIN.create(l, EntitySpawnReason.COMMAND);
                if (m == null) return;
                m.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0); m.setYBodyRot(p.getYRot()); m.setYHeadRot(p.getYRot());
                m.setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(p.getGameProfile()));
                m.setComponent(DataComponents.CUSTOM_NAME, p.getDisplayName());
                m.addTag(DECOY);
                RaceLook.copy(p, m);
                l.addFreshEntity(m);
                DOUBLES.put(p.getUUID(), new Double(m, now + 160));
                for (var mob : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), x -> x.getTarget() == p && !Demon.boss(x))) mob.setTarget(m);
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1, false, false));
                show(p, ParticleTypes.POOF, SoundEvents.FOX_SNIFF, 1.3f);
            }
            case "kick" -> {
                var t = DragonKind.foes(p, 3.5).stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                if (t == null) { Demon.refuse(p, "{-Nobody is close enough to kick.}"); return; }
                if (t.hurtServer(l, hit, 8)) { t.knockback(1.5, p.getX() - t.getX(), p.getZ() - t.getZ(), hit, 0f); push(t); }
                show(p, ParticleTypes.CRIT, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f);
            }
            case "hop" -> {
                var look = p.getLookAngle().multiply(1, 0, 1).normalize();
                leap(p, new Vec3(look.x * .9, 1.05, look.z * .9));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));
                show(p, ParticleTypes.CLOUD, SoundEvents.RABBIT_JUMP, .9f);
            }
            case "gore" -> {
                rush(p, 14, Vec3.directionFromRotation(0, p.getYRot()).scale(.85), 2.2, 10, 1.6, false);
                show(p, ParticleTypes.CLOUD, SoundEvents.RAVAGER_ROAR, 1f);
            }
            case "stomp" -> {
                for (var t : DragonKind.foes(p, 5)) if (t.onGround() && t.hurtServer(l, hit, 7)) { t.setDeltaMovement(0, .55, 0); push(t); slow(t, 60, 1, p); }
                show(p, ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE.value(), 1.3f);
            }
            default -> { }
        }
    }
}
