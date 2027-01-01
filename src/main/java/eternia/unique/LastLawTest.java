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
        Map.entry(Rusts.FAULT, "1245"), Map.entry(Chases.TAG, "25"), Map.entry(Chases.FATE, "135"), Map.entry(Rushes.METEOR, "345"), Map.entry(Rushes.FORCE, "15"), Map.entry(Rushes.FORGE, "25"),
        Map.entry(Hushes.BEAT, "145"), Map.entry(Hushes.NOISE, "15"), Map.entry(Hushes.HUSH, "15"), Map.entry(Hushes.QUIET, "15"), Map.entry(Truths.TRUTH, "15"), Map.entry(Truths.VEIL, "1245"),
        Map.entry(Truths.JUDGE, "145"), Map.entry(Truths.EVEN, "145"), Map.entry(Points.MIND, "15"), Map.entry(Points.POINT, "1345"), Map.entry(Points.STROLL, "15"), Map.entry(Points.WIND, "15"),
        Map.entry(Havens.LINE, "125"), Map.entry(Havens.HOLY, "145"), Map.entry(Havens.LEGION, "15"), Map.entry(Havens.BASTION, "35"), Map.entry(Havens.HAVEN, "35"), Map.entry(Havens.MOUNTAIN, "15"),
        Map.entry(Springs.WELL, "5"), Map.entry(Springs.GRACE, "25"), Map.entry(Springs.PAD, "15"), Map.entry(Springs.FLOAT, "15"), Map.entry(Springs.PEACE, "15"), Map.entry(Springs.FEAST, "15"));

    private static LivingEntity foe(double side, double ahead) { var f = mob(EntityTypes.HUSK, side, ahead); f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(90); f.setHealth(90); return f; }
    private static void pass(int ticks) { for (int i = 0; i < ticks; i++) { later(1); Laws.tick(); } }
    private static void floor() { for (BlockPos q : BlockPos.betweenClosed(feet.offset(-14, -1, -14), feet.offset(14, -1, 14))) l.setBlock(q, Blocks.STONE.defaultBlockState(), 2); }
    private static Arrow arrow(LivingEntity by, double side, double ahead) { var a = new Arrow(l, home.x + side, home.y + 1, home.z + ahead, new ItemStack(Items.ARROW), null); a.setOwner(by); a.setDeltaMovement(0, 0, -.5); l.addFreshEntity(a); return a; }

    public static String test(ServerLevel level) {
        var at = level.getRespawnData().pos();
        var p = Mock.join(level, "last_laws", at.getX() + .5, level.getMaxY() - 40, at.getZ() + .5);
        try {
            var wrong = alone(p, () -> { every(); each(); more(); rest(); two(level); });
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
                    if (id.equals(Springs.FEAST) && skill == 3) { l.setBlock(feet.offset(2, -1, 2), Blocks.FARMLAND.defaultBlockState(), 2); l.setBlock(feet.offset(2, 0, 2), ((net.minecraft.world.level.block.CropBlock) Blocks.WHEAT).getStateForAge(7), 2); }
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
                        && Rule.lent(p, Attributes.ARMOR, "naked") == 0 && Rule.lent(p, Attributes.FRICTION_MODIFIER, "brakes") == 0
                        && a.getAttributeValue(Attributes.GRAVITY) == a.getAttributeBaseValue(Attributes.GRAVITY) && p.getAttributeValue(Attributes.GRAVITY) == p.getAttributeBaseValue(Attributes.GRAVITY) && p.getAttributeValue(Attributes.BOUNCINESS) == p.getAttributeBaseValue(Attributes.BOUNCINESS);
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

    // ---- the second twelve ----

    private static float magic(LivingEntity by, LivingEntity at, float n) { if (at instanceof net.minecraft.server.level.ServerPlayer one) eternia.combat.Clash.fresh(one); float was = at.getHealth(); at.damageCooldownTime = 0; at.hurtServer(l, l.damageSources().indirectMagic(by, by), n); return was - at.getHealth(); }
    private static void more() {
        check("a hiccup swallows one blow", () -> { be(Hushes.BEAT, 1000); var a = foe(0, 3); cast(Hushes.BEAT, 1); return hit(a, p, 6) == 0 && hit(a, p, 6) > 0; });
        check("a drum solo grows and being hit costs beats", () -> {
            be(Hushes.BEAT, 1000); var a = foe(0, 3); float was = hit(p, a, 5); cast(Hushes.BEAT, 2); for (int i = 0; i < 5; i++) { later(8); hit(p, a, 1); }
            boolean full = about(hit(p, a, 5), was * 1.4); hit(a, p, 1); return full && Rule.of(p, Hushes.Drums.class).beats == 3; });
        check("every third blow misses", () -> { be(Hushes.BEAT, 1000); var a = foe(0, 3); cast(Hushes.BEAT, 3); return hit(a, p, 2) > 0 && hit(a, p, 2) > 0 && hit(a, p, 2) == 0 && hit(a, p, 2) > 0; });
        check("in airplane mode nobody has skills or magic", () -> { be(Hushes.NOISE, 1000); var a = foe(0, 3); boolean before = Uniques.muted(p) == null; cast(Hushes.NOISE, 2); boolean off = Uniques.muted(p) != null && magic(a, p, 6) == 0 && hit(a, p, 6) > 0; pass(500); return before && off && Uniques.muted(p) == null; });
        check("wrong numbers set monsters on each other", () -> {   // each call picks somebody by chance, you or the other one: about one cast in a thousand never gets it right
            var a = mob(EntityTypes.HUSK, 0, 3); var b = mob(EntityTypes.HUSK, 1, 4); boolean each = false;
            for (int casts = 0; casts < 4 && !each; casts++) { be(Hushes.NOISE, 1000); if (!cast(Hushes.NOISE, 3)) return false; for (int i = 0; i < 12 && !each; i++) { pass(41 / 3); each = a.getTarget() == b || b.getTarget() == a; } }
            return each; });
        check("weapons slip, fists don't", () -> {
            be(Hushes.NOISE, 1000); var a = foe(0, 3); float was = hit(a, p, 6); p.setHealth(p.getMaxHealth()); cast(Hushes.NOISE, 4); a.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); float fist = hit(a, p, 6);
            a.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)); return fist > was * 1.2 && hit(a, p, 6) < was * .6; });
        check("nothing heals in total interference", () -> { be(Hushes.NOISE, 1000); foe(0, 3); cast(Hushes.NOISE, 5); p.setHealth(5); p.heal(5); return p.getHealth() == 5 && Uniques.muted(p) != null; });
        check("the voiceless have no magic, you do", () -> { be(Hushes.HUSH, 1000); var a = foe(0, 3); cast(Hushes.HUSH, 5); return magic(a, p, 6) == 0 && magic(p, a, 6) > 0 && Uniques.muted(p) == null; });
        check("an indoor voice strikes the unaware hard, once", () -> { be(Hushes.HUSH, 1000); var a = foe(0, 3); ((net.minecraft.world.entity.Mob) a).setTarget(null); float was = hit(p, a, 4); ((net.minecraft.world.entity.Mob) a).setTarget(null); cast(Hushes.HUSH, 4); boolean hard = hit(p, a, 4) > was * 2.2; return hard && about(hit(p, a, 4), was); });
        check("a pin drops louder when nobody is near", () -> { be(Hushes.QUIET, 1000); var a = foe(0, 3); cast(Hushes.QUIET, 1); float alone = 90 - a.getHealth(); a.setHealth(90); foe(1, 4); cast(Hushes.QUIET, 1); return about(alone, 2 * (90 - a.getHealth())); });
        check("the loudest is punished, you too", () -> { be(Hushes.QUIET, 1000); var a = foe(0, 3); cast(Hushes.QUIET, 3); hit(p, a, 10); pass(61); return about(p.getMaxHealth() - p.getHealth(), 7); });
        check("nothing hurts in a moment of silence", () -> { be(Hushes.QUIET, 1000); var a = foe(0, 3); cast(Hushes.QUIET, 4); return hit(p, a, 9) == 0 && hit(a, p, 9) == 0 && magic(p, a, 9) == 0; });
        check("a blow breaks the deafening silence", () -> { be(Hushes.QUIET, 1000); var a = foe(0, 3); cast(Hushes.QUIET, 5); pass(21); float one = 90 - a.getHealth(); pass(60); a.setHealth(90); hit(p, a, 1); a.setHealth(90); pass(20); return one > 0 && about(90 - a.getHealth(), one); });
        check("show yourself finds the invisible and a mimic", () -> {
            be(Truths.TRUTH, 1000); var a = foe(0, 6); a.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 600)); var q = feet.offset(3, 0, 3); boolean made = eternia.mimic.MimicTest.hide(l, q);
            cast(Truths.TRUTH, 1); boolean gone = l.getBlockState(q).isAir(); l.getEntitiesOfClass(eternia.mimic.Mimic.class, p.getBoundingBox().inflate(16)).forEach(m -> { m.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED); }); return made && gone && !a.hasEffect(MobEffects.INVISIBILITY) && a.hasEffect(MobEffects.GLOWING); });
        check("ores shine through rock, and go dark again", () -> {
            be(Truths.TRUTH, 1000); var q = feet.offset(2, -3, 2); l.setBlock(q, Blocks.DIAMOND_ORE.defaultBlockState(), 2); cast(Truths.TRUTH, 2); var lit = Rule.of(p, Truths.Lit.class); boolean on = lit != null && lit.lights.size() == 1 && lit.lights.getFirst().isAlive() && lit.lights.getFirst().isCurrentlyGlowing(); var light = on ? lit.lights.getFirst() : null;
            pass(1500); l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); return on && light.isRemoved(); });
        check("trap radar finds a dispenser and a spawner", () -> { be(Truths.TRUTH, 1000); var a = feet.offset(2, -3, 2); var b = feet.offset(-2, -3, 2); l.setBlock(a, Blocks.DISPENSER.defaultBlockState(), 2); l.setBlock(b, Blocks.SPAWNER.defaultBlockState(), 2); cast(Truths.TRUTH, 4); var lit = Rule.of(p, Truths.Lit.class); boolean two = lit != null && lit.lights.size() == 2; Rule.forgetAll(); for (var q : List.of(a, b)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); return two; });
        check("truth hurts more for each good effect", () -> { be(Truths.VEIL, 1000); var a = foe(0, 3); cast(Truths.VEIL, 2); float plain = 90 - a.getHealth(); a.setHealth(90); a.addEffect(new MobEffectInstance(MobEffects.SPEED, 600)); a.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600)); cast(Truths.VEIL, 2); return about((90 - a.getHealth()) / plain, 19 / 11.); });
        check("nobody dodges with nothing up their sleeve", () -> { be(Truths.VEIL, 1000); cast(Truths.VEIL, 3); return p.getAttributeValue(eternia.power.Stats.DODGE) <= 0 && !p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100)); });
        check("a dare leaves those who strike alone", () -> { be(Truths.VEIL, 1000); var a = foe(0, 3); cast(Truths.VEIL, 4); for (int i = 0; i < 5; i++) { pass(12); hit(a, p, .5f); } boolean spared = a.getHealth() == 90; pass(61); return spared && a.getHealth() < 90; });
        check("no barrier stands without lies", () -> { be(Truths.VEIL, 1000); var a = foe(0, 3); a.getAttribute(Attributes.ARMOR).setBaseValue(20); p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 2)); cast(Truths.VEIL, 5); return p.getAbsorptionAmount() == 0 && about(a.getAttributeValue(Attributes.ARMOR), 10); });
        check("what they do to you they get too", () -> { be(Truths.JUDGE, 1000); var a = foe(0, 3); cast(Truths.JUDGE, 2); float n = hit(a, p, 7); pass(2); return n > 0 && a.getHealth() < 90 - n * .5; });
        check("the more foes, the stronger", () -> { be(Truths.JUDGE, 1000); var a = foe(0, 3); foe(1, 4); foe(-1, 4); float was = hit(p, a, 10); cast(Truths.JUDGE, 3); return about(hit(p, a, 10), was * 1.24); });
        check("a trade swaps effects", () -> { be(Truths.JUDGE, 1000); var a = foe(0, 3); a.addEffect(new MobEffectInstance(MobEffects.SPEED, 600)); p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600)); return cast(Truths.JUDGE, 4) && p.hasEffect(MobEffects.SPEED) && !a.hasEffect(MobEffects.SPEED) && a.hasEffect(MobEffects.WEAKNESS) && !p.hasEffect(MobEffects.WEAKNESS); });
        check("a reality check makes a brute plain, for a while", () -> { be(Truths.EVEN, 1000); var a = foe(0, 3); a.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(20); a.getAttribute(Attributes.ARMOR).setBaseValue(20); cast(Truths.EVEN, 1); boolean plain = about(a.getAttributeValue(Attributes.ATTACK_DAMAGE), 3) && about(a.getAttributeValue(Attributes.ARMOR), 2); pass(600); return plain && about(a.getAttributeValue(Attributes.ATTACK_DAMAGE), 20); });
        check("every blow does exactly six", () -> { be(Truths.EVEN, 1000); var a = foe(0, 3); cast(Truths.EVEN, 2); return about(hit(p, a, 60), 6) && about(hit(a, p, 1), 6); });
        check("whoever strikes pays half", () -> { be(Truths.EVEN, 1000); var a = foe(0, 3); cast(Truths.EVEN, 3); float n = hit(p, a, 10); pass(2); return about(p.getMaxHealth() - p.getHealth(), n); });
        check("the healthiest pays", () -> { be(Truths.EVEN, 1000); var a = foe(0, 3); p.setHealth(p.getMaxHealth() / 2); cast(Truths.EVEN, 5); pass(21); return a.getHealth() < 90 && about(p.getHealth(), p.getMaxHealth() / 2); });
        check("a deep breath doubles one blow", () -> { be(Points.MIND, 1000); var a = foe(0, 3); float was = hit(p, a, 5); cast(Points.MIND, 3); later(105); return about(hit(p, a, 5), was * 2) && about(hit(p, a, 5), was); });
        check("eyes on the prize", () -> { be(Points.MIND, 1000); var a = foe(0, 3); var b = foe(3, 1); float was = hit(p, a, 10); cast(Points.MIND, 1); return about(hit(p, a, 10), was * 1.3) && about(hit(p, b, 10), was * .75); });
        check("in the zone heats the forge", () -> { be(Points.MIND, 1000); eternia.progress.Crafts.forged(p); int before = eternia.progress.Crafts.smith(p); boolean ok = cast(Points.MIND, 4) && eternia.progress.Crafts.smith(p) == before + 5; eternia.progress.Crafts.forged(p); return ok; });
        check("tunnel vision spares everyone but the first", () -> { be(Points.POINT, 1000); var a = foe(0, 3); var b = foe(1, 4); cast(Points.POINT, 2); return hit(p, a, 5) > 0 && hit(p, b, 5) == 0 && hit(p, a, 5) > 0; });
        check("point blank hurts most up close", () -> { be(Points.POINT, 1000); var a = foe(0, 2); cast(Points.POINT, 4); float near = 90 - a.getHealth(); a.discard(); var b = foe(0, 13); cast(Points.POINT, 4); return near > (90 - b.getHealth()) * 2; });
        check("blows spoil the single point", () -> { be(Points.POINT, 1000); var a = foe(0, 5); cast(Points.POINT, 5); pass(62); float full = 90 - a.getHealth(); a.setHealth(90); cast(Points.POINT, 5); hit(a, p, 1); hit(a, p, 1); pass(62); return full > 30 && about((90 - a.getHealth()) / full, .6); });
        check("don't blink puts you behind them", () -> { be(Points.STROLL, 1000); var a = foe(0, 5); a.setYRot(180); a.setYHeadRot(180); return cast(Points.STROLL, 1) && p.getZ() > a.getZ() + 1; });
        check("a statue hardly feels it", () -> { be(Points.STROLL, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); cast(Points.STROLL, 2); return !Points.still(p) || about(hit(a, p, 10), was * .3); });
        check("foes stand while you walk", () -> { be(Points.STROLL, 1000); var a = foe(0, 3); cast(Points.STROLL, 5); pass(11); boolean held = a.hasEffect(eternia.power.Status.PARALYSIS); a.removeEffect(eternia.power.Status.PARALYSIS); p.setSprinting(true); pass(21); boolean free = !a.hasEffect(eternia.power.Status.PARALYSIS); p.setSprinting(false); return held && free; });
        check("nothing slows whoever is in no hurry", () -> { be(Points.STROLL, 1000); cast(Points.STROLL, 4); return !p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100)) && p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100)); });
        check("fresh air cures and rests", () -> { be(Points.WIND, 1000); p.addEffect(new MobEffectInstance(MobEffects.POISON, 600)); eternia.world.Exposure.set(p, 2); cast(Points.WIND, 2); boolean ok = !p.hasEffect(MobEffects.POISON) && eternia.world.Exposure.level(p) == 1; eternia.world.Exposure.set(p, 0); return ok; });
        check("a blow spread thin", () -> { be(Points.WIND, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); cast(Points.WIND, 4); float now = hit(a, p, 10); pass(2); return about(now, was * .6) && a.getHealth() < 90; });
        check("no bad effects in a wind of relief", () -> { be(Points.WIND, 1000); cast(Points.WIND, 5); return !p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)) && p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100)); });
    }

    // ---- the last twelve ----

    private static void rest() {
        check("a welcome mat catches whoever steps on it", () -> { be(Havens.LINE, 1000); cast(Havens.LINE, 2); var m = Rule.ALL.getLast(); pass(20); boolean waits = !Rule.ALL.isEmpty(); var a = foe(0, 3); a.teleportTo(m.at.x, m.at.y, m.at.z); pass(2); return waits && a.getHealth() < 90 && a.hasEffect(eternia.power.Status.PARALYSIS); });
        check("a password stops one big blow", () -> { be(Havens.LINE, 1000); var a = foe(0, 3); cast(Havens.LINE, 3); return hit(a, p, 9) == 0 && hit(a, p, 9) > 0 && !p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)) && p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)); });
        check("foes can't stay past the line", () -> { be(Havens.LINE, 1000); var a = foe(0, 3); var x = arrow(a, 0, 5.5); x.setOwner(a); a.teleportTo(home.x, home.y, home.z + 9); cast(Havens.LINE, 4); pass(1); boolean shot = x.getDeltaMovement().z > -.2; x.discard(); a.teleportTo(home.x, home.y, home.z + 4); pass(1); return shot && a.getDeltaMovement().z > .3; });
        check("whoever was hit can't be hit again at once", () -> { be(Havens.HOLY, 1000); var a = foe(0, 3); cast(Havens.HOLY, 2); boolean one = hit(p, a, 5) > 0 && hit(p, a, 5) == 0; later(31); return one && hit(p, a, 5) > 0; });
        check("nobody hits whoever is down", () -> { be(Havens.HOLY, 1000); var a = foe(0, 3); cast(Havens.HOLY, 3); a.setHealth(20); return hit(p, a, 5) == 0; });
        check("nobody dies on hallowed ground", () -> { be(Havens.HOLY, 1000); var a = foe(0, 3); cast(Havens.HOLY, 5); hit(p, a, 500); boolean foe = a.isAlive() && a.getHealth() == 1; hit(a, p, 500); boolean me = p.isAlive() && p.getHealth() == 1; p.setHealth(p.getMaxHealth()); return foe && me; });
        check("a raised banner makes blows harder", () -> { be(Havens.LEGION, 1000); var a = foe(0, 3); float was = hit(p, a, 10); cast(Havens.LEGION, 3); return about(hit(p, a, 10), was * 1.2); });
        check("the legion strikes back", () -> { be(Havens.LEGION, 1000); var a = foe(0, 3); cast(Havens.LEGION, 5); a.setHealth(90); a.teleportTo(home.x, home.y, home.z + 3); hit(a, p, 3); pass(2); return a.getHealth() < 90; });
        check("brick by brick up to six", () -> { be(Havens.BASTION, 1000); var a = foe(0, 3); float was = hit(a, p, 5); cast(Havens.BASTION, 1); for (int i = 0; i < 9; i++) { p.setHealth(p.getMaxHealth()); later(6); hit(a, p, 1); } p.setHealth(p.getMaxHealth()); return about(hit(a, p, 5), was * .4); });
        check("nothing hurts across the drawbridge", () -> { be(Havens.BASTION, 1000); var a = foe(0, 3); var b = foe(0, 13); cast(Havens.BASTION, 4); return hit(p, a, 5) > 0 && hit(p, b, 5) == 0 && hit(b, p, 5) == 0; });
        check("the wall takes it all until it falls", () -> { be(Havens.BASTION, 1000); var a = foe(0, 3); cast(Havens.BASTION, 5); var w = Rule.of(p, Havens.Wall.class); boolean stands = hit(p, a, 20) == 0 && w.left < 120; w.left = 1; hit(a, p, 9); pass(1); return stands && a.getHealth() < 80 && Rule.of(p, Havens.Wall.class) == null; });
        check("under a roof the weather doesn't tire you", () -> { be(Havens.HAVEN, 1000); eternia.world.Exposure.set(p, 3); boolean before = Uniques.weatherproof(p); cast(Havens.HAVEN, 2); boolean ok = !before && Uniques.weatherproof(p) && eternia.world.Exposure.level(p) == 2; eternia.world.Exposure.set(p, 0); return ok; });
        check("a second press comes home, once", () -> { be(Havens.HAVEN, 1000); cast(Havens.HAVEN, 4); later(30); p.teleportTo(home.x + 9, home.y, home.z); String id = Havens.HAVEN + "_4"; boolean went = Uniques.again(p, id); return went && p.position().distanceTo(home) < .5 && !Uniques.again(p, id); });
        check("friends of a haven can't be hurt, its keeper a little", () -> { be(Havens.HAVEN, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); cast(Havens.HAVEN, 5); return about(hit(a, p, 10), was * .6); });
        check("nobody shoots in a cave", () -> { be(Havens.MOUNTAIN, 1000); var a = foe(0, 6); var x = arrow(a, 0, 5); cast(Havens.MOUNTAIN, 2); boolean ok = x.getDeltaMovement().horizontalDistance() < .2 || x.isRemoved(); x.discard(); return ok && a.getAttributeValue(Attributes.GRAVITY) > a.getAttributeBaseValue(Attributes.GRAVITY) * 2; });
        check("thick walls soften what comes from far", () -> { be(Havens.MOUNTAIN, 1000); var a = foe(0, 3); var b = foe(0, 9); float was = hit(b, p, 10); p.setHealth(p.getMaxHealth()); cast(Havens.MOUNTAIN, 3); float far = hit(b, p, 10); p.setHealth(p.getMaxHealth()); return about(far, was * .4) && hit(a, p, 10) > was * .9; });
        check("second wind gives half back", () -> { be(Springs.WELL, 1000); var a = foe(0, 3); cast(Springs.WELL, 2); hit(a, p, 8); float low = p.getHealth(), lost = p.getMaxHealth() - low; pass(401); return about(p.getHealth() - low, lost / 2); });
        check("a save point gives health back", () -> { be(Springs.GRACE, 1000); cast(Springs.GRACE, 1); p.setHealth(4); pass(162); return p.getHealth() == p.getMaxHealth(); });
        check("a big blow is done over, a small one isn't", () -> { be(Springs.GRACE, 1000); var a = foe(0, 3); cast(Springs.GRACE, 3); hit(p, a, 5); pass(32); boolean small = a.getHealth() < 90; a.setHealth(90); hit(p, a, 60); boolean low = a.getHealth() < 65; pass(32); return small && low && a.getHealth() > 88; });
        check("a mulligan costs a quarter", () -> { be(Springs.GRACE, 1000); cast(Springs.GRACE, 4); return about(p.getHealth(), p.getMaxHealth() * .75); });
        check("an airbag opens once", () -> { be(Springs.PAD, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); cast(Springs.PAD, 2); boolean soft = about(hit(a, p, 10), was * .15); p.setHealth(p.getMaxHealth()); return soft && about(hit(a, p, 10), was); });
        check("falling doesn't hurt on a trampoline", () -> { be(Springs.PAD, 1000); cast(Springs.PAD, 3); p.damageCooldownTime = 0; p.hurtServer(l, l.damageSources().fall(), 9); return p.getHealth() == p.getMaxHealth() && p.getAttributeValue(Attributes.BOUNCINESS) > .5; });
        check("half of a blow bounces back", () -> { be(Springs.PAD, 1000); var a = foe(0, 3); float was = hit(a, p, 10); p.setHealth(p.getMaxHealth()); cast(Springs.PAD, 5); a.teleportTo(home.x, home.y, home.z + 3); a.setHealth(90); boolean half = about(hit(a, p, 10), was / 2); pass(2); return half && a.getHealth() < 90; });
        check("everything comes down after weightless world", () -> { be(Springs.FLOAT, 1000); var a = foe(0, 3); cast(Springs.FLOAT, 5); pass(1); boolean light = a.getAttributeValue(Attributes.GRAVITY) < a.getAttributeBaseValue(Attributes.GRAVITY) * .1 && a.getHealth() == 90; pass(181); return light && a.getHealth() < 75; });
        check("whoever yawns wakes when hit", () -> { be(Springs.PEACE, 1000); var a = foe(0, 3); cast(Springs.PEACE, 3); boolean asleep = a.hasEffect(eternia.power.Status.PARALYSIS); hit(p, a, 1); return asleep && !a.hasEffect(eternia.power.Status.PARALYSIS); });
        check("counting to ten heals, a blow breaks it", () -> { be(Springs.PEACE, 1000); var a = foe(0, 6); p.setHealth(5); cast(Springs.PEACE, 4); pass(61); boolean up = p.getHealth() > 7; hit(p, a, 1); pass(2); float now = p.getHealth(); pass(60); return up && p.getHealth() == now; });
        check("monsters keep the peace until your side breaks it", () -> { be(Springs.PEACE, 1000); var a = (net.minecraft.world.entity.Mob) foe(0, 3); cast(Springs.PEACE, 5); a.setTarget(p); boolean calm = a.getTarget() == null && hit(a, p, 5) == 0; hit(p, a, 1); return calm && hit(a, p, 5) > 0; });
        check("harvest home brings crops in and sows again", () -> {
            be(Springs.FEAST, 1000); p.getInventory().clearContent(); var q = feet.offset(2, 0, 2); l.setBlock(q.below(), Blocks.FARMLAND.defaultBlockState(), 2); l.setBlock(q, ((net.minecraft.world.level.block.CropBlock) Blocks.WHEAT).getStateForAge(7), 2);
            boolean ok = cast(Springs.FEAST, 3) && p.getInventory().countItem(Items.WHEAT) >= 1 && l.getBlockState(q).is(Blocks.WHEAT) && !((net.minecraft.world.level.block.CropBlock) Blocks.WHEAT).isMaxAge(l.getBlockState(q)) && refused(Springs.FEAST, 3);
            l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); floor(); p.getInventory().clearContent(); return ok; });
        check("leftovers feed you", () -> { be(Springs.FEAST, 1000); var a = foe(0, 3); cast(Springs.FEAST, 4); p.setHealth(5); a.setHealth(1); hit(p, a, 9); return p.getHealth() >= 7.9; });
    }

    // ---- two players ----

    private static void two(ServerLevel level) {
        var o = Mock.join(level, "last_laws_friend", home.x + 1, home.y, home.z + 3);
        o.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-100); o.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        try {
            check("a ring spares and heals the player next to you", () -> { be(Springs.WELL, 1000); var a = foe(0, 3); o.teleportTo(home.x + 1, home.y, home.z + 3); o.setHealth(10); cast(Springs.WELL, 5); pass(41); return o.getHealth() > 12 && a.getHealth() < 90; });
            check("a foe's ring silences you, a friend's doesn't", () -> { be(Hushes.HUSH, 1000); o.setHealth(o.getMaxHealth()); cast(Hushes.HUSH, 5); boolean free = Uniques.muted(o) == null; hit(o, p, 1); return free && Uniques.muted(o) != null; });
            check("once you two fight, it burns them and heals you alone", () -> { be(Springs.WELL, 1000); Laws.forgetAll(); o.setHealth(o.getMaxHealth()); hit(o, p, 2); cast(Springs.WELL, 5); float was = o.getHealth(); pass(41); return Rule.foe(p, o) && o.getHealth() < was; });
            check("a grudge is over after half a minute, ring or no ring", () -> { be(Springs.WELL, 1000); Laws.forgetAll(); hit(o, p, 2); o.setHealth(o.getMaxHealth()); cast(Springs.WELL, 5); pass(601); eternia.combat.Duel.forgive(); return !Rule.foe(p, o); });
            check("airplane mode holds for both", () -> { be(Hushes.NOISE, 1000); Laws.forgetAll(); cast(Hushes.NOISE, 2); return Uniques.muted(o) != null && Uniques.muted(p) != null; });
            check("friends of a haven can't be hurt", () -> { be(Havens.HAVEN, 1000); Laws.forgetAll(); var a = foe(0, 3); o.setHealth(o.getMaxHealth()); cast(Havens.HAVEN, 5); return hit(a, o, 5) == 0; });
            check("covering a friend costs you", () -> { be(Havens.LEGION, 1000); Laws.forgetAll(); var a = foe(0, 3); o.setHealth(o.getMaxHealth()); float was = hit(a, o, 6); o.setHealth(o.getMaxHealth()); cast(Havens.LEGION, 4); float now = hit(a, o, 6); pass(2); return about(now, was * .4) && p.getHealth() < p.getMaxHealth(); });
        } finally { Mock.leave(o); }
    }
}
