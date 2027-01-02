package eternia.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Part of the launch test: what each boss of the land does that no other boss does, and how players turn it against him. */
final class LandBossTest {
    private LandBossTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static void turn(Boss c, int n) { for (int i = 0; i < n; i++) { c.setOldPosAndRot(); c.tickCount++; c.tick(); } }
    private static LivingEntity golem(ServerLevel w, Vec3 at) { LivingEntity e = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND); e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); e.setHealth(1000); ((net.minecraft.world.entity.Mob) e).setNoAi(true); e.snapTo(at.x, at.y, at.z, 0, 0); w.addFreshEntity(e); return e; }
    @SuppressWarnings("unchecked") private static <T extends Boss> T come(ServerLevel w, Vec3 at, String id) { var c = (T) Bosses.arrive(w, at, BossSpec.ALL.get(id)); turn(c, 45); c.snapTo(at.x, at.y, at.z, 0, 0); return c; }
    private static Boss.Move move(Boss c, String id) { return c.moves().stream().filter(m -> m.id().equals(id)).findFirst().orElseThrow(); }
    private static void blow(Boss c, LivingEntity by, float n) { c.damageCooldownTime = 0; c.hurtServer((ServerLevel) c.level(), c.damageSources().mobAttack(by), n); }

    static String test(ServerLevel w, BlockPos floor) {
        Vec3 at = Vec3.atBottomCenterOf(floor); var p = eternia.dev.Mock.join(w, "land1", at.x, at.y, at.z + 4); LivingEntity foe = null;
        try {
            foe = golem(w, at.add(0, 0, 5));
            // The King hides among his doubles; the real one is the one that falls over.
            Hayfever h = come(w, at, "hayfever"); blow(h, foe, 1); turn(h, 11); h.begin(move(h, "shuffle")); turn(h, 22);
            check(h.now().id().equals("pose") && h.props(w).size() == 3, "he hid as " + h.now() + " with " + h.props(w).size() + " doubles");
            h.props(w).getFirst().hurtServer(w, w.damageSources().mobAttack(foe), 5); check(h.props(w).size() == 2 && !h.stunned(), "a straw man stood, or the King fell with him");
            blow(h, foe, 1); check(h.stunned() && h.props(w).isEmpty(), "found, he did not fall");
            turn(h, 110); h.begin(move(h, "flurry")); turn(h, 2); for (int i = 0; i < 3; i++) h.answered(p, "parry"); turn(h, 40); check(h.stunned(), "three jabs met did not stop him"); h.discard();
            // The Baron eats, grows, and loses it all when he misses.
            Hogwash b = come(w, at, "hogwash"); blow(b, foe, 1); turn(b, 11); foe.snapTo(at.x, at.y, at.z + 14, 0, 0);
            int i = 0; while (b.state() == 0 && i++ < 3000) { turn(b, 1); if (b.position().distanceTo(at) > 14) b.snapTo(at.x, at.y, at.z, 0, 0); foe.setHealth(1000); } check(b.state() == 1 && b.modelScale() > 1.05f, "he never ate");
            b.begin(move(b, "charge")); turn(b, 1); b.answered(p, "dodge"); turn(b, 2); check(b.stunned() && b.state() == 0, "a dodged charge left him standing"); b.discard();
            // A parried tongue is a knot; a full mood is a tantrum.
            foe.snapTo(at.x, at.y, at.z + 5, 0, 0); Kermudgeon k = come(w, at, "kermudgeon"); blow(k, foe, 1); turn(k, 11); k.begin(move(k, "tongue")); turn(k, 3); k.answered(p, "parry"); turn(k, 3); check(k.stunned(), "no knot in his tongue");
            turn(k, 105); for (int q = 0; q < 12; q++) blow(k, foe, 20); int hops = 0; for (i = 0; i < 260; i++) { turn(k, 1); String now = k.now().id(); if (now.equals("hop") && k.ticksIn() == 1) hops++; } check(hops >= 5, "his tantrum was " + hops + " hops"); k.discard();
            // Spines prick back, and are gone after the volley.
            PricklyPete y = come(w, at, "prickly_pete"); foe.snapTo(at.x, at.y, at.z + 2.5, 0, 0); float full = foe.getHealth(); foe.damageCooldownTime = 0; blow(y, foe, 20); float lost = y.getMaxHealth() - y.getHealth(); check(lost > 7 && lost < 9 && foe.getHealth() < full, "spines out, a blow of 20 did " + lost + " and pricked for " + (full - foe.getHealth()));
            turn(y, 11); y.begin(move(y, "volley")); turn(y, 22); check(y.state() == 1, "he kept his spines"); float had = y.getHealth(); blow(y, foe, 20); check(had - y.getHealth() > 19, "bare, a blow of 20 did " + (had - y.getHealth()));
            y.begin(move(y, "duel")); turn(y, 2); blow(y, foe, 1); check(y.now().id().equals("draw"), "he waited while he was hit"); y.answered(p, "dodge"); y.begin(move(y, "draw")); turn(y, 2); y.answered(p, "dodge"); turn(y, 9); check(y.stunned(), "he shot past you and stood"); y.discard();
            // Stones come out one by one, he gets lower, and he puts them back.
            Wobbly o = come(w, at, "wobbly"); double tall = o.getBbHeight(); blow(o, foe, 1); o.knock(w, true); check(o.stones() == 4 && o.getBbHeight() < tall - .4, "a stone out left " + o.stones() + " and a height of " + o.getBbHeight());
            for (int q = 0; q < 3; q++) o.knock(w, true); check(o.stones() == 1 && o.stunned(), "the last stone left him standing"); turn(o, 100); o.begin(move(o, "restack")); turn(o, 58); check(o.stones() == 3, "he stacked up to " + o.stones()); o.discard();
            // His mane halves blows and comes off when he roars; the flowers he sowed bring it back, or shame him when they are all stomped.
            foe.snapTo(at.x, at.y, at.z + 5, 0, 0); Dandelion l = come(w, at, "dandelion"); blow(l, foe, 1); had = l.getHealth(); blow(l, foe, 20); lost = had - l.getHealth(); check(lost > 7 && lost < 11, "under his mane a blow of 20 did " + lost);
            l.begin(move(l, "roar")); turn(l, 40); check(l.state() == 1 && l.props(w).size() >= 3, "his roar sowed " + l.props(w).size()); had = l.getHealth(); blow(l, foe, 20); check(had - l.getHealth() > 19, "bare, a blow of 20 did " + (had - l.getHealth()));
            had = l.getHealth(); for (i = 0; i < 260 && l.state() == 1; i++) { turn(l, 1); foe.setHealth(1000); } check(l.state() == 0 && l.getHealth() > had && l.props(w).isEmpty(), "his mane never grew back");
            l.begin(move(l, "roar")); turn(l, 40); for (var q : l.props(w)) q.hurtServer(w, w.damageSources().mobAttack(foe), 5); check(l.stunned() && l.state() == 1, "no shame without his flowers"); l.discard();
            // Nobody stirs and she nods off; whoever hits her while she looks is pounced on.
            Hootenanny n = come(w, at, "hootenanny"); blow(n, foe, 1); n.begin(move(n, "stare")); turn(n, 86); check(n.stunned(), "she did not nod off"); turn(n, 95); n.begin(move(n, "stare")); turn(n, 40); blow(n, foe, 1); check(n.now().id().equals("swoop"), "hit while she looked, she did " + n.now()); n.discard();
            // Nothing through his front, more in his back, and a stab that misses leaves him stuck.
            Bumbershoot u = come(w, at, "bumbershoot"); blow(u, foe, 1); u.setYRot(0); foe.snapTo(at.x, at.y, at.z + 3, 0, 0); had = u.getHealth(); blow(u, foe, 20); check(had == u.getHealth(), "a blow came through his front");
            foe.snapTo(at.x, at.y, at.z - 3, 0, 0); blow(u, foe, 20); check(had - u.getHealth() > 25, "in his back a blow of 20 did " + (had - u.getHealth())); u.begin(move(u, "poke")); turn(u, 3); u.answered(p, "dodge"); turn(u, 14); check(u.stunned(), "dodged, he was not stuck"); u.discard();
            // She swallows, and blows from inside or out make her choke.
            Snapdragon g = come(w, at, "snapdragon"); foe.snapTo(at.x, at.y, at.z + 4.4, 0, 0); blow(g, foe, 1); g.setYRot(0); foe.damageCooldownTime = 0; g.begin(move(g, "gulp")); turn(g, 21); check(foe.getVehicle() == g && g.now().id().equals("chew"), "she did not swallow: " + g.now());
            for (int q = 0; q < 3; q++) blow(g, foe, 12); check(g.stunned() && foe.getVehicle() == null, "three good blows did not free anyone"); turn(g, 80); foe.snapTo(at.x, at.y, at.z + 4.4, 0, 0); g.setYRot(0); foe.damageCooldownTime = 0; g.begin(move(g, "gulp")); turn(g, 60); check(foe.getVehicle() == null, "she never lets go"); g.discard();
            // On the beat is more, off it is less, and five in a row end the concert.
            foe.snapTo(at.x, at.y, at.z + 5, 0, 0); Morel z = come(w, at, "morel"); blow(z, foe, 1); z.tickCount = 2000; check(z.onBeat() && z.beat(p) && z.beat(p), "2000 is no beat"); z.tickCount = 2010; check(!z.onBeat() && !z.beat(p), "2010 is a beat"); z.tickCount = 2020; for (int q = 0; q < Morel.BRAVO; q++) { check(!z.stunned(), "stunned after " + q); z.beat(p); } check(z.stunned(), "no bravo"); z.discard();
            more(w, at, p, foe); high(w, at, p, foe); top(w, at, p, foe);
            wardrobe(w, at, p);
            return "land bosses OK";
        } finally { eternia.dev.Mock.leave(p); if (foe != null) foe.discard(); w.getEntitiesOfClass(Boss.class, new AABB(floor).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard); }
    }

    /** The third five. */
    private static void high(ServerLevel w, Vec3 at, net.minecraft.server.level.ServerPlayer p, LivingEntity foe) {
        p.snapTo(at.x + 50, at.y, at.z, 0, 0); foe.removeAllEffects();
        // Whoever looks at him turns to stone; whoever looks away doesn't; a raised guard sends it back.
        foe.snapTo(at.x, at.y, at.z + 9, 180, 0); foe.setYHeadRot(180); foe.setHealth(1000); Basil b = come(w, at, "basil"); blow(b, foe, 1); check(b.seen(foe) && b.looks(foe), "he looks at him and it does nothing"); b.begin(move(b, "stare")); for (int i = 0; i < 87; i++) { foe.damageCooldownTime = 0; turn(b, 1); } check(foe.getHealth() < 1000 && !b.stunned(), "his stare did nothing");
        foe.setHealth(1000); foe.setYHeadRot(0); foe.setYRot(0); check(!b.looks(foe), "looking away counts as looking"); b.snapTo(at.x, at.y, at.z, 0, 0); b.begin(move(b, "stare")); turn(b, 87); check(foe.getHealth() == 1000, "he looked away and was hurt"); b.reflected(w); check(b.stunned(), "his own stare did nothing"); turn(b, 5); float had = b.getHealth(); b.discard();
        // The leg he stands on topples him, the other one doesn't.
        foe.setHealth(1000); foe.snapTo(at.x, at.y, at.z + 4, 0, 0); HillBilly g = come(w, at, "billy"); blow(g, foe, 1); g.begin(move(g, "stomp_l")); turn(g, 12); Vec3 leg = g.standing(), other = g.position().scale(2).subtract(leg);
        foe.snapTo(other.x, at.y, other.z, 0, 0); had = g.getHealth(); blow(g, foe, 20); blow(g, foe, 20); check(!g.stunned() && Math.abs(had - g.getHealth() - 28) < 2, "the wrong leg did " + (had - g.getHealth()) + " " + g.now());
        foe.snapTo(leg.x, at.y, leg.z, 0, 0); blow(g, foe, 5); check(!g.stunned() && g.state() == 1, "one hit was enough"); blow(g, foe, 5); check(g.stunned(), "two hits did not topple him"); g.discard();
        foe.snapTo(at.x, at.y, at.z + 4, 0, 0); foe.setHealth(1000); foe.damageCooldownTime = 0; g = come(w, at, "billy"); blow(g, foe, 1); g.begin(move(g, "stomp_r")); for (int i = 0; i < 43; i++) { foe.damageCooldownTime = 0; turn(g, 1); } check(foe.getHealth() < 1000, "his boot did nothing"); g.discard();
        // She hides as soon as somebody fights her; three true hits find her.
        foe.snapTo(at.x, at.y, at.z + 3, 0, 0); MissPlaced c = come(w, at, "missplaced"); check(c.aside() == 0, "hidden before the fight"); blow(c, foe, 1); turn(c, 2); check(c.aside() != 0, "she never hid"); for (int i = 0; i < MissPlaced.HITS; i++) { check(!c.stunned(), "found too soon"); blow(c, foe, 2); } check(c.stunned() && c.aside() == 0, "three hits did not find her"); turn(c, 95); check(c.aside() == 0, "she hid again at once"); blow(c, foe, 1); turn(c, 60); blow(c, foe, 1); turn(c, 80); check(c.aside() != 0, "she never hid again"); c.discard();
        // His ring closes in, hurts who touches it and withers when it is cut.
        foe.snapTo(at.x, at.y, at.z + 4, 0, 0); Barkimedes t = come(w, at, "barkimedes"); blow(t, foe, 1); t.begin(move(t, "roots")); turn(t, 19); check(t.props(w).size() == Barkimedes.BRIARS, "briars: " + t.props(w).size()); double wide = t.ring(); turn(t, 60); check(t.ring() < wide - 1, "the ring stands still at " + t.ring());
        foe.snapTo(at.x + t.ring(), at.y, at.z, 0, 0); foe.setHealth(1000); foe.damageCooldownTime = 0; turn(t, 3); check(foe.getHealth() < 1000, "the briars don't hurt"); foe.snapTo(at.x, at.y, at.z + 4, 0, 0); for (int i = 0; i < Barkimedes.CUT; i++) { check(!t.stunned(), "stunned too soon"); var q = t.props(w).getFirst(); for (int k = 0; k < 4 && !q.isRemoved(); k++) { q.damageCooldownTime = 0; q.hurtServer(w, w.damageSources().mobAttack(foe), 5); } } check(t.stunned() && t.props(w).isEmpty(), "cut, his ring left him " + t.now() + " " + t.props(w).size()); t.discard();
        // The head that breathes in chokes, but only when it is the one that is hit; all three and they fall.
        foe.snapTo(at.x, at.y, at.z + 4, 0, 0); Crowd h = come(w, at, "crowd"); blow(h, foe, 1); int head = 0; for (String id : new String[]{"fire", "frost", "venom"}) { Vec3 d = new Vec3[]{new Vec3(0, 0, 3), new Vec3(3, 0, .3), new Vec3(-3, 0, .3)}[head], no = new Vec3[]{new Vec3(3, 0, .3), new Vec3(-3, 0, .3), new Vec3(0, 0, 3)}[head];
            h.snapTo(at.x, at.y, at.z, 0, 0); h.begin(move(h, id)); h.setTarget(null); turn(h, 4); h.snapTo(at.x, at.y, at.z, 0, 0); check(h.inhaling() == head, id + " inhales " + h.inhaling()); foe.snapTo(at.x + no.x, at.y, at.z + no.z, 0, 0); blow(h, foe, 2); blow(h, foe, 2); turn(h, 1); check(h.inhaling() == head, "the wrong head choked"); h.snapTo(at.x, at.y, at.z, 0, 0); foe.snapTo(at.x + d.x, at.y, at.z + d.z, 0, 0); check(h.at(foe) == head, id + " is at " + h.at(foe)); blow(h, foe, 2); blow(h, foe, 2); turn(h, 2); check(h.inhaling() < 0 && h.stunned() == (head == 2), id + " left them " + h.now()); head++; }
        h.discard(); foe.snapTo(at.x, at.y, at.z + 6, 0, 0); h = come(w, at, "crowd"); foe.setHealth(1000); blow(h, foe, 1); h.begin(move(h, "fire")); for (int i = 0; i < 50; i++) { foe.damageCooldownTime = 0; turn(h, 1); } check(foe.getHealth() < 1000, "its breath did nothing"); h.discard();
        foe.snapTo(at.x, at.y, at.z + 5, 0, 0); foe.removeAllEffects(); foe.clearFire(); foe.setHealth(foe.getMaxHealth());
    }
    /** The last five. */
    private static void top(ServerLevel w, Vec3 at, net.minecraft.server.level.ServerPlayer p, LivingEntity foe) {
        p.snapTo(at.x + 50, at.y, at.z, 0, 0); foe.removeAllEffects(); var hand = w.damageSources().mobAttack(foe);
        // Looked at he is clay, unseen he comes; three of his moves with a blow in them break him.
        foe.snapTo(at.x, at.y, at.z + 8, 180, 0); foe.setHealth(1000); Gnorman g = come(w, at, "gnorman"); blow(g, foe, 1); g.wait = 400; float had = g.getHealth(); blow(g, foe, 20); check(Math.abs(had - g.getHealth() - 20 * Gnorman.CLAY) < .3, "a blow on clay did " + (had - g.getHealth()));
        // On the hook: standing still is no help, running away is. Gnomes on the line make it harder, and fall with him.
        g.begin(move(g, "cast")); turn(g, 21); check(g.caught() == foe && g.now() == move(g, "tug"), "nobody on the hook: " + g.now()); turn(g, 14); check(g.pulled() == 0, "he pulled himself"); for (int i = 0; i < 150 && g.now() == move(g, "tug"); i++) turn(g, 1); check(!g.stunned() && g.caught() == null, "he lost to somebody who stood still"); turn(g, 40);
        foe.snapTo(at.x, at.y, at.z + 5, 180, 0); g.snapTo(at.x, at.y, at.z, 0, 0); g.begin(move(g, "call")); turn(g, 21); check(g.props(w).size() == Gnorman.GNOMES, "gnomes: " + g.props(w).size()); check(g.needed(w) == Gnorman.PULL + Gnorman.GNOMES * Gnorman.EACH, "gnomes don't pull"); turn(g, 30); foe.snapTo(at.x, at.y, at.z + 5, 180, 0); g.snapTo(at.x, at.y, at.z, 0, 0); blow(g, foe, 1); foe.damageCooldownTime = 0; foe.setHealth(1000); g.begin(move(g, "cast")); turn(g, 21); check(g.caught() == foe, "missed at five blocks"); had = g.getHealth();
        for (int i = 0; i < 90 && !g.stunned(); i++) { Vec3 out = foe.position().subtract(g.position()).multiply(1, 0, 1).normalize().scale(.15); foe.snapTo(foe.getX() + out.x, foe.getY(), foe.getZ() + out.z, 180, 0); turn(g, 1); } check(g.stunned() && g.props(w).isEmpty() && g.getHealth() < had, "pulled " + g.pulled() + " of " + g.needed(w) + ", and he stands"); g.discard();
        // A head cut and left grows back as two; cut and burnt it is gone; without heads she is down.
        foe.snapTo(at.x, at.y, at.z + 5, 0, 0); Hydrangea h = come(w, at, "hydrangea"); blow(h, foe, 1); h.cut(w); check(h.heads() == 2 && h.open(), "cut, she has " + h.heads()); turn(h, Hydrangea.WINDOW + 2); check(h.heads() == 4 && !h.open(), "left alone, she grew " + h.heads()); foe.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
        for (int i = 3; i >= 0; i--) { check(!h.stunned(), "down too soon"); h.cut(w); blow(h, foe, 1); turn(h, 2); check(h.heads() == i && !h.open(), "burnt, she has " + h.heads()); } check(h.stunned(), "no heads and she stands"); foe.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); turn(h, 175); check(h.heads() == 3, "after that she has " + h.heads()); had = h.getHealth(); for (int i = 0; i < 2 && !h.open(); i++) { blow(h, foe, 8); turn(h, 2); } check(h.open(), "blows never cut a head"); h.discard();
        // The right stone stuns her and takes a tale; the wrong one hurts whoever hit it; so does no answer.
        foe.snapTo(at.x, at.y, at.z + 5, 0, 0); Ninetales n = come(w, at, "ninetales"); blow(n, foe, 1); n.begin(move(n, "riddle")); turn(n, 17); check(n.props(w).size() == 3 && n.right() != null && n.props(w).stream().allMatch(e -> e.hasCustomName()), "stones: " + n.props(w).size()); n.right().hurtServer(w, hand, 5); check(n.stunned() && n.state() == 1 && n.props(w).isEmpty(), "right, and she is " + n.now());
        for (int i = 0; i < 2; i++) { turn(n, 150); blow(n, foe, 1); n.begin(move(n, "riddle")); turn(n, 17); n.begin(Boss.NONE); n.wait = 400; foe.setHealth(1000); foe.damageCooldownTime = 0; if (i == 0) n.props(w).stream().filter(e -> e != n.right()).findFirst().orElseThrow().hurtServer(w, hand, 5); else { foe.snapTo(at.x, at.y, at.z + 12, 0, 0); for (int k = 0; k < Ninetales.THINK + 2; k++) { if (k % 40 == 0 && k < 210) { blow(n, foe, .01f); foe.setHealth(1000); foe.damageCooldownTime = 0; } turn(n, 1); } } check(foe.getHealth() < 1000 && !n.stunned() && n.props(w).isEmpty(), (i == 0 ? "a wrong answer" : "no answer") + " did nothing"); } n.discard(); foe.removeAllEffects();
        // He throws his head; smashed, he falls; left alone, he gets it back.
        foe.snapTo(at.x, at.y, at.z + 9, 0, 0); foe.setHealth(1000); Horace r = come(w, at, "horace"); blow(r, foe, 1); r.begin(move(r, "throw")); turn(r, 16); check(r.headless() && r.head() != null, "he kept his head"); had = r.getHealth(); blow(r, foe, 20); check(Math.abs(had - r.getHealth() - 7) < .6, "headless, a blow of 20 did " + (had - r.getHealth())); var head = r.head(); for (int i = 0; i < 3; i++) { check(!r.stunned(), "down after " + i); head.damageCooldownTime = 0; head.hurtServer(w, hand, 5); } check(r.stunned() && !r.headless(), "his head smashed, he is " + r.now());
        turn(r, 145); r.begin(move(r, "throw")); turn(r, 16); for (int i = 0; i < 420 && r.headless(); i++) { turn(r, 1); foe.setHealth(1000); blow(r, foe, .01f); } check(!r.headless() && !r.stunned() && r.props(w).isEmpty(), "he never whistled"); r.discard(); foe.clearFire();
        r = come(w, at, "horace"); foe.snapTo(at.x, at.y, at.z + 9, 0, 0); foe.setHealth(1000); foe.damageCooldownTime = 0; blow(r, foe, 1); r.begin(move(r, "gallop")); turn(r, 50); check(foe.getHealth() < 1000, "he rode past"); r.discard();
        // Each plate breaks to its own move, and all four bring him down.
        foe.snapTo(at.x, at.y, at.z + 6, 0, 0); Terry t = come(w, at, "terry"); p.snapTo(at.x + 5, at.y, at.z, 0, 0); blow(t, foe, 1); had = t.getHealth(); blow(t, foe, 20); check(Math.abs(had - t.getHealth() - 20 * (1 - 4 * Terry.STOPS)) < .6, "in full plate a blow of 20 did " + (had - t.getHealth())); t.answered(p, "dodge"); t.answered(p, "dodge"); check(t.plates() == 3 && !t.on(2), "dodges broke " + (4 - t.plates())); t.answered(p, "dodge"); t.answered(p, "parry"); check(!t.on(1), "a parry broke nothing"); t.watched(p, "heavy"); check(t.on(0), "one heavy strike was enough"); t.watched(p, "heavy"); check(!t.on(0) && !t.stunned(), "two heavy strikes broke nothing"); t.watched(p, "plunge"); turn(t, 3); check(t.plates() == 0 && t.stunned(), "bare, he is " + t.now());
        turn(t, 190); had = t.getHealth(); blow(t, foe, 20); check(had - t.getHealth() > 19, "bare, a blow of 20 did " + (had - t.getHealth())); for (int i = 0; i < Terry.BARE + 5 && t.plates() == 0; i++) { turn(t, 1); foe.setHealth(1000); foe.clearFire(); } check(t.plates() == 4, "his plates never came back"); t.discard();
        p.snapTo(at.x + 50, at.y, at.z, 0, 0); foe.snapTo(at.x, at.y, at.z + 5, 0, 0); foe.removeAllEffects(); foe.clearFire(); foe.setHealth(foe.getMaxHealth());
    }
    private static void more(ServerLevel w, Vec3 at, net.minecraft.server.level.ServerPlayer p, LivingEntity foe) {
        // A ball he serves comes back to him, and after two returns it bowls him over.
        foe.snapTo(at.x, at.y, at.z + 9, 0, 0); Rollo r = come(w, at, "rollo"); blow(r, foe, 1); r.begin(move(r, "serve")); int back = 0;
        for (int i = 0; i < 260 && !r.stunned(); i++) { turn(r, 1); foe.setHealth(1000); if (!r.playing() && i > 20) break; if (r.playing() && i > 16 && r.ticksIn() != 15) for (var q : r.props(w)) if (q.distanceTo(foe) < 3) { q.damageCooldownTime = 0; int had = r.rally(); q.hurtServer(w, w.damageSources().mobAttack(foe), 5); if (r.rally() > had) back++; } }
        check(back == 2 && r.stunned() && !r.playing(), back + " returns left him " + r.now()); turn(r, 100); r.begin(move(r, "serve")); turn(r, 95); check(!r.playing() && !r.stunned(), "a ball nobody met never stopped"); r.discard();
        p.snapTo(at.x + 50, at.y, at.z, 0, 0);
        // Behind a hedge nobody is burnt, and she sulks; in the open they are.
        foe.snapTo(at.x, at.y, at.z + 9, 0, 0); Helia h = come(w, at, "helia"); blow(h, foe, 1); h.grow(w, foe); check(h.props(w).size() >= 3, "she grew " + h.props(w).size()); for (var q : h.props(w)) q.snapTo(at.x + 9, at.y, at.z, 0, 0); check(!h.hidden(w, foe), "hidden in the open"); h.props(w).getFirst().snapTo(at.x, at.y, at.z + 7.4, 0, 0); check(h.hidden(w, foe), "a hedge hides nobody");
        foe.setHealth(1000); h.begin(move(h, "noon")); for (int i = 0; i < 90; i++) turn(h, 1); check(foe.getHealth() == 1000 && h.stunned() && h.props(w).isEmpty(), "hidden, he had " + foe.getHealth() + " and she did " + h.now()); turn(h, 120);
        foe.setHealth(1000); blow(h, foe, 1); h.begin(move(h, "noon")); for (int i = 0; i < 90; i++) { foe.damageCooldownTime = 0; turn(h, 1); } check(foe.getHealth() < 1000 && !h.stunned(), "in the open nobody was burnt"); foe.clearFire(); h.discard();
        // The swarm follows one of them, and stings her when she is in the way.
        foe.snapTo(at.x, at.y, at.z + 6, 0, 0); Beatrix b = come(w, at, "beatrix"); blow(b, foe, 1); b.begin(move(b, "decree")); turn(b, 17); check(b.hunting(), "no swarm"); float had = foe.getHealth(); foe.damageCooldownTime = 0; turn(b, 24); foe.damageCooldownTime = 0; turn(b, 20); check(foe.getHealth() < had && b.hunting(), "the swarm never stung");
        b.begin(move(b, "honey")); foe.snapTo(b.getX(), at.y, b.getZ() - 7, 0, 0); for (int i = 0; i < 70 && !b.stunned(); i++) turn(b, 1); check(b.stunned() && !b.hunting(), "led through her, the swarm left her " + b.now()); b.discard();
        // He mends until he burns; his own lantern knocks him down; an emerald buys a pause.
        foe.snapTo(at.x, at.y, at.z + 5, 0, 0); Tollbert t = come(w, at, "tollbert"); blow(t, foe, 60); had = t.getHealth(); turn(t, 60); check(t.getHealth() > had + t.getMaxHealth() * Tollbert.MEND * 2, "he mended " + (t.getHealth() - had)); t.damageCooldownTime = 0; t.hurtServer(w, w.damageSources().indirectMagic(foe, foe), 1); check(t.mends(), "magic burns"); t.igniteForSeconds(1); turn(t, 2); check(!t.mends(), "fire does not burn him"); had = t.getHealth(); t.clearFire(); turn(t, 60); check(t.getHealth() <= had, "burnt, he mended");
        t.begin(move(t, "light")); turn(t, 19); check(t.props(w).size() == 1, "no lantern"); t.props(w).getFirst().hurtServer(w, w.damageSources().mobAttack(foe), 5); check(t.stunned(), "his lantern did nothing"); turn(t, 90); t.begin(move(t, "toll")); var coin = new net.minecraft.world.entity.item.ItemEntity(w, t.getX(), t.getY() + .5, t.getZ() + 2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD)); w.addFreshEntity(coin); turn(t, 15); check(t.stunned() && coin.isRemoved(), "the toll was not taken"); t.discard();
        // Two eyes shut and he is lost; hurt enough he hides, and nothing harms him there.
        foe.snapTo(at.x, at.y, at.z + 5, 0, 0); Escargoliath e = come(w, at, "escargoliath"); blow(e, foe, 1); had = e.getHealth(); blow(e, foe, 20); check(Math.abs(had - e.getHealth() - 14) < 1.5, "a blow of 20 did " + (had - e.getHealth())); e.poke(w); check(!e.stunned() && e.state() == 1, "one eye was enough"); e.poke(w); check(e.stunned(), "two eyes were not"); turn(e, 130);
        for (int i = 0; i < 6; i++) blow(e, foe, 20); for (int i = 0; i < 60 && !e.now().id().equals("spin"); i++) turn(e, 1); check(e.now().id().equals("spin"), "he never hid: " + e.now()); had = e.getHealth(); blow(e, foe, 20); check(e.getHealth() == had, "hurt in his shell"); e.discard();
        foe.snapTo(at.x, at.y, at.z + 5, 0, 0); foe.removeAllEffects(); foe.clearFire();
    }

    private static void put(net.minecraft.server.level.ServerPlayer p, String set) {
        for (var t : BossArmour.SLOTS) { var i = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", set + "_" + t.getName())).getDefaultInstance(); check(i.getItem() instanceof BossArmour.Piece, set + " has no " + t.getName()); p.setItemSlot(t.getSlot(), i); }
        check(BossArmour.of(p) != null, set + " is no set"); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; eternia.combat.Clash.fresh(p);
    }
    /** What each full set does for its wearer. */
    private static void wardrobe(ServerLevel w, Vec3 at, net.minecraft.server.level.ServerPlayer p) {
        LivingEntity foe = golem(w, at.add(0, 0, 2)); p.snapTo(at.x, at.y, at.z, 0, 0); var src = w.damageSources(); var hand = src.mobAttack(foe);
        for (String set : new String[]{"hayfever", "hogwash", "kermudgeon", "prickly_pete", "wobbly", "dandelion", "hootenanny", "bumbershoot", "snapdragon", "morel", "rollo", "helia", "beatrix", "tollbert", "escargoliath", "basil", "billy", "missplaced", "barkimedes", "crowd", "gnorman", "hydrangea", "ninetales", "horace", "terry"}) {
            put(p, set); var trick = BossArmour.of(p); trick.worn(p, w);
            for (var t : BossArmour.SLOTS) { String id = set + "_" + t.getName(); check(LandBossTest.class.getResource("/data/eternia/recipe/boss/" + id + ".json") != null, id + " has no recipe"); check(p.getItemBySlot(t.getSlot()).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.withDefaultNamespace(new String[]{"head", "chest", "leg", "foot"}[t.ordinal()] + "_armor"))), id + " is no armour"); }
            check(LandBossTest.class.getResource("/assets/eternia/geo/armour/" + set + ".geo.json") != null, set + " has no shape");
            switch (set) {
                case "hayfever" -> { check(trick.hurt(p, w, hand, 5) == 0, "no straw"); check(trick.hurt(p, w, hand, 5) == 5, "straw twice"); }
                case "hogwash" -> { p.setHealth(5); trick.ate(p, w); check(p.getHealth() > 8 && p.hasEffect(net.minecraft.world.effect.MobEffects.STRENGTH), "a poor meal"); }
                case "kermudgeon" -> check(p.hasEffect(net.minecraft.world.effect.MobEffects.JUMP_BOOST) && trick.hurt(p, w, src.fall(), 9) == 0, "no frog");
                case "prickly_pete" -> { float h = foe.getHealth(); foe.damageCooldownTime = 0; check(trick.hurt(p, w, hand, 5) == 5 && foe.getHealth() < h, "no prick"); }
                case "wobbly" -> { check(Math.abs(trick.hurt(p, w, hand, 5) - 4) < .01, "no stone"); p.setDeltaMovement(Vec3.ZERO); p.knockback(1, 1, 0, hand, 1, false); check(p.getDeltaMovement().horizontalDistance() < .01, "knocked back"); }
                case "bumbershoot" -> check(Math.abs(trick.hurt(p, w, src.arrow(new net.minecraft.world.entity.projectile.arrow.Arrow(EntityTypes.ARROW, w), foe), 5) - 3) < .01, "no umbrella");
                case "hootenanny" -> check(p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "dark");
                case "snapdragon" -> { p.setHealth(5); trick.beat(p, w, foe); check(p.getHealth() > 8, "no meal"); }
                case "morel" -> { trick.hit(p, w, foe, 10, true); check(Math.abs(trick.hit(p, w, foe, 10, true) - 10.4) < .01, "no tempo"); }
                case "rollo" -> { p.setYRot(180); check(Math.abs(trick.hurt(p, w, hand, 6) - 3) < .01, "no shell on the back"); p.setYRot(0); check(trick.hurt(p, w, hand, 6) == 6, "a shell in front"); }
                case "helia" -> { trick.hurt(p, w, hand, 5); check(foe.isOnFire() && trick.hurt(p, w, src.onFire(), 4) == 2, "no sun"); foe.clearFire(); }
                case "beatrix" -> check(p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED) && p.hasEffect(net.minecraft.world.effect.MobEffects.HASTE), "no court");
                case "tollbert" -> { p.setHealth(4); trick.worn(p, w); check(p.getHealth() > 4, "no troll"); }
                case "escargoliath" -> { LandBosses.give(p, net.minecraft.world.effect.MobEffects.SLOWNESS, 100, 1); trick.worn(p, w); trick.hurt(p, w, hand, 5); check(!p.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS) && foe.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "no slime"); }
                case "basil" -> { trick.worn(p, w); trick.worn(p, w); check(Math.abs(trick.hurt(p, w, hand, 5) - 3) < .01, "no statue"); p.snapTo(at.x + 1, at.y, at.z, 0, 0); trick.worn(p, w); check(trick.hurt(p, w, hand, 5) == 5, "a walking statue"); p.snapTo(at.x, at.y, at.z, 0, 0); }
                case "billy" -> { float h = foe.getHealth(); foe.damageCooldownTime = 0; check(trick.hurt(p, w, src.fall(), 9) == 0 && foe.getHealth() < h, "no landing"); }
                case "missplaced" -> { int missed = 0; for (int i = 0; i < 400; i++) if (trick.hurt(p, w, hand, 5) == 0) missed++; check(missed > 55 && missed < 150, missed + " of 400 missed"); }
                case "barkimedes" -> { var under = net.minecraft.core.BlockPos.containing(at.x, at.y - .5, at.z); var had = w.getBlockState(under); w.setBlockAndUpdate(under, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState()); p.setHealth(4); trick.worn(p, w); check(p.getHealth() > 4, "no roots"); w.setBlockAndUpdate(under, had); }
                case "crowd" -> { check(Math.abs(trick.hurt(p, w, hand, 5) - 2) < .01, "no second head"); check(trick.hurt(p, w, hand, 5) == 5, "three heads at once"); }
                case "gnorman" -> { p.setShiftKeyDown(true); p.setPose(net.minecraft.world.entity.Pose.CROUCHING); trick.worn(p, w); check(p.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY), "seen"); p.setShiftKeyDown(false); p.setPose(net.minecraft.world.entity.Pose.STANDING); }
                case "hydrangea" -> { trick.hurt(p, w, hand, 5); check(!p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "a scratch counts"); check(trick.hurt(p, w, hand, 7) == 7 && p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "nothing grew back"); }
                case "ninetales" -> { int none = 0; for (int i = 0; i < 18; i++) if (trick.hurt(p, w, hand, 5) == 0) none++; check(none == 2, none + " of 18 did nothing"); }
                case "horace" -> { check(trick.hurt(p, w, hand, 5) == 5, "brave too soon"); p.setHealth(5); trick.worn(p, w); check(Math.abs(trick.hurt(p, w, hand, 5) - 3.5) < .01 && p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "no ride"); }
                case "terry" -> check(trick.hurt(p, w, hand, 9) == 9 && Math.abs(trick.hurt(p, w, hand, 20) - 12) < .01, "no carapace");
                default -> { }
            }
            p.removeAllEffects();
        }
        put(p, "morel"); p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY); check(BossArmour.of(p) == null, "three pieces make a set"); foe.discard();
    }
}
