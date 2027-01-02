package eternia.science;

import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/**
 * The Spell Breaker beams messy arcana at a caster, so that their circuits cannot shape any of their own. It has to stay
 * on them, walls stop it, and bodies, blades and anything not paid with Mana go on working.
 */
public final class Jammer {
    private Jammer() {}
    static final double RANGE = 20, WATTS = 4000;
    /** Noise only drowns out what is weaker than itself. A dragon with more health than this still gets half through. */
    static final double LOUD = 200;
    static final int EVERY = 4, STAYS = 10;
    /** Until when each one is jammed, and when each player last cast with Mana. */
    private static final Map<LivingEntity, Long> JAMMED = new WeakHashMap<>(), CAST = new WeakHashMap<>();

    /** Whether this one can shape no arcana right now. */
    public static boolean jams(LivingEntity e) { return JAMMED.getOrDefault(e, 0L) > e.level().getGameTime() || bursts(e) || Garden.Decayer.starved(e); }
    public static final String WHY = "{-A Spell Breaker drowns out your Mana!} **Get out of its beam.**";
    /** A player shaped arcana. For a second after that, hurting them counts as interrupting. */
    public static void cast(ServerPlayer p) { CAST.put(p, p.level().getGameTime()); }
    /** Whether an Oversaturation Field is bursting this one's magikas: then nothing leaves the body, Tao included. */
    public static boolean bursts(LivingEntity e) { return Fields.Saturator.over(e) || nulls(e) || Voids.over(e); }
    /** Why nothing leaves this one's body. */
    public static String why(LivingEntity e) { return nulls(e) ? NULLED : Fields.Saturator.over(e) ? BURST : Voids.WHY; }
    /** Whether a Nullifying Field has switched this one's magikas off: no Mana, no Tao, and no strength that was trained into them. */
    public static boolean nulls(LivingEntity e) { return Garden.NULLS.over(e); }
    public static final String NULLED = "{-A Nullifying Field has switched your magikas off!} **Fists, Stamina and machines still work.**";
    public static final String BURST = "{-An Oversaturation Field bursts your magikas!} Nothing leaves your body. **Fists and Stamina still work.**";
    static boolean casting(LivingEntity e) {
        return e instanceof SpellcasterIllager s && s.isCastingSpell() || e instanceof ServerPlayer && e.level().getGameTime() - CAST.getOrDefault(e, -100L) <= 20;
    }

    static void jam(LivingEntity e) {
        boolean fresh = !jams(e);
        JAMMED.put(e, e.level().getGameTime() + STAYS);
        if (e instanceof SpellcasterIllager s) {
            for (var g : s.goalSelector.getAvailableGoals()) if (g.isRunning() && g.getGoal() instanceof SpellcasterIllager.SpellcasterUseSpellGoal) g.stop();
            s.spellCastingTickCount = 0;
            s.setIsCastingSpell(SpellcasterIllager.IllagerSpell.NONE);
        }
        if (fresh && e instanceof ServerPlayer p) p.sendOverlayMessage(Emphasis.CHAT.of(WHY));
    }
    /** A jammed monster's magic comes to nothing, whatever kind it is. Players are stopped before they pay. */
    static void hurt(LivingIncomingDamageEvent e) {
        var s = e.getSource();
        if ((s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC)) && s.getEntity() instanceof LivingEntity by && s.getDirectEntity() == by && !(by instanceof Player) && by != e.getEntity() && jams(by)) {
            if (by.getMaxHealth() > LOUD && !bursts(by) && !Garden.Decayer.starved(by)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true);
        }
    }

    static final class Breaker extends Item {
        Breaker(Properties p) { super(p); }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            if (Packs.carried(p) < WATTS * EVERY / 20) {
                if (level instanceof ServerLevel) p.sendOverlayMessage(Emphasis.CHAT.of("{-No power.} Carry a charged **Mana Battery**."));
                return InteractionResult.FAIL;
            }
            p.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        @Override public void onUseTick(Level level, LivingEntity e, ItemStack s, int left) {
            if (!(level instanceof ServerLevel l) || !(e instanceof Player p) || left % EVERY != 0) return;
            if (!beam(l, p)) p.stopUsingItem();
        }
        /** A fifth of a second of noise. False when the power is out. */
        static boolean beam(ServerLevel l, Player p) {
            if (!Packs.draw(l, p, WATTS * EVERY / 20)) return false;
            var on = Arcs.Gauntlet.aim(l, p, RANGE);
            var from = p.getEyePosition().add(p.getLookAngle().scale(.7)).add(0, -.3, 0);
            var to = on == null ? from.add(p.getLookAngle().scale(6)) : on.position().add(0, on.getBbHeight() * .6, 0);
            SpellFx.spawn(l, from, SpellFx.ARC, 0xb07cff, .25f, 5, to.subtract(from), (float) to.distanceTo(from), Vfx.Theme.LIGHTNING);
            if (p.tickCount % 8 < EVERY) l.playSound(null, p.blockPosition(), SoundEvents.BEE_LOOP, SoundSource.PLAYERS, .5f, .5f);
            if (on == null) return true;
            jam(on);
            l.sendParticles(ParticleTypes.WITCH, to.x, to.y, to.z, 3, .3, .4, .3, 0);
            p.sendOverlayMessage(Emphasis.CHAT.of("**" + on.getName().getString() + "** {+can't use Mana}"));
            return true;
        }
        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
        @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.BOW; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            for (String line : List.of("**Hold right-click** and keep it on someone within **20 blocks**: they {+can't cast with Mana}.", "Walls stop it. **Stamina and Tao still work**, and so do fists.",
                "Runs on a **Mana Battery** you carry: **40 seconds** each.")) out.accept(Emphasis.CHAT.of(line));
        }
    }
}
