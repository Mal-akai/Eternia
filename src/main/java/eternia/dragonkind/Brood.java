package eternia.dragonkind;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

final class Brood {
    UUID mate,mother,father;
    boolean female,known,dispersed;
    BlockPos den,goal,ore,mouth;
    int cruiseLeg; int cursor; boolean hollow;
    Block cargo;
    CompoundTag recoveredEgg;
    int clutch,meals,feedDelay,rest,laid,build,scan,goalTime,oreTime,deposit;
    String task="roam";
    void init(InfernoDragon d){
        if(!known){female=d.getRandom().nextBoolean();known=true;}
    }
    boolean relative(InfernoDragon d,InfernoDragon o){
        return o.getUUID().equals(mate)||d.getUUID().equals(o.life.mate)||
            Life.related(d.getUUID(),mother,father,o.getUUID(),o.life.mother,o.life.father);
    }
    double vigor(){return Life.vigor(clutch,meals);}
    void save(CompoundTag t){
        if(recoveredEgg!=null)t.put("DKRecoveredEgg",recoveredEgg.copy());
        if(known)t.putBoolean("DKFemale",female);
        if(mate!=null)t.putUUID("DKMate",mate);
        if(mother!=null)t.putUUID("DKMother",mother);
        if(father!=null)t.putUUID("DKFather",father);
        if(mouth!=null){t.putBoolean("DKHollow",hollow);t.putLong("DKMouth",mouth.asLong());t.putInt("DKDig",cursor);}
        if(den!=null)t.putLong("DKDen",den.asLong());
        if(cargo!=null)t.putString("DKCargo",BuiltInRegistries.BLOCK.getKey(cargo).toString());
        t.putInt("DKClutch",clutch);t.putInt("DKMeals",meals);t.putInt("DKFeedDelay",feedDelay);
        t.putInt("DKBreedWait",rest);t.putInt("DKLaid",laid);t.putInt("DKBuild",build);
        t.putBoolean("DKLeft",dispersed);
    }
    void load(CompoundTag t){
        recoveredEgg=t.contains("DKRecoveredEgg")?t.getCompound("DKRecoveredEgg"):null;
        known=t.contains("DKFemale");female=t.getBoolean("DKFemale");
        mate=t.hasUUID("DKMate")?t.getUUID("DKMate"):null;
        mother=t.hasUUID("DKMother")?t.getUUID("DKMother"):null;
        father=t.hasUUID("DKFather")?t.getUUID("DKFather"):null;
        den=t.contains("DKDen")?BlockPos.of(t.getLong("DKDen")):null;
        mouth=t.contains("DKMouth")?BlockPos.of(t.getLong("DKMouth")):null;
        if(mouth!=null&&!DeepDen.slope(this)&&(den==null||!mouth.atY(DenPlan.FLOOR).equals(den)||mouth.getY()<12))mouth=null;
        hollow=mouth!=null&&DeepDen.slope(this)&&t.getBoolean("DKHollow");
        cursor=mouth==null?0:Math.clamp(t.getInt("DKDig"),0,DeepDen.total(this));
        cargo=null;
        if(t.contains("DKCargo")){
            var id=ResourceLocation.tryParse(t.getString("DKCargo"));
            if(id!=null){Block b=BuiltInRegistries.BLOCK.get(id);if(Ecology.metal(b))cargo=b;}
        }
        clutch=Math.clamp(t.getInt("DKClutch"),0,6);meals=Math.clamp(t.getInt("DKMeals"),0,40);
        feedDelay=t.getInt("DKFeedDelay");rest=t.getInt("DKBreedWait");laid=t.getInt("DKLaid");
        build=t.getInt("DKBuild");dispersed=t.getBoolean("DKLeft");
    }
    String report(){
        return " sex="+(female?"female":"male")+" mate="+mate+" mother="+mother+" father="+father+
            " dig="+cursor+" entrance="+mouth+" den="+den+" brood="+clutch+" nutrition="+meals+" vigor="+Math.round(100*vigor())+
            "% nest="+build+" eggs="+laid+" breedWait="+rest+" cargo="+cargo+" activity="+task;
    }
}
