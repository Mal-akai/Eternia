package eternia.unique;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import eternia.progress.Crafts;
import eternia.progress.Packages;
import eternia.vfx.SpellFx;
import eternia.world.Cataclysm;
import eternia.world.Disasters;
import eternia.world.Seasons;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * Six Transcendents that act on the world itself (GOD/Noxys, 30 Dec 2026: "it would be cool if some of the transcendant
 * abilities could cause disasters", and abilities should change weather and seasons, summon weapons and help at the
 * forge). Four skills of each belong to the fight and leave the land as it was. The fifth, at level 100, also starts a
 * great work: a volcano, a rift, winter, a storm, spring or a falling star, with the limits of {@link Cataclysm}. Where
 * the land can't be touched the blow still lands and the player is told why nothing else moved. PROVISIONAL: every number.
 */
final class Cataclysms {
    private Cataclysms() {}
    static final String VOLCANO = "path_heat_transcendent", QUAKE = "path_split_transcendent", WINTER = "path_cool_transcendent",
        STORM = "path_disperse_transcendent", STAR = "path_temper_transcendent", SPRING = "path_nourish_transcendent";
    static final List<String> IDS = List.of(VOLCANO, QUAKE, WINTER, STORM, STAR, SPRING);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int LAVA = 0xff6a1a, STONE = 0xd8a45a, FROST = 0xbfefff, SKY = 0xd9ecff, STEEL = 0x7feaf2, LEAF = 0x9be36b;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, VOLCANO, Theme.FIRE, Cataclysms::vent, Cataclysms::summer, Cataclysms::floorIsLava, Cataclysms::lavaLamp, Cataclysms::volcano);
        put(out, QUAKE, Theme.EARTH, Cataclysms::stomp, Cataclysms::gap, Cataclysms::aftershocks, Cataclysms::wobble, Cataclysms::bigOne);
        put(out, WINTER, Theme.ICE, Cataclysms::shoulder, Cataclysms::snowGlobe, Cataclysms::hail, Cataclysms::freeze, Cataclysms::snowDay);
        put(out, STORM, Theme.WIND, Cataclysms::hairdryer, Cataclysms::weather, Cataclysms::twister, Cataclysms::bolts, Cataclysms::century);
        put(out, STAR, Theme.LIGHT, Cataclysms::sword, Cataclysms::strikeHot, Cataclysms::swords, Cataclysms::jacket, Cataclysms::wish);
        put(out, SPRING, Theme.HEALING, Cataclysms::snack, Cataclysms::thumb, Cataclysms::springHere, Cataclysms::roots, Cataclysms::springBreak);
    }
    static void put(Map<String, Uniques.Skill> out, String id, Theme theme, Uniques.Effect... all) {
        for (int i = 0; i < all.length; i++) {
            var effect = all[i];
            out.put(id + "_" + (i + 1), new Uniques.Skill(theme, (p, power) -> quiet(p) ? Uniques.refuse(p, "This is a safe place") : effect.apply(p, power)));
        }
    }
    private static boolean quiet(ServerPlayer p) { return eternia.death.Zones.of(p) == eternia.death.Zones.Zone.SAFE; }

    // ---- what they share ----

    /** Harm of an element to everyone hostile to p within r of a place. */
    static List<LivingEntity> burst(ServerPlayer p, Vec3 at, double r, double damage, Element el, Consumer<LivingEntity> also) {
        var hit = Laws.around(p.level(), at, r).stream().filter(e -> !Laws.friend(p, e)).toList();
        for (var e : hit) { blow(p, e, damage, el); if (e.isAlive()) also.accept(e); }
        return hit;
    }
    static void blow(ServerPlayer p, LivingEntity e, double damage, Element el) {
        var s = p.damageSources().indirectMagic(p, p);
        Hit.of(s).element(el);
        e.damageCooldownTime = 0;
        e.hurtServer(p.level(), s, eternia.progress.Might.later(p, e, (float) damage));
        Laws.angers(p, e);
    }
    static void toss(LivingEntity e, double x, double y, double z) {
        double hold = 1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        e.setDeltaMovement(e.getDeltaMovement().add(x * hold, y * hold, z * hold)); Weight.moved(e);
    }
    static void away(LivingEntity e, Vec3 from, double out, double up) {
        var d = e.position().subtract(from).multiply(1, 0, 1); d = d.lengthSqr() < .01 ? new Vec3(0, 0, 1) : d.normalize();
        toss(e, d.x * out, up, d.z * out);
    }
    static void slow(LivingEntity e, int ticks, int amp) { Uniques.effect(e, MobEffects.SLOWNESS, ticks, amp); }
    static void chill(LivingEntity e, int ticks) { e.setTicksFrozen(Math.min(300, e.getTicksFrozen() + ticks)); }
    static void fx(ServerPlayer p, Vec3 at, int kind, int rgb, double size, int life, double length, eternia.power.Vfx.Theme element) { SpellFx.spawn(p.level(), at, kind, rgb, (float) size, life, UP, (float) length, element); }
    static void sound(ServerPlayer p, Vec3 at, SoundEvent what, float loud, float pitch) { p.level().playSound(null, BlockPos.containing(at), what, SoundSource.PLAYERS, loud, pitch); }
    /** The view of everyone near shakes, less with distance. */
    static void shake(ServerPlayer p, Vec3 at, double r, double strength, int ticks) {
        for (var o : p.level().players()) { double d = o.position().distanceTo(at); if (d < r) Disasters.shake(o, (float) (strength * (1 - .7 * d / r)), ticks); }
    }
    /** What a player looks at: a foe, or the ground within range. */
    static Vec3 aim(ServerPlayer p, double range) {
        var t = Laws.foe(p, range);
        if (t != null) return t.position();
        var eye = p.getEyePosition();
        var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(p.getLookAngle().scale(range)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? hit.getLocation() : null;
    }
    static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }
    /** Somewhere random within r, on foes first, so that a rain of anything is worth casting. */
    static Vec3 somewhere(ServerPlayer p, double r) {
        var foes = Laws.foes(p, r); var rnd = p.getRandom();
        if (!foes.isEmpty() && rnd.nextInt(3) > 0) return foes.get(rnd.nextInt(foes.size())).position();
        double a = rnd.nextDouble() * Math.PI * 2, d = 3 + (r - 3) * Math.sqrt(rnd.nextDouble());
        var q = BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
        int y = p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ());
        return new Vec3(q.getX() + .5, Math.abs(y - p.getY()) > 8 ? p.getY() : y, q.getZ() + .5);
    }
    static void repeat(ServerPlayer p, int first, int every, int times, Runnable what) { for (int i = 0; i < times; i++) Laws.later(p, first + i * every, () -> { if (!quiet(p)) what.run(); }); }
    /** Says what became of the great work. The blow itself has landed either way. */
    static boolean work(ServerPlayer p, String refused, String begun) {
        if (refused == null) Laws.tell(p.level(), p.position(), 64, begun);
        else Uniques.say(p, "The land stays as it is: " + refused);
        return true;
    }

    // ---- Meltdown: the volcano ----

    private static void vent(ServerPlayer p, Vec3 at, double damage) {
        fx(p, at, SpellFx.PILLAR, LAVA, 1.7, 22, 11, Vfx.Theme.FIRE); fx(p, at, SpellFx.FRACTURE, 0xffc04a, 4, 26, 0, Vfx.Theme.EARTH); fx(p, at, SpellFx.FLAME, LAVA, 3.5, 24, 0, Vfx.Theme.FIRE);
        p.level().sendParticles(ParticleTypes.LAVA, at.x, at.y + .5, at.z, 18, .8, .4, .8, 0);
        sound(p, at, SoundEvents.FIRECHARGE_USE, 1.2f, .5f); shake(p, at, 20, .8, 10);
        burst(p, at, 3.5, damage, Element.FIRE, e -> { e.igniteForSeconds(5); toss(e, 0, .7, 0); });
    }
    private static boolean vent(ServerPlayer p, double power) {
        var at = aim(p, 28);
        if (at == null) return Uniques.refuse(p, "Look at a foe or at the ground");
        vent(p, at, 13 * power); return true;
    }
    private static boolean summer(ServerPlayer p, double power) {
        String no = Cataclysm.local(p, "a borrowed summer", 1.1f, -.3f, 48, 10);
        if (no != null) return Uniques.refuse(p, no);
        fx(p, p.position(), SpellFx.RING, 0xffd060, 24, 30, 0, Vfx.Theme.EARTH);
        Laws.tell(p.level(), p.position(), 48, "It is summer here for ten minutes. Snow and ice will melt."); return true;
    }
    private static boolean floorIsLava(ServerPlayer p, double power) {
        var c = p.position();
        repeat(p, 1, 10, 6, () -> { fx(p, c, SpellFx.FLAME, LAVA, 9, 14, 0, Vfx.Theme.FIRE); burst(p, c, 9, 4 * power, Element.FIRE, e -> { e.igniteForSeconds(3); if (e.onGround()) toss(e, 0, .45, 0); }); });
        fx(p, c, SpellFx.FRACTURE, LAVA, 9, 62, 0, Vfx.Theme.FIRE); return true;
    }
    private static boolean lavaLamp(ServerPlayer p, double power) {
        var c = p.position(); int n = 8;
        for (int i = 0; i < n; i++) { double a = i * 2 * Math.PI / n; Laws.later(p, 1 + i * 3, () -> vent(p, c.add(Math.cos(a) * 6, 0, Math.sin(a) * 6), 9 * power)); }
        return true;
    }
    private static boolean volcano(ServerPlayer p, double power) {
        repeat(p, 1, 6, 12, () -> vent(p, somewhere(p, 18), 11 * power));
        shake(p, p.position(), 64, 2, 80); sound(p, p.position(), SoundEvents.GENERIC_EXPLODE.value(), 4, .4f);
        return work(p, Cataclysm.volcano(p), "Something is waking up under the ground ahead. Run.");
    }

    // ---- Thousand Fragments: the earthquake ----

    private static void quake(ServerPlayer p, Vec3 at, double r, double damage, double up) {
        fx(p, at, SpellFx.FRACTURE, STONE, r, 28, 0, Vfx.Theme.EARTH); fx(p, at, SpellFx.RING, STONE, r, 16, 0, Vfx.Theme.EARTH);
        sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .5f); shake(p, at, r * 3, 1.6, 20);
        burst(p, at, r, damage, Element.EARTH, e -> { if (e.onGround()) toss(e, 0, up, 0); });
    }
    private static boolean stomp(ServerPlayer p, double power) { quake(p, p.position(), 8, 11 * power, .75); return true; }
    private static boolean gap(ServerPlayer p, double power) {
        Vec3 from = p.position(), way = flat(p); var hit = new java.util.HashSet<java.util.UUID>();
        for (int i = 1; i <= 8; i++) {
            Vec3 at = from.add(way.scale(i * 2.6));
            Laws.later(p, i * 2, () -> {
                fx(p, at, SpellFx.FRACTURE, STONE, 2.8, 40, 0, Vfx.Theme.EARTH); shake(p, at, 16, 1, 8); sound(p, at, SoundEvents.DEEPSLATE_BREAK, 1.5f, .5f);
                for (var e : Laws.around(p.level(), at, 2.6)) if (!Laws.friend(p, e) && hit.add(e.getUUID())) { blow(p, e, 15 * power, Element.EARTH); if (e.isAlive()) Uniques.effect(e, Status.BURDENED, Uniques.ticks(4, power), 0); }
            });
        }
        return true;
    }
    private static boolean aftershocks(ServerPlayer p, double power) { repeat(p, 1, 20, 5, () -> quake(p, p.position(), 10, 6 * power, .5)); return true; }
    private static boolean wobble(ServerPlayer p, double power) {
        var all = Laws.foes(p, 14);
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here to knock over");
        shake(p, p.position(), 24, 2.2, 60); fx(p, p.position(), SpellFx.WAVE, STONE, 14, 40, 0, Vfx.Theme.EARTH);
        for (var e : all) { blow(p, e, 6 * power, Element.EARTH); if (Uniques.boss(e)) slow(e, Uniques.ticks(4, power), 1); else Laws.hold(e, Uniques.ticks(2.5, power)); }
        return true;
    }
    private static boolean bigOne(ServerPlayer p, double power) {
        quake(p, p.position(), 18, 20 * power, 1.1); repeat(p, 15, 15, 5, () -> quake(p, p.position(), 14, 5 * power, .5));
        return work(p, Cataclysm.quake(p), "The Big One is coming. The land ahead will tear open.");
    }

    // ---- Polar Night: winter ----

    private static boolean shoulder(ServerPlayer p, double power) {
        var t = Laws.foe(p, 24);
        if (t == null) return Uniques.refuse(p, "Look at the one who gets the cold shoulder");
        fx(p, t.position(), SpellFx.FROST, FROST, 3, 30, 0, Vfx.Theme.ICE); sound(p, t.position(), SoundEvents.GLASS_BREAK, 1.2f, .7f);
        blow(p, t, 14 * power, Element.ICE); chill(t, 200); slow(t, Uniques.ticks(5, power), 3); return true;
    }
    private static boolean snowGlobe(ServerPlayer p, double power) {
        String no = Cataclysm.local(p, "a borrowed winter", -1.3f, .3f, 48, 10);
        if (no != null) return Uniques.refuse(p, no);
        fx(p, p.position(), SpellFx.DOME, FROST, 16, 40, 0, Vfx.Theme.ICE);
        Laws.tell(p.level(), p.position(), 48, "It is winter here for ten minutes. Water will freeze."); return true;
    }
    private static void hail(ServerPlayer p, double r, double damage) {
        var at = somewhere(p, r);
        SpellFx.spawn(p.level(), at, SpellFx.RAIN_LANCE, FROST, .35f, 22, null, 16, Vfx.Theme.ICE);
        Laws.later(p, 6, () -> { sound(p, at, SoundEvents.GLASS_BREAK, .8f, 1.2f); fx(p, at, SpellFx.FROST, FROST, 2.2, 18, 0, Vfx.Theme.ICE); burst(p, at, 2.4, damage, Element.ICE, e -> { chill(e, 80); slow(e, 60, 1); }); });
    }
    private static boolean hail(ServerPlayer p, double power) { repeat(p, 1, 5, 24, () -> hail(p, 14, 6 * power)); return true; }
    private static boolean freeze(ServerPlayer p, double power) {
        burst(p, p.position(), 12, 8 * power, Element.ICE, e -> { chill(e, 300); if (Uniques.boss(e)) slow(e, Uniques.ticks(4, power), 2); else Laws.hold(e, Uniques.ticks(3, power)); });
        fx(p, p.position(), SpellFx.FROST, FROST, 12, 60, 0, Vfx.Theme.ICE); fx(p, p.position(), SpellFx.RING, FROST, 12, 20, 0, Vfx.Theme.ICE);
        for (var shot : Laws.shots(p.level(), p.position(), 12)) if (shot.getOwner() != p) Laws.drop(shot);
        p.clearFire(); return true;
    }
    private static boolean snowDay(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.DOME, FROST, 22, 60, 0, Vfx.Theme.ICE); freeze(p, power * 1.5); repeat(p, 10, 5, 24, () -> hail(p, 18, 6 * power));
        return work(p, Cataclysm.season(p, Seasons.Season.WINTER), "Snow day. Winter has come early.");
    }

    // ---- Great Scattering: the storm ----

    private static boolean hairdryer(ServerPlayer p, double power) {
        Vec3 way = flat(p), at = p.position().add(way.scale(6));
        SpellFx.spawn(p.level(), p.getEyePosition(), SpellFx.FAN, SKY, 12, 18, way, 12, Vfx.Theme.WIND); sound(p, at, SoundEvents.BREEZE_WHIRL, 1.4f, .8f);
        for (var e : Laws.around(p.level(), p.position(), 12)) {
            if (Laws.friend(p, e) || e.position().subtract(p.position()).normalize().dot(way) < .5) continue;
            blow(p, e, 9 * power, Element.WIND); toss(e, way.x * 1.8, .5, way.z * 1.8);
        }
        for (Projectile s : Laws.shots(p.level(), p.position(), 12)) if (s.getOwner() != p) Laws.drop(s);
        return true;
    }
    private static boolean weather(ServerPlayer p, double power) {
        var l = p.level();
        if (l.dimension() != Level.OVERWORLD) return Uniques.refuse(p, "This place has no weather");
        var next = switch (Forecast.here(l)) { case CLEAR -> Forecast.Weather.RAIN; case RAIN -> Forecast.Weather.STORM; case STORM -> Forecast.Weather.CLEAR; };
        Forecast.set(l, next, 6000);
        for (var o : l.players()) Uniques.say(o, p.getName().getString() + " asked for " + next.text);
        return true;
    }
    private static boolean tornado(ServerPlayer p) {
        var q = BlockPos.containing(p.position().add(flat(p).scale(12)));
        if (!eternia.world.Loaded.at(p.level(), q)) return false;
        q = p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q);
        eternia.world.Twister.start(p, Vec3.atBottomCenterOf(q), false); return true;
    }
    private static boolean twister(ServerPlayer p, double power) {
        if (!p.level().canSeeSky(p.blockPosition().above()) || p.level().dimension() != Level.OVERWORLD) return Uniques.refuse(p, "A tornado needs the open sky");
        tornado(p); shake(p, p.position(), 32, .8, 40); return true;
    }
    private static void bolt(ServerPlayer p, Vec3 at, double damage) {
        var b = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        b.setVisualOnly(true); b.snapTo(at); p.level().addFreshEntity(b);
        fx(p, at, SpellFx.RING, 0xbfe0ff, 3, 10, 0, Vfx.Theme.PHYSICAL); shake(p, at, 20, .7, 8);
        burst(p, at, 3, damage, Element.LIGHTNING, e -> {});
    }
    private static boolean bolts(ServerPlayer p, double power) {
        var all = Laws.foes(p, 18);
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here for the lightning to find");
        for (int i = 0; i < 6; i++) { var t = all.get(i % all.size()); Laws.later(p, 1 + i * 5, () -> bolt(p, t.position(), 9 * power)); }
        return true;
    }
    private static boolean century(ServerPlayer p, double power) {
        repeat(p, 5, 12, 14, () -> bolt(p, somewhere(p, 20), 9 * power));
        shake(p, p.position(), 48, 1.2, 100);
        if (p.level().dimension() != Level.OVERWORLD) return work(p, "this place has no sky", "");
        Forecast.set(p.level(), Forecast.Weather.STORM, 6000); tornado(p);
        return work(p, null, "The storm of the century. Get under a roof.");
    }

    // ---- Starforged Body: weapons, the forge and falling stars ----

    /** Full damage of the borrowed sword: past Star Metal at first, past Nth Metal at level 100. */
    static double edge(int level) { return 20 + 20 * Math.clamp(level, 1, 100) / 100.0; }
    private static boolean sword(ServerPlayer p, double power) {
        Conjured.sweep(p, true);
        var held = p.getMainHandItem(); var bag = p.getInventory();
        if (!held.isEmpty()) {
            int free = bag.getFreeSlot();
            if (free < 0) return Uniques.refuse(p, "Clear an inventory slot first");
            bag.setItem(free, held);
        }
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Conjured.sword(p, edge(Packages.level(p)), 60));
        fx(p, p.position(), SpellFx.PILLAR, STEEL, .8, 20, 24, Vfx.Theme.PHYSICAL); sound(p, p.position(), SoundEvents.ANVIL_USE, .8f, 1.6f); return true;
    }
    private static boolean strikeHot(ServerPlayer p, double power) {
        Crafts.heat(p, 10); p.clearFire();
        fx(p, p.position(), SpellFx.AURA, 0xffa040, 2, 40, 0, Vfx.Theme.FIRE); sound(p, p.position(), SoundEvents.ANVIL_USE, 1, .8f);
        Uniques.say(p, "Begin a piece at the forge within 10 minutes: it is made as if you were 5 smith ranks higher"); return true;
    }
    private static void blade(ServerPlayer p, Vec3 at, double damage) {
        SpellFx.spawn(p.level(), at, SpellFx.RAIN_LANCE, STEEL, .3f, 24, null, 18, Vfx.Theme.PHYSICAL);
        Laws.later(p, 6, () -> { sound(p, at, SoundEvents.ANVIL_LAND, .5f, 1.7f); fx(p, at, SpellFx.RING, STEEL, 2.4, 12, 0, Vfx.Theme.PHYSICAL); burst(p, at, 2.2, damage, Element.NONE, e -> {}); });
    }
    private static boolean swords(ServerPlayer p, double power) { repeat(p, 1, 4, 10, () -> blade(p, somewhere(p, 14), 9 * power)); return true; }
    private static boolean jacket(ServerPlayer p, double power) {
        int t = Uniques.ticks(8, power);
        for (var e : Laws.company(p, 8)) { Uniques.effect(e, MobEffects.RESISTANCE, t, e == p ? 1 : 0); Uniques.effect(e, MobEffects.FIRE_RESISTANCE, t, 0); fx(p, e.position(), SpellFx.WARD, STEEL, 1.6, 30, 0, Vfx.Theme.PHYSICAL); }
        return true;
    }
    private static void meteor(ServerPlayer p, Vec3 at, double r, double damage) {
        fx(p, at, SpellFx.METEOR, 0xfff0a8, r * 1.4, 30, 0, Vfx.Theme.FIRE);
        Laws.later(p, 14, () -> {
            fx(p, at, SpellFx.FLASH, 0xffffff, r, 8, 0, Vfx.Theme.FIRE); fx(p, at, SpellFx.PILLAR, 0xffe9a0, r * .5, 16, 20, Vfx.Theme.FIRE); fx(p, at, SpellFx.FRACTURE, LAVA, r * 1.3, 26, 0, Vfx.Theme.FIRE);
            sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), 1.6f, .7f); shake(p, at, 32, 1.4, 12);
            burst(p, at, r, damage, Element.FIRE, e -> { e.igniteForSeconds(4); away(e, at, .7, .5); });
        });
    }
    private static boolean wish(ServerPlayer p, double power) {
        repeat(p, 1, 9, 12, () -> meteor(p, somewhere(p, 20), 4, 11 * power));
        return work(p, Cataclysm.star(p), "Make a wish. One of these stars is real: mine it for Stardust.");
    }

    // ---- Tree of Life: spring ----

    private static boolean snack(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 10)) {
            e.heal((float) (7 * power)); fx(p, e.position(), SpellFx.MEND, LEAF, 1.6, 26, 0, Vfx.Theme.HEALING);
            if (e instanceof ServerPlayer o) o.getFoodData().eat(5, .8f);
        }
        return true;
    }
    private static boolean thumb(ServerPlayer p, double power) {
        int n = p.mayBuild() ? Cataclysm.grow(p, 9, (int) Math.round(24 * power)) : 0;
        if (n == 0) return Uniques.refuse(p, "Nothing here that can still grow");
        fx(p, p.position(), SpellFx.FIELD, LEAF, 9, 40, 0, Vfx.Theme.HEALING); Uniques.say(p, n + (n == 1 ? " plant grows" : " plants grow")); return true;
    }
    private static boolean springHere(ServerPlayer p, double power) {
        String no = Cataclysm.local(p, "a borrowed spring", .15f, .6f, 48, 10);
        if (no != null) return Uniques.refuse(p, no);
        fx(p, p.position(), SpellFx.RING, LEAF, 24, 30, 0, Vfx.Theme.HEALING); Cataclysm.bloom(p);
        Laws.tell(p.level(), p.position(), 48, "It is spring here for ten minutes. The soil drinks and everything grows."); return true;
    }
    private static boolean roots(ServerPlayer p, double power) {
        var all = Laws.foes(p, 12);
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here for the roots to hold");
        double taken = 0;
        for (var e : all) {
            float was = e.getHealth(); blow(p, e, 7 * power, Element.EARTH); taken += Math.max(0, was - e.getHealth());
            fx(p, e.position(), SpellFx.BIND, LEAF, 1.8, 50, 0, Vfx.Theme.HEALING);
            if (Uniques.boss(e)) slow(e, Uniques.ticks(4, power), 1); else Laws.hold(e, Uniques.ticks(3, power));
        }
        var mine = Laws.company(p, 12).stream().filter(e -> !all.contains(e)).toList();   // nobody who just paid for it
        for (var e : mine) e.heal((float) Math.min(p.getMaxHealth() * .3, taken * .5 / mine.size()));
        return true;
    }
    private static boolean springBreak(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 20)) {
            e.heal((float) (e.getMaxHealth() * Math.min(1, .6 * power)));
            for (var x : List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS, MobEffects.SLOWNESS, MobEffects.HUNGER)) e.removeEffect(x);
            fx(p, e.position(), SpellFx.MEND, LEAF, 2, 40, 0, Vfx.Theme.HEALING);
        }
        fx(p, p.position(), SpellFx.PILLAR, LEAF, 3, 50, 40, Vfx.Theme.HEALING); fx(p, p.position(), SpellFx.RING, LEAF, 20, 40, 0, Vfx.Theme.HEALING);
        if (p.mayBuild()) { Cataclysm.grow(p, 14, 64); for (int i = 0; i < 3; i++) Cataclysm.bloom(p); }
        return work(p, Cataclysm.season(p, Seasons.Season.SPRING), "Spring break. The world turns green.");
    }
}
