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
            wardrobe(w, at, p);
            return "land bosses OK";
        } finally { eternia.dev.Mock.leave(p); if (foe != null) foe.discard(); w.getEntitiesOfClass(Boss.class, new AABB(floor).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard); }
    }

    private static void put(net.minecraft.server.level.ServerPlayer p, String set) {
        for (var t : BossArmour.SLOTS) { var i = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", set + "_" + t.getName())).getDefaultInstance(); check(i.getItem() instanceof BossArmour.Piece, set + " has no " + t.getName()); p.setItemSlot(t.getSlot(), i); }
        check(BossArmour.of(p) != null, set + " is no set"); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; eternia.combat.Clash.fresh(p);
    }
    /** What each full set does for its wearer. */
    private static void wardrobe(ServerLevel w, Vec3 at, net.minecraft.server.level.ServerPlayer p) {
        LivingEntity foe = golem(w, at.add(0, 0, 2)); p.snapTo(at.x, at.y, at.z, 0, 0); var src = w.damageSources(); var hand = src.mobAttack(foe);
        for (String set : new String[]{"hayfever", "hogwash", "kermudgeon", "prickly_pete", "wobbly", "dandelion", "hootenanny", "bumbershoot", "snapdragon", "morel"}) {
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
                default -> { }
            }
            p.removeAllEffects();
        }
        put(p, "morel"); p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY); check(BossArmour.of(p) == null, "three pieces make a set"); foe.discard();
    }
}
