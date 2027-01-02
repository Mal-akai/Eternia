package eternia.boss;

import static eternia.boss.BossItem.aim;
import static eternia.boss.BossItem.foes;
import static eternia.boss.BossItem.harm;
import static eternia.boss.LandBosses.bits;
import static eternia.boss.LandBosses.give;
import static eternia.boss.LandBosses.quiet;
import static eternia.boss.LandBosses.sound;
import static eternia.boss.LandBosses.wear;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import eternia.power.Vfx;
/** The last five bosses of the land, and the hardest: gardens, flower woods, deserts, roads by night and the high badlands. */
final class LandTop {
    private LandTop() {}
    static void all() { gardens(); flowerWoods(); deserts(); roads(); highlands(); }
    private static String n(double v) { return String.valueOf((int) v); }

    private static void gardens() {
        var b = BossSpec.of("gnorman", "Gnorman", "The Lawn Ornament").level(81).body(Gnorman::new, 1.5f, 3.6f).color(0x8fd070)
            .arrives(Place.land(x -> x.is(Biomes.PLAINS) || x.is(Biomes.FLOWER_FOREST) || x.is(Biomes.OLD_GROWTH_BIRCH_FOREST) || x.is(Biomes.MEADOW)), "Gone fishing. For you.", "**A garden gnome taller than a door** is fishing in no water at all to the **{way}**. He thinks you will bite.")
            .codex("A clay gnome who has never caught a fish, so now he fishes for people. He is **solid clay**: 45% of every blow is wasted until he falls over.",
                "{+when his line hooks you, run the other way}. It is a tug of war: keep pulling and he is **dragged off his feet**, cracked and stunned for over 5 seconds. His little gnomes line up to pull with him, so {+smash them before he casts}. {-Stand still on the hook and he hauls you in front of his hat.}",
                "on **plains, meadows and in flower and old birch forests**. Calm until you hit him.", "**No Place Like Gnome**. Plant it, and come back to it in a blink.", "Plains, meadows and flower forests");
        LandBosses.gardenGnome = b.prop("garden_gnome", .7f, 1.5f, 1, () -> Blocks.FLOWER_POT, false);
        b.special("no_place_like_gnome", "He never moved. You did.", List.of("Use: plants a spot. Use it again within 2 minutes to be", "back there, 4 hearts healed. Then wait 30 seconds."), 20, (p, w, s) -> {
            var kept = p.getPersistentData(); long now = w.getGameTime(); if (kept.getLongOr("eternia_gnome_wait", 0) > now) return false; String here = w.dimension().identifier().toString();
            if (kept.getLongOr("eternia_gnome_until", 0) < now || !kept.getStringOr("eternia_gnome_in", "").equals(here)) { kept.putLong("eternia_gnome_until", now + 2400); kept.putString("eternia_gnome_in", here); kept.putDouble("eternia_gnome_x", p.getX()); kept.putDouble("eternia_gnome_y", p.getY()); kept.putDouble("eternia_gnome_z", p.getZ()); bits(w, p.position(), Blocks.TERRACOTTA, 24, .3); sound(w, p, SoundEvents.DECORATED_POT_PLACE, 1, .8f); return true; }
            kept.remove("eternia_gnome_until"); kept.putLong("eternia_gnome_wait", now + 600); w.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 20, .3, .6, .3, .02); p.stopRiding(); p.teleportTo(kept.getDoubleOr("eternia_gnome_x", p.getX()), kept.getDoubleOr("eternia_gnome_y", p.getY()), kept.getDoubleOr("eternia_gnome_z", p.getZ())); p.resetFallDistance(); p.heal(8); bits(w, p.position(), Blocks.TERRACOTTA, 30, .4); sound(w, p, SoundEvents.DECORATED_POT_SHATTER, 1, .8f); return true;
        });
        b.material("gnome_ceramic", Rarity.RARE, "Fired once. Angry ever since.");
        b.material("pointy_felt", Rarity.UNCOMMON, "Points up. Always. Even upside down.");
        b.material("second_smallest_hat", Rarity.RARE, "He has one for every hat he has.");
        b.weapon("catch_of_the_day", 1.5, 2100, Rarity.RARE, BossSpec.mends("gnorman"), "You should have seen the other one.", List.of("A full hit reels your foe in", "and slows it for 2 seconds."), (p, w, foe, full) -> { if (!full) return; give(foe, MobEffects.SLOWNESS, 40, 1, p); if (!Bosses.is(foe)) Boss.shove(foe, p.position().subtract(foe.position()).multiply(1, 0, 1).normalize().scale(.7).add(0, .2, 0)); w.sendParticles(ParticleTypes.FISHING, foe.getX(), foe.getY() + 1, foe.getZ(), 20, .3, .5, .3, .05); });
        b.charge("gnome_grown_salad", "Local. Very local. He's standing on it.", List.of("Use: fills you up, and you dig and", "hit faster for 3 minutes."), 20, (p, w, s) -> { p.getFoodData().eat(20, .8f); give(p, MobEffects.HASTE, 3600, 1); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, 1.1f); return true; });
    }

    private static void flowerWoods() {
        var b = BossSpec.of("hydrangea", "Hydrangea", "The Cutting Garden").level(85).body(Hydrangea::new, 2.8f, 3.6f).color(0xa8c8ff)
            .arrives(Place.land(x -> x.is(Biomes.FLOWER_FOREST) || x.is(Biomes.BAMBOO_JUNGLE) || x.is(Biomes.SPARSE_JUNGLE) || x.is(Biomes.CHERRY_GROVE)), "Something smells lovely, three times over", "**Three flowers with teeth**, all on one body, are in bloom to the **{way}**.")
            .codex("A hydra in full flower. Cut off a head and **two grow back**, up to seven, and every head is one more bite.",
                "{+burn the stump}. When a head falls you have about 5 seconds: {+strike her with a torch in either hand}, or with anything that burns. Burn **every head** and she is stunned for over 6 seconds. {-Cut and don't burn, and it only gets worse.} Bring torches.",
                "in **flower forests, cherry groves and jungles**. Calm until you hit her.", "**Heads Up**. Three flowers bite three foes.", "Flower forests, cherry groves and jungles");
        b.special("heads_up", "Two more where that came from.", List.of("Use: flowers bite up to three foes within 12 blocks:", n(b.gear(12)) + " damage and poison. Every 12 seconds."), 240, (p, w, s) -> {
            var all = new java.util.ArrayList<>(foes(p, 12)); all.sort(java.util.Comparator.comparingDouble(e -> e.distanceTo(p))); if (all.isEmpty()) return false;
            for (LivingEntity e : all.subList(0, Math.min(3, all.size()))) { harm(p, e, (float) b.gear(12), Element.EARTH); give(e, MobEffects.POISON, 80, 0, p); w.sendParticles(ParticleTypes.CHERRY_LEAVES, e.getX(), e.getY() + 1, e.getZ(), 40, .4, .6, .4, .05); w.playSound(null, e.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.3f); } return true;
        });
        b.material("hydra_vine", Rarity.RARE, "Cut one, get two. Good business.");
        b.material("two_for_one_bud", Rarity.UNCOMMON, "Keep it away from the other one.");
        b.material("pressed_hydrangea", Rarity.RARE, "It took a very big book.");
        b.weapon("off_with_their_heads", 1.0, 2200, Rarity.RARE, BossSpec.mends("hydrangea"), "All of them. Twice.", List.of("A full hit does " + n(b.gear(9)) + " more damage", "to a foe that is burning."), (p, w, foe, full) -> { if (!full || !foe.isOnFire()) return; foe.damageCooldownTime = 0; harm(p, foe, (float) b.gear(9), Element.FIRE); w.sendParticles(ParticleTypes.FLAME, foe.getX(), foe.getY() + 1, foe.getZ(), 24, .3, .6, .3, .05); });
        b.charge("hydration", "Important. Drink it with every head.", List.of("Use: fire can't hurt you for 2 minutes,", "and you heal for 20 seconds."), 20, (p, w, s) -> { give(p, MobEffects.FIRE_RESISTANCE, 2400, 0); give(p, MobEffects.REGENERATION, 400, 1); p.clearFire(); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, 1); return true; });
    }

    private static void deserts() {
        var b = BossSpec.of("ninetales", "Cat o' Nine Tales", "The Sphinx").level(89).body(Ninetales::new, 2.1f, 3.8f).color(0x40e0d0)
            .arrives(Place.land(x -> x.is(Biomes.DESERT) || x.is(Biomes.BADLANDS)), "You feel quizzed", "**A cat the size of a house** has questions. She is waiting to the **{way}**.")
            .codex("A sphinx with a tale at the tip of every tail. Every so often she **asks a riddle**, and three stones come up around her, each with an answer on it.",
                "{+read the bar at the top, then hit the stone with the right answer}. She is stunned for 7 seconds, loses a tail, and every tail she loses lets more of your blows through. {-The wrong stone curses you}, and {-no answer in 12 seconds curses everybody}. She keeps fighting while you think.",
                "in **deserts and badlands**. Calm until you hit her.", "**Curiosity**. See every creature near you through walls.", "Deserts and badlands");
        LandBosses.tablet = b.prop("riddle_tablet", 1.1f, 2.2f, 99, () -> Blocks.CHISELED_SANDSTONE, false);
        b.special("curiosity", "It's fine. She had nine.", List.of("Use: every creature within 48 blocks shines through walls", "for 20 seconds, and you see in the dark. Every 30 seconds."), 600, (p, w, s) -> {
            for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48), e -> e != p && e.isAlive())) give(e, MobEffects.GLOWING, 400, 0); give(p, MobEffects.NIGHT_VISION, 600, 0); w.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.6, p.getZ(), 80, .6, .6, .6, .6); sound(w, p, SoundEvents.OCELOT_AMBIENT, 1, .7f); return true;
        });
        b.material("sphinx_plush", Rarity.RARE, "Softer than the questions.");
        b.material("ancient_tale", Rarity.UNCOMMON, "Once upon a time there was a cat. The end.");
        b.material("the_right_answer", Rarity.RARE, "Nobody remembers the question.");
        b.weapon("catastrophe", 2.0, 2200, Rarity.RARE, BossSpec.mends("ninetales"), "Nine little words. All of them ow.", List.of("Every ninth full hit does", n(b.gear(30)) + " more damage."), (p, w, foe, full) -> {
            if (!full) return; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_ninth", 0) + 1; kept.putInt("eternia_ninth", n % 9); if (n < 9) return; foe.damageCooldownTime = 0; harm(p, foe, (float) b.gear(30), Element.LIGHT); w.sendParticles(ParticleTypes.ENCHANTED_HIT, foe.getX(), foe.getY() + 1, foe.getZ(), 40, .4, .7, .4, .4); sound(w, p, SoundEvents.OCELOT_HURT, 1, .6f);
        });
        b.charge("fig_of_speech", "Try not to eat your words.", List.of("Use: fills you up, and you are faster", "and jump higher for 2 minutes."), 20, (p, w, s) -> { p.getFoodData().eat(20, .8f); give(p, MobEffects.SPEED, 2400, 1); give(p, MobEffects.JUMP_BOOST, 2400, 1); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, 1.2f); return true; });
    }

    private static void roads() {
        var b = BossSpec.of("horace", "Headless Horace", "The Night Rider").level(93).body(Horace::new, 2f, 3.7f).color(0xff9030)
            .arrives(Place.land(x -> x.is(Biomes.PLAINS) || x.is(Tags.Biomes.IS_TAIGA) || x.is(Biomes.DARK_FOREST) || x.is(Biomes.FOREST)).when(Place.NIGHT), "Hoofbeats, and somebody laughing", "**A rider with his head under his arm** is coming down the road from the **{way}**.")
            .codex("He carries his pumpkin head under one arm, and **throws it** at you. It lands, laughs, and spits fire while he gallops through the lot of you without looking.",
                "{+smash the head}. It takes **three blows**, and then he is stunned for over 5 seconds. While it is out, 65% of every blow on **him** is wasted. {+Keep to the side of the glowing line} when he gallops. {-After 15 seconds he whistles} and the head is back under his arm.",
                "on **plains and in forests and taigas by night**. Calm until you hit him.", "**Heads Will Roll**. Throw a pumpkin that goes off.", "Plains, forests and taigas, at night");
        LandBosses.pumpkinHead = b.prop("horace_head", 1.3f, 1.4f, 3, () -> Blocks.PUMPKIN, true);
        b.special("heads_will_roll", "He has a spare. You have the spare.", List.of("Use: a pumpkin flies to where you look, up to 24 blocks away:", n(b.gear(18)) + " damage and fire within 4 blocks. Every 12 seconds."), 240, (p, w, s) -> {
            LivingEntity t = aim(p, 24); Vec3 eye = p.getEyePosition(), at = t != null ? t.position() : w.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(p.getLookAngle().scale(24)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getLocation();
            for (int i = 1; i < 12; i++) { Vec3 q = eye.lerp(at, i / 12.).add(0, Math.sin(i * Math.PI / 12) * 1.6, 0); w.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 6, .12, .12, .12, .01); }
            for (LivingEntity e : foes(p, 30)) if (e.position().distanceTo(at) < 4.2) { harm(p, e, (float) b.gear(18), Element.FIRE); e.igniteForSeconds(5); }
            bits(w, at.add(0, .5, 0), Blocks.PUMPKIN, 60, .9); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .6, at.z, 3, .8, .4, .8, 0); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.4f, 1.1f); return true;
        });
        b.material("night_mane", Rarity.RARE, "Warm to the touch. On fire to the touch.");
        b.material("unlucky_horseshoe", Rarity.UNCOMMON, "It worked for the horse.");
        b.material("head_of_the_household", Rarity.RARE, "For special occasions.");
        b.weapon("neckromancer", 1.6, 2300, Rarity.RARE, BossSpec.mends("horace"), "Off the shoulder.", List.of("A full hit does " + n(b.gear(10)) + " more damage to a", "foe with less than a third of its health."), (p, w, foe, full) -> { if (!full || foe.getHealth() > foe.getMaxHealth() / 3) return; foe.damageCooldownTime = 0; harm(p, foe, (float) b.gear(10), Element.DARKNESS); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, foe.getX(), foe.getY() + 1.4, foe.getZ(), 30, .3, .4, .3, .05); });
        b.charge("pumpkin_spice", "It's always the season somewhere.", List.of("Use: you hit harder and are", "faster for 90 seconds."), 20, (p, w, s) -> { give(p, MobEffects.STRENGTH, 1800, 1); give(p, MobEffects.SPEED, 1800, 1); p.getFoodData().eat(8, .6f); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, .9f); return true; });
    }

    private static void highlands() {
        var b = BossSpec.of("terry", "Terry Rasque", "The Final Exam").level(97).body(Terry::new, 4.8f, 6.8f).color(0xffa050)
            .arrives(Place.land(x -> x.is(Biomes.WOODED_BADLANDS) || x.is(Biomes.ERODED_BADLANDS) || x.is(Biomes.SAVANNA_PLATEAU) || x.is(Biomes.WINDSWEPT_SAVANNA) || x.is(Biomes.SNOWY_SLOPES)), "The ground takes a deep breath", "**Something with a graduation cap** and no patience has climbed out of the ground to the **{way}**. {-Nothing on land is stronger.}")
            .codex("The end of the land's own ladder. He wears **four plates**, and each one stops 18% of every blow. Each breaks to **one combat move** and to nothing else.",
                "**Red**: {+a heavy strike}, twice. **Blue**: {+parry him once, or guard twice}. **Gold**: {+dodge two of his blows}. **Purple**: {+plunge on him} from above. The bar asks for one after the other, and any order counts. {+All four gone} and he is stunned for 9 seconds and stays bare for 25 more. {-His bite, his quake and his charge} are the ones to dodge. Bring friends.",
                "on **wooded and eroded badlands, high savannas and snowy slopes**. Calm until you hit him.", "**Top Marks**. Roar like he does.", "High badlands, high savannas and snowy slopes");
        b.special("top_marks", "With distinction. And teeth.", List.of("Use: a roar. " + n(b.gear(20)) + " damage to foes within 12 blocks, who are", "thrown back. You take 40% less for 6 seconds. Every 25 seconds."), 500, (p, w, s) -> {
            for (LivingEntity e : foes(p, 12)) if (harm(p, e, (float) b.gear(20), Element.EARTH) && !Bosses.is(e)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, .5, 0));
            give(p, MobEffects.RESISTANCE, 120, 1); SpellFx.spawn(w, p.position().add(0, 1, 0), SpellFx.FLASH, 0xffa050, 5, 10, null, 0, Vfx.Theme.FIRE); for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; w.sendParticles(ParticleTypes.LAVA, p.getX() + Math.cos(a) * 4, p.getY() + .4, p.getZ() + Math.sin(a) * 4, 2, .2, .1, .2, 0); } sound(w, p, SoundEvents.ENDER_DRAGON_GROWL, 1.6f, .8f); return true;
        });
        b.material("tarrasque_plate", Rarity.RARE, "Extra credit.");
        b.material("ungraded_paper", Rarity.UNCOMMON, "Every answer is \"roar\".");
        b.material("graduation_cap", Rarity.RARE, "You passed. He didn't.");
        b.weapon("the_final_exam", 1.1, 2600, Rarity.RARE, BossSpec.mends("terry"), "You may begin.", List.of("Each full hit on the same foe within 4 seconds does", n(b.gear(3)) + " more damage than the last, up to " + n(b.gear(12)) + "."), (p, w, foe, full) -> {
            if (!full) return; var kept = p.getPersistentData(); long now = w.getGameTime(); boolean same = kept.getIntOr("eternia_exam_foe", 0) == foe.getId() && now - kept.getLongOr("eternia_exam_at", 0) <= 80; int n = same ? Math.min(4, kept.getIntOr("eternia_exam", 0) + 1) : 0; kept.putInt("eternia_exam_foe", foe.getId()); kept.putLong("eternia_exam_at", now); kept.putInt("eternia_exam", n); if (n == 0) return; foe.damageCooldownTime = 0; harm(p, foe, (float) b.gear(3 * n), Element.NONE); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1, foe.getZ(), 10 * n, .3, .6, .3, .3);
        });
        b.charge("brain_food", "Studies show it works. He ate the studies.", List.of("Use: fills you up, ends every bad effect", "and gives 8 extra hearts for 2 minutes."), 30, (p, w, s) -> { for (var e : List.copyOf(p.getActiveEffects())) if (!e.getEffect().value().isBeneficial()) p.removeEffect(e.getEffect()); p.getFoodData().eat(20, .8f); give(p, MobEffects.ABSORPTION, 2400, 3); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, .7f); return true; });
    }

    static void wardrobe() {
        wear("gnorman", "Nobody looks twice at a gnome.", new BossArmour.Trick("Crouch and you are invisible", "until you stand up.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (p.isCrouching()) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.INVISIBILITY, 14, 0, true, false)); }
        });
        wear("hydrangea", "Needs watering. Waters itself.", new BossArmour.Trick("A blow of 3 hearts or more makes you", "heal fast for 5 seconds.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (amount >= 6) { give(p, MobEffects.REGENERATION, 100, 2); w.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 1, p.getZ(), 16, .4, .6, .4, .02); } return amount; }
        });
        wear("ninetales", "Every stitch is a footnote.", new BossArmour.Trick("Every ninth blow does nothing at all.", "You see in the dark.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.NIGHT_VISION, 0); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || source.getEntity() == p) return amount; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_wear_nine", 0) + 1; kept.putInt("eternia_wear_nine", n % 9); if (n < 9) return amount; w.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.4, p.getZ(), 40, .4, .6, .4, .4); sound(w, p, SoundEvents.OCELOT_AMBIENT, 1, 1.4f); return 0; }
        });
        wear("horace", "Collar up. Nothing above it matters.", new BossArmour.Trick("Below a third of your health you run", "much faster and take 30% less damage.") {
            private boolean low(ServerPlayer p) { return p.getHealth() < p.getMaxHealth() / 3; }
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (low(p)) give(p, MobEffects.SPEED, 30, 2); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return low(p) ? amount * .7f : amount; }
        });
        wear("terry", "Passed with flying everything.", new BossArmour.Trick("Nothing pushes you, and a blow of more than", "half your health does 40% less.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return amount > p.getMaxHealth() * .5f ? amount * .6f : amount; }
            @Override protected boolean steady() { return true; }
        });
    }
}
