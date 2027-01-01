package eternia.artisans;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.effect.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.*;
import net.neoforged.neoforge.registries.DeferredItem;
import static eternia.artisans.Artisans.*;

final class Runes {
    static final DeferredItem<Item> BOOKLET=ITEMS.registerSimpleItem("grimoire",()->new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> SCROLL=ITEMS.registerSimpleItem("rune_scroll",()->new Item.Properties().stacksTo(1));
    static void register(){
        var bus=net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        Ink.register();Enchanting.register();
        bus.addListener(Runes::use);
        bus.addListener(Runes::strike);
        Energy.register();
    }
    static Pathways.Pool pool(ServerPlayer p){return new Pathways.Pool(Meditation.journal(p),Meditation.clock(p));}
    static void charge(ServerPlayer p,int amount){
        pool(p).pay(amount);Meditation.get(p).setDirty();Energy.sync(p);
    }
    static int supplement(ServerPlayer p,Formula f,int cost){return Soul.aligned(Soul.of(p),f)?0:Math.max(1,(cost+3)/4);}
    static boolean canMagik(ServerPlayer p,Formula f,int cost){
        var d=Meditation.journal(p);
        return WordRegistry.spellEnabled(f)&&Cultivation.monarch(d)&&Cultivation.mana(d)>=cost&&Ambient.magika(p)>=supplement(p,f,cost);
    }
    static boolean payMagik(ServerPlayer p,Formula f,int cost){
        if(!canMagik(p,f,cost))return false;
        var d=Meditation.journal(p);
        Ambient.takeMagika(p,supplement(p,f,cost));
        return PlayerPoints.payMana(p,cost);
    }
    static int express(ServerPlayer p){
        if(!Energy.survival(p))return 0;
        var d=Meditation.journal(p);var soul=Soul.of(p);
        if(Cultivation.monarch(d)||soul==null){tell(p,"Native Tao expression requires a soul without a Monarch.");return 0;}
        if(pool(p).max()<300){tell(p,"Cultivate at least 300 maximum Tao to express your affinity.");return 0;}
        if(!soul.canExpress(d)){tell(p,"Your soul has no executable native expression in the current registry.");return 0;}
        var f=soul.expression;long now=Meditation.clock(p);
        if(d.getLongOr("nativeReady",0L)>now){tell(p,"Your expression is recovering.");return 0;}
        int rank=Math.min(3,1+Soul.rank(d,1));
        int cost=Math.max(1,(f.cost+5*(rank-1)+9)/10);
        if(pool(p).current()<cost){tell(p,"Insufficient Tao.");return 0;}
        if(!manifest(p,f,rank,false)){tell(p,"No valid target or effect already active.");return 0;}
        charge(p,cost);d.putLong("nativeReady",now+f.delay);Meditation.get(p).setDirty();
        tell(p,"Native "+soul.affinity+" expression • "+cost+" Tao");return 1;
    }
    static void strike(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e){
        if(e.getInflictedDamage()<=0||!e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                ||!(e.getSource().getDirectEntity() instanceof ServerPlayer p))return;
        var target=e.getEntity();
        if(!target.isAlive()||p.isAlliedTo(target))return;
        var stack=p.getMainHandItem();if(!stack.has(DataComponents.CUSTOM_DATA))return;
        var data=tag(stack);if(!data.read("bladeSeal",net.minecraft.core.UUIDUtil.CODEC).isPresent())return;
        var db=Meditation.get(p);var id=data.read("bladeSeal",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().toString();
        var seal=db.scrolls.getCompoundOrEmpty(id);
        var kind=seal.getStringOr("formula","");
        if(kind.isEmpty()){var old=Soul.read(seal);kind=old==null||old.expression==null?"":old.expression.name();}
        if(kind.isEmpty()||!seal.getBooleanOr("blade",false)||!seal.read("writer",net.minecraft.core.UUIDUtil.CODEC).isPresent()||seal.getIntOr("paid",0)<5)return;
        if(kind.equals("EMBER")){
            if(target.fireImmune())return;
            target.igniteForSeconds(3);
        }else if(kind.equals("FROST")){
            if(!target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,60,0),p))return;
        }else return;
        int left=seal.getIntOr("paid",0)-5;
        if(left==0)db.scrolls.remove(id);else seal.putInt("paid",left);
        db.setDirty();
        // The item mirrors only the art. The server ledger above owns all charges.
        // Older seals acquire the marker on their first successful strike.
        if(left==0){
            data.remove("bladeSeal");
            data.remove("eterniaBladeArt");
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
        }else if(!kind.equals(data.getStringOr("eterniaBladeArt",""))){
            data.putString("eterniaBladeArt",kind);
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
        }
        eternia.vfx.EnchantVisuals.sealHit(target,kind);
        tell(p,kind+" • "+left+" / 20 energy in blade");
    }
    static void bind(ServerPlayer p,ItemStack stack,Formula formula){
        var data=tag(stack);var id=UUID.randomUUID();
        var seal=new net.minecraft.nbt.CompoundTag();
        seal.store("writer",net.minecraft.core.UUIDUtil.CODEC,p.getUUID());seal.putString("word",Soul.of(p).name());
        seal.putString("formula",formula.name());seal.putString("source","magika");seal.putInt("paid",20);seal.putBoolean("blade",true);
        var db=Meditation.get(p);db.scrolls.put(id.toString(),seal);db.setDirty();
        data.store("bladeSeal",net.minecraft.core.UUIDUtil.CODEC,id);
        data.putString("eterniaBladeArt",formula.name());
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
    }
    /** A spell written on paper, sealed with the writer's Mana, or added to a grimoire (a blank book becomes one). */
    static ItemStack page(ServerPlayer p,ItemStack item,Formula f){
        boolean scroll=item.is(Items.PAPER);
        var out=item.is(BOOKLET.get())?item.copy():new ItemStack(scroll?SCROLL.get():BOOKLET.get());
        var data=tag(out);
        if(scroll){
            var id=UUID.randomUUID();var seal=new net.minecraft.nbt.CompoundTag();
            seal.store("writer",net.minecraft.core.UUIDUtil.CODEC,p.getUUID());seal.putString("word",Soul.of(p).name());
            seal.putInt("paid",f.cost);seal.putString("formula",f.name());seal.putString("source","magika");
            Meditation.get(p).scrolls.put(id.toString(),seal);Meditation.get(p).setDirty();
            data.store("seal",net.minecraft.core.UUIDUtil.CODEC,id);
        }
        data.putInt("pages",data.getIntOr("pages",0)|f.bit());data.putInt("active",f.ordinal());
        out.set(DataComponents.CUSTOM_DATA,CustomData.of(data));name(out,f);
        return out;
    }
    static void name(ItemStack stack,Formula f){
        stack.set(DataComponents.CUSTOM_NAME,Component.literal((stack.is(SCROLL.get())?"Scroll • ":"Grimoire • ")+f.title).withColor(f.color&0xffffff));
    }
    static void use(RightClickItem e){
        var stack=e.getItemStack();
        if(e.getHand()!=InteractionHand.MAIN_HAND||(!stack.is(BOOKLET.get())&&!stack.is(SCROLL.get())))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator()||!p.isAlive())return;
        if(eternia.science.Jammer.jams(p)){p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of(eternia.science.Jammer.WHY));return;}
        var data=tag(stack);int pages=data.getIntOr("pages",0),i=data.getIntOr("active",0);
        if(i<0||i>=Formula.values().length||(pages&(1<<i))==0)return;
        var f=Formula.values()[i];
        if(!WordRegistry.spellEnabled(f)){tell(p,"This spell is not enabled in the registry.");return;}
        if(p.isShiftKeyDown()){
            f=Formula.next(pages,i);data.putInt("active",f.ordinal());
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));name(stack,f);
            tell(p,f.title+" • "+f.cost+" Mana");return;
        }
        String tired=eternia.combat.Clash.tired(p);
        if(tired!=null){p.sendOverlayMessage(Component.literal(tired));return;}
        var journal=Meditation.journal(p);long now=Meditation.clock(p);
        boolean gift=stack.is(SCROLL.get());
        var db=Meditation.get(p);
        String id=data.read("seal",net.minecraft.core.UUIDUtil.CODEC).isPresent()?data.read("seal",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().toString():"";
        if(gift){
            if(!Soul.authorises(db.scrolls.getCompoundOrEmpty(id),f)){
                tell(p,"This scroll has no living seal.");return;
            }
        }else if(!Cultivation.monarch(journal)){
            tell(p,"Native Tao cannot cast grimoires. Seek an externally sealed scroll.");return;
        }
        long wait=journal.getLongOr("ready_"+f,0L)-now;
        if(wait>0){tell(p,"Recovering • "+((wait+19)/20)+"s");return;}
        int casts=journal.getIntOr("casts_"+f,0);
        int rank=gift?1:Math.min(Formula.rank(casts),1+Soul.rank(journal,1));
        int cost=f.cost+5*(rank-1);
        if(!gift&&!canMagik(p,f,cost)){tell(p,"Need "+cost+" personal Mana and "+supplement(p,f,cost)+" ambient Magikas.");return;}
        if(!manifest(p,f,rank,gift)){tell(p,"No valid target or effect already active.");return;}
        eternia.combat.Clash.cast(p);
        journal.putLong("ready_"+f,now+f.delay);
        if(gift){
            db.scrolls.remove(id);stack.shrink(1);
            tell(p,f.title+" • The writer’s seal is spent.");
        }else{
            journal.putInt("casts_"+f,Math.min(1000000,casts+1));payMagik(p,f,cost);
            tell(p,f.title+" • Rank "+rank+" • "+Cultivation.mana(journal)+"/"+Cultivation.manaMax(journal)+" Mana");
        }
        db.setDirty();
    }
    static boolean manifest(ServerPlayer p,Formula f,int rank,boolean gift){
        if(f==Formula.EMBER||f==Formula.FROST||f==Formula.CHORD){
            Vec3 a=p.getEyePosition(),b=p.pick(18+(gift?0:Circuits.rank(Meditation.journal(p),2)),0,false).getLocation();
            var hit=ProjectileUtil.getEntityHitResult(p,a,b,new AABB(a,b).inflate(1),
                t->t instanceof LivingEntity&&t.isPickable()&&!t.isSpectator()&&!p.isAlliedTo(t),a.distanceToSqr(b));
            if(hit==null||!(hit.getEntity() instanceof LivingEntity target)||
                !target.hurtServer(p.level(),p.damageSources().indirectMagic(p,p),(f==Formula.EMBER?4:2)+rank*2))return false;
            var path=hit.getLocation().subtract(a);
            for(int n=1;n<=22;n++){
                var point=a.add(path.scale(n/22.0));
                p.level().sendParticles(f==Formula.EMBER?ParticleTypes.FLAME:f==Formula.FROST?ParticleTypes.SNOWFLAKE:ParticleTypes.NOTE,point.x,point.y,point.z,1,.025,.025,.025,0);
            }
            if(f==Formula.EMBER&&!target.fireImmune())target.igniteForSeconds(1+rank);
            if(f==Formula.FROST)target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,40+rank*20,0),p);
            if(f==Formula.CHORD)target.knockback(.35+.15*rank,p.getX()-target.getX(),p.getZ()-target.getZ(),p.damageSources().indirectMagic(p,p),0f);
            return true;
        }
        var effect=switch(f){
            case TIDE->MobEffects.WATER_BREATHING;
            case STONE->MobEffects.RESISTANCE;
            case GALE->MobEffects.SPEED;
            default->MobEffects.NIGHT_VISION;
        };
        int seconds=switch(f){case TIDE->30;case STONE->8;case GALE->10;default->Tao.duration(gift?Tao.START:pool(p).max(),true)/20;};
        int circuit=switch(f){case TIDE->3;case STONE->5;case GALE->4;default->0;};
        int ticks=seconds*(18+2*rank);
        if(!gift)ticks=(int)(ticks*Circuits.duration(Meditation.journal(p)));
        return !p.hasEffect(effect)&&p.addEffect(new MobEffectInstance(effect,ticks,0,false,true,true));
    }
}
