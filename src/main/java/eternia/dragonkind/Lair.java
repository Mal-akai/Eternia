package eternia.dragonkind;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Lair actions, after D&D: while a Prime or older dragon fights in its own den, the den acts once per round
 * (6 seconds), never the same way twice in a row. Every action is announced and can be dodged; what it asks for is in
 * its hint. The moves are Eternia's own. Nothing here changes blocks. PROVISIONAL BALANCE: all numbers.
 */
final class Lair {
    private Lair() {}

    static final int ROUND = 120, RADIUS = 32, HEIGHT = 14;
    /** One blow is this share of the dragon's attack, but never more than HURT of the victim's full health before bonuses. */
    static final float SHARE = .12f, HURT = .35f;

    /** ERUPT: one blow on marked ground. CLOUD: marked ground stays dangerous for a while. HALL: everyone in the lair who doesn't do what the hint says. MEND: heals the dragon unless it is hit first. */
    enum Shape { ERUPT, CLOUD, HALL, MEND }

    interface Dodge { boolean safe(InfernoDragon d, LivingEntity v, Vec3 stood); }
    interface Extra { void on(InfernoDragon d, LivingEntity v, Vec3 center); }

    enum Move {
        SLAG_BURST("fire", Shape.ERUPT, 3, "Slag Burst", "the floor is melting under you, move!", null, (d, v, c) -> push(v, 0, .8, 0)),
        SMOKE_BREAK("fire", Shape.CLOUD, 5, "Smoke Break", "get out of the smoke!", null, (d, v, c) -> give(d, v, MobEffects.BLINDNESS, 40, 0)),
        ICICLE_DROP("frost", Shape.ERUPT, 3, "Icicle Drop", "the ceiling is coming down, move!", null, null),
        COLD_SNAP("frost", Shape.HALL, 0, "Cold Snap", "keep moving or freeze!", (d, v, s) -> v.position().distanceToSqr(s) > 9, (d, v, c) -> v.setTicksFrozen(Math.max(v.getTicksFrozen(), 300))),
        RISE_AND_SHINE("radiance", Shape.HALL, 0, "Rise and Shine", "look away from the dragon!", (d, v, s) -> !facing(d, v), (d, v, c) -> give(d, v, MobEffects.BLINDNESS, 80, 0)),
        TAKE_FIVE("radiance", Shape.MEND, 0, "Take Five", "it is healing, hit it to stop it!", null, null),
        GRAVE_GRAB("decay", Shape.CLOUD, 4, "Grave Grab", "hands reach up from the floor, get away!", null, (d, v, c) -> give(d, v, MobEffects.SLOWNESS, 30, 4)),
        LIGHTS_OFF("decay", Shape.HALL, 0, "Last One Out", "the dark is hungry, stand by a light!", (d, v, s) -> v.level().getBrightness(LightLayer.BLOCK, v.blockPosition()) >= 8, (d, v, c) -> give(d, v, MobEffects.DARKNESS, 120, 0)),
        GOING_UP("gust", Shape.ERUPT, 4, "Going Up", "an updraft gathers under you, move!", null, (d, v, c) -> push(v, 0, 1.3, 0)),
        CROSSWIND("gust", Shape.HALL, 0, "Crosswind", "crouch and hold on!", (d, v, s) -> v.isShiftKeyDown(), (d, v, c) -> { Vec3 out = flat(v.position().subtract(d.position())); push(v, out.x * 1.6, .35, out.z * 1.6); }),
        CAVE_IN("quake", Shape.ERUPT, 4, "Cave-In", "rocks overhead, move!", null, null),
        ROOT_CANAL("quake", Shape.CLOUD, 4, "Root Canal", "roots are coiling, get off them!", null, (d, v, c) -> give(d, v, MobEffects.SLOWNESS, 40, 5)),
        GROUND_FAULT("lightning", Shape.HALL, 0, "Ground Fault", "the floor is live, jump!", (d, v, s) -> !v.onGround(), null),
        STRIKE_ZONE("lightning", Shape.ERUPT, 3, "Strike Zone", "your hair stands up, move!", null, null),
        RIPTIDE("water", Shape.HALL, 0, "Riptide", "crouch or be dragged in!", (d, v, s) -> v.isShiftKeyDown(), (d, v, c) -> { Vec3 in = flat(d.position().subtract(v.position())); push(v, in.x * 1.5, .2, in.z * 1.5); }),
        HIGH_TIDE("water", Shape.CLOUD, 5, "High Tide", "the water is rising, get out or drown!", null, (d, v, c) -> v.setAirSupply(Math.max(0, v.getAirSupply() - 80))),
        AFTERSHOCK("thunder", Shape.HALL, 0, "Aftershock", "the floor is about to kick, jump!", (d, v, s) -> !v.onGround(), (d, v, c) -> push(v, 0, .7, 0)),
        BOOM_BOX("thunder", Shape.HALL, 0, "Boom Box", "get away from the dragon!", (d, v, s) -> d.distanceTo(v) > 12, (d, v, c) -> give(d, v, MobEffects.NAUSEA, 120, 0)),
        ACID_RAIN("acid", Shape.CLOUD, 5, "Acid Rain", "it eats armour, get out from under it!", null, (d, v, c) -> wear(v)),
        SOUR_GROUND("acid", Shape.ERUPT, 3, "Sour Ground", "the ground is fizzing, move!", null, (d, v, c) -> wear(v)),
        WRONG_WAY("psychic", Shape.ERUPT, 4, "Wrong Way", "the air is bending, move!", null, (d, v, c) -> spin(v)),
        BAD_DREAM("psychic", Shape.HALL, 0, "Bad Dream", "don't look at it!", (d, v, s) -> !facing(d, v), (d, v, c) -> give(d, v, MobEffects.DARKNESS, 100, 0)),
        SNAKE_PIT("poison", Shape.CLOUD, 4, "Snake Pit", "something is moving down there, get out!", null, null),
        SPORE_LOSER("poison", Shape.ERUPT, 4, "Spore Loser", "a pod is swelling under you, move!", null, (d, v, c) -> give(d, v, MobEffects.HUNGER, 200, 2));

