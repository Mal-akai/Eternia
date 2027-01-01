package eternia.combat;

import eternia.folk.Citizen;
import eternia.rewards.Rewards;
import eternia.text.Voice;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * A practice fight against a trainer or a watch captain, first to five touches, with the rules of a fight between players:
 * Stamina, parry, dodge, quick against heavy against guard. Nobody loses a heart. Their strikes are real blows to the
 * guard and the dodge, and become a touch where the damage would be; blows on them are judged here, since citizens can't
 * be hurt. Rules: docs/COMBAT_MECHANICS.md.
 */
public final class Spar {
    private Spar() {}
    /** What the sparring partner does, seen by everyone: numbers of {@link Citizen#act()}. */
    public static final int READY = 4, QUICK = 5, HEAVY = 6, GUARD = 7, REEL = 8;
    public static final int TOUCHES = 5;
    /** Ticks before the first move, the longest bout, how long nobody can be touched again, and how far from the start it may go. */
    static final int START = 60, LONGEST = 20 * 240, SAFE = 12, OPEN = 28;
    private static final double REACH = 3.3, AWAY = 16;
    /** What a strike is worth to the guard it meets. */
    private static final float BLOW = 5;
    private static final String WON = "eternia_spar";

    /** How hard they are to beat: ticks a quick hit and a heavy strike are announced, the rest between moves, and how often they see things coming. */
    public enum Level {
        EASY("Go easy on me", "slow", 15, 32, 34, 0, Rewards.Tier.COMMON),
        FAIR("A fair fight", "they strike back", 11, 25, 22, .4f, Rewards.Tier.UNCOMMON),
        HARD("Don't hold back", "fakes and dodges", 8, 20, 12, .7f, Rewards.Tier.RARE);
        public final String label, hint; final int quick, heavy, rest; final float wit; final Rewards.Tier prize;
        Level(String label, String hint, int quick, int heavy, int rest, float wit, Rewards.Tier prize) { this.label = label; this.hint = hint; this.quick = quick; this.heavy = heavy; this.rest = rest; this.wit = wit; this.prize = prize; }
    }

