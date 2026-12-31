package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;

/** Genesis-inspired surface sculpting. Loaded columns only, one bounded job per world, conditional session undo. */
final class GenesisBrush {
    enum Brush { MEADOW, DESERT, MARSH, TUNDRA, FOREST, RAISE, LOWER, LEVEL, BIOME_PLAINS, BIOME_FOREST, BIOME_DESERT, BIOME_SWAMP, BIOME_SNOWY_PLAINS;
        boolean biome(){return name().startsWith("BIOME_");}
        String biomeId(){return "minecraft:"+name().substring(6).toLowerCase(java.util.Locale.ROOT);}
    }
    private static final int MAX_RADIUS=64, BUDGET=6, MAX_CHANGES=160_000;
    record Change(BlockPos pos,BlockState before,BlockState after){}
    record BiomeChange(BlockPos pos,String before,String after){}
    static final class Job {
        final UUID owner;final BlockPos center;final Brush brush;final int radius,strength;
        final List<Change> changes=new ArrayList<>();
        final List<BiomeChange> biomes=new ArrayList<>();
        int cursor,changed,skipped,undoCursor,conflicts;boolean paused,finished,undoing;
        Job(UUID owner,BlockPos center,Brush brush,int radius,int strength){
            this.owner=owner;this.center=center.immutable();this.brush=brush;this.radius=radius;this.strength=strength;
        }
        int total(){return (2*radius+1)*(2*radius+1);}
        int snapshots(){return changes.size()+biomes.size();}
    }
    private static final WeakHashMap<ServerLevel,Job> JOBS=new WeakHashMap<>();
    static void register(){
        NeoForge.EVENT_BUS.addListener(GenesisBrush::tick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->JOBS.clear());
    }
    static boolean inside(int x,int z,int r){return (long)x*x+(long)z*z<=(long)r*r;}
    static int rise(int strength,int x,int z,int radius){
        double f=1-Math.sqrt((long)x*x+(long)z*z)/radius;
        return Math.max(0,(int)Math.round(strength*Math.max(0,f)));
    }
    static String preview(ServerPlayer p,BlockPos at,int radius){
        var l=p.level();radius=Math.clamp(radius,16,MAX_RADIUS);
        for(int i=0;i<72;i++){
            double a=i*Math.PI*2/72;int x=at.getX()+(int)Math.round(radius*Math.cos(a)),z=at.getZ()+(int)Math.round(radius*Math.sin(a));
            var q= new BlockPos(x,at.getY(),z);if(!Loaded.at(l, q))continue;
            int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            l.sendParticles(p,ParticleTypes.END_ROD,true,true,x+.5,y+.4,z+.5,1,0,0,0,0);
        }
        return "Preview X "+at.getX()+" Z "+at.getZ()+" radius "+radius+". Loaded natural ground only.";
    }
    static String start(ServerPlayer p,BlockPos at,Brush brush,int radius,int strength){
        var l=p.level();var old=JOBS.get(l);
        if(old!=null&&(!old.finished||old.undoing))return "Finish or cancel the active Genesis job first.";
        if(old!=null&&old.snapshots()>0)return "Undo or discard the previous snapshot first.";
        JOBS.put(l,new Job(p.getUUID(),at,brush,Math.clamp(radius,16,MAX_RADIUS),strength));
        return "Genesis "+brush.name().toLowerCase(java.util.Locale.ROOT)+" queued; refresh to see progress.";
    }
    static String status(ServerLevel l){
        var j=JOBS.get(l);if(j==null)return "Genesis idle.";
        if(j.undoing)return "Undo: "+j.undoCursor+" changes left; "+j.conflicts+" conflicts.";
        if(j.finished)return "Genesis done: "+j.changed+" edits, "+j.skipped+" skipped. Undo available: "+j.snapshots();
        return (j.paused?"Paused ":"Working ")+j.brush+" "+(100*j.cursor/j.total())+"% | "+j.changed+" edits";
    }
    static String control(ServerPlayer p,NatureControl.Action action){
        var l=p.level();var j=JOBS.get(l);if(j==null)return "No Genesis job or undo snapshot.";
        if(!j.owner.equals(p.getUUID()))return "Only the operator who started this job can control it.";
        switch(action){
            case GEN_PAUSE:if(j.finished||j.undoing)return "No running terrain job.";j.paused=true;break;
            case GEN_RESUME:if(j.finished||j.undoing)return "No paused terrain job.";j.paused=false;break;
            case GEN_CANCEL:if(j.undoing){j.undoing=false;return "Undo paused; resume with Undo.";}j.finished=true;break;
            case GEN_UNDO:if(!j.finished)return "Cancel or finish landscaping first.";if(j.snapshots()==0)return "No changes to undo.";
                j.undoing=true;j.undoCursor=j.snapshots();j.conflicts=0;break;
            case GEN_DISCARD:if(!j.finished||j.undoing)return "Finish or cancel first.";JOBS.remove(l);return "Undo snapshot discarded.";
            default:break;
        }
        return status(l);
    }
    static boolean ground(BlockState b){
        return b.is(Blocks.GRASS_BLOCK)||b.is(Blocks.DIRT)||b.is(Blocks.COARSE_DIRT)||b.is(Blocks.PODZOL)||
            b.is(Blocks.SAND)||b.is(Blocks.RED_SAND)||b.is(Blocks.GRAVEL)||b.is(Blocks.MUD)||b.is(Blocks.SNOW_BLOCK)||
            b.is(BlockTags.BASE_STONE_OVERWORLD);
    }
    static BlockState surface(Brush b){
        return switch(b){
            case DESERT->Blocks.SAND.defaultBlockState();
            case MARSH->Blocks.MUD.defaultBlockState();
            case TUNDRA->Blocks.SNOW_BLOCK.defaultBlockState();
            default->Blocks.GRASS_BLOCK.defaultBlockState();
        };
    }
    static boolean safe(ServerLevel l,BlockPos p){
        return p.getY()>l.getMinY()+2&&p.getY()<l.getMaxY()-2&&Loaded.at(l, p)&&
            Seasons.natural(l,p)&&l.getEntitiesOfClass(LivingEntity.class,new AABB(p)).isEmpty();
    }
    static void put(ServerLevel l,Job j,BlockPos p,BlockState next){
        var old=l.getBlockState(p);
        if(old.equals(next)||j.changes.size()>=MAX_CHANGES)return;
        if(l.setBlockAndUpdate(p,next)){j.changes.add(new Change(p.immutable(),old,next));j.changed++;}
    }
    static boolean column(ServerLevel l,Job j,int dx,int dz){
        BlockPos q=j.center.offset(dx,0,dz);if(!Loaded.at(l, q))return false;
        if(j.brush.biome())return paintColumn(l,j,q);
        BlockPos top=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
        BlockPos base=top.below();var floor=l.getBlockState(base);
        if(!ground(floor)||!l.getBlockState(top).isAir()||!l.canSeeSky(top)||!safe(l,base)||!safe(l,top))return false;
        if(j.brush==Brush.RAISE||j.brush==Brush.LOWER||j.brush==Brush.LEVEL){
            int delta=j.brush==Brush.LEVEL?Math.clamp(j.center.getY()-top.getY(),-j.strength,j.strength):
                rise(j.strength,dx,dz,j.radius)*(j.brush==Brush.LOWER?-1:1);
            if(delta==0)return true;
            int y0=Math.min(0,delta),y1=Math.max(0,delta);
            // Preflight every affected block before touching the column. No caves, ores, vegetation, or builds.
            for(int dy=y0;dy<=y1;dy++){
                var p=base.above(dy);if(!safe(l,p))return false;
                var b=l.getBlockState(p);if(dy<=0?!ground(b):!b.isAir())return false;
            }
            if(delta>0){
                for(int dy=0;dy<delta;dy++)put(l,j,base.above(dy),Blocks.DIRT.defaultBlockState());
                put(l,j,base.above(delta),Blocks.GRASS_BLOCK.defaultBlockState());
            }else{
                for(int dy=0;dy>delta;dy--)put(l,j,base.above(dy),Blocks.AIR.defaultBlockState());
                put(l,j,base.above(delta),Blocks.GRASS_BLOCK.defaultBlockState());
            }
            return true;
        }
        // A sand cap is used only where there is solid support; no falling blocks from the brush.
        if(j.brush==Brush.DESERT&&!ground(l.getBlockState(base.below())))return false;
        put(l,j,base,surface(j.brush));
        if(j.brush==Brush.FOREST&&Math.floorMod(dx,5)==0&&Math.floorMod(dz,5)==0){
            var sapling=Blocks.OAK_SAPLING.defaultBlockState();
            if(sapling.canSurvive(l,top))put(l,j,top,sapling);
        }
        if(j.brush==Brush.MARSH&&Math.floorMod(dx,4)==0&&Math.floorMod(dz,4)==0&&Flora.fits(l,top,Flora.Kind.RAINREED))put(l,j,top,Flora.state(Flora.Kind.RAINREED,2));
        return true;
    }
    /** Vanilla biome command performs the saved palette mutation and sends chunk-biome packets to clients. */
    static String biomeAt(ServerLevel l,BlockPos q){
        return l.getChunk(q).getNoiseBiome(Math.floorDiv(q.getX(),4),Math.floorDiv(q.getY(),4),Math.floorDiv(q.getZ(),4))
            .unwrapKey().map(k->k.identifier().toString()).orElse("");
    }
    static boolean paint(ServerLevel l,BlockPos q,String id){
        if(!Loaded.at(l, q)||!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))return false;
        var end=q.offset(3,3,3);
        String cmd="fillbiome "+q.getX()+" "+q.getY()+" "+q.getZ()+" "+end.getX()+" "+end.getY()+" "+end.getZ()+" "+id;
        var server=l.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),cmd);
        return biomeAt(l,q).equals(id);
    }
    static boolean paintColumn(ServerLevel l,Job j,BlockPos q){
        // Quart cells never straddle chunk boundaries. Paint the surface band, not the cave biome below.
        if(Math.floorMod(q.getX(),4)!=0||Math.floorMod(q.getZ(),4)!=0)return true;
        for(int dx:new int[]{0,3})for(int dz:new int[]{0,3}){
            var corner=q.offset(dx,0,dz);
            if(!inside(corner.getX()-j.center.getX(),corner.getZ()-j.center.getZ(),j.radius)||!Loaded.at(l, corner))return false;
            var top=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,corner);
            if(!Seasons.natural(l,top))return false;
        }
        int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q.getX(),q.getZ());
        y=Math.floorDiv(y,4)*4;
        String id=j.brush.biomeId();
        for(int dy=-8;dy<=8;dy+=4){
            var pos=q.atY(y+dy);
            if(pos.getY()<l.getMinY()||pos.getY()+3>=l.getMaxY())continue;
            String old=biomeAt(l,pos);
            if(old.isEmpty()||old.equals(id))continue;
            if(paint(l,pos,id)){j.biomes.add(new BiomeChange(pos,old,id));j.changed++;}
        }
        return true;
    }
    static void tick(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return;
        Job j=JOBS.get(l);if(j==null)return;
        if(j.undoing){
            for(int n=0;n<(j.biomes.isEmpty()?64:2)&&j.undoCursor>0;n++){
                if(j.undoCursor>j.changes.size()){
                    int index=j.undoCursor-j.changes.size()-1;var biome=j.biomes.get(index);
                    if(!Loaded.at(l, biome.pos())){j.undoing=false;return;}
                    j.undoCursor--;
                    if(!biomeAt(l,biome.pos()).equals(biome.after())||!paint(l,biome.pos(),biome.before()))j.conflicts++;
                    else j.biomes.remove(index);
                    continue;
                }
                var c=j.changes.get(j.undoCursor-1);
                if(!Loaded.at(l, c.pos())){j.undoing=false;return;}
                j.undoCursor--;
                if(!l.getBlockState(c.pos()).equals(c.after())||!safe(l,c.pos())){j.conflicts++;continue;}
                l.setBlockAndUpdate(c.pos(),c.before());
                j.changes.remove(j.undoCursor);
            }
            if(j.undoCursor==0){j.undoing=false;int conflicts=j.conflicts;JOBS.remove(l);
                for(var p:l.players())if(p.getUUID().equals(j.owner))p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Genesis undo finished; "+conflicts+" changed or protected blocks skipped."));
            }
            return;
        }
        if(j.finished||j.paused)return;
        // No remote jobs after the owner leaves the world.
        if(l.players().stream().noneMatch(p->p.getUUID().equals(j.owner)))return;
        long until=System.nanoTime()+2_000_000L;
        for(int n=0;n<BUDGET&&j.cursor<j.total()&&System.nanoTime()<until;n++){
            int i=j.cursor++,side=2*j.radius+1,dx=i%side-j.radius,dz=i/side-j.radius;
            if(inside(dx,dz,j.radius)&&!column(l,j,dx,dz))j.skipped++;
            if(j.changes.size()+j.strength+2>=MAX_CHANGES){j.finished=true;break;}
        }
        if(j.cursor>=j.total())j.finished=true;
    }
}
