package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx.Theme;
import eternia.progress.Progress;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import eternia.power.Vfx;

/** Rhythm Thief and Total Interference (nothing goes the way it was meant), Voiceless Dominion and Deafening Silence (magic needs a voice). */
final class Hushes {
    private Hushes() {}
    static final String BEAT = "path_disrupt_mythic", NOISE = "path_disrupt_transcendent", HUSH = "path_silence_mythic", QUIET = "path_silence_transcendent";
    private static final int PINK = 0xff7ad0, STATIC = 0x9fe8ff, NIGHT = 0x6a74c8, GREY = 0xb9bfd8;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, BEAT, Theme.LIGHTNING, Hushes::hiccup, Hushes::drumSolo, Hushes::offBeat, Hushes::skipABeat, Hushes::beatDrop);
        put(out, NOISE, Theme.LIGHTNING, Hushes::staticShock, Hushes::airplane, Hushes::wrongNumber, Hushes::butterfingers, Hushes::interference);
        put(out, HUSH, Theme.DARK, Hushes::shh, Hushes::library, Hushes::catGotYourTongue, Hushes::indoorVoice, Hushes::voiceless);
        put(out, QUIET, Theme.DARK, Hushes::pinDrop, Hushes::quietHours, Hushes::complaint, Hushes::moment, Hushes::deafening);
    }
    private static final String NO_SKILLS = "No skills here for now. Fists and swords still work";
    private static boolean magic(LivingIncomingDamageEvent e) { return Hit.read(e.getSource()).magical() || e.getSource().is(Tags.DamageTypes.IS_MAGIC); }

    // ---- Rhythm Thief ----

    private static boolean hiccup(ServerPlayer p, double power) {
        var t = pick(p, 20);
        if (t == null) return nobody(p);
        blow(p, t, 7 * power, Element.LIGHTNING); fx(p, middle(t), SpellFx.RESONATE, PINK, 1.6, 20, 0, Vfx.Theme.SOUND); sound(p, t.position(), SoundEvents.PLAYER_BURP, 1.2f, 1.6f);
        Rule.start(new Rule(p, BEAT + "_1", 0, Uniques.ticks(8, power)) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from != t || done) return;
                done = true; if (Uniques.boss(t)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true);
                sound(by, t.position(), SoundEvents.PLAYER_BURP, 1, 1.8f); Laws.puff(t, ParticleTypes.NOTE, 4);
            }
        });
        return true;
    }
    static final class Drums extends Rule {
        int beats; long last = now();
        Drums(ServerPlayer p, int ticks) { super(p, BEAT + "_2", 0, ticks); }
        @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from == by && who != by) e.setAmount(e.getAmount() * (1 + .08f * beats)); }
        @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {
            if (who == by && from != null) { if (beats > 0) { beats = Math.max(0, beats - 2); say(by, "You lost the beat: " + beats + " of 5"); } return; }
            if (from != by || beats > 0 && now() - last < 6) return;   // a blow that lands on five foes is still one beat
            beats = Math.min(5, beats + 1); last = now(); by.level().playSound(null, by.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1, .7f + beats * .15f);
        }
        @Override void tick() { if (beats > 0 && now() - last > 60) { beats = 0; say(by, "The beat is gone"); } }
    }
    private static boolean drumSolo(ServerPlayer p, double power) { fx(p, p.position(), SpellFx.IMBUE, PINK, 1.6, 40, 0, Vfx.Theme.SOUND); Rule.start(new Drums(p, Uniques.ticks(15, power))); return say(p, "Keep hitting: every blow adds 8%"); }
    private static boolean offBeat(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.AURA, PINK, 1.8, 60, 0, Vfx.Theme.SOUND);
        Rule.start(new Rule(p, BEAT + "_3", 0, Uniques.ticks(12, power)) {
            private int n;
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (who != by || from == null || ++n % 3 != 0) return;
                e.setCanceled(true); Laws.puff(by, ParticleTypes.NOTE, 5); sound(by, by.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 1, 1.4f);
            }
        });
        return say(p, "Every third blow misses you");
    }
    private static boolean skipABeat(ServerPlayer p, double power) {
        var t = pick(p, 20);
        if (t == null) return nobody(p);
        int ticks = Uniques.ticks(Uniques.boss(t) ? 2 : 4, power);
        fx(p, middle(t), SpellFx.BIND, PINK, 1.6, ticks, 0, Vfx.Theme.SOUND); sound(p, t.position(), SoundEvents.NOTE_BLOCK_BASS.value(), 1.4f, .5f); blow(p, t, 6 * power, Element.LIGHTNING);
        if (t instanceof ServerPlayer o) { Progress.hurry(o, -100); say(o, "Your skills skipped a beat: 5 seconds longer"); }
        Rule.start(new Rule(p, BEAT + "_4", 0, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from == t) e.setCanceled(true); } });
        Progress.hurry(p, 100); return say(p, "Your skills are ready 5 seconds sooner");
    }
    private static boolean beatDrop(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, PINK, 13, ticks, 0, Vfx.Theme.SOUND);
        Rule.start(new Rule(p, BEAT + "_5", 13, ticks) {
            private int n;
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                boolean drop = ++n % 4 == 0;
                fx(by, at, SpellFx.RING, drop ? 0xffffff : PINK, r, drop ? 16 : 10, 0, Vfx.Theme.SOUND); sound(by, at, drop ? SoundEvents.NOTE_BLOCK_BASEDRUM.value() : SoundEvents.NOTE_BLOCK_SNARE.value(), 2, drop ? .5f : 1);
                effect(by, MobEffects.SPEED, 1.5, Math.min(3, 1 + n / 4));
                for (var e : foes()) { blow(by, e, (drop ? 10 : 4) * power, Element.LIGHTNING); if (!drop || !e.isAlive()) continue; if (Uniques.boss(e)) slow(e, 15, 2); else Laws.hold(e, 15); }
            }
        });
        return true;
    }

    // ---- Total Interference ----

    /** Those who have lost their voice: no skills, no magic, and whoever never had any strikes more softly. */
    private static final class Muted extends Rule {
        final Set<LivingEntity> who = new HashSet<>();
        Muted(ServerPlayer p, String id, int ticks) { super(p, id, 0, ticks); }
        @Override void incoming(LivingIncomingDamageEvent e, LivingEntity v, LivingEntity from) {
            if (from == null || !who.contains(from)) return;
            if (magic(e) && !Uniques.boss(from)) { e.setCanceled(true); Laws.puff(from, ParticleTypes.SMOKE, 6); } else e.setAmount(e.getAmount() * .75f);
        }
        @Override String mutes(ServerPlayer p) { return who.contains(p) ? "You have no voice for skills right now" : null; }
    }
    private static boolean staticShock(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.RING, STATIC, 10, 14, 0, Vfx.Theme.LIGHTNING); fx(p, p.position().add(0, 1, 0), SpellFx.STORM, STATIC, 2, 16, 0, Vfx.Theme.LIGHTNING); sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), .7f, 1.9f);
        var hit = strike(p, p.position(), 10, 9 * power, Element.LIGHTNING);
        Rule.start(new Muted(p, NOISE + "_1", Uniques.ticks(5, power))).who.addAll(hit); return true;
    }
    private static boolean airplane(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, STATIC, 13, ticks, 0, Vfx.Theme.LIGHTNING); sound(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 1.5f, 1.5f);
        Rule.start(new Rule(p, NOISE + "_2", 13, ticks) {
            @Override String mutes(ServerPlayer o) { return in(o) ? NO_SKILLS : null; }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(from) && magic(e)) { if (Uniques.boss(from)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true); } }
        });
        Laws.tell(p.level(), p.position(), 15, "Airplane mode: nobody can use skills here, whoever they are"); return true;
    }
    private static boolean wrongNumber(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, STATIC, 14, ticks, 0, Vfx.Theme.LIGHTNING); sound(p, p.position(), SoundEvents.VILLAGER_NO, 1.4f, .8f);
        Rule.start(new Rule(p, NOISE + "_3", 14, ticks) {
            final Set<Mob> lost = new HashSet<>(); final Set<UUID> turned = new HashSet<>();
            { call(); }
            private void call() {
                var all = everyone();
                for (var e : all) {
                    if (!(e instanceof Mob m) || Uniques.boss(m) || !Workers.fights(m) || !foe(by, m)) continue;
                    var others = all.stream().filter(o -> o != m && (o == by || foe(by, o))).toList();
                    if (others.size() < 2) continue;   // with nobody else to mix you up with
                    lost.add(m); Uniques.hunt(m, others.get(by.getRandom().nextInt(others.size()))); Laws.puff(m, ParticleTypes.NOTE, 1);
                }
            }
            @Override void tick() {
                if (beat(0, 40)) call();
                for (var s : Laws.shots(level, at, r)) if (turned.add(s.getUUID())) { double v = s.getDeltaMovement().length(), a = by.getRandom().nextDouble() * 6.283; if (v > .2) { s.setDeltaMovement(Math.cos(a) * v, .15, Math.sin(a) * v); s.needsSync = true; } }
            }
            @Override void end(boolean over) { for (var m : lost) if (m.isAlive()) Uniques.forget(m); }
        });
        Laws.tell(p.level(), p.position(), 16, "Wrong number! Monsters and shots go anywhere, yours too"); return true;
    }
    private static boolean butterfingers(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, STATIC, 12, ticks, 0, Vfx.Theme.LIGHTNING); sound(p, p.position(), SoundEvents.ITEM_BREAK.value(), 1.4f, .7f);
        Rule.start(new Rule(p, NOISE + "_4", 12, ticks) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == null || !in(from) || magic(e)) return;
                e.setAmount(e.getAmount() * (from.getMainHandItem().isEmpty() ? 1.3f : .5f));
            }
        });
        Laws.tell(p.level(), p.position(), 14, "Weapons slip here and do half. Fists do a third more"); return true;
    }
    private static boolean interference(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, STATIC, 14, ticks, 0, Vfx.Theme.LIGHTNING); fx(p, p.position(), SpellFx.FIELD, 0x4aa8ff, 14, ticks, 0, Vfx.Theme.LIGHTNING); sound(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 2, .6f);
        Rule.start(new Rule(p, NOISE + "_5", 14, ticks) {
            @Override String mutes(ServerPlayer o) { return in(o) ? NO_SKILLS : null; }
            @Override void heal(LivingHealEvent e) { if (in(e.getEntity())) e.setCanceled(true); }
            @Override boolean refuses(MobEffectEvent.Applicable e) { return in(e.getEntity()) && e.getEffectInstance().getEffect().value().isBeneficial(); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && from != by && in(from) && magic(e)) { if (Uniques.boss(from)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true); } }
            @Override void tick() {
                for (var s : Laws.shots(level, at, r)) Laws.drop(s);
                if (!beat(0, 20)) return;
                fx(by, at.add(0, 1, 0), SpellFx.STORM, STATIC, 5, 10, 0, Vfx.Theme.LIGHTNING);
                for (var e : foes()) blow(by, e, 5 * power, Element.LIGHTNING);
            }
        });
        Laws.tell(p.level(), p.position(), 18, "Nothing works here: no skills, no shots, no healing. Fists and swords do"); return true;
    }

    // ---- Voiceless Dominion ----

    private static boolean shh(ServerPlayer p, double power) {
        var t = pick(p, 22);
        if (t == null) return nobody(p);
        int ticks = Uniques.ticks(Uniques.boss(t) ? 3 : 6, power); blow(p, t, 8 * power, Element.DARKNESS);
        fx(p, t.position().add(0, t.getBbHeight() + .3, 0), SpellFx.MARK, NIGHT, .8, ticks, 0, Vfx.Theme.SOUND); sound(p, t.position(), SoundEvents.CANDLE_EXTINGUISH, 1.6f, .7f);
        Rule.start(new Muted(p, HUSH + "_1", ticks)).who.add(t); return true;
    }
    private static boolean library(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, NIGHT, 12, ticks, 0, Vfx.Theme.SOUND); sound(p, p.position(), SoundEvents.BOOK_PAGE_TURN, 1.6f, .7f);
        Rule.start(new Rule(p, HUSH + "_2", 12, ticks) {
            { follows = true; }
            private final Map<UUID, Long> told = new HashMap<>();
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {
                if (from == null || from == by || !in(from) || !foe(by, from) || now() - told.getOrDefault(from.getUUID(), -100L) < 20) return;
                told.put(from.getUUID(), now());
                Laws.later(by, 1, () -> { if (!Laws.gone(from, by)) { blow(by, from, 7 * power, Element.DARKNESS); if (from.isAlive()) slow(from, 40, 1); sound(by, from.position(), SoundEvents.BOOK_PUT, 1.4f, .6f); } });
            }
        });
        return say(p, "Whoever strikes near you gets told off");
    }
    private static boolean catGotYourTongue(ServerPlayer p, double power) {
        var all = Rule.foes(p, p.position(), 11);
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here to hush");
        int ticks = Uniques.ticks(6, power); var m = Rule.start(new Muted(p, HUSH + "_3", ticks) ); m.who.addAll(all);
        fx(p, p.position(), SpellFx.DISPEL, NIGHT, 11, 20, 0, Vfx.Theme.SOUND); sound(p, p.position(), SoundEvents.CANDLE_EXTINGUISH, 2, .5f);
        for (var e : all) { effect(e, MobEffects.WEAKNESS, 6, 1); if (e instanceof Mob o && !Uniques.boss(o)) Uniques.forget(o); }
        return say(p, s(all.size(), "foe", "foes") + " lost for words");
    }
    private static boolean indoorVoice(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.FADE, NIGHT, 2, 30, 0, Vfx.Theme.SOUND);
        Rule.start(new Rule(p, HUSH + "_4", 0, Uniques.ticks(20, power)) {
            private final Set<UUID> knows = new HashSet<>();
            @Override void target(LivingChangeTargetEvent e) {
                var m = e.getEntity();
                if (e.getNewAboutToBeSetTarget() == by && !knows.contains(m.getUUID()) && !Uniques.boss(m) && m.distanceTo(by) > 4) e.setCanceled(true);
            }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from != by || !(who instanceof Mob m) || !knows.add(m.getUUID()) || m.getTarget() == by) return;
                e.setAmount(e.getAmount() * (Uniques.boss(m) ? 1.5f : 2.5f)); fx(by, middle(m), SpellFx.STRIKE, NIGHT, 1.6, 12, 0, Vfx.Theme.SOUND); sound(by, m.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1, .6f);
            }
        });
        return say(p, "Nobody hears you unless you stand next to them");
    }
    private static boolean voiceless(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, NIGHT, 14, ticks, 0, Vfx.Theme.SOUND); sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 2, .5f);
        Rule.start(new Rule(p, HUSH + "_5", 14, ticks) {
            @Override String mutes(ServerPlayer o) { return in(o) && foe(by, o) ? "You have no voice for skills in here" : null; }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == null || !in(from) || !foe(by, from)) return;
                if (magic(e) && !Uniques.boss(from)) e.setCanceled(true); else e.setAmount(e.getAmount() * .75f);
            }
            @Override void tick() { if (beat(0, 20)) for (var e : foes()) { blow(by, e, 5 * power, Element.DARKNESS); slow(e, 30, 0); } }
        });
        return true;
    }

    // ---- Deafening Silence ----

    private static boolean pinDrop(ServerPlayer p, double power) {
        var t = pick(p, 28);
        if (t == null) return nobody(p);
        boolean alone = Laws.around(p.level(), t.position(), 5).stream().allMatch(e -> e == t || e == p);
        fx(p, middle(t), SpellFx.LANCE, GREY, 1, 12, 3, Vfx.Theme.SOUND); fx(p, t.position(), SpellFx.RESONATE, GREY, alone ? 3 : 1.4, 24, 0, Vfx.Theme.SOUND); sound(p, t.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 2, 2);
        blow(p, t, (alone ? 26 : 13) * power, Element.NONE); return true;
    }
    private static boolean quietHours(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, GREY, 13, ticks, 0, Vfx.Theme.SOUND); sound(p, p.position(), SoundEvents.BELL_RESONATE, 1.4f, .5f);
        Rule.start(new Rule(p, QUIET + "_2", 13, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (in(who) && magic(e)) { e.setCanceled(true); Laws.puff(who, ParticleTypes.SMOKE, 6); } } });
        Laws.tell(p.level(), p.position(), 15, "Quiet hours: no magic hurts anyone here"); return true;
    }
    private static boolean complaint(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(15, power); fx(p, p.position(), SpellFx.FIELD, GREY, 13, ticks, 0, Vfx.Theme.SOUND);
        Rule.start(new Rule(p, QUIET + "_3", 13, ticks) {
            private final Map<LivingEntity, Float> noise = new HashMap<>(); private boolean knocking;
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (from != null && !knocking && in(from)) noise.merge(from, e.getInflictedDamage(), Float::sum); }
            @Override void tick() {
                if (!beat(0, 60)) return;
                var loud = noise.entrySet().stream().filter(x -> in(x.getKey())).max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null); noise.clear();
                if (loud == null) return;
                sound(by, loud.position(), SoundEvents.BELL_BLOCK, 2, .6f); fx(by, loud.position(), SpellFx.PILLAR, GREY, 1.2, 14, 8, Vfx.Theme.SOUND); knocking = true;
                try { if (loud == by) price(by, 7); else if (foe(by, loud)) blow(by, loud, 16 * power, Element.NONE); } finally { knocking = false; }
                Laws.tell(level, at, r + 2, (loud == by ? by.getName().getString() : Laws.name(loud)) + " is too loud!");
            }
        });
        Laws.tell(p.level(), p.position(), 15, "Every 3 seconds the loudest one is punished. Damage is noise"); return true;
    }
    private static boolean moment(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(5, power); fx(p, p.position(), SpellFx.DOME, GREY, 14, ticks, 0, Vfx.Theme.SOUND); sound(p, p.position(), SoundEvents.BELL_RESONATE, 2, .5f);
        for (var s : Laws.shots(p.level(), p.position(), 14)) Laws.drop(s);
        Rule.start(new Rule(p, QUIET + "_4", 14, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (in(who)) e.setCanceled(true); } });
        Laws.tell(p.level(), p.position(), 18, "A moment of silence. Nothing hurts anyone"); return true;
    }
    private static boolean deafening(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, GREY, 14, ticks, 0, Vfx.Theme.SOUND); fx(p, p.position(), SpellFx.FIELD, NIGHT, 14, ticks, 0, Vfx.Theme.SOUND); sound(p, p.position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.6f, .5f);
        Rule.start(new Rule(p, QUIET + "_5", 14, ticks) {
            private int n; private boolean pressing;
            @Override String mutes(ServerPlayer o) { return in(o) ? NO_SKILLS : null; }
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (!pressing && from != null && in(from)) n = 0; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                n = Math.min(8, n + 1); pressing = true; fx(by, at, SpellFx.RESONATE, GREY, 2 + n, 16, 0, Vfx.Theme.SOUND); sound(by, at, SoundEvents.WARDEN_HEARTBEAT, 2, .4f + n * .1f);
                try { for (var e : foes()) blow(by, e, (2 + n) * power, Element.NONE); if (in(by)) price(by, n * .4); } finally { pressing = false; }
            }
        });
        Laws.tell(p.level(), p.position(), 18, "The silence grows every second. Landing any blow breaks it"); return true;
    }
}