        final String power, title, hint;
        final Shape shape;
        final int radius;
        final Dodge dodge;
        final Extra extra;
        Move(String power, Shape shape, int radius, String title, String hint, Dodge dodge, Extra extra) {
            this.power = power; this.shape = shape; this.radius = radius; this.title = title; this.hint = hint; this.dodge = dodge; this.extra = extra;
        }
        /** Ticks between the announcement and the blow. */
        int warning() { return shape == Shape.MEND ? 60 : 40; }
        int length() { return warning() + (shape == Shape.CLOUD ? 100 : 0); }
        static List<Move> of(String power) { return Arrays.stream(values()).filter(m -> m.power.equals(power)).toList(); }
    }

    private static boolean facing(InfernoDragon d, LivingEntity v) { return v.getLookAngle().dot(d.getEyePosition().subtract(v.getEyePosition()).normalize()) > .3; }
    private static Vec3 flat(Vec3 v) { v = v.multiply(1, 0, 1); return v.lengthSqr() < .01 ? new Vec3(1, 0, 0) : v.normalize(); }
    private static void push(LivingEntity v, double x, double y, double z) { v.push(x, y, z); v.needsSync = true; }
    private static void give(InfernoDragon d, LivingEntity v, net.minecraft.core.Holder<MobEffect> effect, int ticks, int level) { v.addEffect(new MobEffectInstance(effect, ticks, level), d); }
    private static void wear(LivingEntity v) {
        for (var slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) v.getItemBySlot(slot).hurtAndBreak(4, v, slot);
    }
    private static void spin(LivingEntity v) {
        if (v instanceof ServerPlayer p) p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180, p.getXRot());
        else v.setYRot(v.getYRot() + 180);
    }

    // ---- who and when ----

    /** Whether a dragon is grown and at its finished den. */
    static boolean home(InfernoDragon d) {
        return d.age >= 2 && d.isAlive() && d.life.den != null && !DeepDen.digging(d.life) && within(d, d.position());
    }
    private static boolean within(InfernoDragon d, Vec3 p) {
        BlockPos den = d.life.den;
        double x = p.x - den.getX() - .5, z = p.z - den.getZ() - .5;
        return x * x + z * z <= RADIUS * RADIUS && Math.abs(p.y - den.getY()) <= HEIGHT;
    }
    /** Players in the lair, and creatures fighting its owner there. Never its family. */
    static List<LivingEntity> intruders(ServerLevel w, InfernoDragon d) {
        return w.getEntitiesOfClass(LivingEntity.class, new AABB(d.life.den).inflate(RADIUS, HEIGHT, RADIUS), v -> d.eligible(v) && within(d, v.position())
            && (v instanceof Player || v == d.getTarget() || v instanceof Mob m && m.getTarget() == d));
    }

    private static final class Turn { long next; Move last; }
    private static final Map<InfernoDragon, Turn> TURNS = new WeakHashMap<>();
    private static final Map<ServerLevel, List<Cast>> CASTS = new WeakHashMap<>();

    static void register() { NeoForge.EVENT_BUS.addListener(Lair::tick); }

    private static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel w)) return;
        var casts = CASTS.get(w);
        if (casts != null) casts.removeIf(c -> !c.tick());
        if (w.getGameTime() % 20 != 0 || !Ecology.cfg.lairActions) return;
        for (InfernoDragon d : w.getEntities(Dragonkind.INFERNO.get(), Lair::home)) {
            // Only while it fights in there: a peaceful dragon's den is safe to walk through.
            if (d.isNoAi() || d.getTarget() == null || !d.eligible(d.getTarget()) || !within(d, d.getTarget().position())) continue;
            Turn t = TURNS.computeIfAbsent(d, k -> new Turn());
            if (t.next == 0) t.next = w.getGameTime() + 40;
            if (w.getGameTime() < t.next) continue;
            t.next = w.getGameTime() + ROUND;
            start(w, d, pick(d, t));
        }
    }
    private static Move pick(InfernoDragon d, Turn t) {
        var moves = new ArrayList<>(Move.of(d.profile.power()));
        if (moves.size() > 1) moves.remove(t.last);
        return t.last = moves.get(d.getRandom().nextInt(moves.size()));
    }
    static Cast start(ServerLevel w, InfernoDragon d, Move move) {
        var cast = new Cast(w, d, move);
        CASTS.computeIfAbsent(w, k -> new ArrayList<>()).add(cast);
        return cast;
    }
    /** /dragonkind lair: the next action now, wherever the dragon has its den. */
    static String command(InfernoDragon d) {
        if (d.life.den == null) return "This dragon has no den yet";
        if (!home(d)) return "It must be Prime or older, at a finished den";
        var cast = start((ServerLevel) d.level(), d, pick(d, TURNS.computeIfAbsent(d, k -> new Turn())));
        return cast.move.title + " (" + cast.stood.size() + " in the lair)";
    }

    // ---- one action ----

    static final class Cast {
        final ServerLevel w; final InfernoDragon d; final Move move;
        /** Where each intruder stood when it began, and the ground marked under them. */
        final Map<UUID, Vec3> stood = new HashMap<>();
        final List<Vec3> marks = new ArrayList<>();
        final Set<UUID> hit = new HashSet<>();
        final float health;
        int time;
        boolean broken;

        Cast(ServerLevel w, InfernoDragon d, Move move) {
            this.w = w; this.d = d; this.move = move; health = d.getHealth();
            for (LivingEntity v : intruders(w, d)) {
                stood.put(v.getUUID(), v.position());
                if (move.radius > 0 && marks.size() < 8) marks.add(ground(v));
                hint(v);
            }
            w.playSound(null, d.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 2.5f, 1.2f);
        }
        private void hint(LivingEntity v) {
            if (v instanceof ServerPlayer p) p.sendSystemMessage(WingPresentation.tint(Component.literal(move.title + ": " + move.hint), d.art()), true);
        }
        private Vec3 ground(LivingEntity v) {
            Vec3 from = v.position().add(0, .1, 0);
            return w.clip(new net.minecraft.world.level.ClipContext(from, from.add(0, -12, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, v)).getLocation();
        }

        /** Runs one tick. False when it is over. */
        boolean tick() {
            if (!d.isAlive() || d.isRemoved() || d.life.den == null) return false;
            time++;
            int warning = move.warning();
            if (time < warning) {
                if (move.shape == Shape.MEND && d.getHealth() < health - .01f) { broken = true; w.playSound(null, d.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2f, .8f); return false; }
                if (time % 4 == 1) warn();
                // Said again, because other notices use the same line.
                if (time % 10 == 0) for (UUID id : stood.keySet()) if (w.getEntity(id) instanceof LivingEntity v) hint(v);
                return true;
            }
            if (time == warning) land();
            if (move.shape == Shape.CLOUD) {
                if (time % 4 == 0) for (Vec3 m : marks) w.sendParticles(d.effect(), m.x, m.y + .8, m.z, 14, move.radius * .45, .6, move.radius * .45, .02);
                if (time > warning && (time - warning) % 20 == 0) area(.3f);
            }
            return time < move.length();
        }
        private void warn() {
            for (Vec3 m : marks) for (int i = 0; i < 20; i++) {
                double a = i * Math.PI / 10;
                w.sendParticles(d.effect(), m.x + move.radius * Math.cos(a), m.y + .15, m.z + move.radius * Math.sin(a), 1, .04, .04, .04, 0);
            }
            if (marks.isEmpty()) {
                // Nothing to mark on the ground, so the dragon itself gathers the light.
                double r = 1 + (move.warning() - time) * .12 + d.getBbWidth() * .5;
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    w.sendParticles(d.effect(), d.getX() + r * Math.cos(a), d.getY() + d.getBbHeight() * .5, d.getZ() + r * Math.sin(a), 1, .05, .1, .05, 0);
                }
            }
        }
        private void land() {
            var art = Signature.of(move.power);
            for (Vec3 m : marks) {
                Impact.send(w, m, move.radius, art);
                if (move == Move.STRIKE_ZONE) bolt(m);
                if (move == Move.CAVE_IN || move == Move.ICICLE_DROP) {
                    var block = (move == Move.CAVE_IN ? net.minecraft.world.level.block.Blocks.TUFF : net.minecraft.world.level.block.Blocks.PACKED_ICE).defaultBlockState();
                    w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, block), m.x, m.y + 2, m.z, 90, move.radius * .4, 1.6, move.radius * .4, .1);
                }
            }
            switch (move.shape) {
                case ERUPT -> area(1);
                case CLOUD -> area(.3f);
                case HALL -> {
                    Impact.send(w, d.position(), 6, art);
                    for (LivingEntity v : intruders(w, d)) if (!move.dodge.safe(d, v, stood.getOrDefault(v.getUUID(), v.position()))) blow(v, .8f, d.position());
                }
                case MEND -> {
                    Impact.send(w, d.position(), 6, art);
                    d.heal(d.getMaxHealth() * .03f);
                    for (var bad : List.copyOf(d.getActiveEffects())) if (bad.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) d.removeEffect(bad.getEffect());
                }
            }
        }
        private void area(float strength) {
            for (LivingEntity v : intruders(w, d)) for (Vec3 m : marks) {
                double x = v.getX() - m.x, z = v.getZ() - m.z, r = move.radius + v.getBbWidth() * .5;
                if (x * x + z * z > r * r || v.getY() - m.y > 4 || m.y - v.getY() > 2) continue;
                blow(v, strength, m);
                break;
            }
        }
        private void blow(LivingEntity v, float strength, Vec3 center) {
            hit.add(v.getUUID());
            double attack = Math.max(1, d.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
            d.strike(v, (float) (strength * Math.min(SHARE, HURT * v.getMaxHealth() / attack)), true, 0);
            if (move.extra != null && v.isAlive()) move.extra.on(d, v, center);
        }
        private void bolt(Vec3 at) {
            var bolt = EntityTypes.LIGHTNING_BOLT.create(w, EntitySpawnReason.EVENT);
            if (bolt == null) return;
            bolt.setVisualOnly(true); bolt.snapTo(at); w.addFreshEntity(bolt);
        }
    }
}
