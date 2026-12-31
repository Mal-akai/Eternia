package eternia.unique;

import static eternia.unique.Cataclysms.*;

import eternia.power.Element;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The last Mythic and Transcendent abilities that were remixes of older skills now have five of their own each. The
 * line between the tiers holds here too: a Mythic breaks one rule of the fight for its holder, a Transcendent makes a
 * rule for everyone in its ring, its holder included. What lasts is a {@link Rule}. Many reach into the rest of the mod:
 * the forge, gear souls, ores, monster parts, crops, spawning, the sun. PROVISIONAL: every number.
 */
final class LastLaws {
    private LastLaws() {}

    static void skills(Map<String, Uniques.Skill> out) { Sizes.skills(out); Glows.skills(out); Rusts.skills(out); Chases.skills(out); Rushes.skills(out); Hushes.skills(out); Truths.skills(out); Points.skills(out); Havens.skills(out); Springs.skills(out); }

    /** The foe a player looks at, or else the one closest to where they look. */
    static LivingEntity pick(ServerPlayer p, double range) {
        var t = Laws.foe(p, range);
        if (t != null) return Rule.quiet(t) ? null : t;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        return Rule.foes(p, p.position(), range).stream().filter(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > .85 && p.hasLineOfSight(e))
            .max(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look))).orElse(null);
    }
    /** Where a player looks: at a foe, at the ground, or else straight ahead at the end of the reach. */
    static Vec3 spot(ServerPlayer p, double range) {
        var t = pick(p, range);
        if (t != null) return t.position();
        var at = aim(p, range);
        return at != null ? at : p.position().add(flat(p).scale(range * .6));
    }
    static List<LivingEntity> strike(ServerPlayer p, Vec3 at, double r, double damage, Element el, Consumer<LivingEntity> also) {
        var hit = Rule.foes(p, at, r);
        for (var e : hit) { blow(p, e, damage, el); if (e.isAlive()) also.accept(e); }
        return hit;
    }
    static List<LivingEntity> strike(ServerPlayer p, Vec3 at, double r, double damage, Element el) { return strike(p, at, r, damage, el, e -> {}); }
    /** What a rule costs its own holder. It never kills them. */
    static void price(ServerPlayer p, double n) {
        if (n <= 0 || p.isCreative()) return;
        float left = Math.min((float) n, p.getHealth() - 1);
        if (left > 0) { p.damageCooldownTime = 0; eternia.progress.Might.exact(() -> p.hurtServer(p.level(), p.damageSources().magic(), left)); p.damageCooldownTime = 0; }
    }
    static void effect(LivingEntity e, Holder<MobEffect> what, double seconds, int level) { Uniques.effect(e, what, (int) (seconds * 20), level - 1); }
    static List<MobEffectInstance> effects(LivingEntity e, boolean good) {
        return e.getActiveEffects().stream().filter(x -> x.getEffect().value().getCategory() == (good ? MobEffectCategory.BENEFICIAL : MobEffectCategory.HARMFUL)).toList();
    }
    static int strip(LivingEntity e, boolean good) { var all = effects(e, good); for (var x : all) e.removeEffect(x.getEffect()); return all.size(); }
    static void blind(LivingEntity e, double seconds) { effect(e, MobEffects.BLINDNESS, seconds, 1); if (e instanceof net.minecraft.world.entity.Mob m && !Uniques.boss(e)) Uniques.forget(m); }
    static boolean nobody(ServerPlayer p) { return Uniques.refuse(p, "Look at a foe"); }
    static boolean say(ServerPlayer p, String text) { Uniques.say(p, text); return true; }
    static Vec3 middle(LivingEntity e) { return e.getBoundingBox().getCenter(); }
    static String s(int n, String one, String many) { return n + " " + (n == 1 ? one : many); }
}
