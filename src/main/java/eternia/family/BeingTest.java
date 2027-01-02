package eternia.family;

import eternia.dev.Mock;
import eternia.folk.Being;
import eternia.folk.Relatives;
import eternia.life.Folk;
import eternia.life.Souls;
import eternia.power.Vitals;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/** Launch test for {@link Being}: villagers are people with a race, scores, Mana and Tao, through birth, undeath and marriage. */
public final class BeingTest {
    private BeingTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static Villager villager(ServerLevel l, BlockPos at) {
        var v = EntityTypes.VILLAGER.create(l, EntitySpawnReason.STRUCTURE); v.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        v.finalizeSpawn(l, l.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null); check(l.addFreshEntity(v), "no villager"); return v;
    }
    public static String test(ServerLevel l) {
        ServerPlayer p = null; var base = l.getRespawnData().pos(); var at = new BlockPos((base.getX() & ~15) + 8, 290, (base.getZ() & ~15) + 8); var area = new AABB(at).inflate(12);
        try {
            l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 0);
            for (var q : BlockPos.betweenClosed(at.offset(-6, -1, -6), at.offset(6, -1, 6))) l.setBlock(q, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);

            // Four hundred of them: mostly human, all complete, and common people are common.
            var races = new TreeMap<String, Integer>(); int common = 0; double sum = 0, mana = 0;
            for (int i = 0; i < 400; i++) {
                var v = EntityTypes.VILLAGER.create(l, EntitySpawnReason.STRUCTURE); var b = Being.of(v); races.merge(b.race(), 1, Integer::sum);
                for (int n : b.all()) check(n >= 3 && n <= 20, "a score of " + n);
                check(Souls.of(v).capacity() > 0 && Being.of(v) == b, "no soul, or somebody else the second time");
                if (Folk.birth(v) == Folk.Birth.COMMONER) { common++; for (int n : b.all()) sum += n / 6.0; }
            }
            check(races.get("human") > 270 && races.get("human") < 345 && races.containsKey("elf") && races.containsKey("halfling") && races.containsKey("beast"), "races: " + races);
            check(sum / common > 9.5 && sum / common < 11.3, "common people score " + sum / common);

            // One who spawns like any other: a body that fits, and pools of their own.
            var a = villager(l, at); var b = villager(l, at.east(2)); var is = Being.seen(a);
            check(!is.nobody() && Math.abs(a.getScale() - is.size()) < .01 && a.getHealth() == a.getMaxHealth(), "no body: " + is + " " + a.getScale());
            check(Vitals.of(a).maxMana() != 100 && Vitals.of(a).maxMana() >= 10 && Vitals.of(a).mana() == Vitals.of(a).maxMana(), "Mana " + Vitals.of(a).maxMana());

            // Their child takes after them.
            a.setAge(6000); b.setAge(6000); a.getBrain().setMemory(MemoryModuleType.BREED_TARGET, b);
            var elf = new Being("elf", "", is.scores(), is.look() | 1 << 24, 0, 1); Being.set(a, elf); Being.set(b, elf);
            var baby = a.getBreedOffspring(l, b); baby.setAge(-24000); baby.snapTo(a.getX(), a.getY(), a.getZ(), 0, 0); l.addFreshEntity(baby);
            check(Being.seen(baby).race().equals("elf") && baby.isBaby(), "two elves had " + Being.seen(baby).called());

            // Undeath and back: still the same person.
            var dead = a.convertTo(EntityTypes.ZOMBIE_VILLAGER, ConversionParams.single(a, false, false), z -> net.neoforged.neoforge.event.EventHooks.onLivingConvert(a, z));
            check(Being.seen(dead).equals(elf), "undeath made them " + Being.seen(dead));
            var back = dead.convertTo(EntityTypes.VILLAGER, ConversionParams.single(dead, false, false), z -> net.neoforged.neoforge.event.EventHooks.onLivingConvert(dead, z));
            check(Being.seen(back).equals(elf) && Vitals.of(back).maxMana() >= 30, "the cure made them " + Being.seen(back)); back.discard();

            // A cleric heals a neighbour, and pays for it.
            var cleric = villager(l, at.west(2)); cleric.setVillagerData(cleric.getVillagerData().withProfession(l.registryAccess(), VillagerProfession.CLERIC));
            Being.set(cleric, Being.kin("human", "", new int[] {10, 10, 10, 10, 14, 10}, 1)); b.setHealth(8); double had = Vitals.of(cleric).mana();
            for (int i = 0; i < 60; i++) { cleric.tickCount++; net.neoforged.neoforge.event.EventHooks.fireEntityTickPost(cleric); }
            check(b.getHealth() >= 14 && Vitals.of(cleric).mana() < had, "no healing: " + b.getHealth() + " health, " + Vitals.of(cleric).mana() + " of " + had + " Mana");

            // The page, and a wedding.
            p = Mock.join(l, "villagefriend", at.getX() + .5, at.getY(), at.getZ() + 2.5); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            Relatives.talk(p, b); String said = Relatives.answer(p, b, "who"); check(said.contains("an elf") && said.contains("**Mana**") && said.contains("**Tao**") && said.contains("**Str**"), "says: " + said);
            var k = Kin.of(l.getServer()); String name = Relatives.who(b).name(); b.setAge(0);
            Relatives.talk(p, baby); check(!Relatives.answer(p, baby, "heart:date").contains("walk"), "a child was asked out");
            Relatives.befriend(p, b, 100); k.dates.putInt(p.getStringUUID() + "|" + b.getStringUUID(), Family.DATES);
            p.getInventory().add(new ItemStack(Items.GOLD_INGOT)); p.getInventory().add(new ItemStack(Items.DIAMOND)); Relatives.talk(p, b); Relatives.answer(p, b, "heart:ask");
            var spouse = k.spouse(Kin.me(p)); check(spouse != null && spouse.name.equals(name) && spouse.race.equals("elf") && java.util.Arrays.equals(spouse.scores, elf.all()) && b.isRemoved(), "no wedding with a villager");
            var body = Bodies.body(l.getServer(), spouse); check(body != null && Being.seen(body).race().equals("elf") && Vitals.of(body).maxMana() >= 30, "the spouse has no body");
            return "villagers OK, " + races;
        } catch (Exception ex) {
            eternia.dev.Smoke.LOG.error("villagers", ex); return "villagers FAILED: " + ex.getMessage();
        } finally {
            if (p != null) { var k = Kin.of(l.getServer()); if (Kin.known(p) instanceof Kin.Person me) { if (k.spouse(me) instanceof Kin.Person s) k.all.remove(s.id); k.all.remove(me.id); } Mock.leave(p); }
            l.getEntitiesOfClass(Entity.class, area, e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
            for (var q : BlockPos.betweenClosed(at.offset(-6, -1, -6), at.offset(6, -1, 6))) l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
