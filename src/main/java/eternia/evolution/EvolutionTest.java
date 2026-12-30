package eternia.evolution;

import eternia.life.Growth;
import eternia.life.LifeStory;
import eternia.life.Souls;
import eternia.progress.Awakened;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test: the dead rise, starve, regrow and are cured as themselves, and places are fought over. CI requires "undead forms OK". */
public final class EvolutionTest {
    private EvolutionTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static Mob put(ServerLevel w, BlockPos at, String id) {
        Mob m = (Mob) Evolution.type(id).create(w, EntitySpawnReason.NATURAL);
        m.getPersistentData().putInt("eternia_awakened", -1);   // no lucky champions in the test
        m.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 0);
        m.addTag("eternia_evolution_test");
        check(w.addFreshEntity(m), id + " could not be placed");
        return m;
    }
    private static void story(Mob m, double daysLived, double daysHungry) {
        long now = m.level().getGameTime();
        var s = Growth.story(m);
        m.setData(Growth.STORY, new LifeStory(s.born(), (long) (daysLived * LifeStory.DAY), now, 0, 0, now - (long) (daysHungry * LifeStory.DAY), false, Optional.empty(), 0));
    }
    private static List<Mob> near(ServerLevel w, AABB area, String id) { return w.getEntitiesOfClass(Mob.class, area, m -> m.isAlive() && Evolution.id(m).equals(id)); }
    private static void kill(ServerLevel w, Mob m, net.minecraft.world.damagesource.DamageSource how) { m.hurtServer(w, how, 1e6f); m.remove(Entity.RemovalReason.KILLED); }

    public static String test(ServerLevel w) {
        var chunk = net.minecraft.world.level.ChunkPos.containing(w.getRespawnData().pos());
        BlockPos o = new BlockPos(chunk.getMinBlockX(), 270, chunk.getMinBlockZ());
        AABB area = new AABB(Vec3.atLowerCornerOf(o), Vec3.atLowerCornerOf(o.offset(16, 8, 16)));
        var difficulty = w.getDifficulty();
        try {
            w.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) w.setBlock(o.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
            for (var s : Step.ALL) if (!s.from().startsWith(Step.RACE)) { Evolution.type(s.from()); Evolution.type(s.to()); Evolution.type(s.personTo()); }
            long now = w.getGameTime(), later = now + 100000;

            // A villager left where it fell rises as itself; a buried one and a burnt one do not.
            Villager smith = (Villager) put(w, o.offset(4, 0, 4), "minecraft:villager");
            smith.setVillagerXp(42);
            var offers = smith.getOffers().size();
            var soul = Souls.creature(smith).soulId();
            story(smith, 50, 50);
            Mob buried = put(w, o.offset(8, 0, 4), "minecraft:villager"), burnt = put(w, o.offset(12, 0, 4), "minecraft:villager");
            kill(w, smith, w.damageSources().generic()); kill(w, buried, w.damageSources().generic()); kill(w, burnt, w.damageSources().lava());
            Evolution.tick(w, now);
            check(near(w, area, "minecraft:zombie_villager").isEmpty(), "a body rose at once");
            w.setBlock(o.offset(8, 1, 4), Blocks.DIRT.defaultBlockState(), 2);
            Evolution.tick(w, later);
            var up = near(w, area, "minecraft:zombie_villager");
            check(up.size() == 1, up.size() + " bodies rose, not 1");
            Mob z = up.get(0);
            check(Souls.creature(z).soulId().equals(soul) && Growth.story(z).lived() >= 50 * LifeStory.DAY, "the risen has another soul");
            check(Evolution.risen(z) && Growth.story(z).fedAt() >= now, "the risen does not know its past, or rose starving");

            // It starves to bone, but not before its time, and Regeneration gives back the same person.
            Evolution.hunger(z);
            check(z.isAlive() && !z.isRemoved(), "a fed zombie rotted");
            story(z, 50, 3.1);
            Evolution.hunger(z);
            var bones = near(w, area, "minecraft:skeleton");
            check(z.isRemoved() && bones.size() == 1, "a starving zombie did not rot");
            Mob b = bones.get(0);
            check(Souls.creature(b).soulId().equals(soul) && Evolution.person(b), "the skeleton forgot who it was");
            check(b.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200)), "a skeleton cannot regenerate");
            Evolution.tick(w, later);
            up = near(w, area, "minecraft:zombie_villager");
            check(b.isRemoved() && up.size() == 1, "Regeneration did not bring flesh back");
            var back = (ZombieVillager) up.get(0);
            check(back.getVillagerXp() == 42 && Growth.story(back).fedAt() >= now, "the flesh came back without its trade, or starving");
            back.setVillagerConversionTime(1);
            back.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
            var trader = Evolution.save(w, back);
            trader.putInt("ConversionTime", 1);
            Evolution.restore(w, back, trader);
            back.tick();
            var cured = near(w, area, "minecraft:villager");
            check(cured.size() == 1 && cured.get(0) instanceof Villager v && v.getVillagerXp() == 42 && v.getOffers().size() == offers, "the cured villager is not the one who died");
            check(Souls.creature(cured.get(0)).soulId().equals(soul) && !Evolution.past(cured.get(0)).person(), "the cure lost its soul");

            // A skeleton that was never a person stops at zombie, and illagers rise too.
            Mob plain = put(w, o.offset(2, 0, 10), "minecraft:skeleton");
            plain.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
            Evolution.tick(w, later);
            check(near(w, area, "minecraft:zombie").size() == 1, "a plain skeleton did not become a plain zombie");
            // A champion stays the same champion.
            Mob champion = put(w, o.offset(2, 0, 14), "minecraft:skeleton");
            Awakened.awaken(champion, 1, "ICE");
            var changed = Evolution.change(champion, Step.of("minecraft:skeleton", Step.When.EFFECT).orElseThrow());
            check(Awakened.rank(changed) == 1 && changed.getName().getString().equals("Ascendant Ice Zombie"), "a champion lost its rank: " + changed.getName().getString());
            Mob raider = put(w, o.offset(12, 0, 12), "minecraft:vindicator");
            kill(w, raider, w.damageSources().generic());
            Evolution.tick(w, now); Evolution.tick(w, later);
            check(near(w, area, "minecraft:zombie_villager").stream().anyMatch(m -> Evolution.describe(m).equals("once a vindicator")), "a vindicator did not rise");
            w.getEntitiesOfClass(Mob.class, area.inflate(16)).forEach(Entity::discard);

            // One that feeds becomes a ghoul, and remembers who it was even when the ghoul starves in turn.
            var eater = (ZombieVillager) put(w, o.offset(4, 0, 4), "minecraft:zombie_villager");
            eater.setVillagerXp(7);
            for (int i = 0; i < 3; i++) {
                Evolution.hunger(eater);
                check(!eater.isRemoved(), "a zombie became a ghoul after " + i + " meals");
                put(w, o.offset(5, 0, 4), "minecraft:chicken").hurtServer(w, w.damageSources().mobAttack(eater), 1e6f);
            }
            Evolution.hunger(eater);
            var ghouls = near(w, area, "eternia:ghoul");
            check(eater.isRemoved() && ghouls.size() == 1, "a fed zombie did not become a ghoul");
            Mob ghoul = ghouls.get(0);
            check(Evolution.person(ghoul) && ghoul.typeHolder().is(net.minecraft.tags.EntityTypeTags.UNDEAD) && Growth.story(ghoul).meals() == 3, "the ghoul lost its past");
            Mob prey = put(w, o.offset(6, 0, 4), "minecraft:villager");
            check(eternia.creature.CreatureTest.claw(w, ghoul, prey) && prey.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "a ghoul's grave chill does not weaken");
            // One who has just been held is safe for a while, from every ghoul.
            Mob spared = put(w, o.offset(6, 0, 6), "minecraft:villager");
            spared.getPersistentData().merge(prey.getPersistentData());
            check(eternia.creature.CreatureTest.claw(w, ghoul, spared) && !spared.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "a ghoul applies grave chill twice in a row");
            story(ghoul, 1, 3.1);
            Evolution.hunger(ghoul);
            bones = near(w, area, "minecraft:skeleton");
            check(ghoul.isRemoved() && bones.size() == 1, "a starving ghoul did not rot");
            var again = (ZombieVillager) Evolution.change(bones.get(0), Step.of("minecraft:skeleton", Step.When.EFFECT).orElseThrow());
            check(again.getVillagerXp() == 7, "the ghoul's bones forgot who they were");
            w.getEntitiesOfClass(Mob.class, area.inflate(16)).forEach(Entity::discard);

            // A full list: a newcomer has no place, hunts a holder, and takes its place by killing it.
            var holders = new ArrayList<Mob>();
            for (int i = 0; i < Growth.KEEP; i++) { Mob h = put(w, o.offset(12, 0, 12), "minecraft:husk"); story(h, 9, 0); Growth.settle(h); holders.add(h); }
            Mob comer = put(w, o.offset(3, 0, 12), "minecraft:husk");
            comer.getNavigation().stop();
            story(comer, 9, 0); Growth.settle(comer);
            check(holders.stream().allMatch(h -> Growth.kept(w, h)) && !Growth.kept(w, comer), "the places are wrong before the fight");
            for (int i = 0; i < 220 && comer.getTarget() == null; i++) { comer.tickCount++; comer.setOnGround(true); comer.tick(); }
            check(comer.getTarget() != null && holders.contains(comer.getTarget()), "a newcomer does not challenge anyone");
            for (int i = 0; i < 210; i++) { holders.get(0).tickCount++; holders.get(0).setOnGround(true); holders.get(0).tick(); }
            check(holders.get(0).getTarget() == null || holders.get(0).getTarget() == comer, "a fed holder hunts its rivals");
            Mob loser = (Mob) comer.getTarget();
            loser.hurtServer(w, w.damageSources().mobAttack(comer), 1e6f);
            check(Growth.kept(w, comer) && !Growth.kept(w, loser) && Growth.story(comer).meals() == 1, "the winner did not take the place");
            // Changing form keeps it.
            story(comer, 9, 4);
            Evolution.hunger(comer);
            var parched = near(w, area.inflate(8), "minecraft:parched");
            check(parched.size() == 1 && Growth.kept(w, parched.get(0)), "it lost its place by rotting");

            Mob late = put(w, o.offset(3, 0, 3), "minecraft:husk");
            story(late, 9, 0); Growth.settle(late);
            long t = System.nanoTime();
            Mob h = holders.stream().filter(Mob::isAlive).findFirst().orElseThrow();
            for (int i = 0; i < 10000; i++) Evolution.hunger(h);
            return "undead forms OK, one hunger check takes " + (System.nanoTime() - t) / 10000 + " ns, one look for a rival " + Growth.rivalCost((net.minecraft.world.entity.PathfinderMob) late) + " ns";
        } catch (Exception ex) {
            eternia.dev.Smoke.LOG.error("undead forms", ex);
            return "undead forms FAILED: " + ex.getMessage();
        } finally {
            w.getServer().setDifficulty(difficulty, true);
            w.getEntitiesOfClass(Entity.class, area.inflate(16), e -> !(e instanceof net.minecraft.server.level.ServerPlayer)).forEach(Entity::discard);
            for (int x = 0; x < 16; x++) for (int y = 0; y < 2; y++) for (int z = 0; z < 16; z++) w.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
