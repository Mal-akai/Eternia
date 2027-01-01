package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.power.Hit;
import eternia.progress.Progress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/** Launch test: a half-dragon earns Dragonification, turns, fights another player as a dragon and turns back. CI requires "dragon form OK". */
public final class DragonFormTest {
    private DragonFormTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static boolean near(double a, double b) { return Math.abs(a - b) < .02 * Math.abs(b) + .01; }

    private static float struck(ServerPlayer who, ServerPlayer by, eternia.power.Element element) {
        who.setHealth(who.getMaxHealth()); who.damageCooldownTime = 0; eternia.combat.Clash.fresh(who);   // four single blows, not one burst
        var source = by.damageSources().indirectMagic(by, by);
        Hit.of(source).element(element);
        float before = who.getHealth();
        who.hurtServer((ServerLevel) who.level(), source, 8);
        return before - who.getHealth();
    }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, o = null;
        var at = l.getRespawnData().pos().atY(270);
        for (var b : BlockPos.betweenClosed(at.offset(-7, 0, -7), at.offset(7, 0, 7))) l.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        try {
            p = Mock.join(l, "dragon", at.getX() + .5, at.getY() + 1, at.getZ() + .5);
            o = Mock.join(l, "knight", at.getX() + .5, at.getY() + 1, at.getZ() + 6.5);
            for (var x : new ServerPlayer[] {p, o}) {
                x.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-100);
                x.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-100);   // humans get 2%
                PlayerPoints.journal(x).putString("package", "");   // a random birth ability can soften or dodge a blow
            }
            Birth.set(o, "human");
            PlayerPoints.journal(o).putString("word", "CREATE");   // a Word without an element: a water Word is immune to an ice dragon, and Words are random
            // Earned last: after True Flight, and forty ranks or a free soul.
            PlaytestRace.become(p, "dragon");
            var j = PlayerPoints.journal(p);
            j.putString("skills", String.join(",", PlayerPoints.skills(p).stream().filter(s -> !s.equals(DragonForm.ID)).toList()));
            j.remove("tao"); j.putBoolean("sealed", true);
            check(!RaceSync.unlock(p, DragonForm.ID) && DragonForm.missing(p).contains("True Flight") && DragonForm.missing(p).contains("ranks"), "open from the start");
            PlaytestRace.trainFlight(p);
            check(!RaceSync.unlock(p, DragonForm.ID), "open without any training");
            j.putInt("body", 0x55555555);
            check(PlayerPoints.trained(p) == DragonForm.RANKS && RaceSync.unlock(p, DragonForm.ID), "locked at " + PlayerPoints.trained(p) + " ranks: " + DragonForm.missing(p));
            PlayerPoints.body(p); Physiology.passives(p, "dragon"); PlayerPoints.fill(p); p.setHealth(p.getMaxHealth());
            check(PlayerPoints.manaMax(p) >= 80, "it can never be paid with " + PlayerPoints.manaMax(p) + " mana");

            // No room, no dragon, and nothing paid.
            var walls = java.util.List.of(at.offset(1, 2, 0), at.offset(-1, 2, 0), at.offset(0, 2, 1), at.offset(0, 2, -1), at.offset(0, 3, 0));
            for (var w : walls) l.setBlockAndUpdate(w, Blocks.STONE.defaultBlockState());
            int mana = PlayerPoints.mana(p);
            Progress.smokePress(p, DragonForm.ID);
            check(!DragonForm.in(p) && PlayerPoints.mana(p) == mana, "turned inside a wall");
            for (var w : walls) l.setBlockAndUpdate(w, Blocks.AIR.defaultBlockState());

            float health = p.getMaxHealth(); double bite = p.getAttributeValue(Attributes.ATTACK_DAMAGE), armor = p.getAttributeValue(Attributes.ARMOR);
            var own = Physiology.element(p); var other = own == eternia.power.Element.ICE ? eternia.power.Element.WATER : eternia.power.Element.ICE;
            float foreign = struck(p, o, other), native_ = struck(p, o, own);
            p.setHealth(p.getMaxHealth() / 2);
            Progress.smokePress(p, DragonForm.ID);
            check(DragonForm.in(p) && PlayerPoints.mana(p) < mana, "did not turn");
            check(p.getBbWidth() > 1.9f && p.getBbHeight() > 2.1f, "a dragon is " + p.getBbWidth() + " by " + p.getBbHeight());
            check(p.getAttachments().get(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0, 0).y > 2.8, "the name is inside the dragon's head");
            check(near(p.getMaxHealth(), health * 1.3) && near(p.getHealth(), p.getMaxHealth() / 2), "health " + health + " became " + p.getMaxHealth() + ", now " + p.getHealth());
            check(p.getAttributeValue(Attributes.ATTACK_DAMAGE) > bite * 1.05 && p.getAttributeValue(Attributes.ATTACK_DAMAGE) <= bite * 1.21 && p.getAttributeValue(Attributes.ARMOR) == armor + 4, "bite " + bite + " became " + p.getAttributeValue(Attributes.ATTACK_DAMAGE));
            check(p.mayFly() && Physiology.wings(p), "it cannot fly");
            float half = struck(p, o, own), same = struck(p, o, other);
            check(native_ > 0 && near(half, native_ / 2) && near(same, foreign), "its own element: " + own + " " + native_ + " and " + half + ", another: " + foreign + " and " + same);

            // Breath reaches further than it did, and never takes half of an equal's life.
            p.teleportTo(at.getX() + .5, at.getY() + 1, at.getZ() - 4.5); p.setYRot(0); p.setYHeadRot(0); p.setXRot(5);
            o.teleportTo(at.getX() + .5, at.getY() + 1, at.getZ() + 6.5);
            o.setHealth(o.getMaxHealth()); o.damageCooldownTime = 0; PlayerPoints.fill(p);
            Progress.smokePress(p, "dragon_breath");
            float lost = o.getMaxHealth() - o.getHealth();
            check(lost > 0 && lost < o.getMaxHealth() * .45 && DragonForm.look(p).breaths() == 1, "breath at 11 blocks took " + lost + " of " + o.getMaxHealth());

            // Pressing the key again ends it at once, though it is still recharging.
            Progress.smokePress(p, DragonForm.ID);
            check(!DragonForm.in(p) && p.getBbWidth() < 1 && near(p.getMaxHealth(), health), "did not turn back: in " + DragonForm.in(p) + ", width " + p.getBbWidth() + ", health " + p.getMaxHealth() + " not " + health);
            boolean tired = p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.SLOWNESS); p.removeAllEffects();
            check(near(p.getAttributeValue(Attributes.ATTACK_DAMAGE), bite), "kept a dragon's bite: " + p.getAttributeValue(Attributes.ATTACK_DAMAGE) + " not " + bite);
            check(tired && !Physiology.wings(p), "not worn out, or the wings stayed open");
            Progress.smokePress(p, DragonForm.ID);
            check(!DragonForm.in(p), "no recharge");

            // It ends by itself, and with the race.
            Progress.recharged(p); PlayerPoints.fill(p); check(DragonForm.cast(p), "not a second time");
            Shifts.end("dragon_form", p); DragonForm.tick(p, "dragon"); check(!DragonForm.in(p), "went on without an end");
            check(DragonForm.cast(p), "not a third time");
            PlaytestRace.become(p, "human"); check(!DragonForm.in(p) && !DragonForm.cast(p) && Demon.refused(), "a human stayed a dragon");
            for (String art : java.util.List.of("fire", "light", "darkness", "air", "earth", "lightning", "water", "ice", "thunder", "acid", "psychic", "poison"))
                for (String build : java.util.List.of("tank", "blitzer", "reaver", "powerhouse"))
                    check(DragonFormTest.class.getResource("/assets/eternia/" + eternia.dragonkind.DragonArt.skin(art, build).texture()) != null, "no " + build + " " + art + " dragon");
            return "dragon form OK (" + health + " to " + health * 1.3f + " health, breath " + lost + " at 11 blocks)";
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("dragon form test", e);
            return "dragon form FAILED: " + e.getMessage();
        } finally {
            for (var x : java.util.Arrays.asList(p, o)) if (x != null) { DragonForm.end(x); Mock.leave(x); }
            for (var b : BlockPos.betweenClosed(at.offset(-7, 0, -7), at.offset(7, 4, 7))) l.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        }
    }
}
