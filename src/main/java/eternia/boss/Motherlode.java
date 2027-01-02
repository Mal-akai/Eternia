package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A mole that wears the seam it dug through. What no other beast does: it can be mined. Three seams of ore lie over its
 * back; they soak up most of every blow, each gives it an attack, and only a pickaxe takes them off quickly. Which one
 * goes first depends on where you stand, so you choose what it loses. PROVISIONAL BALANCE.
 */
public final class Motherlode extends Boss {
    static final Move SWIPE = new Move("swipe", 24), STOMP = new Move("stomp", 34), SNEEZE = new Move("sneeze", 44), SHARDS = new Move("shards", 40), RUSH = new Move("rush", 46), DIVE = new Move("dive", 24), UNDER = new Move("under", 60), RISE = new Move("rise", 30);
    private static final List<Move> MOVES = List.of(SWIPE, STOMP, SNEEZE, SHARDS, RUSH, DIVE, UNDER, RISE);
    enum Seam {
        COAL(Items.COAL, 4, Blocks.COAL_ORE), RED(Items.REDSTONE, 6, Blocks.REDSTONE_ORE), GEM(Items.DIAMOND, 1, Blocks.DIAMOND_ORE);
        final Item gives; final int many; final Block rock;
        Seam(Item gives, int many, Block rock) { this.gives = gives; this.many = many; this.rock = rock; }
        int bit() { return 1 << ordinal(); }
    }
    /** Strokes of a pickaxe that take a seam off, what each seam keeps off it, and how strong another blow must be to count as a stroke. */
    static final int STROKES = 4; static final double KEEPS = .18; /** How much of its full health a blow without a pickaxe needs to do to chip ore. */ static final double HARD = .044;
    private final int[] left = {STROKES, STROKES, STROKES};
    private final Set<UUID> run = new HashSet<>();
    private Vec3 heading = Vec3.ZERO; private int chipped, sinceDive;

