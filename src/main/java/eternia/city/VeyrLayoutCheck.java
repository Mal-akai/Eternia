package eternia.city;

import eternia.building.Building;
import eternia.folk.Citizen;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Opt-in integration test for a normal new city, not the smoke fixture or an old save. */
public final class VeyrLayoutCheck {
    private VeyrLayoutCheck() {}
    private static boolean loaded, finished;
    private static int ticks;
    private static final Path ROSTER=Path.of("veyr-layout-roster.txt");

    public static void install() {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event)->{
            // As in Smoke.started: the disposable CI save must not stall on the
            // vanilla experimental custom-dimension acknowledgement on client Quick Play.
            if(event.getServer().getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)data.withConfirmedWarning(true);
        });
        NeoForge.EVENT_BUS.addListener(VeyrLayoutCheck::tick);
    }

    private static void block(ServerLevel l,int x,int z,int h,String id){
        var at=new BlockPos(x,Capital.floor(l)+CityPlan.grade(x,z)+h,z);
        if(!l.getBlockState(at).is(Building.block(id)))throw new IllegalStateException(id+" missing at "+at+": "+l.getBlockState(at));
    }

    private static void tick(ServerTickEvent.Post event){
        if(finished)return;
        var server=event.getServer();var l=server.overworld();
        if(!Capital.ready(l))return;
        if(!loaded){
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),"forceload add -128 -128 127 127");
            loaded=true;
        }
        if(++ticks%100!=0||ticks<600)return;
        var expected=new TreeSet<String>();for(var s:Citizens.all())expected.add(s.id());
        var found=new TreeMap<String,String>();
        for(var e:l.getAllEntities()){
            String id=null;
            if(e instanceof Citizen c&&!c.slot.isEmpty())id=c.slot;
            else if(e.entityTags().contains(Capital.RESIDENT)&&e.entityTags().contains("eternia_vesper"))id="__gribble";
            if(id!=null&&found.put(id,e.getUUID().toString())!=null)throw new IllegalStateException("Veyr duplicate: "+id);
        }
        expected.add("__gribble");
        if(!found.keySet().containsAll(expected)){
            if(ticks%600==0){expected.removeAll(found.keySet());System.out.println("Veyr layout: waiting for "+expected);}
            return;
        }
        if(!found.keySet().equals(expected))throw new IllegalStateException("Unexpected resident IDs: "+found.keySet());
        block(l,0,-106,3,"royal_throne");
        block(l,5,-89,1,"charter_lectern");
        block(l,27,-102,1,"council_chair");
        // Every hall: the crests beside the doors and the Head's place free of furniture.
        for(int x:new int[]{-112,-80,48,80})for(int z:new int[]{-112,-80}){
            String house=CityPlan.court(x+16,z+16);
            for(int i:new int[]{14,17}){block(l,x+i,z+17,2,"house_"+house+"_crest");block(l,x+i,z+15,2,"house_"+house+"_crest");}
            for(int[] spot:new int[][]{{15,9},{13,12},{18,13}}){
                var at=new BlockPos(x+spot[0],Capital.floor(l)+CityPlan.grade(x+16,z+16)+1,z+spot[1]);
                if(!l.getBlockState(at).getCollisionShape(l,at).isEmpty()&&l.getBlockState(at).getCollisionShape(l,at).max(net.minecraft.core.Direction.Axis.Y)>.1)throw new IllegalStateException(house+": something stands where its people do, "+at);
            }
        }
        // The ready-made hunts: every place is free to stand on, and not far from where it was meant.
        for(var h:eternia.maker.Pack.HUNTS)if(h.veyr())for(var key:new String[]{"steps","people"}){
            if(!h.data().has(key))continue;
            var all=key.equals("steps")?h.data().getAsJsonArray(key).asList():h.data().getAsJsonObject(key).asMap().values();
            for(var e:all){
                var at=e.getAsJsonObject().getAsJsonArray("at");if(at==null)continue;
                var q=eternia.maker.Pack.spot(l,BlockPos.ZERO,true,at);
                if(!q.equals(Citizen.clear(l,q))||Math.abs(q.getX()-at.get(0).getAsInt())+Math.abs(q.getZ()-at.get(1).getAsInt())>4)throw new IllegalStateException("hunt "+h.id()+": no room at "+at+", "+q);
            }
        }
        for(int z=26;z<=30;z+=2){var at=new BlockPos(-29,Capital.floor(l)-10,z);if(!l.getBlockState(at).is(z==28?net.minecraft.world.level.block.Blocks.MAGMA_BLOCK:net.minecraft.world.level.block.Blocks.REINFORCED_DEEPSLATE))throw new IllegalStateException("the Quiet Door is not at "+at);}
        System.out.println("Veyr layout: "+eternia.story.Story.layout(l,"veyr"));
        int loose=l.getEntities(net.minecraft.world.entity.EntityTypes.ITEM,e->true).size();
        if(loose>0)System.out.println("Veyr layout: "+loose+" loose items on the ground");
        try{
            var contents=found.toString();
            if(Files.exists(ROSTER)){
                if(!Files.readString(ROSTER).equals(contents))throw new IllegalStateException("Resident identities changed after restart");
                System.out.println("Veyr layout RESTART OK: "+found.size()+" unique resident identities retained");
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),"forceload remove all");
            }else{
                Files.writeString(ROSTER,contents);
                System.out.println("Veyr layout FRESH OK: "+found.size()+" unique resident identities and placed props");
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        finished=true;
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),"stop");
    }
}