    static final class Bout {
        final ServerPlayer p; final Level level; final Vec3 at; final ItemStack held; final ServerBossEvent bar;
        int yours, theirs, age, state = READY, t, need = START, safe, side = 1;
        /** A heavy strike that will turn into a guard, and whether the player's present wind-up has been answered. */
        boolean fake, seen;
        /** How the last strike ended, and when it touched, for an answer that is still on its way. */
        String met = ""; boolean touched; int touchedAt = -100;
        int rushed, clanged, slow, byQuick, byHeavy;
        Bout(Citizen c, ServerPlayer p, Level level) {
            this.p = p; this.level = level; at = c.position(); held = c.getMainHandItem().copy();
            bar = new ServerBossEvent(java.util.UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
        }
    }
    private static final Map<Citizen, Bout> BOUTS = new WeakHashMap<>();
    /** Whose strike is landing at this moment. */
    private static Citizen striking; private static Bout landing;

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        // After Stamina was paid and a reeling fighter was held back.
        bus.addListener(EventPriority.LOW, (AttackEntityEvent e) -> {
            if (!(e.getTarget() instanceof Citizen c) || !(e.getEntity() instanceof ServerPlayer p) || !(BOUTS.get(c) instanceof Bout b)) return;
            e.setCanceled(true);
            if (b.p != p) return;
            float full = p.getAttackStrengthScale(.5f);
            p.resetAttackStrengthTicker();
            struck(c, b, full, Moves.striking() == p);
        });
        bus.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre e) -> {
            if (landing == null || e.getSource().getEntity() != striking || e.getEntity() != landing.p) return;
            e.setNewDamage(0); landing.touched = true;
        });
        bus.addListener((ArmorHurtEvent e) -> { if (landing != null && e.getEntity() == landing.p) e.setCanceled(true); });
        bus.addListener((ServerStoppingEvent e) -> { for (var c : List.copyOf(BOUTS.keySet())) end(c, null); });
        Guard.listen(Spar::moved);
    }

    public static boolean on(Object who) { return who instanceof Citizen c && BOUTS.containsKey(c); }
    /** Whether this player is the one they practise with. */
    public static boolean with(ServerPlayer p, Object who) { return who instanceof Citizen c && BOUTS.get(c) instanceof Bout b && b.p == p; }
    /** Whether this is a practice blow, which weighs nothing but counts for dodges and wind-ups. */
    static boolean practice(DamageSource s) { return landing != null && s.getEntity() == striking; }
    static boolean heavy(DamageSource s) { return practice(s) && landing.state == HEAVY; }

    private static int wins(ServerPlayer p) { return p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getIntOr(WON, 0); }
    public static boolean beaten(ServerPlayer p, Level l) { return (wins(p) & 1 << l.ordinal()) != 0; }
    /** Why there can be no bout now, or null. */
    public static String refuse(ServerPlayer p, Citizen c) {
        if (on(c)) return "One at a time! **Wait for your turn.**";
        if (BOUTS.values().stream().anyMatch(b -> b.p == p)) return "**Finish your other bout** first.";
        if (!Moves.weapon(p)) return "With your bare hands? **Take a sword or an axe in your hand**, then ask me again.";
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) return "Nobody lifts a blade in a **peaceful** world. {-The difficulty has to be higher.}";
        if (Clash.fighting(p) || Duel.fighting(p)) return "You have a **real fight** on your hands. Finish that first!";
        return null;
    }
    public static void start(ServerPlayer p, Citizen c, Level level) {
        var b = new Bout(c, p, level);
        BOUTS.put(c, b);
        c.spar(READY);
        c.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        b.bar.addPlayer(p); score(c, b);
        Clash.practice(p, c.who().name());
        c.call("First to " + TOUCHES + ". Ready?", 50);
    }

    // ---- a tick ------------------------------------------------------------------------------------------------------

    /** Their whole behaviour while a bout goes on. Returns whether there is one. */
    public static boolean tick(Citizen c) {
        var b = BOUTS.get(c);
        if (b == null) return false;
        var p = b.p;
        if (p.isRemoved() || !p.isAlive() || p.isSpectator() || p.level() != c.level() || p.position().distanceTo(b.at) > AWAY || ++b.age > LONGEST) { end(c, "Where are you going? **Come back when you want another go.**"); return true; }
        if (!Clash.practice(p, c.who().name())) { end(c, "That's **no practice** any more!"); return true; }
        if (c.position().distanceTo(b.at) > AWAY) { c.snapTo(b.at.x, b.at.y, b.at.z, c.getYRot(), 0); c.getNavigation().stop(); }
        b.t++; if (b.safe > 0) b.safe--;
        face(c, p);
        double far = c.distanceTo(p);
        if (b.age < START) { if (b.age == START - 2) { Guard.sound(c, SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1); Guard.say(p, "**Fight!**", 0xffeac27c); } return true; }
        switch (b.state) {
            case READY -> {
                boolean winding = Moves.winding(p);
                if (!winding) b.seen = false;
                else if (!b.seen && far < REACH) {   // whoever winds up in front of them gets a quick answer, from those who can read it
                    b.seen = true;
                    if (c.getRandom().nextFloat() < b.level.wit) { to(c, b, QUICK, b.level.quick - 2); break; }
                }
                walk(c, p, far, b);
                if (b.t >= b.need && far < REACH) choose(c, b);
            }
            case QUICK -> { if (far > 2.2) step(c, p, .5f, 0); if (b.t >= b.need) { land(c, b); if (b.state == QUICK) again(c, b); } }
            case HEAVY -> {
                if (far > 2.4) step(c, p, .35f, 0);
                if (b.fake && b.t >= b.need * 2 / 3) { b.fake = false; to(c, b, GUARD, 22); break; }
                if (b.t % 4 == 0) glint(c, b.t >= b.need - 6);
                if (b.t == b.need - 6) Guard.sound(c, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, .8f);
                if (b.t >= b.need) { land(c, b); if (b.state == HEAVY) rest(c, b, b.level.rest + 6); }
            }
            case GUARD -> { if (far > 2.6) step(c, p, .3f, b.side * .2f); if (b.t >= b.need) rest(c, b, b.level.rest / 2); }
            case REEL -> {
                if (b.t % 5 == 0 && c.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CRIT, c.getX(), c.getY() + c.getBbHeight() + .25, c.getZ(), 3, .25, .05, .25, 0);
                if (b.t >= b.need) rest(c, b, 8);
            }
            default -> rest(c, b, 10);
        }
        return true;
    }
    private static void face(Citizen c, ServerPlayer p) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - c.getX()), p.getZ() - c.getZ()));
        c.setYRot(yaw); c.setYBodyRot(yaw); c.getLookControl().setLookAt(p, 90, 60);
    }
    private static void walk(Citizen c, ServerPlayer p, double far, Bout b) {
        if (far > 4.5) { if (c.tickCount % 5 == 0) c.getNavigation().moveTo(p, 1.9); return; }
        c.getNavigation().stop();
        if (b.t % 35 == 0 && c.getRandom().nextBoolean()) b.side = -b.side;
        step(c, p, far > 2.9 ? .8f : far < 2 ? -.6f : 0, b.side * (b.level == Level.EASY ? .15f : .35f));
    }
    /** A step towards the player (or away) and to the side: the walking is the body's own, so walls and ledges hold. */
    private static void step(Citizen c, ServerPlayer p, float ahead, float aside) {
        var to = p.position().subtract(c.position()).multiply(1, 0, 1);
        if (to.lengthSqr() < .01 || !c.onGround()) return;
        to = to.normalize();
        var move = to.scale(ahead * .22).add(to.z * aside * .22, 0, -to.x * aside * .22);
        // Never over an edge.
        if (c.level().noCollision(c, c.getBoundingBox().move(move.normalize().scale(.5)).expandTowards(0, -1.6, 0))) return;
        c.setDeltaMovement(move.x, c.getDeltaMovement().y, move.z);
    }

    private static void to(Citizen c, Bout b, int state, int need) {
        b.state = state; b.t = 0; b.need = need; c.spar(state);
        if (state == QUICK) Guard.sound(c, SoundEvents.PLAYER_ATTACK_WEAK, .8f, .7f);
        if (state == HEAVY) Guard.sound(c, SoundEvents.TRIDENT_RETURN, .8f, .6f);
        if (state == GUARD) Guard.sound(c, SoundEvents.TRIDENT_HIT_GROUND, .35f, 1.4f);
    }
    private static void rest(Citizen c, Bout b, int ticks) { to(c, b, READY, ticks + c.getRandom().nextInt(Math.max(1, b.level.rest / 2))); }
    private static void choose(Citizen c, Bout b) {
        float r = c.getRandom().nextFloat();
        // A raised guard asks for a heavy strike.
        if (b.p.isBlocking() && r < .3f + b.level.wit / 2) to(c, b, HEAVY, b.level.heavy);
        else if (r < .48f) to(c, b, QUICK, b.level.quick);
        else if (r < .76f) { to(c, b, HEAVY, b.level.heavy); b.fake = b.level == Level.HARD && c.getRandom().nextFloat() < .35f; }
        else to(c, b, GUARD, 30 + c.getRandom().nextInt(20));
    }
    /** After a quick hit the better ones like to follow up. */
    private static void again(Citizen c, Bout b) { if (c.getRandom().nextFloat() < b.level.wit * .6f) to(c, b, QUICK, b.level.quick + 1); else rest(c, b, b.level.rest); }
    private static void glint(Citizen c, boolean ripe) {
        double yaw = Math.toRadians(c.getYRot());
        ((ServerLevel) c.level()).sendParticles(ripe ? ParticleTypes.CRIT : ParticleTypes.ENCHANTED_HIT, c.getX() - Math.cos(yaw) * .5, c.getY(1.15), c.getZ() - Math.sin(yaw) * .5, ripe ? 5 : 2, .08, .12, .08, .05);
    }

    // ---- their strike ------------------------------------------------------------------------------------------------

    static void land(Citizen c, Bout b) {
        var p = b.p; boolean heavy = b.state == HEAVY;
        c.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        Guard.sound(c, SoundEvents.PLAYER_ATTACK_SWEEP, .9f, heavy ? .6f : 1.1f);
        if (c.distanceTo(p) > REACH || !c.hasLineOfSight(p)) return;
        b.met = ""; b.touched = false;
        striking = c; landing = b;
        try { p.damageCooldownTime = 0; p.hurtServer((ServerLevel) c.level(), c.damageSources().mobAttack(c), BLOW); } finally { striking = null; landing = null; }
        switch (b.met) {
            case "parry" -> { to(c, b, REEL, OPEN + (heavy ? Guard.HEAVY_REEL : 0)); return; }
            case "dodge" -> { to(c, b, REEL, OPEN - 8); return; }
            case "smashed" -> { rest(c, b, 4); return; }
            default -> {}
        }
        if (b.touched) touched(c, b, heavy);
    }
    private static void touched(Citizen c, Bout b, boolean heavy) {
        var p = b.p;
        if (Moves.winding(p)) { b.slow++; Moves.halt(p); Guard.say(p, "**Too slow!** They hit first", 0xffe07060); }
        else Guard.say(p, "**Touched!**", 0xffe07060);
        b.theirs++; b.touchedAt = b.age; if (heavy) b.byHeavy++; else b.byQuick++;
        Guard.sound(p, SoundEvents.NOTE_BLOCK_BASS.value(), 1, .8f);
        score(c, b);
        // The last touch waits a moment, in case the parry is still on its way.
    }
    /** What the player's guard and dodge report. */
    private static void moved(ServerPlayer p, String move) {
        if (landing != null && landing.p == p) { if (!move.equals("guard") || landing.met.isEmpty()) landing.met = move; return; }
        if (!move.equals("parry") && !move.equals("guard") && !move.equals("dodge") || BOUTS.isEmpty()) return;
        // To this player the blow had not landed yet when they answered it.
        for (var x : BOUTS.entrySet()) {
            var b = x.getValue();
            if (b.p != p || b.age - b.touchedAt > Guard.MOST_LAG) continue;
            b.touchedAt = -100; b.theirs--; score(x.getKey(), b);
            if (!move.equals("guard")) to(x.getKey(), b, REEL, OPEN);
        }
    }

    // ---- the player's strike -----------------------------------------------------------------------------------------

    static void struck(Citizen c, Bout b, float full, boolean heavy) {
        var p = b.p;
        if (b.age < START || b.safe > 0) return;
        if (!heavy && full < .85f || Guard.reeling(p)) {
            b.rushed++; Guard.sound(c, SoundEvents.PLAYER_ATTACK_WEAK, 1, 1);
            if (b.rushed % 3 == 1) c.call("Too soft! Wait for your weapon.", 50);
            return;
        }
        float luck = c.getRandom().nextFloat();
        if (b.state == GUARD && !heavy) {
            b.clanged++; Guard.sound(c, SoundEvents.TRIDENT_HIT_GROUND, 1, 1);
            ((ServerLevel) c.level()).sendParticles(ParticleTypes.CRIT, c.getX(), c.getY(.7), c.getZ(), 8, .3, .3, .3, .2);
            if (b.level == Level.EASY || b.clanged % 3 == 1) c.call("Guard up! Hold attack to break it.", 50);
            if (b.level != Level.EASY) to(c, b, QUICK, b.level.quick - 1);
            return;
        }
        // Awake and on their feet, the better ones see a lone blow coming.
        if (b.state == READY && luck < b.level.wit * (heavy ? 1 : .7f)) {
            if (heavy) { hop(c, p); c.call("I saw that coming!", 50); to(c, b, QUICK, b.level.quick + 2); }
            else { Guard.sound(c, SoundEvents.TRIDENT_HIT_GROUND, 1, 1.1f); to(c, b, GUARD, 16); }
            return;
        }
        b.yours++; b.safe = SAFE;
        boolean broke = b.state == GUARD, stopped = b.state == HEAVY, open = b.state == REEL;
        Guard.sound(c, SoundEvents.PLAYER_ATTACK_STRONG, 1, 1); Guard.sound(c, SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.5f);
        ((ServerLevel) c.level()).sendParticles(ParticleTypes.ENCHANTED_HIT, c.getX(), c.getY(.6), c.getZ(), 12, .25, .3, .25, .2);
        Guard.say(p, broke ? "**Guard broken!** A touch" : stopped ? "**Stopped them!** A touch" : open ? "**Riposte!** A touch" : "**A touch!**", 0xffeac27c);
        hop(c, p);
        if (b.state != QUICK) { if (broke) { Guard.sound(c, SoundEvents.SHIELD_BREAK.value(), 1, .8f); to(c, b, REEL, OPEN); } else rest(c, b, 14); }
        score(c, b);
        if (b.yours >= TOUCHES) end(c, null); else if (b.level == Level.EASY && (broke || stopped || open)) c.call(broke ? "Good! **That's how you open a guard.**" : stopped ? "Yes! **Quick beats heavy.**" : "Well timed!", 45);
    }
    private static void hop(Citizen c, ServerPlayer p) { var away = c.position().subtract(p.position()).multiply(1, 0, 1).normalize(); c.setDeltaMovement(away.x * .35, .2, away.z * .35); c.needsSync = true; }

    // ---- the score ---------------------------------------------------------------------------------------------------

    private static void score(Citizen c, Bout b) {
        b.bar.setName(eternia.text.Emphasis.CHAT.of("**You " + b.yours + "** : **" + b.theirs + " " + c.who().first() + "**"));
        b.bar.setProgress(Math.clamp(.5f + (b.yours - b.theirs) / (2f * TOUCHES), 0, 1));
        b.bar.setColor(b.yours > b.theirs ? BossEvent.BossBarColor.GREEN : b.yours < b.theirs ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }
    /** Called once their last touch can't be answered any more. */
    public static void settle(Citizen c) { if (BOUTS.get(c) instanceof Bout b && b.theirs >= TOUCHES && b.age - b.touchedAt > Guard.lag(b.p)) end(c, null); }

    /** {@code why}: the words when nobody has won. */
    static void end(Citizen c, String why) {
        var b = BOUTS.remove(c);
        if (b == null) return;
        var p = b.p;
        b.bar.removeAllPlayers();
        c.setItemSlot(EquipmentSlot.MAINHAND, b.held);
        c.spar(Citizen.STAND); c.getNavigation().stop();
        if (!p.isRemoved()) Clash.practised(p);
        if (why != null) { c.call(why, 70); return; }
        if (b.yours < TOUCHES && b.theirs < TOUCHES || p.isRemoved()) return;
        String score = b.yours + " : " + b.theirs;
        if (b.yours < TOUCHES) {
            c.call("**" + b.theirs + " : " + b.yours + "** for me. Again?", 80);
            Voice.FOLK.say(score + ", not bad", "Next time, " + advice(b)).by(c).from(c.who().name()).to(p);
            return;
        }
        c.call("**" + b.yours + " : " + b.theirs + "**, you win. Well fought!", 80);
        boolean first = !beaten(p, b.level);
        eternia.fun.Fun.cheer(p, "YOU WON!", "**" + score + "** against **" + c.who().name() + "**", 0xffd866);
        if (!first) return;
        var data = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        data.putInt(WON, wins(p) | 1 << b.level.ordinal()); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        Rewards.give(p, Rewards.satchel(b.level.prize));
        Voice.FOLK.say("You earned this", (b.level == Level.HARD ? "There is **nothing left I can teach you**. Go and find a real opponent." : "**Ask me for a harder fight** when you are ready. There is another prize for it.")).by(c).from(c.who().name()).to(p);
    }
    /** The one thing that would have helped most. */
    static String advice(Bout b) {
        if (b.rushed > b.yours + 2) return "**don't rush.** A swing only counts when your weapon is **ready** again.";
        if (b.clanged > 2) return "when my guard is up, **hold attack** for a **heavy strike**. Quick hits bounce off.";
        if (b.slow > 1) return "don't wind up a heavy strike **right in front of me**. Use it when I guard.";
        if (b.byHeavy > b.byQuick) return "**hit me quickly** while I draw back for a heavy strike. That stops it.";
        return "**right-click** with a sword just before my quick hit, or **dodge** with <" + Moves.KEY + ">. Then hit back at once.";
    }
    /** For tests. */
    static Bout bout(Citizen c) { return BOUTS.get(c); }
}
