package eternia.soulbind;

import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The ritual: the item floats over the fire, and its soul and its owner's circle each other. Sneaking at the moment the two
 * lights touch fuses them a little; {@link #NEED} times and they are one. The item never leaves its owner's hand (what
 * floats is a picture), so nothing can be lost when it is broken off.
 */
public final class Rite {
    private Rite() {}
    public static final int NEED = 5, MISSES = 3, CANDLES = 4;
    private static final int LIMIT = 1200, EARLY = 5, LATE = 6;
    private static final double REACH = 6, COST = .1;
    /** Ticks from one touch to the next, faster each time. */
    static final int[] PERIOD = {44, 40, 36, 32, 28};
    private static final String MARK = "eternia_soul_rite";

    private static final class Run {
        BlockPos fire; ServerLevel level; ItemStack item; Vec3 heart, side;
        Display mine, its, shown;
        double turn = -1.5; int hits, misses, age, judged = Integer.MIN_VALUE, rung = Integer.MIN_VALUE; boolean sneaking;
    }
    private static final Map<UUID, Run> RUNS = new HashMap<>();

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Rite::clicked);
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && RUNS.containsKey(p.getUUID())) tick(p); });
        bus.addListener((LivingDamageEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getHealthDamage() > 0 && busy(p)) end(p, "{-You were hit!} The ritual broke off. **Nothing is lost.**"); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) end(p, null); });
        bus.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity().entityTags().contains(MARK)) e.setCanceled(true); });
    }
    static boolean busy(ServerPlayer p) { return RUNS.containsKey(p.getUUID()); }

    // ---- starting --------------------------------------------------------------------------------------------------

    private static void clicked(PlayerInteractEvent.RightClickBlock e) {
        var state = e.getLevel().getBlockState(e.getPos()); var s = e.getItemStack();
        if (e.getHand() != InteractionHand.MAIN_HAND || !state.is(Blocks.SOUL_CAMPFIRE) || !state.getValue(CampfireBlock.LIT) || !ItemSoul.can(s)) return;
        if (!ItemSoul.awake(s)) {   // a shovel still puts out the fire
            if (e.getEntity() instanceof ServerPlayer p) p.sendOverlayMessage(Emphasis.CHAT.of("**Its soul is asleep: " + ItemSoul.percent(s) + "%.** Use it and repair it."));
            return;
        }
        e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getEntity() instanceof ServerPlayer p) start(p, e.getPos());
    }
    static int candles(ServerLevel l, BlockPos fire) {
        int n = 0;
        for (var at : BlockPos.betweenClosed(fire.offset(-3, -1, -3), fire.offset(3, 1, 3))) { var b = l.getBlockState(at); if (b.getBlock() instanceof CandleBlock && b.getValue(AbstractCandleBlock.LIT)) n++; }
        return n;
    }
    static boolean start(ServerPlayer p, BlockPos fire) {
        if (busy(p) || p.isSpectator()) return false;
        var l = p.level(); var s = p.getMainHandItem();
        String no = Bonds.refusal(p, s);
        int lit = candles(l, fire);
        if (no == null && lit < CANDLES) no = "**Light " + CANDLES + " candles** around the fire, at most 3 blocks away. {-You have " + lit + ".}";
        if (no == null) for (var r : RUNS.values()) if (r.level == l && r.fire.equals(fire)) no = "Somebody else is using this fire.";
        if (no != null) { Bonds.tell(p, no); return false; }
        var r = new Run();
        r.fire = fire.immutable(); r.level = l; r.item = s; 
        // Upright and face to face with the player, and a little on their side of the smoke.
        Vec3 to = p.position().subtract(Vec3.atBottomCenterOf(fire)).multiply(1, 0, 1);
        to = to.lengthSqr() < .01 ? new Vec3(0, 0, 1) : to.normalize();
        r.side = new Vec3(-to.z, 0, to.x);
        r.heart = Vec3.atBottomCenterOf(fire).add(to.scale(.9)).add(0, 1.55, 0);
        r.sneaking = p.isShiftKeyDown();
        r.shown = display(l, r.heart, s.copy(), .8f, 0);
        r.mine = display(l, r.heart, light("soul_light_gold"), .5f, 0xffd45e); r.its = display(l, r.heart, light("soul_light"), .5f, 0x5ef2dc);
        RUNS.put(p.getUUID(), r);
        Bonds.tell(p, "**Two lights: your soul and " + ItemSoul.name(s) + ".** Press **SNEAK** at the moment they {+touch}. **" + NEED + " times!**");
        sound(r, SoundEvents.BEACON_ACTIVATE, 1, 1.4f);
        return true;
    }
    private static ItemStack light(String model) {
        var s = new ItemStack(net.minecraft.world.item.Items.NETHER_STAR);
        s.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, Soulbound.id(model));
        return s;
    }
    private static Display display(ServerLevel l, Vec3 at, ItemStack s, float size, int glow) {
        var d = EntityTypes.ITEM_DISPLAY.create(l, EntitySpawnReason.EVENT);
        if (d == null) return null;
        try {
            var t = net.minecraft.nbt.TagParser.parseCompoundFully("{billboard:\"" + (glow != 0 ? "center" : "vertical") + "\",brightness:{sky:15,block:15},Glowing:" + (glow != 0 ? "1b,glow_color_override:" + glow : "0b") + ",teleport_duration:2,transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[" + size + "f," + size + "f," + size + "f]}}");
            t.put("item", ItemStack.CODEC.encodeStart(l.registryAccess().createSerializationContext(NbtOps.INSTANCE), s).getOrThrow());
            d.load(TagValueInput.create(ProblemReporter.DISCARDING, l.registryAccess(), t));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException bad) { throw new IllegalStateException(bad); }
        d.setUUID(UUID.randomUUID());
        d.addTag(MARK);
        d.setPos(at.x, at.y, at.z);
        l.addFreshEntity(d);
        return d;
    }

    // ---- the dance -------------------------------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        var r = RUNS.get(p.getUUID());
        r.age++;
        var s = p.getMainHandItem(); var fire = r.level.getBlockState(r.fire);
        if (!p.isAlive() || p.level() != r.level || p.position().distanceTo(Vec3.atCenterOf(r.fire)) > REACH) { end(p, "{-You left the fire.} The ritual broke off. **Nothing is lost.**"); return; }
        if (s != r.item) { end(p, "**Keep the item in your hand.** The ritual broke off. **Nothing is lost.**"); return; }
        if (!fire.is(Blocks.SOUL_CAMPFIRE) || !fire.getValue(CampfireBlock.LIT) || r.age % 10 == 0 && candles(r.level, r.fire) < CANDLES) { end(p, "{-The fire or a candle went out.} The ritual broke off. **Nothing is lost.**"); return; }
        if (r.age > LIMIT) { end(p, "{-The lights grew tired.} Try again. **Nothing is lost.**"); return; }
        int period = PERIOD[r.hits];
        r.turn += 1.0 / period;
        // They run round the item in opposite directions, closer with every touch, and meet whenever turn is a whole number.
        double wide = 1.2 - r.hits * .15, angle = Math.PI * r.turn;
        place(r.mine, at(r, angle, wide));
        place(r.its, at(r, -angle, wide));
        if (r.age % 6 == 0) for (int i = 0; i < 4; i++) { double a = Math.PI / 2 * i + r.age * .02; r.level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, r.fire.getX() + .5 + Math.cos(a) * 2.2, r.fire.getY() + .15, r.fire.getZ() + .5 + Math.sin(a) * 2.2, 1, 0, 0, 0, .004); }
        int near = (int) Math.floor(r.turn);
        if (near >= 0 && near > r.rung) {   // heard as well as seen
            r.rung = near;
            sound(r, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, .8f + r.hits * .15f);
            Vec3 at = at(r, Math.PI * near, wide);
            r.level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 4, .05, .05, .05, .03);
        }
        if (r.age % 10 == 0) score(p, r);
        boolean sneak = p.isShiftKeyDown(), pressed = sneak && !r.sneaking;
        r.sneaking = sneak;
        if (pressed) press(p, r, period);
    }
    private static void score(ServerPlayer p, Run r) {
        p.sendOverlayMessage(Emphasis.CHAT.of("**SNEAK** when the lights touch!  " + (r.hits > 0 ? "{+" + "●".repeat(r.hits) + "}" : "") + "○".repeat(NEED - r.hits) + (r.misses > 0 ? "   {-" + "✖".repeat(r.misses) + "}" : "")));
    }
    /** What the player saw is as old as their connection is slow, and drawn two ticks behind. */
    private static void press(ServerPlayer p, Run r, int period) {
        double seen = r.turn - (2 + Math.min(8, p.connection.latency() / 50.0)) / period;
        int touch = (int) Math.round(seen);
        if (touch < 0 || touch <= r.judged) return;   // still winding up, or this one was tried already
        r.judged = touch;
        double off = (seen - touch) * period;
        if (off < -EARLY || off > LATE) {
            r.misses++;
            sound(r, SoundEvents.AMETHYST_BLOCK_BREAK, 1.2f, .6f);
            if (r.misses >= MISSES) { ItemSoul.say(p, r.item, ItemSoul.Mood.MISSED); end(p, "**The souls slipped apart.** {+Nothing is lost.} Click the fire to try again."); return; }
            p.sendOverlayMessage(Emphasis.CHAT.of(off < 0 ? "{-Too early!}" : "{-Too late!}"));
            return;
        }
        r.hits++;
        score(p, r);
        sound(r, SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, .8f + r.hits * .2f);
        r.level.sendParticles(ParticleTypes.SOUL, r.heart.x, r.heart.y, r.heart.z, 8 + 4 * r.hits, .3, .3, .3, .05);
        if (r.hits < NEED) { r.turn = touch + (r.turn - touch) * period / PERIOD[r.hits]; return; }
        done(p, r);
    }
    private static void done(ServerPlayer p, Run r) {
        end(p, null);
        if (!Bonds.bind(p, r.item)) return;
        int paid = PlayerPoints.leaveTao(p, COST);
        if (paid > 0) Bonds.tell(p, "You gave it **" + paid + " Tao** of your own soul.");
        var h = r.heart;
        for (int i = 0; i < 40; i++) r.level.sendParticles(ParticleTypes.END_ROD, h.x, h.y + i * .35, h.z, 1, .04, .1, .04, .005);
        for (int i = 0; i < 48; i++) { double a = Math.PI * i / 24; r.level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, h.x, h.y, h.z, 0, Math.cos(a), .05, Math.sin(a), .35); }
        r.level.sendParticles(ParticleTypes.END_ROD, h.x, h.y, h.z, 30, .2, .2, .2, .15);
        for (int i = 0; i < 12; i++) { var at = h.lerp(p.getEyePosition().add(0, -.5, 0), i / 11.0); r.level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 2, .05, .05, .05, .01); }
        sound(r, SoundEvents.TOTEM_USE, .7f, 1.3f); sound(r, SoundEvents.BEACON_POWER_SELECT, 1, 1.2f);
    }
    /** Stops the ritual, whatever became of it. */
    static void end(ServerPlayer p, String why) {
        var r = RUNS.remove(p.getUUID());
        if (r == null) return;
        for (var d : new Display[]{r.mine, r.its, r.shown}) if (d != null) d.discard();
        if (why != null) { Bonds.tell(p, why); sound(r, SoundEvents.BEACON_DEACTIVATE, 1, 1.4f); }
    }
    private static Vec3 at(Run r, double angle, double wide) { return r.heart.add(r.side.scale(Math.cos(angle) * wide)).add(0, Math.sin(angle) * wide, 0); }
    private static void place(Display d, Vec3 at) { if (d != null) d.setPos(at.x, at.y, at.z); }
    private static void sound(Run r, SoundEvent s, float volume, float pitch) { r.level.playSound(null, r.fire, s, SoundSource.PLAYERS, volume, pitch); }

    // ---- for testers and tests -------------------------------------------------------------------------------------

    static BlockPos build(ServerPlayer p) {
        var l = p.level(); var at = p.blockPosition().relative(p.getDirection(), 3);
        l.setBlockAndUpdate(at, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) l.setBlockAndUpdate(at.relative(side, 2), net.minecraft.world.level.block.Blocks.CANDLE.defaultBlockState().setValue(AbstractCandleBlock.LIT, true));
        return at;
    }
    /** Ticks until the lights touch as this player sees them, for a tester that plays by itself. NaN without a ritual. */
    static double until(ServerPlayer p) {
        var r = RUNS.get(p.getUUID());
        if (r == null) return Double.NaN;
        double seen = r.turn - 2.0 / PERIOD[r.hits], next = Math.max(Math.ceil(seen), Math.max(0, r.judged + 1));
        return (next - seen) * PERIOD[r.hits];
    }
}
