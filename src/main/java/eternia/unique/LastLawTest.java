package eternia.unique;

import static eternia.unique.UniqueTest.*;

import eternia.dev.Mock;
import eternia.progress.Packages;
import eternia.progress.PowerRarity;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Launch test on a server: the last Mythic and Transcendent abilities ({@link LastLaws}). CI requires "last laws OK". */
public final class LastLawTest {
    private LastLawTest() {}
    /** The skills that hurt whoever stands three or four blocks ahead, without anyone striking a blow. */
    private static final Map<String, String> HARM = Map.ofEntries(
        Map.entry(Sizes.TINY, "45"), Map.entry(Sizes.HOLE, "135"), Map.entry(Glows.DAWN, "15"), Map.entry(Glows.NOVA, "125"), Map.entry(Rusts.TIDE, "235"), Map.entry(Rusts.ACID, "1345"),
        Map.entry(Rusts.FAULT, "1245"), Map.entry(Chases.TAG, "25"), Map.entry(Chases.FATE, "135"), Map.entry(Rushes.METEOR, "345"), Map.entry(Rushes.FORCE, "15"), Map.entry(Rushes.FORGE, "25"));

    private static LivingEntity foe(double side, double ahead) { var f = mob(EntityTypes.HUSK, side, ahead); f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(90); f.setHealth(90); return f; }
    private static void pass(int ticks) { for (int i = 0; i < ticks; i++) { later(1); Laws.tick(); } }
    private static void floor() { for (BlockPos q : BlockPos.betweenClosed(feet.offset(-14, -1, -14), feet.offset(14, -1, 14))) l.setBlock(q, Blocks.STONE.defaultBlockState(), 2); }
    private static Arrow arrow(LivingEntity by, double side, double ahead) { var a = new Arrow(l, home.x + side, home.y + 1, home.z + ahead, new ItemStack(Items.ARROW), null); a.setOwner(by); a.setDeltaMovement(0, 0, -.5); l.addFreshEntity(a); return a; }

    public static String test(ServerLevel level) {
        var at = level.getRespawnData().pos();
        var p = Mock.join(level, "last_laws", at.getX() + .5, level.getMaxY() - 40, at.getZ() + .5);
        try {
            var wrong = alone(p, () -> { every(); each(); });
            return "last laws " + (wrong.isEmpty() ? "OK: " + HARM.size() + " abilities" : "FAILED " + wrong);
        } catch (Throwable t) { return "last laws FAILED stopped: " + t + " at " + List.of(t.getStackTrace()).stream().limit(5).toList(); }
        finally { Mock.leave(p); }
    }

