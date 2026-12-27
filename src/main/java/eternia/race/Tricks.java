package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.power.Status;
import eternia.progress.Abilities;
import eternia.text.Emphasis;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The common births (GOD/Noxys, 27 Dec 2026): Djinn grant wishes, Fae play tricks, Diablo are beasts. Devils make deals,
 * which every Baron can ({@link SoulDeal}); a Devil does it from birth and earns double. All numbers are PROVISIONAL.
 */
final class Tricks {
    private Tricks() {}
    static final int WISHES = 3, BEAST = 400;

    static Boolean act(ServerPlayer p, String what) {
        return switch (what) {
            case "wish" -> wish(p);
            case "prank" -> prank(p);
            case "beast" -> beast(p);
            default -> null;
        };
    }
    private static void say(ServerPlayer p, String s) { p.sendSystemMessage(Emphasis.CHAT.of(s)); }

    // ---- djinn -------------------------------------------------------------------------------------------------

    enum Wish {
        LIFE("**\"I wish I were not dying.\"** Full health and extra hearts"),
        RICHES("**\"I wish I were rich.\"** A handful of treasure"),
        POWER("**\"I wish I were strong.\"** Strength, speed and resistance for 90 seconds"),
        HOME("**\"I wish I were home.\"** Straight to your bed");
        final String text;
        Wish(String text) { this.text = text; }
    }
    private static final String PICK = "demonWish", DAY = "demonWishDay", USED = "demonWishUsed";
    private static Wish picked(ServerPlayer p) { return Wish.values()[Math.floorMod(PlayerPoints.journal(p).getIntOr(PICK, 0), Wish.values().length)]; }

    static int left(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        return j.getLongOr(DAY, -1) == today(p) ? WISHES - j.getIntOr(USED, 0) : WISHES;
    }
    private static long today(ServerPlayer p) { return p.level().getGameTime() / eternia.life.LifeStory.DAY; }

