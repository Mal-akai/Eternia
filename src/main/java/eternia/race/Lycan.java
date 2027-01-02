package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.text.Voice;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * A human somebody has bitten. Werewolves are born Beastkind and turn when they please ({@link BeastKind}); a lycan was
 * humankind, looks human all day ("humankind needs to be human in its appearence", GOD/Noxys, 2 Jan 2027), and has no
 * say in it at night. What they were born as is kept, and a golden apple under Weakness gives it back.
 *
 * PROVISIONAL: the idea and every number are Claude's, first playtest values.
 */
public final class Lycan {
    private Lycan() {}
    public static final String LYCAN = "lycan";
    /** Out of 100: a bite of an angry wolf by night, and a blow of a werewolf in its beast form. */
    static final int WOLF = 4, WEREWOLF = 10;
    private static final String OUT = "eternia_moon";
    private static final Identifier MIGHT = Physiology.id("lycan_might"), SPEED = Physiology.id("lycan_speed"), SIZE = Physiology.id("lycan_size"), HIDE = Physiology.id("lycan_hide"), HEALTH = Physiology.id("lycan_health");

    /** Whether the moon has them: every night, from dusk to dawn. */
    static boolean out(ServerPlayer p) { return Physiology.race(p).equals(LYCAN) && Physiology.d(p).getBooleanOr(OUT, false); }

    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 == 0) second(p, p.level().isDarkOutside());
    }
    static void second(ServerPlayer p, boolean night) {
        boolean lycan = Physiology.race(p).equals(LYCAN), out = lycan && night, was = Physiology.d(p).getBooleanOr(OUT, false);
        var add = AttributeModifier.Operation.ADD_VALUE; var base = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
        Physiology.mod(p, Attributes.MAX_HEALTH, HEALTH, lycan ? 4 : 0, add);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, MIGHT, out ? 3 : 0, add);
        Physiology.mod(p, Attributes.ARMOR, HIDE, out ? 4 : 0, add);
        Physiology.mod(p, Attributes.MOVEMENT_SPEED, SPEED, out ? .2 : 0, base);
        Physiology.mod(p, Attributes.SCALE, SIZE, out ? .12 : 0, base);
        if (out && p.tickCount % 20 == 0) p.causeFoodExhaustion(.05f);
        if (out == was) return;
        if (out) Physiology.d(p).putBoolean(OUT, true); else Physiology.d(p).remove(OUT);
        RaceLook.update(p, Physiology.race(p));
        if (!lycan) return;
        var l = (ServerLevel) p.level();
        l.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 24, .4, .7, .4, .03);
        l.playSound(null, p.blockPosition(), out ? SoundEvents.RAVAGER_ROAR : SoundEvents.WOLF_SHAKE, SoundSource.PLAYERS, .8f, out ? 1.3f : .8f);
        Voice.SOUL.line(out ? "**The moon is up. The beast is out** until morning." : "Morning. You are **human** again, and hungry.").to(p);
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || e.getHealthDamage() <= 0 || !p.isAlive() || !Birth.humankind(Physiology.race(p)) || e.getSource().getDirectEntity() != e.getSource().getEntity()) return;
            int odds = e.getSource().getEntity() instanceof Wolf w && !w.isTame() && p.level().isDarkOutside() ? WOLF : e.getSource().getEntity() instanceof ServerPlayer o && (BeastKind.form(o) || out(o)) ? WEREWOLF : 0;
            if (odds > 0 && p.getRandom().nextInt(100) < odds) become(p);
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || !Physiology.race(p).equals(LYCAN)) return;
            var with = e.getSource().getWeaponItem();
            if (with != null && !with.isEmpty() && BuiltInRegistries.ITEM.getKey(with.getItem()).getPath().startsWith("golden_")) e.setAmount(e.getAmount() * 2);
        });
        NeoForge.EVENT_BUS.addListener((LivingEntityUseItemEvent.Finish e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getItem().is(Items.GOLDEN_APPLE) && p.hasEffect(MobEffects.WEAKNESS) && Physiology.race(p).equals(LYCAN)) cure(p);
        });
    }

    /** Turns somebody of humankind. Whatever a dragon's heart had begun in them, the bite ends. */
    static void become(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        DragonBlood.clear(j);
        Vampire.clear(j);
        j.putString("race", LYCAN);
        Demon.body(p);
        second(p, p.level().isDarkOutside());
        HumanKind.hand(p);
        Voice.SOUL.say("The bite burns", "You are a **lycan**: human by day. {+Every night the beast comes out:} {+much stronger, faster and tougher}.\n{-You can't stop it. Gold hurts twice as much.}\n**Cure:** a golden apple while you have Weakness.").to(p);
    }
    static void cure(ServerPlayer p) {
        Birth.set(p, Birth.as(p));
        second(p, false);
        HumanKind.hand(p);
        Voice.SOUL.say("The beast is gone", "You are **" + Birth.name(Birth.as(p)) + "** again.").to(p);
    }
    /** For testing: straight from whatever they were born as. */
    public static void force(ServerPlayer p) { Birth.set(p, Birth.as(p)); become(p); }

    /** Launch test, called by {@link HumanKindTest}. */
    static void test(ServerPlayer p) {
        PlaytestRace.become(p, "seer"); force(p);
        second(p, false);
        double blow = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (!p.getData(RaceLook.TYPE).isEmpty() || !Undeath.kind(p).equals("human") || !Birth.as(p).equals("seer")) throw new IllegalStateException("a lycan looks like " + p.getData(RaceLook.TYPE) + " by day");
        second(p, true);
        if (!out(p) || !p.getData(RaceLook.TYPE).equals("beast:werewolf:form") || p.getAttributeValue(Attributes.ATTACK_DAMAGE) < blow + 2.5) throw new IllegalStateException("the moon does nothing: " + p.getData(RaceLook.TYPE));
        cure(p);
        if (!Physiology.race(p).equals("seer") || !p.getData(RaceLook.TYPE).isEmpty() || p.getAttribute(Attributes.ATTACK_DAMAGE).hasModifier(MIGHT) || PlayerPoints.skills(p).contains("human_moon")) throw new IllegalStateException("a cure that leaves the beast");
    }
}
