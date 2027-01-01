package eternia.progress;

import eternia.text.Voice;
import eternia.item.ItemEssence;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

/**
 * Sensing skills (Noxys, 20 Dec 2026). Magic Sense (a Universal Skill) sees mana as clouds; Tao Sight (the soul's own
 * counterpart) sees Tao. Both light up creatures and energy-rich items nearby, and read the aura of whatever you look
 * at as a comparison with your own (no exact numbers: canon reveals strength through sensitivity, not stats).
 * PROVISIONAL: the glow uses the vanilla glowing effect, which other players also see.
 */
final class Sight {
    private Sight() {}
    enum Kind { TAO, MANA }
    record Active(long until, Kind kind, List<ItemEntity> lit) {}
    static final Map<UUID, Active> ACTIVE = new HashMap<>();
    static final double RANGE = 32;
    /** Soul Sight reaches further as the soul grows (Tao Sensing: range per 100 Tao). */
    static double range(ServerPlayer p, Kind kind) { return kind == Kind.TAO ? Math.min(64, RANGE + eternia.life.Souls.of(p).capacity() / 100.0) : RANGE; }

    static boolean start(ServerPlayer p, Kind kind, int ticks) {
        stop(p, false);
        var level = Abilities.level(p);
        var box = new AABB(p.blockPosition()).inflate(range(p, kind));
        int auras = 0, items = 0;
        for (var e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive() && !e.isSpectator())) {
            if (strength(e, kind) <= 0) continue;
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false), p);
            auras++;
        }
        var lit = new ArrayList<ItemEntity>();
        for (var i : level.getEntitiesOfClass(ItemEntity.class, box, ItemEntity::isAlive)) {
            if (!charged(i, kind)) continue;
            i.setGlowingTag(true); lit.add(i); items++;
        }
        ACTIVE.put(p.getUUID(), new Active(level.getGameTime() + ticks, kind, lit));
        Voice.SOUL.say(kind == Kind.TAO ? "Your other eyes open" : "The air hums", "**" + auras + "** aura" + (auras == 1 ? "" : "s") + " and **" + items + "** charged item" + (items == 1 ? "" : "s") + " around you. **Look at a creature** to read it.").to(p);
        return true;
    }

    /** Once a second: read the aura in sight, and end the sense when its time is up. */
    static void tick(ServerPlayer p) {
        var a = ACTIVE.get(p.getUUID());
        if (a == null) return;
        if (Abilities.level(p).getGameTime() > a.until()) { stop(p, true); return; }
        var t = Abilities.aimed(p, RANGE);
        if (t == null) return;
        p.sendOverlayMessage(Component.literal(t.getName().getString() + ": " + read(p, t, a.kind())).withColor(a.kind() == Kind.TAO ? 0xff4cbcb0 : 0xff8aa6ff));
    }

    static void stop(ServerPlayer p, boolean tell) {
        var a = ACTIVE.remove(p.getUUID());
        if (a == null) return;
        for (var i : a.lit()) if (i.isAlive()) i.setGlowingTag(false);
        if (tell) p.sendOverlayMessage(Component.literal(a.kind() == Kind.TAO ? "Your Soul Sight fades" : "Your Magic Sense fades"));
    }

    static double strength(LivingEntity e, Kind kind) {
        if (kind == Kind.TAO) return e.hasEffect(eternia.power.Status.SUPPRESSED) ? 0 : eternia.life.Souls.of(e).capacity();
        if (e instanceof ServerPlayer o) return eternia.artisans.PlayerPoints.manaMax(o);
        return eternia.power.Vitals.of(e).maxMana();
    }

    static String read(ServerPlayer p, LivingEntity t, Kind kind) {
        double theirs = strength(t, kind), mine = Math.max(1, strength(p, kind));
        if (theirs <= 0) return kind == Kind.TAO ? "no soul you can see" : "no mana";
        double r = theirs / mine;
        String word = r < 0.25 ? "far weaker than you" : r < 0.75 ? "weaker than you" : r < 1.33 ? "about as strong as you"
            : r < 4 ? "stronger than you" : "far stronger than you";
        String life = kind == Kind.TAO ? eternia.life.Growth.describe(t) : "";
        return (kind == Kind.TAO ? "its soul is " : "its aura is ") + word + (life.isEmpty() ? "" : " (" + life + ")");
    }

    /** Items that carry energy of the kind sensed, by Aristotle's item essence tags (#44). */
    static boolean charged(ItemEntity i, Kind kind) {
        var e = ItemEssence.read(i.getItem());
        boolean affinity = e.affinities().stream().anyMatch(a -> !a.equals("neutral"));
        int tier = e.rarity() == null ? 0 : e.rarity().ordinal();
        if (kind == Kind.MANA) return affinity || tier >= ItemEssence.Tier.UNCOMMON.ordinal() || e.kinds().contains("crystal");
        return tier >= ItemEssence.Tier.RARE.ordinal() || e.kinds().stream().anyMatch(k -> k.equals("dragon_part") || k.equals("relic") || k.equals("artifact"));
    }
}
