package eternia.unique;

import static eternia.unique.UniqueTest.about;
import static eternia.unique.UniqueTest.be;
import static eternia.unique.UniqueTest.cast;
import static eternia.unique.UniqueTest.check;
import static eternia.unique.UniqueTest.hit;
import static eternia.unique.UniqueTest.later;
import static eternia.unique.UniqueTest.mob;
import static eternia.unique.UniqueTest.refused;

import eternia.artisans.PlayerPoints;
import eternia.artisans.PlayerWord;
import eternia.power.Status;
import eternia.progress.Packages;
import eternia.progress.PowerRarity;
import eternia.progress.Progress;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Launch test: the Mythic and Transcendent abilities of {@link Laws}, on the stage {@link UniqueTest} builds. */
final class LawTest {
    private LawTest() {}
    private static ServerPlayer p;
    private static ServerLevel l;

    static void run() {
        p = UniqueTest.p; l = UniqueTest.l;
        check("four Mythics and four Transcendents, each with five skills of its own", () ->
            all(PowerRarity.MYTHIC, Borrow.ID, Encore.ID, Simon.ID, Snip.ID) && all(PowerRarity.TRANSCENDENT, No.ID, Even.ID, Sea.ID, Lights.ID));
        check("someone who had the old path gets the new skills on their keys, once", () -> {
            be(Encore.ID, 40); var j = PlayerPoints.journal(p); j.putString("gift", "ability_echo_second_impact_returning_pulse"); j.remove("lawsKept");
            p.setData(Progress.SLOTTED, new java.util.ArrayList<>(List.of("ability_echo_second_impact_echo_tap"))); Laws.welcome(p);
            boolean kept = j.getStringOr("lawsOldGift", "").equals("ability_echo_second_impact_returning_pulse") && j.getStringOr("lawsOldKeys", "").equals("ability_echo_second_impact_echo_tap") && Packages.mastery(p) == 40;
            boolean moved = kept && p.getData(Progress.SLOTTED).contains(Encore.ID + "_1") && !p.getData(Progress.SLOTTED).contains("ability_echo_second_impact_echo_tap") && !Progress.owned(p).contains("ability_echo_second_impact_returning_pulse");
            p.setData(Progress.SLOTTED, new java.util.ArrayList<>()); Laws.welcome(p); return moved && !p.getData(Progress.SLOTTED).contains(Encore.ID + "_1"); });
        borrow(); encore(); simon(); snip(); no(); even(); sea(); lights(); next(); ThirdLawTest.run();
    }
    private static void next(){
        check("five more Mythics and Transcendents use native skills",()->all(PowerRarity.MYTHIC,NextLaws.RAMPART,NextLaws.STAR,NextLaws.SKY,NextLaws.FLEET,NextLaws.SWARM)
            &&all(PowerRarity.TRANSCENDENT,NextLaws.WORLD,NextLaws.SINGULARITY,NextLaws.SOVEREIGN,NextLaws.SEPARATION,NextLaws.MOTION));
        check("rampart stores a blow and releases force; expiry restores the attribute",()->{
            be(NextLaws.RAMPART,1000);var v=foe(0,3);double previous=p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            boolean ok=cast(NextLaws.RAMPART,1)&&p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)>=previous;
            hit(v,p,8);ok&=cast(NextLaws.RAMPART,3)&&v.getDeltaMovement().z>0;
            later(500);Laws.tick(p);return ok&&about(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),previous);
        });
        check("falling star accelerates the owner toward a mark",()->{
            be(NextLaws.STAR,1000);var v=foe(0,5);
            return cast(NextLaws.STAR,1)&&cast(NextLaws.STAR,2)&&p.getDeltaMovement().z>0&&v.getDeltaMovement().horizontalDistance()<.01;
        });
        check("sky reaver fall immunity expires",()->{
            be(NextLaws.SKY,1000);float was=p.getHealth();boolean cast=cast(NextLaws.SKY,1);
            p.hurtServer(l,l.damageSources().fall(),7);boolean held=p.getHealth()==was;
            later(1000);Laws.tick(p);return cast&&held&&!NextLaws.personallyActive(p,NextLaws.SKY);
        });
        check("held aloft weighs nothing, and only as long as it lasts",()->{
            be(NextLaws.SKY,1000);double was=p.getGravity();boolean cast=cast(NextLaws.SKY,3);double held=p.getGravity();
            later(1000);Laws.tick(p);return cast&&held<.0001&&was>0&&Math.abs(p.getGravity()-was)<.0001;
        });
        check("wingless flight keeps the way its owner is really flying",()->{
            be(NextLaws.SKY,1000);boolean cast=cast(NextLaws.SKY,5);
            p.setOnGround(false);p.setKnownMovement(new Vec3(.4,-.3,0));p.setDeltaMovement(Vec3.ZERO);
            for(int i=0;i<5;i++){later(1);Laws.tick(p);}
            boolean ok=cast&&about(p.getDeltaMovement().x,.4)&&about(p.getDeltaMovement().y,-.1);
            p.setKnownMovement(Vec3.ZERO);p.setDeltaMovement(Vec3.ZERO);return ok;
        });
        check("fleet requires stored strides before a burst",()->{
            be(NextLaws.FLEET,1000);return cast(NextLaws.FLEET,1)&&refused(NextLaws.FLEET,2)&&NextLaws.personallyActive(p,NextLaws.FLEET);
        });
        check("swarm spends finite links",()->{
            be(NextLaws.SWARM,1000);var v=foe(0,4);float was=v.getHealth();
            return cast(NextLaws.SWARM,1)&&cast(NextLaws.SWARM,5)&&v.getHealth()<was&&refused(NextLaws.SWARM,5);
        });
        check("worldbreaker pushes occupants outwards",()->{
            be(NextLaws.WORLD,1000);var v=foe(0,4);boolean cast=cast(NextLaws.WORLD,1);Laws.tick();
            return cast&&v.getDeltaMovement().z>0&&NextLaws.fieldActive(p,NextLaws.WORLD);
        });
        check("singularity draws occupants inward",()->{
            be(NextLaws.SINGULARITY,1000);var v=foe(0,4);boolean cast=cast(NextLaws.SINGULARITY,1);Laws.tick();return cast&&v.getDeltaMovement().z<0;
        });
        check("sovereign sky lifts the owner too",()->{
            be(NextLaws.SOVEREIGN,1000);var v=foe(0,4);boolean cast=cast(NextLaws.SOVEREIGN,2);Laws.tick();
            return cast&&v.getDeltaMovement().y>0&&p.getDeltaMovement().y>0;
        });
        check("separation stops damage across the boundary both ways",()->{
            be(NextLaws.SEPARATION,1000);var v=foe(0,10);boolean cast=cast(NextLaws.SEPARATION,1);
            return cast&&hit(v,p,6)==0&&hit(p,v,6)==0;
        });
        check("beyond motion permits one blow per second including the caster",()->{
            be(NextLaws.MOTION,1000);var v=foe(0,4);boolean cast=cast(NextLaws.MOTION,1);
            boolean held=hit(p,v,5)>0&&hit(p,v,5)==0;later(21);return cast&&held&&hit(p,v,5)>0;
        });
    }
    private static boolean all(PowerRarity rarity, String... ids) {
        return List.of(ids).stream().allMatch(x -> { var pack = Packages.ALL.get(x); be(x, 0); boolean one = Packages.skills(p).size() == 1; be(x, 1000);
            return one && Packages.skills(p).size() == 5 && pack.rarity().rarity() == rarity && pack.skills().stream().allMatch(s -> Uniques.is(s.cast()) && PowerRarity.skill(s.id()) != null) && PlayerWord.rollable(pack.word()); });
    }
    /** Something living, armed and hard to kill, so amounts can be compared. */
    private static Vindicator foe(double side, double ahead) {
        var v = mob(EntityTypes.VINDICATOR, side, ahead);
        v.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80); v.setHealth(80);
        return v;
    }
    private static float lost(LivingEntity e) { return e.getMaxHealth() - e.getHealth(); }

    private static void borrow() {
        String id = Borrow.ID;
        be(id, 1000);
        check("borrowed strength is missing where it came from, and goes back", () -> {
            var v = foe(0, 3); double its = v.getAttributeValue(Attributes.ATTACK_DAMAGE), mine = p.getAttributeValue(Attributes.ATTACK_DAMAGE); cast(id, 1);
            boolean moved = about(v.getAttributeValue(Attributes.ATTACK_DAMAGE), its / 2) && about(p.getAttributeValue(Attributes.ATTACK_DAMAGE), mine + its / 2);
            later(900); Laws.tick(p);
            return moved && about(v.getAttributeValue(Attributes.ATTACK_DAMAGE), its) && about(p.getAttributeValue(Attributes.ATTACK_DAMAGE), mine); });
        check("armour and blessings change hands", () -> {
            var v = foe(0, 3); v.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE)); v.getAttribute(Attributes.ARMOR).setBaseValue(6); v.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 1));
            double mine = p.getAttributeValue(Attributes.ARMOR); cast(id, 2);
            return v.getAttributeValue(Attributes.ARMOR) < 0.1 && p.getAttributeValue(Attributes.ARMOR) >= mine + 5.9 && !v.hasEffect(MobEffects.STRENGTH) && p.hasEffect(MobEffects.STRENGTH); });
        check("what the dead lent is gone", () -> { var v = foe(0, 3); double mine = p.getAttributeValue(Attributes.ATTACK_DAMAGE); cast(id, 1); v.kill(l); Laws.tick(p); return Borrow.loans(p) == 0 && about(p.getAttributeValue(Attributes.ATTACK_DAMAGE), mine); });
        check("a caught blow is harmless, and yours to give", () -> {
            var v = foe(0, 3); float plain = hit(p, v, 4); cast(id, 3); boolean safe = hit(v, p, 10) == 0; float given = hit(p, v, 4), after = hit(p, v, 4);
            return safe && given > plain + 5 && Math.abs(after - plain) < 0.5; });
        check("a bite only moves health", () -> { var v = foe(0, 3); p.setHealth(4); cast(id, 4); return lost(v) > 5 && about(p.getHealth(), Math.min(p.getMaxHealth(), 4 + lost(v))); });
        check("everyone lends at once, and leaving returns it all", () -> {
            var a = foe(2, 3); var b = foe(-2, 3); double its = a.getAttributeValue(Attributes.MOVEMENT_SPEED); cast(id, 5);
            boolean took = Borrow.loans(p) == 2 && a.getAttributeValue(Attributes.MOVEMENT_SPEED) < its * 0.75; Uniques.leave(p);
            return took && about(a.getAttributeValue(Attributes.MOVEMENT_SPEED) * 10, its * 10) && b.isAlive() && refusedAlone(id, 5); });
    }
    private static boolean refusedAlone(String id, int n) { for (var e : Laws.foes(p, 30)) e.discard(); return refused(id, n); }

    private static void encore() {
        String id = Encore.ID;
        be(id, 1000);
        check("nothing to repeat, nothing happens", () -> { foe(0, 3); return refused(id, 1) && refused(id, 4) && refused(id, 5); });
        check("the last blow lands again, but an echo is never echoed", () -> {
            var v = foe(0, 3); float first = hit(p, v, 8); cast(id, 1); float once = lost(v); cast(id, 5); float all = lost(v);
            return about(once, first * 2) && about(all, first * 2.6) && refused(id, 1); });
        check("a blow fades", () -> { hit(p, foe(0, 3), 8); later(500); return refused(id, 1); });
        check("others sing along", () -> { var a = foe(0, 3); var b = foe(3, 3); cast(id, 2); float first = hit(p, a, 8); later(20); Laws.tick(); return about(lost(b), first * 0.6) && about(lost(a), first); });
        check("an answer reaches everyone near", () -> { var a = foe(0, 3); var b = foe(3, 3); cast(id, 3); float mine = hit(a, p, 5); return mine > 0 && lost(a) >= mine - 0.05 && about(lost(b), mine); });   // a: the launch script may have left a mirror up that hurts whoever strikes
        check("stuck in its head six times", () -> { var v = foe(0, 3); float first = hit(p, v, 8); cast(id, 4); for (int i = 0; i < 8; i++) { later(30); Laws.tick(); } return about(lost(v), first + 6 * first * 0.35f); });
    }

    private static void simon() {
        String id = Simon.ID;
        be(id, 1000);
        check("frozen: no walking, no striking, and not the same order twice", () -> {
            var v = foe(0, 3); cast(id, 1); boolean held = v.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0 && hit(v, p, 5) == 0; later(300); Laws.tick();
            return held && hit(v, p, 5) > 0 && refused(id, 1) && cast(id, 3) && cast(id, 1); });
        check("come here", () -> { var v = foe(0, 6); cast(id, 2); Laws.tick(); return v.getDeltaMovement().z < -0.2 && hit(v, p, 5) == 0; });
        check("hands up hurts more", () -> { var v = foe(0, 3); float plain = hit(p, v, 8); cast(id, 3); return hit(p, v, 8) > plain * 1.15 && hit(v, p, 5) == 0; });
        check("told to fight, it turns on its friends and never on you", () -> { var a = foe(0, 3); var b = foe(3, 3); cast(id, 4); boolean turned = a.getTarget() == b; a.setTarget(p); return turned && a.getTarget() != p && hit(a, p, 5) == 0 && hit(a, b, 5) > 0; });
        check("Simon didn't say, not to you either", () -> {
            var v = foe(0, 3); cast(id, 5); boolean its = hit(v, p, 5) == 0 && lost(v) > 0; float was = lost(v); boolean mine = hit(p, v, 5) == 0 && lost(v) == was && p.getHealth() < p.getMaxHealth();
            later(400); Laws.tick(); p.setHealth(p.getMaxHealth()); return its && mine && hit(v, p, 5) > 0; });
    }

    private static void snip() {
        String id = Snip.ID;
        be(id, 1000);
        check("cut anger can't find or harm you, until you strike", () -> {
            var v = foe(0, 3); v.setTarget(p); cast(id, 1); v.setTarget(p); boolean lostYou = v.getTarget() == null && hit(v, p, 5) == 0; hit(p, v, 2); v.setTarget(p); return lostYou && v.getTarget() == p && hit(v, p, 5) > 0; });
        check("nothing bad sticks", () -> {
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200)); cast(id, 2); boolean clean = !p.hasEffect(MobEffects.POISON); p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200));
            return clean && !p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.SPEED); });
        check("cut off from help", () -> {
            var v = foe(0, 3); v.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400)); cast(id, 3); float was = v.getHealth(); v.heal(5); v.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400)); boolean off = v.getHealth() == was && v.getActiveEffects().isEmpty();
            later(600); Laws.tick(); v.heal(5); return off && v.getHealth() > was; });
        check("a clean break counts the cut ties", () -> { var v = foe(0, 3); cast(id, 4); float plain = lost(v); v.setHealth(80); cast(id, 5); float was = lost(v); boolean both = Snip.ties(v) == 2; cast(id, 4); return both && lost(v) - was > plain * 1.8; });
    }

    private static void no() {
        String id = No.ID;
        be(id, 1000);
        check("one blow doesn't happen, the next one does, and nothing heals you", () -> {
            var v = foe(0, 3); cast(id, 1); boolean none = hit(v, p, 6) == 0 && v.hasEffect(MobEffects.WEAKNESS); boolean next = hit(v, p, 6) > 0; float was = p.getHealth(); p.heal(3); boolean hoarse = p.getHealth() == was; later(120); p.heal(3);
            return none && next && hoarse && p.getHealth() > was; });
        check("arrows drop, yours too", () -> {
            var a = new net.minecraft.world.entity.projectile.arrow.Arrow(l, p, new ItemStack(Items.ARROW), new ItemStack(Items.BOW)); a.snapTo(p.getX(), p.getY() + 1.5, p.getZ() + 2); a.setDeltaMovement(0, 0, 2); l.addFreshEntity(a);
            cast(id, 2); boolean fell = a.getDeltaMovement().horizontalDistance() < 0.01 && !a.isRemoved(); a.discard(); return fell; });
        check("harm of the last seconds never happened, older harm did", () -> { var v = foe(0, 3); hit(v, p, 4); float old = p.getHealth(); later(200); hit(v, p, 6); boolean hurt = p.getHealth() < old; cast(id, 3); return hurt && about(p.getHealth(), old) && refused(id, 3); });
        check("someone who isn't allowed", () -> { var v = foe(0, 3); var h = mob(EntityTypes.COW, 3, 3); cast(id, 4); v.setTarget(p); boolean ok = hit(v, p, 6) == 0 && hit(v, h, 6) == 0 && v.getTarget() == null; later(400); Laws.tick(); return ok && hit(v, p, 6) > 0; });
        check("no means no, for you as well", () -> {
            var v = foe(0, 3); p.setHealth(10); cast(id, 5); later(110); p.heal(4); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200)); boolean still = hit(v, p, 6) == 0 && hit(p, v, 6) == 0 && p.getHealth() == 10 && !p.hasEffect(MobEffects.SPEED);
            later(300); Laws.tick(); return still && hit(p, v, 6) > 0; });
    }

    private static void even() {
        String id = Even.ID;
        be(id, 1000);
        check("splitting the bill moves health and makes none", () -> { var v = foe(0, 3); p.setHealth(4); float all = p.getHealth() + v.getHealth(); cast(id, 1); return about(Even.part(p), Even.part(v)) && about(p.getHealth() + v.getHealth(), all) && refused(id, 1); });
        check("no sharing with yourself", () -> { foe(0, 3); return refused(id, 2); });
        check("your wolf shares", () -> { var w = mob(EntityTypes.WOLF, 2, 2); w.tame(p); w.setHealth(1); float all = p.getHealth() + 1; cast(id, 2); return about(Even.part(p), Even.part(w)) && about(p.getHealth() + w.getHealth(), all); });
        check("a trade swaps shares, never for the worse", () -> { var v = foe(0, 3); boolean bad = refused(id, 3); p.setHealth(p.getMaxHealth() / 4); cast(id, 3); return bad && about(Even.part(p), 1) && about(Even.part(v), 0.25); });
        check("what one feels, the others half feel, once", () -> { var a = foe(0, 3); var b = foe(3, 3); var c = foe(-3, 3); cast(id, 4); float first = hit(p, a, 8); return about(lost(a), first) && about(lost(b), first / 2) && about(lost(c), first / 2); });
        check("one huge blow shares no more health than its victim had", () -> { var a = foe(0, 3); var weak = mob(EntityTypes.HUSK, 3, 3); float half = weak.getMaxHealth() / 2; cast(id, 4); hit(p, weak, 5000); return !weak.isAlive() && a.isAlive() && lost(a) > 0 && lost(a) <= half * 1.5f; });
        check("everyone even, the total unchanged, nobody dead", () -> {
            var a = foe(0, 3); var b = mob(EntityTypes.COW, 3, 3); b.setHealth(1); p.setHealth(2); float all = a.getHealth() + b.getHealth() + p.getHealth(); cast(id, 5);
            return about(Even.part(a), Even.part(p)) && about(Even.part(b), Even.part(p)) && about(a.getHealth() + b.getHealth() + p.getHealth(), all); });
        check("a boss parts with a tenth", () -> { var v = foe(0, 3); v.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); v.setHealth(200); p.setHealth(1); cast(id, 1); return lost(v) <= 20.1 && lost(v) > 0 && refused(id, 3); });
    }

    private static void sea() {
        String id = Sea.ID;
        be(id, 1000);
        check("drowning on dry land, but not for the undead", () -> { var v = foe(0, 3); cast(id, 1); boolean in = lost(v) > 0 && v.getAirSupply() == 0; v.discard(); mob(EntityTypes.HUSK, 0, 3); return in && refused(id, 1); });
        check("you swim, and get out again", () -> { cast(id, 2); boolean up = p.mayFly() && p.getAbilities().flying; p.hurtServer(l, l.damageSources().fall(), 5); up &= p.getHealth() == p.getMaxHealth(); later(500); Laws.tick(p); return up && !p.mayFly() && !p.getAbilities().flying && p.hasEffect(MobEffects.SLOW_FALLING); });
        check("dragged to your feet", () -> { var v = foe(0, 7); cast(id, 3); return v.getDeltaMovement().z < -0.3 && lost(v) > 0; });
        check("pressure is worse under water", () -> { var v = foe(0, 3); cast(id, 4); float dry = lost(v); v.setHealth(80); cast(id, 1); float was = lost(v); cast(id, 4); return lost(v) - was > dry * 1.4; });
        check("in the sea nobody burns, foes run out of air and you don't", () -> {
            var v = foe(0, 3); cast(id, 5); p.damageCooldownTime = 0; p.hurtServer(l, l.damageSources().lava(), 5); v.damageCooldownTime = 0; v.hurtServer(l, l.damageSources().lava(), 5); boolean wet = lost(v) == 0 && p.getHealth() == p.getMaxHealth();
            Sea.second(); boolean air = lost(v) == 0; for (int i = 0; i < 4; i++) Sea.second(); return wet && air && lost(v) > 0 && p.getHealth() == p.getMaxHealth(); });
    }

    private static void lights() {
        String id = Lights.ID;
        be(id, 1000);
        check("freeze tag: the first blow is double, and frees", () -> { var v = foe(0, 3); float plain = hit(p, v, 6); cast(id, 1); boolean held = v.hasEffect(Status.PARALYSIS) && hit(v, p, 5) == 0; float twice = hit(p, v, 6); return held && about(twice, plain * 2) && !v.hasEffect(Status.PARALYSIS) && hit(v, p, 5) > 0; });
        check("a statue can't be hurt until it moves", () -> { var v = foe(0, 3); cast(id, 2); boolean safe = hit(v, p, 6) == 0; p.teleportTo(p.getX() + 1, p.getY(), p.getZ()); return safe && hit(v, p, 6) > 0; });
        check("a statue that strikes is none", () -> { var v = foe(0, 3); cast(id, 2); hit(p, v, 2); return hit(v, p, 6) > 0; });
        check("green light frees you", () -> { p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 3)); cast(id, 3); return !p.hasEffect(MobEffects.SLOWNESS) && p.hasEffect(MobEffects.SPEED); });
        check("only the moving are caught", () -> { var a = foe(2, 3); var b = foe(-2, 3); a.setDeltaMovement(0.2, 0, 0); b.setDeltaMovement(Vec3.ZERO); b.xo = b.getX(); b.zo = b.getZ(); a.xo = a.getX(); a.zo = a.getZ(); cast(id, 4); return lost(a) > 0 && a.hasEffect(Status.PARALYSIS) && lost(b) == 0; });
        check("red light: whoever moves pays, you too", () -> {
            var a = foe(2, 3); var b = foe(-2, 3); cast(id, 5); Lights.tick(); a.snapTo(a.getX() + 1, a.getY(), a.getZ()); Lights.tick(); boolean green = !Lights.red(p) && lost(a) == 0;
            later(Lights.PHASE + Lights.GRACE + 2); Lights.tick(); a.snapTo(a.getX() + 1, a.getY(), a.getZ()); p.teleportTo(p.getX() + 1, p.getY(), p.getZ()); Lights.tick();
            return green && Lights.red(p) && lost(a) > 0 && lost(b) == 0 && p.getHealth() < p.getMaxHealth() && p.hasEffect(Status.PARALYSIS); });
    }
}

