package eternia.unique;

import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Encore: every blow leaves a sound, and the sound can hit again. An echo is never echoed, so it can't feed itself. */
final class Encore {
    private Encore() {}
    static final String ID = "path_echo_mythic";
    /** How long a blow can still be heard. */
    static final int FADES = 400;

    private record Note(LivingEntity who, float amount, long at) {}
    private static final Map<UUID, List<Note>> HEARD = new HashMap<>();
    private static final Map<UUID, Long> SINGING = new HashMap<>(), ANSWERING = new HashMap<>();
    /** An echo is being played right now. */
    private static boolean echo;

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.SOUND, (p, power) -> encore(p)));
        out.put(ID + "_2", new Uniques.Skill(Theme.SOUND, (p, power) -> { SINGING.put(p.getUUID(), Uniques.now(p.level()) + Uniques.ticks(12, power)); return true; }));
        out.put(ID + "_3", new Uniques.Skill(Theme.SOUND, (p, power) -> { ANSWERING.put(p.getUUID(), Uniques.now(p.level()) + Uniques.ticks(8, power)); return true; }));
        out.put(ID + "_4", new Uniques.Skill(Theme.SOUND, (p, power) -> stuck(p)));
        out.put(ID + "_5", new Uniques.Skill(Theme.SOUND, (p, power) -> curtain(p)));
    }

    /** What can still be heard: living foes, close enough, not too long ago. */
    private static List<Note> notes(ServerPlayer p) {
        var all = HEARD.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        long now = Uniques.now(p.level());
        all.removeIf(n -> Laws.gone(n.who, p) || now - n.at > FADES);
        return all.stream().filter(n -> n.who.distanceToSqr(p) < 40 * 40).toList();
    }
    private static void play(ServerPlayer p, LivingEntity t, float amount) {
        if (Laws.gone(t, p)) return;
        echo = true;
        try { eternia.progress.Might.exact(() -> Laws.hurt(p, t, amount)); } finally { echo = false; }
        Laws.puff(t, ParticleTypes.NOTE, 6);
        t.level().playSound(null, t.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.PLAYERS, 1f, 0.8f);
    }

    /** The written limit of an echo, lifted as far as the ability itself is. */
    private static float most(ServerPlayer p, float limit, float amount) { return Math.min((float) (limit * eternia.progress.Might.reach(p)), amount); }

    private static boolean encore(ServerPlayer p) {
        var all = notes(p);
        if (all.isEmpty()) return Uniques.refuse(p, "Nothing to repeat. Hit something first");
        var n = all.getLast();
        play(p, n.who, most(p, 35, n.amount));
        return true;
    }
    private static boolean stuck(ServerPlayer p) {
        var all = notes(p);
        if (all.isEmpty()) return Uniques.refuse(p, "Nothing to repeat. Hit something first");
        var n = all.getLast();
        float each = most(p, 10, n.amount * 0.35f);
        for (int i = 1; i <= 6; i++) Laws.later(p, i * 30, () -> play(p, n.who, each));
        Uniques.say(p, Laws.name(n.who) + " can't get it out of its head");
        return true;
    }
    private static boolean curtain(ServerPlayer p) {
        var total = new LinkedHashMap<LivingEntity, Float>();
        for (var n : notes(p)) total.merge(n.who, n.amount, Float::sum);
        if (total.isEmpty()) return Uniques.refuse(p, "Nothing to repeat. Hit something first");
        HEARD.remove(p.getUUID());
        total.forEach((t, amount) -> play(p, t, most(p, 50, amount * 0.6f)));
        return true;
    }

    static void dealt(LivingDamageEvent.Post e) {
        float amount = e.getHealthDamage();
        if (echo || amount <= 0) return;
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().getEntity() != p && ANSWERING.getOrDefault(p.getUUID(), 0L) > Uniques.now(p.level()))
            for (var t : Laws.foes(p, 6)) play(p, t, most(p, 20, amount));
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p || !Uniques.holds(p, ID)) return;
        var hit = e.getEntity();
        var all = HEARD.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        all.add(new Note(hit, amount, Uniques.now(p.level())));
        if (all.size() > 60) all.removeFirst();
        if (SINGING.getOrDefault(p.getUUID(), 0L) > Uniques.now(p.level())) Laws.later(p, 15, () -> Laws.foes(p, 24).stream().filter(x -> x != hit && x.distanceToSqr(hit) < 64)
            .min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(hit))).ifPresent(x -> play(p, x, most(p, 20, amount * 0.6f))));
    }
    static void leave(ServerPlayer p) { HEARD.remove(p.getUUID()); SINGING.remove(p.getUUID()); ANSWERING.remove(p.getUUID()); }
    static void forgetAll() { HEARD.clear(); SINGING.clear(); ANSWERING.clear(); }
}
