package eternia.unique;

import static eternia.unique.UniqueTest.*;
import eternia.dev.Mock;
import eternia.progress.Crafts;
import eternia.progress.Packages;
import eternia.progress.PowerRarity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FourthLawTest {
    private FourthLawTest(){}
    private static LivingEntity foe(double x,double z){var f=mob(EntityTypes.VINDICATOR,x,z);f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);f.setHealth(500);return f;}
    public static String test(ServerLevel level){
        var at=level.getRespawnData().pos();var player=Mock.join(level,"fourth_laws",at.getX()+.5,level.getMaxY()-40,at.getZ()+.5);
        var sky=level.getWeatherData();int clear=sky.getClearWeatherTime(),rain=sky.getRainTime(),thunder=sky.getThunderTime();boolean wet=sky.isRaining(),loud=sky.isThundering();
        try{
            var wrong=alone(player,FourthLawTest::skills);
            return "fourth laws "+(wrong.isEmpty()?"OK: 20 paths, 100 rated native casts, guard, marks, crafting and expiry":"FAILED "+wrong);
        }finally{
            Conjured.sweep(player,true);Crafts.forged(player);Crafts.consumeInkGift(player);
            eternia.world.Influences.remove(level,"skill:"+player.getUUID()+":season");
            sky.setClearWeatherTime(clear);sky.setRainTime(rain);sky.setThunderTime(thunder);sky.setRaining(wet);sky.setThundering(loud);
            Mock.leave(player);
        }
    }
    private static void skills(){
        for(int k=0;k<FourthLaws.IDS.size();k++){
            int kind=k;String id=FourthLaws.IDS.get(k);
            check("five native rated skills "+id,()->{
                var pack=Packages.ALL.get(id);be(id,0);boolean first=Packages.skills(p).size()==1;be(id,1000);
                var rarity=id.endsWith("_mythic")?PowerRarity.MYTHIC:PowerRarity.TRANSCENDENT;
                return first&&Packages.skills(p).size()==5&&pack.rarity().rarity()==rarity&&pack.skills().stream().allMatch(s->Uniques.is(s.cast())&&PowerRarity.skill(s.id())!=null&&PowerRarity.skill(s.id()).rarity()==rarity);
            });
            for(int n=1;n<=5;n++){
                int mode=n;
                check("cast, exercise, retire "+id+"_"+mode,()->{
                    be(id,1000);var a=foe(0,3);var b=foe(1,4);a.addEffect(new MobEffectInstance(MobEffects.STRENGTH,200));a.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,200));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,140));p.setHealth(Math.max(2,p.getMaxHealth()-8));
                    if(kind==3&&mode==3){cast(id,1);cast(id,2);}
                    if(!cast(id,mode)||!FourthLaws.active(p,kind,mode))return false;
                    if(kind==18&&mode==4&&Conjured.sweep(p,true)!=1)return false;
                    for(int i=0;i<4;i++){later(20);Laws.tick();}
                    hit(a,p,2);hit(p,a,2);b.addEffect(new MobEffectInstance(MobEffects.SPEED,60));p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,60));
                    later(400);Laws.tick();return !FourthLaws.active(p,kind,mode);
                });
            }
        }
        check("choir spends accumulated notes",()->{
            String id=FourthLaws.IDS.get(3);be(id,1000);var a=foe(0,3);cast(id,1);cast(id,2);float before=a.getHealth();
            return cast(id,3)&&a.getHealth()<before;
        });
        check("guardian uses a finite one-hit guard",()->{
            String id=FourthLaws.IDS.get(12);be(id,1000);var a=foe(0,3);if(!cast(id,1))return false;
            float first=hit(a,p,6);float second=hit(a,p,6);return first<second;
        });
        check("edicts remove and then refuse one category",()->{
            String id=FourthLaws.IDS.get(11);be(id,1000);var a=foe(0,3);
            a.addEffect(new MobEffectInstance(MobEffects.STRENGTH,100));if(!cast(id,1)||a.hasEffect(MobEffects.STRENGTH))return false;
            if(!cast(id,4))return false;a.addEffect(new MobEffectInstance(MobEffects.STRENGTH,100));return !a.hasEffect(MobEffects.STRENGTH);
        });
        check("living anvil gives only one smith boost",()->{
            String id=FourthLaws.IDS.get(17);be(id,1000);Crafts.forged(p);int before=Crafts.smith(p);
            if(!cast(id,4)||Crafts.smith(p)!=before+5)return false;cast(id,4);if(Crafts.smith(p)!=before+5)return false;Crafts.forged(p);return Crafts.smith(p)==before;
        });
        check("scribe grants and spends ink once",()->{
            String id=FourthLaws.IDS.get(18);be(id,1000);Crafts.consumeInkGift(p);
            return cast(id,3)&&cast(id,3)&&eternia.artisans.Enchanting.testInkGift(p);
        });
        check("refrain pulses at fixed, bounded positions",()->{
            String id=FourthLaws.IDS.get(14);be(id,1000);var a=foe(0,3);var b=foe(0,7);float before=a.getHealth();
            if(!cast(id,2)||a.getHealth()>=before)return false;float first=a.getHealth();later(20);Laws.tick();return a.getHealth()<first;
        });
    }
}