    private static void every() {
        for (String id : HARM.keySet()) {
            check(id + " has five rated skills of its own", () -> {
                var pack = Packages.ALL.get(id); var rarity = id.endsWith("_mythic") ? PowerRarity.MYTHIC : PowerRarity.TRANSCENDENT;
                return pack.rarity().rarity() == rarity && pack.skills().size() == 5 && pack.skills().stream().allMatch(s -> Uniques.is(s.cast()) && PowerRarity.skill(s.id()) != null && PowerRarity.skill(s.id()).rarity() == rarity);
            });
            for (int n = 1; n <= 5; n++) {
                final int skill = n;
                check(id + "_" + n, () -> {
                    floor(); be(id, 1000); eternia.artisans.PlayerPoints.journal(p).putLong("greatWorkAt", System.currentTimeMillis());
                    var a = foe(0, 3); var b = foe(1, 4); a.addEffect(new MobEffectInstance(MobEffects.SPEED, 600)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
                    var bag = p.getInventory(); bag.clearContent(); bag.setItem(9, new ItemStack(Items.RAW_IRON, 5));
                    var pick = new ItemStack(Items.IRON_PICKAXE); pick.setDamageValue(100); bag.setItem(0, pick); bag.setSelectedSlot(0);
                    if (id.equals(Chases.TAG) && skill == 2) { if (!cast(id, 1)) return false; p.teleportTo(home.x, home.y, home.z + .5); }
                    boolean dig = id.equals(Rusts.TIDE) && skill == 4; if (dig) p.setXRot(90);
                    boolean went = cast(id, skill); p.setXRot(0);
                    if (!went) return false;
                    if (dig) { boolean gone = l.getBlockState(feet.below()).isAir(); floor(); return gone; }
                    pass(320); p.setHealth(p.getMaxHealth()); hit(a, p, 1);   // a rule may have left its holder one heart, and never less
                    hit(p, a, 1);
                    boolean hurt = a.getHealth() + b.getHealth() < 178, should = HARM.get(id).indexOf('0' + skill) >= 0;
                    if (should && !hurt) return false;
                    pass(12000);
                    return Rule.ALL.isEmpty() && a.getAttributeValue(Attributes.SCALE) == a.getAttributeBaseValue(Attributes.SCALE) && p.getAttributeValue(Attributes.SCALE) == p.getAttributeBaseValue(Attributes.SCALE)
                        && Rule.lent(p, Attributes.ARMOR, "naked") == 0 && Rule.lent(p, Attributes.FRICTION_MODIFIER, "brakes") == 0;
                });
            }
        }
        p.getInventory().clearContent();
    }

    private static void each() {
        check("fun size makes a foe small and its blows weak", () -> { be(Sizes.TINY, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); return cast(Sizes.TINY, 1) && a.getScale() < .4 && about(hit(a, p, 10), was * .6); });
        check("no big deal holds for everyone", () -> { be(Sizes.TINY, 1000); var a = foe(0, 3); return cast(Sizes.TINY, 3) && hit(p, a, 60) <= 10 && hit(a, p, 18) <= 10; });
        check("gulp swallows arrows and heals", () -> { be(Sizes.HOLE, 1000); var a = foe(0, 5); var x = arrow(a, 0, 4); p.setHealth(5); return cast(Sizes.HOLE, 1) && x.isRemoved() && p.getHealth() >= 8.9; });
        check("the vacuum cleaner brings loose items", () -> {
            be(Sizes.HOLE, 1000); foe(0, 3); var i = new ItemEntity(l, home.x + 8, home.y, home.z, new ItemStack(Items.DIAMOND)); l.addFreshEntity(i);
            boolean ok = cast(Sizes.HOLE, 3) && i.distanceTo(p) < 1; i.discard(); return ok; });
        check("dibs gives all healing to whoever is in the middle", () -> { be(Sizes.HOLE, 1000); var a = foe(0, 4); a.setHealth(40); p.setHealth(5); cast(Sizes.HOLE, 4); a.heal(6); return a.getHealth() == 40 && p.getHealth() >= 10.9; });
        check("nobody walks out of the event horizon", () -> { be(Sizes.HOLE, 1000); var a = foe(0, 12); cast(Sizes.HOLE, 5); Laws.tick(); a.teleportTo(home.x, home.y, home.z + 15); a.setDeltaMovement(0, 0, 0); pass(8); return a.getDeltaMovement().z < -.3; });
        check("dawn shield softens and blinds", () -> { be(Glows.DAWN, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); cast(Glows.DAWN, 2); later(5); return about(hit(a, p, 10), was * .7) && a.hasEffect(MobEffects.BLINDNESS); });
        check("sunscreen shades the caster", () -> { be(Glows.DAWN, 1000); boolean before = Uniques.shaded(p); return cast(Glows.DAWN, 4) && !before && Uniques.shaded(p); });
        check("a supernova leaves a quarter of your health", () -> { be(Glows.NOVA, 1000); eternia.artisans.PlayerPoints.journal(p).putLong("greatWorkAt", System.currentTimeMillis()); foe(0, 3); cast(Glows.NOVA, 5); pass(62); return about(p.getHealth(), p.getMaxHealth() / 4); });
        check("overexposed hurts everyone more", () -> { be(Glows.NOVA, 1000); var a = foe(0, 3); float was = hit(a, p, 6), foe = hit(p, a, 10); cast(Glows.NOVA, 4); return hit(a, p, 6) > was * 1.3 && hit(p, a, 10) > foe * 1.3; });
        check("rust takes armour with each blow and gives it back", () -> {
            be(Rusts.TIDE, 1000); var a = foe(0, 3); a.getAttribute(Attributes.ARMOR).setBaseValue(20); cast(Rusts.TIDE, 1);
            hit(p, a, 1); double one = a.getAttributeValue(Attributes.ARMOR); hit(p, a, 1); double two = a.getAttributeValue(Attributes.ARMOR); pass(900);
            return about(one, 17.6) && about(two, 15.2) && about(a.getAttributeValue(Attributes.ARMOR), 20); });
        check("nobody's armour counts in a birthday suit", () -> { be(Rusts.ACID, 1000); var a = foe(0, 3); a.getAttribute(Attributes.ARMOR).setBaseValue(20); return cast(Rusts.ACID, 2) && a.getAttributeValue(Attributes.ARMOR) == 0; });
        check("one block higher the sea of acid is dry", () -> { be(Rusts.ACID, 1000); var a = foe(0, 3); var b = foe(1, 4); b.teleportTo(home.x + 1, home.y + 1, home.z + 4); cast(Rusts.ACID, 5); pass(60); return a.getHealth() < 80 && b.getHealth() == 90; });
        check("a cracked foe takes more from the next four blows only", () -> {
            be(Rusts.FAULT, 1000); var a = foe(0, 3); float was = hit(p, a, 4); cast(Rusts.FAULT, 1); float now = 0; for (int i = 0; i < 4; i++) now = hit(p, a, 4); return now > was * 1.2 && about(hit(p, a, 4), was); });
        check("cleave goes through armour once", () -> { be(Rusts.FAULT, 1000); var a = foe(0, 3); a.getAttribute(Attributes.ARMOR).setBaseValue(20); float was = hit(p, a, 8); cast(Rusts.FAULT, 3); boolean deep = hit(p, a, 8) > was * 2; Laws.tick(); return deep && about(hit(p, a, 8), was); });
        check("a trophy hunter gets one more of each part", () -> {
            be(Chases.TAG, 1000); var a = foe(0, 3); cast(Chases.TAG, 1); cast(Chases.TAG, 4); a.setHealth(1); hit(p, a, 5);
            var part = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(eternia.hunt.Parts::is).findFirst().orElseThrow();
            var drops = new java.util.ArrayList<>(List.of(new ItemEntity(l, home.x, home.y, home.z, part)));
            var b = mob(EntityTypes.HUSK, 1, 4); Rule.dropsAll(new net.neoforged.neoforge.event.entity.living.LivingDropsEvent(b, l.damageSources().playerAttack(p), drops, true)); int other = drops.size();
            Rule.of(p, Rule.class); cast(Chases.TAG, 4); cast(Chases.TAG, 1); hit(p, b, 1);
            Rule.dropsAll(new net.neoforged.neoforge.event.entity.living.LivingDropsEvent(b, l.damageSources().playerAttack(p), drops, true)); return other == 1 && drops.size() == 2; });
        check("fan mail turns arrows towards the mark", () -> {
            be(Chases.TAG, 1000); var a = foe(6, 6); p.setYRot(-45); boolean marked = cast(Chases.TAG, 1); p.setYRot(0); cast(Chases.TAG, 3);
            var x = arrow(p, 0, 0); x.setDeltaMovement(0, 0, 1); pass(6); double side = x.getDeltaMovement().x; x.discard(); return marked && side > .3; });
        check("everybody hunts the wanted one", () -> { be(Chases.FATE, 1000); var a = foe(0, 3); var b = mob(EntityTypes.VINDICATOR, 2, 4); cast(Chases.FATE, 2); pass(11); return b.getTarget() == a; });
        check("the hot potato goes to whoever is hit", () -> { be(Chases.FATE, 1000); var a = foe(0, 3); cast(Chases.FATE, 3); var x = Rule.of(p, Chases.Potato.class); boolean first = x.it == a; later(20); hit(a, p, 2); boolean mine = x.it == p; later(20); hit(p, a, 2); return first && mine && x.it == a; });
        check("on the tab nothing hurts until the end", () -> { be(Chases.FATE, 1000); var a = foe(0, 3); float was = hit(p, a, 10); a.setHealth(90); cast(Chases.FATE, 4); float now = hit(p, a, 10); pass(141); return now == 0 && about(90 - a.getHealth(), was * .85); });
        check("a date nobody keeps falls on you", () -> { be(Chases.FATE, 1000); foe(0, 3); cast(Chases.FATE, 5); pass(162); return about(p.getHealth(), p.getMaxHealth() * .7); });
        check("arrows go back to whoever sent them", () -> { be(Rushes.METEOR, 1000); var a = foe(0, 7); var x = arrow(a, 0, 4); boolean ok = cast(Rushes.METEOR, 4) && x.getDeltaMovement().z > 1 && x.getOwner() == p; x.discard(); return ok; });
        check("billiards hurts both", () -> { be(Rushes.METEOR, 1000); var a = foe(0, 3); var b = foe(0, 4.5); cast(Rushes.METEOR, 3); pass(3); return a.getHealth() < 80 && b.getHealth() < 80; });
        check("dominoes hurt whoever is in the way", () -> { be(Rushes.FORCE, 1000); var a = foe(0, 3); var b = foe(0, 4); cast(Rushes.FORCE, 2); hit(p, a, 1); pass(2); return b.getHealth() < 85; });
        check("five blows temper you, no more", () -> { be(Rushes.FORGE, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); cast(Rushes.FORGE, 1); for (int i = 0; i < 7; i++) { later(6); hit(p, a, 1); } return about(hit(a, p, 10), was * .65); });
        check("house call mends and pocket furnace smelts", () -> {
            be(Rushes.FORGE, 1000); var bag = p.getInventory(); bag.clearContent(); var pick = new ItemStack(Items.IRON_PICKAXE); pick.setDamageValue(100); bag.setSelectedSlot(0); bag.setItem(0, pick); bag.setItem(9, new ItemStack(Items.RAW_IRON, 30));
            boolean ok = cast(Rushes.FORGE, 3) && bag.getItem(0).getDamageValue() < 70 && cast(Rushes.FORGE, 4); int iron = bag.countItem(Items.IRON_INGOT), raw = bag.countItem(Items.RAW_IRON); bag.clearContent(); return ok && iron == 24 && raw == 6; });
        check("fire heals a living forge", () -> { be(Rushes.FORGE, 1000); cast(Rushes.FORGE, 5); p.setHealth(5); later(12); p.damageCooldownTime = 0; p.hurtServer(l, l.damageSources().onFire(), 4); return p.getHealth() >= 6.9; });
    }
}