    public Motherlode(EntityType<? extends Boss> type, Level level) { super(type, level); if (!level.isClientSide()) state(7); }
    @Override protected List<Move> moves() { return MOVES; }
    boolean wears(Seam s) { return (state() & s.bit()) != 0; }
    private int worn() { return Integer.bitCount(state() & 7); }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("wear_" + (state() & 7), ticks); }
    @Override protected double pace() { return .17; }
    @Override protected double near() { return 3; }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == UNDER) return 0;
        boolean pick = source.getDirectEntity() instanceof LivingEntity by && by.getMainHandItem().is(ItemTags.PICKAXES);
        if (worn() > 0 && (pick || amount >= HARD * getMaxHealth()) && source.getEntity() != null && !source.is(DamageTypeTags.IS_FIRE) && tickCount - chipped >= 10) {
            chipped = tickCount; Seam s = facing(source.getEntity().position()); chip(w, s);
        }
        return stunned() ? amount : (float) (amount * (1 - KEEPS * worn()));       // on its side it shows a soft belly
    }
    /** The seam on the side somebody stands: coal in front, redstone beside it, diamond behind. If that is gone, the next one. */
    Seam facing(Vec3 from) {
        double d = from.subtract(position()).multiply(1, 0, 1).normalize().dot(look()); Seam s = d > .5 ? Seam.COAL : d < -.5 ? Seam.GEM : Seam.RED;
        if (!wears(s)) for (Seam o : Seam.values()) if (wears(o)) { s = o; break; }
        return s;
    }
    private void chip(ServerLevel w, Seam s) {
        if (!wears(s)) return;
        Vec3 at = position().add(look().scale(.9 - .9 * s.ordinal())).add(0, 2.2, 0); w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s.rock.defaultBlockState()), at.x, at.y, at.z, 24, .5, .3, .5, .1);
        w.playSound(null, blockPosition(), SoundEvents.DEEPSLATE_BREAK, getSoundSource(), 1.6f, .8f + .1f * left[s.ordinal()]);
        if (--left[s.ordinal()] > 0) return;
        state(state() & ~s.bit()); stun(60);
        w.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, getSoundSource(), 2, .6f); w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s.rock.defaultBlockState()), at.x, at.y, at.z, 120, 1, .5, 1, .2);
        for (int i = 0; i < 2; i++) spawnAtLocation(w, new ItemStack(s.gives, s.many));
    }
    private void bar() { int n = worn(), all = 0; for (Seam s : Seam.values()) if (wears(s)) all += left[s.ordinal()]; gauge(n == 0 ? null : "Its coat of ore: chip it off with a pickaxe", all / (3. * STROKES), BossEvent.BossBarColor.BLUE); }
    @Override protected void always(ServerLevel w) { bar(); }
    @Override protected void restart(ServerLevel w) { state(7); java.util.Arrays.fill(left, STROKES); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        sinceDive++; int roll = random.nextInt(100);
        if (up > 3 || dist > 14 || sinceDive > 6) { sinceDive = 0; return DIVE; }
        if (dist > 5) { if (wears(Seam.RED) && roll < 50) return RUSH; if (wears(Seam.GEM) && roll < 85) return SHARDS; return dist > 12 ? DIVE : null; }
        if (wears(Seam.COAL) && roll < 35) return SNEEZE;
        return dist < 4 ? roll < 75 ? SWIPE : STOMP : null;
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == DIVE) begin(UNDER);
        else if (m == UNDER) begin(RISE);
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != RUSH && m != UNDER) halt();
        if (m == SWIPE) {
            if (k < 9 && t != null) face(t.position(), 9);
            if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, .6f); sweep(w, 4.4, 55, 1, .8); }
        } else if (m == STOMP) {
            if (k < 8 && t != null) face(t.position(), 9);
            if (k == 6) mark(w, ahead(1.6), 4, 13);
            if (k == 19) { strike(w, ahead(1.6), 4, 1.3, .7); dust(w, ahead(1.6), 90, 2); playSound(SoundEvents.GENERIC_EXPLODE.value(), .9f, 1.1f); shake(w, 2, 0xffe0c0); }
        } else if (m == SNEEZE) {                                     // coal dust up its nose
            if (k < 18 && t != null) face(t.position(), 6);
            if (k == 4) playSound(SoundEvents.FOX_SNIFF, 2, .5f);
            if (k == 20) playSound(SoundEvents.PANDA_SNEEZE, 3, .5f);
            if (k >= 21 && k <= 36) {
                Vec3 from = ahead(2.2).add(0, 1, 0);
                for (int i = 0; i < 9; i++) { double d = random.nextDouble() * 7; Vec3 q = from.add(Vec3.directionFromRotation(0, getYRot() + (random.nextFloat() - .5f) * 56).scale(d)); w.sendParticles(i < 5 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, q.x, q.y, q.z, 1, .2, .3, .2, .02); }
                if (k % 5 == 1) { Vec3 look = look(); for (LivingEntity e : foes(w, 9)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); if (to.length() < 9 && Math.abs(e.getY() - getY()) < 3 && to.normalize().dot(look) > .86 && harm(w, e, .5, Element.FIRE)) e.igniteForSeconds(2); } }
            }
        } else if (m == SHARDS) {                                     // it stamps, and crystals come up in a row toward you
            if (k < 12 && t != null) face(t.position(), 9);
            if (k == 12) heading = look();
            if (k == 19) { playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, .6f); shake(w, 1, 0xb0fff8); }
            if (k >= 19 && k < 33 && k % 2 == 1) {
                int n = (k - 19) / 2; Vec3 at = position().add(heading.scale(3 + n * 2)); at = new Vec3(at.x, floor(w, at), at.z); Vec3 q = at; mark(w, q, 1.5, 9);
                later(9, () -> { strike(w, q, 1.5, 1.1, .3); w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIAMOND_BLOCK.defaultBlockState()), q.x, q.y + .6, q.z, 34, .4, .7, .4, .1); SpellFx.spawn(w, q, SpellFx.PILLAR, 0x7ceae8, .7f, 9, null, 2.4f, Vfx.Theme.ICE); w.playSound(null, BlockPos.containing(q), SoundEvents.AMETHYST_CLUSTER_PLACE, getSoundSource(), 1.6f, .8f); });
            }
        } else if (m == RUSH) {                                       // redstone in its legs
            if (k < 12 && t != null) { face(t.position(), 12); halt(); }
            if (k == 12) { heading = look(); run.clear(); line(w, position(), heading, 15, 8); playSound(SoundEvents.REDSTONE_TORCH_BURNOUT, 3, .5f); }
            if (k > 12 && k < 18) halt();
            if (k >= 18) {
                rush(heading, .78); ram(w, run, 1.3, 1.2); dust(w, position(), 5, 1); w.sendParticles(DustParticleOptions.REDSTONE, getX(), getY() + .6, getZ(), 6, .8, .4, .8, 0);
                if (horizontalCollision && k > 20) { playSound(SoundEvents.ANVIL_LAND, 1.4f, .6f); for (Seam s : Seam.values()) if (wears(s)) { chip(w, s); break; } if (now() == RUSH) stun(40); }    // head first into a wall: that loosens something
            }
        } else if (m == DIVE) { dust(w, position(), 10, 1.4); if (k % 4 == 0) playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, .6f); if (k == 24) heading = position(); }
        else if (m == UNDER) {                                        // follow the crumbs; when they stop, move
            dust(w, position(), 9, 1); if (k % 5 == 0) playSound(SoundEvents.GRAVEL_STEP, 2, .5f);
            if (k < 42 && t != null) { Vec3 to = t.position().subtract(position()); face(t.position(), 30); double d = to.horizontalDistance(); if (d > 30 || Math.abs(to.y) > 5) { if (k == 20) { double y = floor(w, t.position()); teleportTo(t.getX(), y, t.getZ()); } } else if (d > .4) rush(to.multiply(1, 0, 1).normalize(), Math.min(d, .34)); else halt(); if (horizontalCollision) setDeltaMovement(getDeltaMovement().add(0, .5, 0)); }
            else halt();
            if (k == 42) { mark(w, position(), 3, 20); playSound(SoundEvents.ROOTED_DIRT_BREAK, 3, .5f); }
        } else if (m == RISE) {
            if (k == 2) { strike(w, position(), 3, 1.5, .5); for (LivingEntity e : foes(w, 2)) if (e.hurtTime > 0) shove(e, new Vec3(0, .55, 0)); dust(w, position(), 160, 1.8); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.1f); shake(w, 2, 0xffe0c0); }
        }
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.FOX_SNIFF; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return worn() > 0 ? SoundEvents.DEEPSLATE_HIT : SoundEvents.PANDA_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.PANDA_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Seams", state()); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); state(in.getIntOr("Seams", 7)); }
}
