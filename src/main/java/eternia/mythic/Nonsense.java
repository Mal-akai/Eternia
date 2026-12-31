package eternia.mythic;

import static eternia.mythic.Mythic.*;

import eternia.power.Status;
import eternia.progress.Abilities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Na'Var's BULLSHIT, Authority of Reality. Imagined things vanish with their creator; what they did stays done. */
final class Nonsense {
    private Nonsense() {}
    static final String ID = "mythic_bullshit";

    static final Power POWER = new Power(ID, "BULLSHIT", "Reality", "Reality Rejection", "Reality Charge", "Double Down", 0xff7ab8,
        "Reality is merely a suggestion, and you have no qualifications to be making any.", List.of(
        new Skill("mythic_bullshit_calling_bullshit", "Calling Bullshit", "Ready for 10 seconds: reject the next attack that would hit you and force a reroll. The second result stands. Always on: invisible creatures nearby can't fool you.",
            Kind.READY, 1, 1, 1, 20, (p, r) -> true),
        new Skill("mythic_bullshit_trust_me_bro", "Trust Me Bro", "Tell a small lie about an object and it is true for a minute. Doors: \"it's unlocked\" (iron too). Floors: \"it's slippery\". A creature's weapon: \"it weighs a ton\" (Charisma save). Otherwise, what you hold: \"it's light as a feather\".",
            Kind.CAST, 1, 1, 1, 40, Nonsense::trustMe),
        new Skill("mythic_bullshit_plot_armour", "Plot Armour", "Ready for 10 seconds: the next damage you take is greatly reduced, for an incredibly unlikely reason.",
            Kind.READY, 2, 2, 1, 20, (p, r) -> true),
        new Skill("mythic_bullshit_actually", "Actually...", "Correct one physical fact about a creature for up to a minute: backwards knees, paper skin, wet-noodle arms, chicken noises or two left hands. Charisma save, repeated every 3 seconds. One creature at a time.",
            Kind.CAST, 2, 3, 3, 60, Nonsense::actually),
        new Skill("mythic_bullshit_manifestation", "Manifestation", "Make something you imagine real for a while. At a creature: a grand piano, from above. While falling: somewhere to land. Otherwise: a wall in front of you.",
            Kind.CAST, 2, 2, 4, 60, Nonsense::manifest)), Malfunctions.REALITY);

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 10 == 0) fade(e.getServer()); });
        NeoForge.EVENT_BUS.addListener((BreakBlockEvent e) -> { if (e.getLevel() instanceof ServerLevel l && imagined(l, e.getPos())) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) unmake(p); });
        NeoForge.EVENT_BUS.addListener(Nonsense::death);
    }

    static void pop(ServerPlayer p, Vec3 at) {
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.WITCH, at.x, at.y, at.z, 25, .4, .6, .4, .1);
        sound(p, SoundEvents.ILLUSIONER_CAST_SPELL, .7f, 1.4f);
    }

    // ---- reactions ---------------------------------------------------------------------------------------------

    static boolean reject(LivingIncomingDamageEvent e, ServerPlayer p, LivingEntity attacker) {
        if (!ready(p, "mythic_bullshit_calling_bullshit")) return false;
        int roll = d(20);
        boolean hit = Combat.hits(roll, e.getAmount(), p);
        react(p, "mythic_bullshit_calling_bullshit");
        say(p, "\"Bullshit.\" " + name(attacker) + " rerolls: " + roll + (hit ? ". It still hits." : ". It misses!"));
        pop(p, p.position().add(0, 1, 0));
        if (!hit) e.setCanceled(true);
        return !hit;
    }

    static final String[] EXCUSES = {
        "A conveniently placed frying pan takes the hit.", "Your wallet turns out to be unexpectedly thick.", "A passing bird intercepts it.",
        "Your attacker slips at the last moment.", "It was cake the whole time.", "You were standing slightly to the left.",
        "It hits the book in your breast pocket. You don't own a book. Or a breast pocket.", "The sound effect played, so everyone agrees it happened."};

    static void plotArmour(LivingIncomingDamageEvent e, ServerPlayer p) {
        if (!ready(p, "mythic_bullshit_plot_armour")) return;
        react(p, "mythic_bullshit_plot_armour");
        float left = Math.max(0, e.getAmount() - d(10) - 3 - 2 * rank(p));
        say(p, EXCUSES[d(EXCUSES.length) - 1]);
        sound(p, SoundEvents.ANVIL_LAND, .5f, 1.8f);
        if (left <= 0) e.setCanceled(true); else e.setAmount(left);
    }

    // ---- Trust Me Bro ------------------------------------------------------------------------------------------

    private record Slick(ServerLevel level, Vec3 at, long until) {}
    private static final Map<UUID, Slick> SLICK = new HashMap<>();

    private static boolean trustMe(ServerPlayer p, int rank) {
        double range = 9;
        var l = (ServerLevel) p.level();
        var t = Abilities.target(p, range);
        if (t != null && !t.getMainHandItem().isEmpty()) {
            pop(p, t.getBoundingBox().getCenter());
            String thing = t.getMainHandItem().getHoverName().getString();
            if (saves(p, t, "Charisma")) return true;
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 1), p);
            t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 1200, 0), p);
            say(p, "\"That " + thing + " weighs a ton.\" It does now.");
            return true;
        }
        Vec3 eye = p.getEyePosition();
        var hit = l.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos at = hit.getBlockPos();
            var s = l.getBlockState(at);
            if (openable(s) && !s.getValue(BlockStateProperties.OPEN) && l.mayInteract(p, at)) {
                swing(p, l, at, true);
                later(p, 1200, q -> { if (eternia.world.Loaded.at(l, at)) swing(q, l, at, false); });
                say(p, "\"That door is unlocked.\" It was. It definitely was.");
                pop(p, hit.getLocation());
                return true;
            }
            if (hit.getDirection() == Direction.UP) {
                SLICK.put(p.getUUID(), new Slick(l, hit.getLocation(), now(p) + 1200));
                say(p, "\"That floor is slippery.\"");
                pop(p, hit.getLocation());
                return true;
            }
        }
        if (p.getMainHandItem().isEmpty()) return false;
        p.addEffect(new MobEffectInstance(MobEffects.HASTE, 1200, 1));
        say(p, "\"This " + p.getMainHandItem().getHoverName().getString() + " is as light as a feather.\"");
        pop(p, eye);
        return true;
    }

    private static boolean openable(BlockState s) { return s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS) || s.is(BlockTags.FENCE_GATES); }
    private static void swing(ServerPlayer p, ServerLevel l, BlockPos at, boolean open) {
        var s = l.getBlockState(at);
        if (!openable(s) || s.getValue(BlockStateProperties.OPEN) == open) return;
        if (s.getBlock() instanceof DoorBlock door) door.setOpen(p, l, s, at, open);
        else { l.setBlock(at, s.setValue(BlockStateProperties.OPEN, open), 10); l.playSound(null, at, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1f, 1f); }
    }

    private static void slide(ServerPlayer p) {
        var s = SLICK.get(p.getUUID());
        if (s == null) return;
        if (s.until <= now(p)) { SLICK.remove(p.getUUID()); return; }
        s.level.sendParticles(ParticleTypes.SPLASH, s.at.x, s.at.y + .1, s.at.z, 6, 1.2, 0, 1.2, 0);
        for (var e : s.level.getEntitiesOfClass(LivingEntity.class, new AABB(s.at, s.at).inflate(2.5, 1, 2.5), e -> e != p && e.isAlive() && e.onGround() && !p.isAlliedTo(e))) {
            if (e instanceof ServerPlayer other && !p.canHarmPlayer(other)) continue;
            Vec3 v = e.getDeltaMovement().multiply(1, 0, 1);
            if (v.lengthSqr() < 1e-4) continue;
            v = v.normalize().scale(.55);
            e.setDeltaMovement(v.x, .05, v.z);
            if (e instanceof ServerPlayer other) Abilities.launch(other); else e.needsSync = true;
            if (d(4) == 1) e.addEffect(new MobEffectInstance(Status.PARALYSIS, 20, 0, false, false), p);
        }
    }

    // ---- Actually... -------------------------------------------------------------------------------------------

    static final String[] FACTS = {"your knees are backwards.", "your skin is made of paper.", "you have the muscles of a wet noodle.", "you speak exclusively in chicken noises.", "you have two left hands."};
    private static final Identifier PAPER = Identifier.fromNamespaceAndPath("eternia", "mythic_paper_skin");
    record Fact(LivingEntity target, int which, long until) {}
    private static final Map<UUID, Fact> FACT = new HashMap<>();

    private static boolean actually(ServerPlayer p, int rank) {
        var t = Abilities.target(p, 9 + rank);
        if (t == null) return false;
        pop(p, t.getBoundingBox().getCenter());
        if (saves(p, t, "Charisma")) return true;
        correct(p, t, d(FACTS.length) - 1);
        return true;
    }

    /** Only one creature can be corrected at a time (concentration). */
    static void correct(ServerPlayer p, LivingEntity t, int which) {
        settleFact(p);
        FACT.put(p.getUUID(), new Fact(t, which, now(p) + 1200));
        if (which == 1) { var a = t.getAttribute(Attributes.ARMOR); if (a != null) a.addOrUpdateTransientModifier(new AttributeModifier(PAPER, -6, AttributeModifier.Operation.ADD_VALUE)); }
        apply(p, t, which);
        say(p, "\"Actually, " + FACTS[which] + "\"");
    }

    private static void apply(ServerPlayer p, LivingEntity t, int which) {
        switch (which) {
            case 0 -> t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2), p);
            case 2 -> t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1), p);
            case 3 -> {
                t.level().playSound(null, t.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.HOSTILE, 1f, .8f);
                if (t instanceof Mob m) m.setTarget(null);
                if (t instanceof ServerPlayer other) flag(other, "clucking", 80);
            }
            default -> { }
        }
    }

    private static void settleFact(ServerPlayer p) {
        var f = FACT.remove(p.getUUID());
        if (f != null && f.which == 1) { var a = f.target.getAttribute(Attributes.ARMOR); if (a != null) a.removeModifier(PAPER); }
    }

    /** Two left hands: every attack of the corrected creature has disadvantage. */
    static boolean misses(LivingEntity attacker) {
        for (var f : FACT.values()) if (f.target == attacker && f.which == 4) return Math.min(d(20), d(20)) < 8;
        return false;
    }

    // ---- Manifestation -----------------------------------------------------------------------------------------

    private record Dream(ServerLevel level, BlockPos at, UUID owner, long until) {}
    private static final List<Dream> DREAMS = new ArrayList<>();
    static BlockState dream() { return Blocks.STAINED_GLASS.pick(DyeColor.PINK).defaultBlockState(); }
    static boolean imagined(ServerLevel l, BlockPos at) { return DREAMS.stream().anyMatch(x -> x.level == l && x.at.equals(at)); }
    static int dreams() { return DREAMS.size(); }

    private static boolean manifest(ServerPlayer p, int rank) {
        var l = (ServerLevel) p.level();
        if (!p.onGround() && p.fallDistance > 2) {
            BlockPos under = p.blockPosition().below(2);
            int made = 0;
            for (BlockPos q : BlockPos.betweenClosed(under.offset(-1, 0, -1), under.offset(1, 0, 1))) if (imagine(p, l, q, 200)) made++;
            if (made == 0) return false;
            p.resetFallDistance();
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));
            say(p, "There was always something here to land on.");
            return true;
        }
        var t = Abilities.target(p, 12);
        if (t != null) {
            say(p, "You imagine a grand piano. Above " + name(t) + ".");
            for (int i = 0; i < 6; i++) { double up = 6 - i; later(p, i * 2 + 1, q -> l.sendParticles(ParticleTypes.LARGE_SMOKE, t.getX(), t.getY() + t.getBbHeight() + up, t.getZ(), 12, .5, .1, .4, 0)); }
            later(p, 14, q -> {
                if (!t.isAlive() || t.level() != l) return;
                float damage = 6 + 2 * rank + d(6);
                boolean dodged = saves(q, t, "Dexterity");
                t.hurtServer(l, q.damageSources().indirectMagic(q, q), dodged ? damage / 2 : damage);
                if (!dodged) t.addEffect(new MobEffectInstance(Status.PARALYSIS, 30, 0, false, false), q);
                l.sendParticles(ParticleTypes.NOTE, t.getX(), t.getY() + 1, t.getZ(), 20, .8, .8, .8, 1);
                l.playSound(null, t.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1f, .6f);
                for (float f : new float[]{.5f, .7f, 1.1f}) l.playSound(null, t.blockPosition(), SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 1f, f);
            });
            return true;
        }
        Direction facing = p.getDirection(), side = facing.getClockWise();
        BlockPos base = p.blockPosition().relative(facing, 3);
        int made = 0;
        for (int across = -2; across <= 2; across++) for (int up = 0; up < 3; up++) if (imagine(p, l, base.relative(side, across).above(up), 400)) made++;
        if (made == 0) return false;
        say(p, "There was always a wall here.");
        pop(p, net.minecraft.world.phys.Vec3.atCenterOf(base));
        return true;
    }

    private static boolean imagine(ServerPlayer p, ServerLevel l, BlockPos at, int ticks) {
        at = at.immutable();
        if (!eternia.world.Loaded.at(l, at) || !l.getBlockState(at).isAir() || !l.mayInteract(p, at) || !l.getEntitiesOfClass(LivingEntity.class, new AABB(at)).isEmpty()) return false;
        l.setBlock(at, dream(), Block.UPDATE_ALL);
        DREAMS.add(new Dream(l, at, p.getUUID(), now(p) + ticks));
        return true;
    }

    private static void wake(Dream x) {
        if (!x.level.getBlockState(x.at).is(dream().getBlock())) return;
        x.level.setBlock(x.at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        x.level.sendParticles(ParticleTypes.POOF, x.at.getX() + .5, x.at.getY() + .5, x.at.getZ() + .5, 3, .2, .2, .2, 0);
    }
    private static void fade(MinecraftServer s) {
        long now = s.overworld().getGameTime();
        DREAMS.removeIf(x -> { if (x.until > now) return false; wake(x); return true; });
    }
    /** Imagined things depend on their creator. */
    static void unmake(ServerPlayer p) {
        DREAMS.removeIf(x -> { if (!x.owner.equals(p.getUUID())) return false; wake(x); return true; });
        SLICK.remove(p.getUUID());
        settleFact(p);
    }
    static void clearAll(MinecraftServer s) { DREAMS.forEach(Nonsense::wake); DREAMS.clear(); SLICK.clear(); FACT.clear(); }

    // ---- passives ----------------------------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        if (p.tickCount % 4 == 0) slide(p);
        // Seeing through illusions: the invisible glow.
        if (p.tickCount % 20 == 0) for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9), x -> x != p && x.isInvisible() && !x.isSpectator()))
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        var f = FACT.get(p.getUUID());
        if (f == null) return;
        if (!f.target.isAlive() || f.target.isRemoved() || f.until <= now(p) || f.target.level() != p.level()) settleFact(p);
        else if ((f.until - now(p)) % 60 == 0) { if (saves(p, f.target, "Charisma")) settleFact(p); else apply(p, f.target, f.which); }
    }

    /** Audience Participation: now and then you hear them. Nobody else does. */
    private static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !p.level().isClientSide()) {
            unmake(p);
            if (held(p) == POWER) p.sendSystemMessage(net.minecraft.network.chat.Component.literal("You hear distant booing.").withColor(POWER.color()));
        } else if (e.getSource().getEntity() instanceof ServerPlayer p && held(p) == POWER && d(6) == 1) {
            say(p, e.getEntity().getMaxHealth() >= 40 ? "Somewhere, an audience applauds." : "Somewhere, an audience chuckles.");
        }
    }
}