    /** Grants the chosen wish to whoever they look at, or to themselves. On a 1 it is granted to the letter. */
    private static boolean wish(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        if (p.isShiftKeyDown()) {
            j.putInt(PICK, picked(p).ordinal() + 1);
            PlayerPoints.save(p);
            return Demon.refuse(p, picked(p).text);
        }
        int left = left(p);
        if (left <= 0) return Demon.refuse(p, "{-Three wishes a day. Those are the rules.}");
        var t = Abilities.aimed(p, 8) instanceof ServerPlayer o ? o : p;
        var w = picked(p);
        j.putLong(DAY, today(p)); j.putInt(USED, WISHES - left + 1);
        PlayerPoints.save(p);
        DemonArts.show(t, ParticleTypes.ENCHANT, 50, SoundEvents.EVOKER_PREPARE_WOLOLO, 1.4f);
        if (Demon.roll(p) == 1) { twist(t, w); if (t != p) say(p, "You rolled a **1**. {-Oh, that is going to be funny.}"); }
        else grant(t, w);
        say(p, "**" + (left - 1) + "** of 3 wishes left today. Sneak and cast to change the wish.");
        return true;
    }
    private static void grant(ServerPlayer t, Wish w) {
        switch (w) {
            case LIFE -> { t.setHealth(t.getMaxHealth()); t.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1)); }
            case RICHES -> { for (var s : List.of(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.GOLD_INGOT, 4), new ItemStack(t.getRandom().nextInt(4) == 0 ? Items.DIAMOND : Items.AMETHYST_SHARD, 1))) t.getInventory().placeItemBackInInventory(s, net.minecraft.util.Prediction.SERVER_ONLY); }
            case POWER -> { for (var x : List.of(MobEffects.STRENGTH, MobEffects.SPEED, MobEffects.RESISTANCE)) t.addEffect(new MobEffectInstance(x, 1800, 0)); }
            case HOME -> {
                Possession.leave(t, null);
                t.teleport(t.findRespawnPositionAndUseSpawnBlock(false, net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
            }
        }
        say(t, "{+Your wish is granted.}");
    }
    private static void twist(ServerPlayer t, Wish w) {
        var l = (ServerLevel) t.level();
        switch (w) {
            case LIFE -> { t.setHealth(t.getMaxHealth()); t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 6000)); say(t, "You are not dying. {-Now everyone can see how healthy you are.}"); }
            case RICHES -> { t.getInventory().placeItemBackInInventory(new ItemStack(Items.GOLD_NUGGET, 1), net.minecraft.util.Prediction.SERVER_ONLY); say(t, "You are rich. {-In experience. Here is a nugget.}"); }
            case POWER -> { t.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1800, 1)); t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 1800, 1)); say(t, "You are strong. {-Strong is heavy.}"); }
            case HOME -> { t.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 3)); t.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400)); say(t, "Home is where the heart is. {-Your heart is up there now.}"); }
        }
        l.playSound(null, t.blockPosition(), SoundEvents.WITCH_CELEBRATE, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.2f);
    }

    // ---- fae ---------------------------------------------------------------------------------------------------

    static final int PRANKS = 8;
    private static boolean prank(ServerPlayer p) {
        var t = Abilities.target(p, 16);
        if (t == null) return Demon.refuse(p, "**Look at your victim** within 16 blocks.");
        if (Demon.boss(t)) return Demon.refuse(p, "{-No sense of humour whatsoever.}");
        if (!Legends.takes(p, t)) return true;
        play(p, t, p.getRandom().nextInt(PRANKS));
        return true;
    }
    static void play(ServerPlayer p, LivingEntity t, int which) {
        var l = (ServerLevel) p.level();
        String name = t.getName().getString();
        DemonArts.show(t, ParticleTypes.HAPPY_VILLAGER, 25, SoundEvents.WITCH_CELEBRATE, 1.7f);
        say(p, switch (which) {
            case 0 -> { t.addEffect(new MobEffectInstance(Status.SHRUNK, 300, 1), p); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1), p); yield name + " is **pocket-sized** for 15 seconds."; }
            case 1 -> { t.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 4), p); yield name + " **falls up**."; }
            case 2 -> {
                var a = p.position(); var b = t.position();
                t.teleportTo(a.x, a.y, a.z); p.teleportTo(b.x, b.y, b.z);
                yield "**You swap places** with " + name + ".";
            }
            case 3 -> { t.addEffect(new MobEffectInstance(Status.PARALYSIS, 80, 0), p); t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0), p); l.sendParticles(ParticleTypes.NOTE, t.getX(), t.getY() + 2, t.getZ(), 20, .6, .5, .6, 1); yield name + " **has to dance** for 4 seconds."; }
            case 4 -> {
                for (int i = 0; i < 6; i++) {
                    var c = EntityTypes.CHICKEN.create(l, EntitySpawnReason.EVENT);
                    c.snapTo(t.getX() + l.getRandom().nextDouble() * 3 - 1.5, t.getY() + 5 + i, t.getZ() + l.getRandom().nextDouble() * 3 - 1.5, l.getRandom().nextFloat() * 360, 0);
                    c.setAge(-24000);
                    l.addFreshEntity(c);
                }
                DemonArts.hurt(p, t, 4, eternia.power.Element.NONE);
                yield "It **rains chickens** on " + name + ".";
            }
            case 5 -> { t.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0), p); t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0), p); if (t instanceof net.minecraft.world.entity.Mob m) m.setTarget(null); yield name + " **forgets where they are**."; }
            case 6 -> { t.push(0, 1.1, 0); t.needsSync = true; t.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0), p); DemonArts.hurt(p, t, 6, eternia.power.Element.WIND); yield name + " **meets a spring** in the ground."; }
            default -> { p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1)); t.playSound(SoundEvents.CREEPER_PRIMED, 1f, .5f); if (t instanceof net.minecraft.world.entity.Mob m) m.setTarget(null); yield "Hiss! " + name + " looks behind them, and **you are gone**."; }
        });
        if (t instanceof ServerPlayer o) say(o, "{-You have been pranked} by a Fae.");
    }

    // ---- diablo ------------------------------------------------------------------------------------------------

    private static boolean beast(ServerPlayer p) {
        if (Shifts.has("beast", p)) { Shifts.end("beast", p); say(p, "The beast lies down."); return true; }
        int tier = Demon.tier(p);
        Shifts.put("beast", p, BEAST, Map.of(Attributes.MAX_HEALTH, 4.0 + 2 * tier, Attributes.ATTACK_DAMAGE, 2.0 + tier, Attributes.ARMOR, 2.0 + tier,
            Attributes.MOVEMENT_SPEED, .03, Attributes.SCALE, .3, Attributes.STEP_HEIGHT, .5, Attributes.SAFE_FALL_DISTANCE, 6.0));
        DemonArts.show(p, ParticleTypes.LARGE_SMOKE, 40, SoundEvents.RAVAGER_ROAR, .7f);
        for (var t : Abilities.foes(p, 6)) if (!Demon.boss(t)) t.addEffect(new MobEffectInstance(Status.FEAR, 60, 0), p);
        say(p, "**BEAST FORM for 20 seconds:** {+bigger, faster, tougher}, and {+those near you are afraid}. Cast again to stop.");
        return true;
    }
}
