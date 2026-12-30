package eternia.unique;

import static eternia.unique.UniqueTest.*;
import eternia.progress.PowerRarity;
import eternia.progress.Packages;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.illager.Vindicator;

/** Actual integrated-client launch, on the existing survival stage. */
final class ThirdLawTest {
    private ThirdLawTest(){}
    private static Vindicator foe(double x,double z){
        var f=mob(EntityTypes.VINDICATOR,x,z);f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);f.setHealth(80);return f;
    }
    static void run(){
        for(String id:ThirdLaws.IDS){
            check("native five and rated: "+id,()->{
                var pack=Packages.ALL.get(id);be(id,0);boolean first=Packages.skills(p).size()==1;be(id,1000);
                var rarity=id.endsWith("_mythic")?PowerRarity.MYTHIC:PowerRarity.TRANSCENDENT;
                return first&&Packages.skills(p).size()==5&&pack.rarity().rarity()==rarity&&pack.skills().stream().allMatch(s->Uniques.is(s.cast())&&PowerRarity.skill(s.id())!=null&&PowerRarity.skill(s.id()).rarity()==rarity);
            });
            for(int n=1;n<=5;n++){
                final int mode=n;
                check("cast, exercise and retire "+id+"_"+mode,()->{
                    be(id,1000);var a=foe(0,3);var b=foe(1,4);
                    if(!cast(id,mode)||!ThirdLaws.active(p,id,mode))return false;
                    if(id.endsWith("_transcendent")&&!ThirdLaws.covers(p,a))return false;
                    a.setHealth(40);b.setHealth(40);
                    hit(a,p,2);hit(p,a,2);hit(b,a,2);
                    a.heal(2);p.heal(2);
                    a.addEffect(new MobEffectInstance(MobEffects.SPEED,60));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,60));
                    later(100);Laws.tick();Laws.tick(p);hit(p,a,2);
                    later(1000);Laws.tick();Laws.tick(p);
                    return !ThirdLaws.active(p,id,mode);
                });
            }
        }
        check("crowds shelter both friend and foe",()->{
            be(ThirdLaws.TEMPEST,1000);var a=foe(0,3);var b=foe(1,4);
            float normal=hit(a,b,8);b.setHealth(80);
            return cast(ThirdLaws.TEMPEST,1)&&hit(a,b,8)<normal;
        });
        check("anchor is removed on expiry",()->{
            be(ThirdLaws.HOST,1000);double base=p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            boolean yes=cast(ThirdLaws.HOST,1)&&p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)>=1;
            later(1000);Laws.tick();return yes&&about(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),base);
        });
        check("chains stop a distant attack in either direction",()->{
            be(ThirdLaws.CHAINS,1000);var a=foe(0,7);
            return cast(ThirdLaws.CHAINS,1)&&hit(a,p,8)==0&&hit(p,a,8)==0;
        });
        check("lion retains the aggressor and its reserve across stances",()->{
            be(ThirdLaws.LION,1000);var a=foe(0,3);
            float normal=hit(p,a,2);a.setHealth(80);
            return cast(ThirdLaws.LION,1)&&hit(a,p,4)>0&&cast(ThirdLaws.LION,3)&&hit(p,a,2)>normal;
        });
        check("thorn reflex wounds the aggressor",()->{
            be(ThirdLaws.THORNS,1000);var a=foe(0,3);
            return cast(ThirdLaws.THORNS,1)&&hit(a,p,8)>0&&a.getHealth()<80;
        });
        check("forest diverts healing to another living occupant",()->{
            be(ThirdLaws.FOREST,1000);var a=foe(0,3);var b=foe(1,4);
            a.setHealth(40);b.setHealth(40);
            if(!cast(ThirdLaws.FOREST,3))return false;a.heal(8);return a.getHealth()<48&&b.getHealth()>40;
        });
        check("stride removes and rejects slowness",()->{
            be(ThirdLaws.STRIDE,1000);p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,100));
            if(!cast(ThirdLaws.STRIDE,1)||p.hasEffect(MobEffects.SLOWNESS))return false;
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,100));return !p.hasEffect(MobEffects.SLOWNESS);
        });
        check("standing saves an occupant once, not twice",()->{
            be(ThirdLaws.STANDING,1000);var a=foe(0,3);var b=foe(1,4);
            if(!cast(ThirdLaws.STANDING,1))return false;a.setHealth(1);hit(b,a,1000);
            boolean saved=a.getHealth()==1;hit(b,a,1000);return saved&&a.isDeadOrDying();
        });
        check("pulse banks real overflow and spends it on a later cast",()->{
            be(ThirdLaws.PULSE,1000);var a=foe(0,3);
            if(!cast(ThirdLaws.PULSE,1))return false;p.setHealth(p.getMaxHealth()-1);p.heal(12);hit(a,p,4);
            float was=p.getHealth();return cast(ThirdLaws.PULSE,3)&&p.getHealth()>was;
        });
        check("dawn rejects poison",()->{
            be(ThirdLaws.DAWN,1000);if(!cast(ThirdLaws.DAWN,1))return false;
            p.addEffect(new MobEffectInstance(MobEffects.POISON,60));return !p.hasEffect(MobEffects.POISON);
        });
        check("holy ground applies the same restriction to creatures and owner",()->{
            be(ThirdLaws.HOLY,1000);var a=foe(0,3);if(!cast(ThirdLaws.HOLY,1))return false;
            for(var x:java.util.List.of(p,a)){x.addEffect(new MobEffectInstance(MobEffects.SPEED,60));x.addEffect(new MobEffectInstance(MobEffects.STRENGTH,60));}
            return p.hasEffect(MobEffects.SPEED)&&a.hasEffect(MobEffects.SPEED)&&!p.hasEffect(MobEffects.STRENGTH)&&!a.hasEffect(MobEffects.STRENGTH);
        });
        check("hearth converts fire rather than taking the hit",()->{
            be(ThirdLaws.HEARTH,1000);if(!cast(ThirdLaws.HEARTH,1))return false;
            float was=p.getHealth();p.hurtServer(l,l.damageSources().lava(),8);return p.getHealth()>=was;
        });
        check("cinders ignites both real combatants",()->{
            be(ThirdLaws.CINDERS,1000);var a=foe(0,3);var b=foe(1,4);
            return cast(ThirdLaws.CINDERS,5)&&hit(a,b,4)>0&&a.isOnFire()&&b.isOnFire();
        });
        check("rime softens a second hit by the same source",()->{
            be(ThirdLaws.RIME,1000);var a=foe(0,3);if(!cast(ThirdLaws.RIME,1))return false;
            float first=hit(a,p,4);return first>0&&hit(a,p,4)<first;
        });
        check("winter transfers frost to both combatants",()->{
            be(ThirdLaws.WINTER,1000);var a=foe(0,3);var b=foe(1,4);
            return cast(ThirdLaws.WINTER,4)&&hit(a,b,4)>0&&a.getTicksFrozen()>0&&b.getTicksFrozen()>0;
        });
        check("patient blade improves its own next blow",()->{
            be(ThirdLaws.STILL,1000);var a=foe(0,3);if(!cast(ThirdLaws.STILL,1))return false;
            float first=hit(p,a,4);later(100);return hit(p,a,4)>first;
        });
        check("dusk fades repeated blows in either direction",()->{
            be(ThirdLaws.DUSK,1000);var a=foe(0,3);var b=foe(1,4);
            if(!cast(ThirdLaws.DUSK,1))return false;
            float first=hit(a,b,4);return first>0&&hit(a,b,4)<first;
        });
        check("glass guard returns incoming melee to the source",()->{
            be(ThirdLaws.HALL,1000);var a=foe(0,3);
            return cast(ThirdLaws.HALL,2)&&hit(a,p,8)>0&&a.getHealth()<80;
        });
        check("perfect return wounds aggressor and target without a loop",()->{
            be(ThirdLaws.RETURN,1000);var a=foe(0,3);var b=foe(1,4);
            return cast(ThirdLaws.RETURN,1)&&hit(a,b,8)>0&&a.getHealth()<80&&b.getHealth()<80;
        });
        check("beacon refuses blindness and gives sight",()->{
            be(ThirdLaws.BEACON,1000);if(!cast(ThirdLaws.BEACON,1))return false;
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,60));return p.hasEffect(MobEffects.NIGHT_VISION)&&!p.hasEffect(MobEffects.BLINDNESS);
        });
    }
}
