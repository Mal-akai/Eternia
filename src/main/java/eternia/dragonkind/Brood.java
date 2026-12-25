package eternia.dragonkind;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

final class Brood {
    UUID mate,mother,father;
    boolean female,known,dispersed;
    BlockPos den,goal,ore,mouth;
    int cruiseLeg; int cursor; boolean hollow;
    Block cargo;
    CompoundTag recoveredEgg;
    int clutch,meals,feedDelay,rest,laid,build,scan,goalTime,oreTime,deposit;
    /** Seconds spent looking for a den site; starts over after a reload. */
    int looked;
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
        if(mate!=null)t.store("DKMate",net.minecraft.core.UUIDUtil.CODEC,mate);
        if(mother!=null)t.store("DKMother",net.minecraft.core.UUIDUtil.CODEC,mother);
        if(father!=null)t.store("DKFather",net.minecraft.core.UUIDUtil.CODEC,father);
        if(mouth!=null){t.putBoolean("DKHollow",hollow);t.putLong("DKMouth",mouth.asLong());t.putInt("DKDig",cursor);}
        if(den!=null)t.putLong("DKDen",den.asLong());
        if(cargo!=null)t.putString("DKCargo",BuiltInRegistries.BLOCK.getKey(cargo).toString());
        t.putInt("DKClutch",clutch);t.putInt("DKMeals",meals);t.putInt("DKFeedDelay",feedDelay);
        t.putInt("DKBreedWait",rest);t.putInt("DKLaid",laid);t.putInt("DKBuild",build);
        t.putBoolean("DKLeft",dispersed);
    }
    void load(CompoundTag t){
        recoveredEgg=t.contains("DKRecoveredEgg")?t.getCompoundOrEmpty("DKRecoveredEgg"):null;
        known=t.contains("DKFemale");female=t.getBooleanOr("DKFemale",false);
        mate=t.read("DKMate",net.minecraft.core.UUIDUtil.CODEC).isPresent()?t.read("DKMate",net.minecraft.core.UUIDUtil.CODEC).orElseThrow():null;
        mother=t.read("DKMother",net.minecraft.core.UUIDUtil.CODEC).isPresent()?t.read("DKMother",net.minecraft.core.UUIDUtil.CODEC).orElseThrow():null;
        father=t.read("DKFather",net.minecraft.core.UUIDUtil.CODEC).isPresent()?t.read("DKFather",net.minecraft.core.UUIDUtil.CODEC).orElseThrow():null;
        den=t.contains("DKDen")?BlockPos.of(t.getLongOr("DKDen",0L)):null;
        mouth=t.contains("DKMouth")?BlockPos.of(t.getLongOr("DKMouth",0L)):null;
        if(mouth!=null&&!DeepDen.slope(this)&&(den==null||!mouth.atY(DenPlan.FLOOR).equals(den)||mouth.getY()<12))mouth=null;
        hollow=mouth!=null&&DeepDen.slope(this)&&t.getBooleanOr("DKHollow",false);
        cursor=mouth==null?0:Math.clamp(t.getIntOr("DKDig",0),0,DeepDen.total(this));
        cargo=null;
        if(t.contains("DKCargo")){
            var id=Identifier.tryParse(t.getStringOr("DKCargo",""));
            if(id!=null){Block b=BuiltInRegistries.BLOCK.getValue(id);if(Ecology.metal(b))cargo=b;}
        }
        clutch=Math.clamp(t.getIntOr("DKClutch",0),0,6);meals=Math.clamp(t.getIntOr("DKMeals",0),0,40);
        feedDelay=t.getIntOr("DKFeedDelay",0);rest=t.getIntOr("DKBreedWait",0);laid=t.getIntOr("DKLaid",0);
        build=t.getIntOr("DKBuild",0);dispersed=t.getBooleanOr("DKLeft",false);
    }
    String report(){
        return " sex="+(female?"female":"male")+" mate="+mate+" mother="+mother+" father="+father+
            " dig="+cursor+" entrance="+mouth+" den="+den+" brood="+clutch+" nutrition="+meals+" vigor="+Math.round(100*vigor())+
            "% nest="+build+" eggs="+laid+" breedWait="+rest+" cargo="+cargo+" activity="+task;
    }
}
