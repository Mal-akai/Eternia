package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

import java.util.Random;
import java.util.Set;

/**
 * Wild animals follow the seasons. This only affects natural spawns; farms, spawners, eggs and commands are untouched.
 * <ul>
 * <li><b>Spring</b> is birthing season: a share of the animals that appear are young.</li>
 * <li><b>Winter</b> thins the herds. Where the ground is frozen in a land that is normally mild, grazing animals are
 * scarce because they have moved on or are sheltering. Cold-blooded and hibernating creatures stay hidden until it
 * thaws. Animals native to snow are unaffected.</li>
 * <li><b>Summer</b> is when cold-blooded creatures are out the most. In heat beyond what a land normally gets,
 * cold-adapted animals stay away.</li>
 * </ul>
 * PROVISIONAL BALANCE: the shares below are first playtest values.
 */
public final class Wildlife {
    private Wildlife() {}

    static final double SPRING_YOUNG = .35, WINTER_GRAZERS = .4;
    static final Random RNG = new Random();

    /** Sleep through the cold (frogs, turtles, bees and the like) or simply can't move until it warms. */
    static final Set<String> HIBERNATE = Set.of("minecraft:frog", "minecraft:turtle", "minecraft:bee", "minecraft:axolotl", "minecraft:armadillo", "minecraft:tadpole", "minecraft:sniffer");
    /** Built for snow and cold: winter does not drive these off, and they keep away from unusual heat. */
    static final Set<String> COLD_NATIVE = Set.of("minecraft:polar_bear", "minecraft:fox", "minecraft:goat", "minecraft:wolf", "minecraft:rabbit", "minecraft:snow_golem", "minecraft:stray", "minecraft:llama");

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Wildlife::position);
        NeoForge.EVENT_BUS.addListener(Wildlife::born);
        NeoForge.EVENT_BUS.addListener(Wildlife::migration);
        NeoForge.EVENT_BUS.addListener(LocalHeat::shade);
        NeoForge.EVENT_BUS.addListener(LocalHeat::warnMiner);
    }

    static boolean natural(EntitySpawnReason r) { return r == EntitySpawnReason.NATURAL || r == EntitySpawnReason.CHUNK_GENERATION; }

    /** Whether a natural spawn of {@code type} (category {@code cat}) goes ahead here; {@code roll} is in [0,1). */
    static boolean allowed(String type, MobCategory cat, float temp, float base, double roll) {
        boolean frozen = temp < Seasons.FREEZE, mildLand = base > Seasons.FREEZE + .1f;
        if (HIBERNATE.contains(type)) return !frozen;
        if (COLD_NATIVE.contains(type)) return !(temp > base + .45f && base < .5f && roll < .6);
        if (cat == MobCategory.CREATURE && frozen && mildLand) return roll < WINTER_GRAZERS;
        return true;
    }

    static void position(MobSpawnEvent.PositionCheck e) {
        if (!natural(e.getSpawnType())) return;
        if (!(e.getLevel().getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        var m = e.getEntity();
        BlockPos pos = BlockPos.containing(e.getX(), e.getY(), e.getZ());
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString();
        float temp = Seasons.temperature(l, pos), base = l.getBiome(pos).value().getBaseTemperature();
        if (!allowed(type, m.getType().getCategory(), temp, base, RNG.nextDouble())) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    static void born(FinalizeSpawnEvent e) {
        if (!natural(e.getSpawnType()) || !(e.getEntity() instanceof AgeableMob a) || a.getType().getCategory() != MobCategory.CREATURE) return;
        if (!(e.getLevel().getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        a.addTag("eternia_wild");
        if (Seasons.season(l) == Seasons.Season.SPRING && RNG.nextDouble() < SPRING_YOUNG) a.setAge(-24000);
    }

    /** Slow, bounded local migration of naturally spawned grazers. Never moves pets or named animals. */
    static void migration(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD||l.getGameTime()%200!=0||l.players().isEmpty())return;
        var p=l.players().get((int)Math.floorMod(l.getGameTime()/200,l.players().size()));
        if(p.isSpectator())return;
        int attempts=0;
        for(Animal a:l.getEntitiesOfClass(Animal.class,p.getBoundingBox().inflate(40,16,40),m->m.entityTags().contains("eternia_wild"))){
            if(attempts++>=6)break;
            if(a.isBaby()||a.isLeashed()||a.isPersistenceRequired()||a.hasCustomName()||a.isPassenger()||a.isInWater()||a.isInLove()||
                !a.getNavigation().isDone()||a.getTarget()!=null||a instanceof TamableAnimal t&&t.isTame())continue;
            String type=BuiltInRegistries.ENTITY_TYPE.getKey(a.getType()).toString();
            if(!Set.of("minecraft:cow","minecraft:sheep","minecraft:pig","minecraft:chicken").contains(type))continue;
            BlockPos at=a.blockPosition();
            if(!Seasons.natural(l,at))continue;
            float here=comfort(l,at);
            if(here>.65f)continue;
            var to=DefaultRandomPos.getPos(a,16,4);
            if(to==null)continue;
            BlockPos dest=BlockPos.containing(to);
            if(Loaded.at(l, dest)&&Seasons.natural(l,dest)&&comfort(l,dest)>here+.12f)a.getNavigation().moveTo(to.x,to.y,to.z,1.05);
        }
    }
    static float comfort(ServerLevel l,BlockPos at){
        return 1f-Math.abs(Seasons.temperature(l,at)-.7f)*.55f-
            Math.abs(SoilMoisture.read(l,at)-.55f)*.5f;
    }
    static String summon(ServerPlayer p,boolean predators){
        var l=p.level();
        if(!NatureControl.allowed(p))return "Operator only.";
        var area=p.getBoundingBox().inflate(40);
        if(l.getEntitiesOfClass(Animal.class,area,a->a.entityTags().contains("eternia_nature_event")).size()>=16)return "Too many event animals nearby.";
        int count=0;
        for(int i=0;i<32&&count<(predators?3:6);i++){
            var q=p.blockPosition().offset(RNG.nextInt(33)-16,0,RNG.nextInt(33)-16);
            if(!Loaded.at(l, q))continue;
            q=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
            if(!l.getBlockState(q).isAir()||!l.getBlockState(q.below()).is(Blocks.GRASS_BLOCK)||!Seasons.natural(l,q))continue;
            var type=predators?EntityTypes.WOLF:count%2==0?EntityTypes.COW:EntityTypes.SHEEP;
            var a=type.create(l,EntitySpawnReason.COMMAND);if(a==null)continue;
            a.snapTo(q.getX()+.5,q.getY(),q.getZ()+.5,0,0);
            if(!l.noCollision(a,a.getBoundingBox()))continue;
            a.addTag("eternia_nature_event");a.addTag("eternia_wild");
            if(l.addFreshEntity(a))count++;
        }
        return "Released "+count+(predators?" wolves.":" grazing animals.");
    }
    public static String test(ServerPlayer p) {
        int cows = 0, frogsW = 0, frogsS = 0, foxes = 0;
        for (int i = 0; i < 1000; i++) {
            double r = i / 1000.0;
            if (allowed("minecraft:cow", MobCategory.CREATURE, -.5f, .8f, r)) cows++;
            if (allowed("minecraft:frog", MobCategory.CREATURE, -.5f, .8f, r)) frogsW++;
            if (allowed("minecraft:frog", MobCategory.CREATURE, 1.05f, .8f, r)) frogsS++;
            if (allowed("minecraft:fox", MobCategory.CREATURE, -.5f, .25f, r)) foxes++;
        }
        return "wildlife: frozen plains keep " + cows / 10 + "% of cows, " + frogsW / 10 + "% of frogs (summer " + frogsS / 10 + "%), " + foxes / 10 + "% of foxes in the snow";
    }
}
