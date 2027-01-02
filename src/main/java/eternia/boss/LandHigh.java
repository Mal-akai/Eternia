package eternia.boss;

import static eternia.boss.BossItem.aim;
import static eternia.boss.BossItem.foes;
import static eternia.boss.BossItem.harm;
import static eternia.boss.LandBosses.bits;
import static eternia.boss.LandBosses.give;
import static eternia.boss.LandBosses.quiet;
import static eternia.boss.LandBosses.ready;
import static eternia.boss.LandBosses.sound;
import static eternia.boss.LandBosses.wear;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import eternia.power.Vfx;

/** The fourth five bosses of the land, for the strong: peaks, hills, dark woods, old woods and high savannas. */
final class LandHigh {
    private LandHigh() {}
    static void all() { peaks(); hills(); darkWoods(); oldWoods(); plateaus(); }

    private static void peaks() {
        var b = BossSpec.of("basil", "Basil", "The Stone Stare").level(61).body(Basil::new, 2.6f, 3f).color(0xffc040)
            .arrives(Place.land(x -> x.is(Biomes.STONY_PEAKS) || x.is(Biomes.WINDSWEPT_GRAVELLY_HILLS) || x.is(Biomes.STONY_SHORE) || x.is(Biomes.WINDSWEPT_HILLS)), "The statues here look surprised", "**Something with eight legs** and two very bad eyes is sunning itself to the **{way}**.")
            .codex("A basilisk who smells lovely. He **stares**, and whoever looks back {-turns to stone} for a moment and is hurt badly. His scales stop 30% of every blow.",
                "{+look away when he stares}, or step behind him. Better: {+look at him with your guard up}, sword or shield, and hold it for a second. His own stare comes back and **he** is the statue, stunned for 6 seconds. Jump his ring, and keep out of his poison.",
                "on **stony peaks, windswept hills and stony shores**. Calm until you hit him.", "**Stone Cold Stare**. Turn whoever you look at to stone for 4 seconds.", "Stony peaks and windswept hills");
        b.special("stone_cold_stare", "Because somebody said so.", List.of("Use: whoever you look at, up to 20 blocks away, can barely", "move for 4 seconds and takes " + (int) b.gear(15) + " damage. Every 20 seconds."), 400, (p, w, s) -> {
            LivingEntity e = aim(p, 20); if (e == null) return false; Vec3 from = p.getEyePosition(), to = e.position().add(0, e.getBbHeight() * .6, 0).subtract(from); SpellFx.spawn(w, from, SpellFx.BEAM, 0xffb82a, .3f, 9, to, (float) to.length(), Vfx.Theme.LIGHT);
            harm(p, e, (float) b.gear(15), Element.EARTH); give(e, MobEffects.SLOWNESS, e instanceof ServerPlayer ? 30 : 80, e instanceof ServerPlayer ? 2 : 5, p); give(e, MobEffects.WEAKNESS, 80, 0, p); bits(w, e.position().add(0, 1, 0), Blocks.STONE, 60, .5); sound(w, p, SoundEvents.STONE_PLACE, 2, .5f); return true;
        });
        b.material("basilisk_scale", Rarity.RARE, "Do not use as a mirror. Do use as a mirror.");
        b.material("giant_basil_leaf", Rarity.UNCOMMON, "He grows it himself. On himself.");
        b.material("lidded_eye", Rarity.RARE, "Still looking for an argument.");
        b.weapon("pesto_mortem", 1.7, 1700, Rarity.RARE, BossSpec.mends("basil"), "Best served cold.", List.of("A full hit from behind does", "40% more damage."), (p, w, foe, full) -> { if (!full || foe.getLookAngle().multiply(1, 0, 1).normalize().dot(p.position().subtract(foe.position()).multiply(1, 0, 1).normalize()) > -.2) return; foe.damageCooldownTime = 0; harm(p, foe, (float) b.gear(7.6), Element.EARTH); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1, foe.getZ(), 16, .3, .5, .3, .3); });
        b.charge("pesto_change_o", "Abracadelicious.", List.of("Use: fills you up, ends every bad effect", "and heals 4 hearts."), 40, (p, w, s) -> { for (var e : List.copyOf(p.getActiveEffects())) if (!e.getEffect().value().isBeneficial()) p.removeEffect(e.getEffect()); p.getFoodData().eat(20, .8f); p.heal(8); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, 1); return true; });
    }

    private static void hills() {
        var b = BossSpec.of("billy", "Hill Billy", "The Hill Giant").level(65).body(HillBilly::new, 2.6f, 6f).color(0xf0c070)
            .arrives(Place.land(x -> x.is(Biomes.WINDSWEPT_HILLS) || x.is(Biomes.WINDSWEPT_FOREST) || x.is(Biomes.MEADOW) || x.is(Biomes.GROVE)), "That hill wasn't there yesterday", "**A hill with a house on it** has stood up to the **{way}**.")
            .codex("A giant who slept so long that somebody built a house on him. They still live there. His boots stop 30% of every blow.",
                "{+when he lifts a foot, hit the other leg}. It glitters. **Two hits** in time and he topples, stunned for over 6 seconds. Hit the wrong side and you are under the boot. {-His stomp and his club go through a guard}: dodge them, jump the ring, and don't stand still when rocks fall.",
                "on **windswept hills, meadows and groves**. Calm until you hit him.", "**Put Your Foot Down**. Stamp so hard that everyone near you is thrown.", "Windswept hills and meadows");
        b.special("put_your_foot_down", "And that's final.", List.of("Use: a giant stamp: " + (int) b.gear(16) + " damage to foes within 7 blocks,", "who fly into the air. Every 15 seconds."), 300, (p, w, s) -> {
            for (LivingEntity e : foes(p, 7)) if (harm(p, e, (float) b.gear(16), Element.EARTH) && !Bosses.is(e)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.4).add(0, .8, 0));
            for (int i = 0; i < 20; i++) { double a = i * Math.PI / 10; bits(w, p.position().add(Math.cos(a) * 4, .3, Math.sin(a) * 4), Blocks.ROOTED_DIRT, 10, .7); } sound(w, p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .6f); return true;
        });
        b.material("giant_denim", Rarity.RARE, "One pocket sleeps four.");
        b.material("piece_of_the_hill", Rarity.UNCOMMON, "Mostly worms and a view.");
        b.material("somebodys_house", Rarity.RARE, "They were out. They will have questions.");
        b.weapon("clubhouse", 1.0, 1900, Rarity.RARE, BossSpec.mends("billy"), "Members only.", List.of("A full hit throws foes up, and hits", "all others within 3 blocks for " + (int) b.gear(8) + "."), (p, w, foe, full) -> { if (!full) return; if (!Bosses.is(foe)) Boss.shove(foe, new Vec3(0, .6, 0)); for (LivingEntity e : foes(p, 9)) if (e != foe && e.distanceTo(foe) < 3) harm(p, e, (float) b.gear(8), Element.EARTH); bits(w, foe.position().add(0, .3, 0), Blocks.OAK_PLANKS, 30, .9); sound(w, p, SoundEvents.MACE_SMASH_GROUND, 1, .8f); });
        b.charge("hill_of_beans", "It doesn't amount to much. Oh wait.", List.of("Use: fills you up, and you hit harder", "for 2 minutes."), 20, (p, w, s) -> { p.getFoodData().eat(20, .8f); give(p, MobEffects.STRENGTH, 2400, 1); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, .8f); return true; });
    }

    private static void darkWoods() {
        var b = BossSpec.of("missplaced", "Miss Placed", "The Lost Cat").level(69).body(MissPlaced::new, 1.7f, 2.6f).color(0xb8a8ff)
            .arrives(Place.land(x -> x.is(Biomes.DARK_FOREST) || x.is(Biomes.PALE_GARDEN) || x.is(Tags.Biomes.IS_TAIGA)).when(Place.NIGHT), "There are posters on the trees", "**LOST CAT. Purple. Large.** Last seen to the **{way}**, or a little to the left of it.")
            .codex("A cat from somewhere between here and there. You see her **three blocks from where she is**, and your sword goes through nothing at all.",
                "{+hit her shadow, not her}. Her **shadow, her footprints and the circles** of her blows show the true place. **Three true hits** and the trick breaks: she is stunned, and for 10 seconds you see her as she is. When she vanishes, {+turn around}: she comes out behind you.",
                "in **dark forests, pale gardens and taigas by night**. Calm until you hit her.", "**Cat out of the Bag**. Be behind whoever you look at, claws first.", "Dark forests and taigas, at night");
        b.special("cat_out_of_the_bag", "She was in there the whole time.", List.of("Use: you appear behind whoever you look at, up to 20", "blocks away, and hit it for " + (int) b.gear(14) + " damage. Every 12 seconds."), 240, (p, w, s) -> {
            LivingEntity e = aim(p, 20); if (e == null) return false; Vec3 back = e.getLookAngle().multiply(-1, 0, -1); if (back.lengthSqr() < .01) back = new Vec3(0, 0, 1); Vec3 q = e.position().add(back.normalize().scale(1.2 + e.getBbWidth() * .5)); q = new Vec3(q.x, Place.floor(w, q, 3, 4), q.z);
            if (Math.abs(q.y - e.getY()) > 3 || !w.noCollision(p, p.getBoundingBox().move(q.subtract(p.position())))) return false;
            w.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, .4, .8, .4, .3); Vec3 to = e.position().subtract(q); p.teleportTo(w, q.x, q.y, q.z, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90, 0, true); w.sendParticles(ParticleTypes.PORTAL, q.x, q.y + 1, q.z, 40, .4, .8, .4, .3); harm(p, e, (float) b.gear(14), Element.DARKNESS); sound(w, p, SoundEvents.ENDERMAN_TELEPORT, 1, 1.5f); return true;
        });
        b.material("shadow_fur", Rarity.RARE, "It sheds. Mostly next to you.");
        b.material("somebodys_key", Rarity.UNCOMMON, "Front door? Diary? Nobody knows.");
        b.material("if_found_collar", Rarity.RARE, "The address has been chewed off.");
        b.weapon("claw_and_order", 2.3, 1600, Rarity.RARE, BossSpec.mends("missplaced"), "Dun dun.", List.of("Every third full hit strikes", "a second time for " + (int) b.gear(9) + " damage."), (p, w, foe, full) -> { if (!full) return; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_claws", 0) + 1; kept.putInt("eternia_claws", n % 3); if (n < 3) return; foe.damageCooldownTime = 0; harm(p, foe, (float) b.gear(9), Element.DARKNESS); w.sendParticles(ParticleTypes.SWEEP_ATTACK, foe.getX(), foe.getY() + 1, foe.getZ(), 3, .4, .4, .4, 0); });
        b.charge("saucer_of_moonmilk", "Warm. Glowing. Slightly lapped.", List.of("Use: you are invisible and see in the dark", "for 1 minute, and run faster."), 20, (p, w, s) -> { give(p, MobEffects.INVISIBILITY, 1200, 0); give(p, MobEffects.NIGHT_VISION, 1200, 0); give(p, MobEffects.SPEED, 1200, 1); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, 1.2f); return true; });
    }

    private static void oldWoods() {
        var b = BossSpec.of("barkimedes", "Barkimedes", "The Old Wood").level(73).body(Barkimedes::new, 2.9f, 6.6f).color(0xf0a040)
            .arrives(Place.land(x -> x.is(Biomes.OLD_GROWTH_PINE_TAIGA) || x.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || x.is(Biomes.OLD_GROWTH_BIRCH_FOREST) || x.is(Biomes.DARK_FOREST) || x.is(Tags.Biomes.IS_JUNGLE)), "The oldest tree has had an idea", "**A tree with reading glasses** is looking for a place to stand to the **{way}**.")
            .codex("He thinks best in his birdbath, and he has thought of a way to get rid of you. A **ring of briars** grows around the fight and {-closes in}. His bark stops 35% of every blow, but not fire.",
                "{+cut the briars first}. They are his own roots: **four** of them gone and the ring withers, and he is stunned for 6 seconds. {-The thorns hurt and throw you back in}, so strike them from a step away. His lever goes through a guard: step to the side. Jump the water.",
                "in **old forests, dark forests and jungles**. Calm until you hit him.", "**Eureka!** All your other boss items are ready again at once.", "Old forests and jungles");
        LandBosses.briarRing = b.prop("briar_ring", 1.3f, 2.4f, 2, () -> Blocks.ROSE_BUSH, false);
        b.special("eureka", "Put a towel on first.", List.of("Use: all your other boss items are ready again at", "once, and you run faster for 10 seconds. Every 90 seconds."), 1800, (p, w, s) -> {
            for (var held : p.getInventory()) if (held != s && held.getItem() instanceof BossItem && p.getCooldowns().isOnCooldown(held)) { p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(held)); }
            give(p, MobEffects.SPEED, 200, 1); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 2.3, p.getZ(), 30, .3, .3, .3, .12); sound(w, p, SoundEvents.PLAYER_LEVELUP, 1, 1.4f); return true;
        });
        b.material("old_heartwood", Rarity.RARE, "Count the rings. Bring lunch.");
        b.material("autumn_of_his_life", Rarity.UNCOMMON, "Falls gracefully.");
        b.material("tree_focals", Rarity.RARE, "For reading the small print on acorns.");
        b.weapon("long_enough_lever", 1.0, 2000, Rarity.RARE, BossSpec.mends("barkimedes"), "Now a place to stand.", List.of("A full hit throws your foe", "high into the air."), (p, w, foe, full) -> { if (!full) return; if (!Bosses.is(foe)) Boss.shove(foe, new Vec3(0, foe instanceof ServerPlayer ? .7 : 1.15, 0)); bits(w, foe.position(), Blocks.STONE, 30, .7); sound(w, p, SoundEvents.MACE_SMASH_GROUND, 1, .6f); });
        b.charge("root_beer", "Brewed in, and from, a friend.", List.of("Use: you take less damage and heal", "for 20 seconds."), 20, (p, w, s) -> { give(p, MobEffects.RESISTANCE, 400, 0); give(p, MobEffects.REGENERATION, 400, 1); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, .7f); return true; });
    }

    private static void plateaus() {
        var b = BossSpec.of("crowd", "Three's a Crowd", "The Chimera").level(77).body(Crowd::new, 2.8f, 3.8f).color(0xff9a50)
            .arrives(Place.land(x -> x.is(Biomes.SAVANNA_PLATEAU) || x.is(Biomes.WINDSWEPT_SAVANNA) || x.is(Biomes.SAVANNA) || x.is(Biomes.JAGGED_PEAKS) || x.is(Biomes.WOODED_BADLANDS)), "You hear three sides of an argument", "**A lion, a goat and a dragon** are sharing one set of legs to the **{way}**.")
            .codex("The lion breathes **fire**, the goat **frost** and the dragon **poison**. They agree on nothing but you. Their hide stops 30% of every blow.",
                "{+hit the head that breathes in}, and it chokes: two hits before it lets go. The **lion** is in front, the **goat** on its left side, the **dragon** on its right, and the bar says which. Choke **all three** and they fall over, stunned for 7 seconds. Below half health {-one breath follows the other}.",
                "on **savannas, wooded badlands and jagged peaks**. Calm until you hit them.", "**Three-Way Split**. Fire, frost and poison on everyone in front of you.", "Savannas and jagged peaks");
        b.special("three_way_split", "Nobody is happy. Least of all them.", List.of("Use: fire, frost and poison hit all foes in front of you", "within 10 blocks: " + 3 * (int) b.gear(6) + " damage in all. Every 15 seconds."), 300, (p, w, s) -> {
            Vec3 d = p.getLookAngle(); for (int i = 0; i < 90; i++) { Vec3 v = d.yRot((i % 3 - 1) * .35f + (w.getRandom().nextFloat() - .5f) * .3f); w.sendParticles(i % 3 == 0 ? ParticleTypes.ITEM_SLIME : i % 3 == 1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, p.getX(), p.getEyeY() - .3, p.getZ(), 0, v.x, v.y, v.z, .5 + w.getRandom().nextDouble() * .5); }
            for (LivingEntity e : foes(p, 10)) if (e.position().subtract(p.position()).normalize().dot(d.multiply(1, 0, 1).normalize()) > .6) { for (Element x : new Element[]{Element.FIRE, Element.ICE, Element.EARTH}) { e.damageCooldownTime = 0; harm(p, e, (float) b.gear(6), x); } e.igniteForSeconds(4); give(e, MobEffects.SLOWNESS, 60, 1, p); give(e, MobEffects.POISON, 80, 0, p); }
            sound(w, p, SoundEvents.BLAZE_SHOOT, 1.4f, .8f); return true;
        });
        b.material("lions_share", Rarity.RARE, "All of it, if you ask him.");
        b.material("scapegoat_wool", Rarity.UNCOMMON, "It was her fault. It always is.");
        b.material("joint_agreement", Rarity.RARE, "Clause one: no biting. Crossed out.");
        b.weapon("triple_threat", 1.8, 1900, Rarity.RARE, BossSpec.mends("crowd"), "It can sing, too.", List.of("Full hits take turns: fire, then frost,", "then poison, each with " + (int) b.gear(5) + " more damage."), (p, w, foe, full) -> {
            if (!full) return; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_triple", 0) % 3; kept.putInt("eternia_triple", n + 1); foe.damageCooldownTime = 0; harm(p, foe, (float) b.gear(5), n == 0 ? Element.FIRE : n == 1 ? Element.ICE : Element.EARTH);
            if (n == 0) foe.igniteForSeconds(4); else if (n == 1) give(foe, MobEffects.SLOWNESS, 60, 1, p); else give(foe, MobEffects.POISON, 80, 1, p); w.sendParticles(n == 0 ? ParticleTypes.FLAME : n == 1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.ITEM_SLIME, foe.getX(), foe.getY() + 1, foe.getZ(), 16, .3, .5, .3, .05);
        });
        b.charge("three_course_meal", "A starter, a main and a fight.", List.of("Use: fills you up, heals 4 hearts, and you hit", "harder and take less damage for 1 minute."), 40, (p, w, s) -> { p.getFoodData().eat(20, .8f); p.heal(8); give(p, MobEffects.STRENGTH, 1200, 0); give(p, MobEffects.RESISTANCE, 1200, 0); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, .9f); return true; });
    }

    static void wardrobe() {
        wear("basil", "You wear it well. You wear it still.", new BossArmour.Trick("Stand still for a second and you take", "40% less damage. Nothing pushes you.") {
            private final java.util.Map<java.util.UUID, Vec3> at = new java.util.HashMap<>(); private final java.util.Map<java.util.UUID, Integer> still = new java.util.HashMap<>();
            @Override protected void worn(ServerPlayer p, ServerLevel w) { Vec3 had = at.put(p.getUUID(), p.position()); still.merge(p.getUUID(), 1, (a, b) -> had != null && had.distanceTo(p.position()) < .15 ? a + b : 0); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return still.getOrDefault(p.getUUID(), 0) >= 2 ? amount * .6f : amount; }
            @Override protected boolean steady() { return true; }
        });
        wear("billy", "With a view of the garden. And a garden.", new BossArmour.Trick("Falls don't hurt you. They hurt foes", "within 5 blocks of where you land.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
                if (!source.is(DamageTypeTags.IS_FALL)) return amount;
                for (LivingEntity e : foes(p, 5)) harm(p, e, Math.min(30, 8 + amount), Element.EARTH); for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6; bits(w, p.position().add(Math.cos(a) * 3, .2, Math.sin(a) * 3), Blocks.ROOTED_DIRT, 8, .5); } sound(w, p, SoundEvents.MACE_SMASH_GROUND, 1, .7f); return 0;
            }
        });
        wear("missplaced", "One size fits somewhere near you.", new BossArmour.Trick("25% of the blows meant for you", "hit where you seem to be.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || source.getEntity() == p || w.getRandom().nextInt(4) != 0) return amount; w.sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .7, .4, 0); sound(w, p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 1.3f); return 0; }
        });
        wear("barkimedes", "Comes with its own shade.", new BossArmour.Trick("On grass, dirt, leaves or wood you", "heal half a heart every 2 seconds.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { var on = p.getBlockStateOn(); if (p.getHealth() < p.getMaxHealth() && (on.is(net.minecraft.tags.BlockTags.DIRT) || on.is(Blocks.GRASS_BLOCK) || on.is(net.minecraft.tags.BlockTags.LEAVES) || on.is(net.minecraft.tags.BlockTags.LOGS) || on.is(net.minecraft.tags.BlockTags.PLANKS)) && ready(p, "grove", 40)) { p.heal(1); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + .3, p.getZ(), 4, .4, .2, .4, 0); } }
        });
        wear("crowd", "Three opinions on every outfit.", new BossArmour.Trick("After 8 seconds without a blow, the next", "one does 60% less: a head saw it coming.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || source.getEntity() == p) return amount; var kept = p.getPersistentData(); long now = w.getGameTime(), due = kept.getLongOr("eternia_wear_crowd", 0); kept.putLong("eternia_wear_crowd", now + 160); if (due > now) return amount; sound(w, p, SoundEvents.RAVAGER_ROAR, .5f, 1.6f); return amount * .4f; }
        });
    }
}
