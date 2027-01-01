package eternia.artisans;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import static eternia.artisans.Artisans.*;
import static eternia.artisans.Focus.*;
import static eternia.artisans.Rules.*;

final class Meditation extends SavedData {
    private static final net.minecraft.world.level.saveddata.SavedDataType<Meditation> TYPE = new net.minecraft.world.level.saveddata.SavedDataType<>(
        net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia","artisans_focus"), Meditation::new,
        net.minecraft.nbt.CompoundTag.CODEC.xmap(tag -> new Meditation(tag,null), v -> v.save(new net.minecraft.nbt.CompoundTag(),null)),null);

    // The overworld clock and player UUID keep charges shared across dimensions,
    // different gems, login sessions and both stat choices.
    private final CompoundTag players;
    CompoundTag scrolls=new CompoundTag(),regions=new CompoundTag();
    boolean systemus;
    /** New worlds start with Systemus active (Noxys, 20 Dec 2026); /eternia systemus dormant turns it off for primordial tests. */
    private Meditation(){players=new CompoundTag();systemus=true;}
    private Meditation(CompoundTag root,HolderLookup.Provider lookup){players=root.getCompoundOrEmpty("players");scrolls=root.getCompoundOrEmpty("scrolls");regions=root.getCompoundOrEmpty("regions");systemus=root.getBooleanOr("systemus",true);}
    public CompoundTag save(CompoundTag root,HolderLookup.Provider lookup){root.put("players",players);root.put("scrolls",scrolls);root.put("regions",regions);root.putBoolean("systemus",systemus);return root;}
    /** Words held by any soul in this world. */
    java.util.Set<String> claimedWords(){return Soul.claimed(players);}
    /** Launch tests: a test player who is done gives back their Word, or the real rolls would run short of them. */
    public static void forget(ServerPlayer p){var db=get(p);db.players.remove(p.getStringUUID());db.setDirty();}
    static Meditation get(ServerPlayer p){
        return get(p.level().getServer());
    }
    static Meditation get(net.minecraft.server.MinecraftServer server){
        return server.getDataStorage().computeIfAbsent(TYPE);
    }
    static long clock(ServerPlayer p){return p.level().getServer().overworld().getGameTime();}
    static CompoundTag journal(ServerPlayer p){
        Meditation db=get(p);
        String key=p.getStringUUID();
        if(!eternia.port.NbtCompat.contains(db.players,key,Tag.TAG_COMPOUND)){
            db.players.put(key,new CompoundTag());db.setDirty();
        }
        var d=db.players.getCompoundOrEmpty(key);
        if(Tao.migrate(d,clock(p)))db.setDirty();
        if(db.systemus&&Tao.seal(d))db.setDirty();
        if(Cultivation.init(d))db.setDirty();
        if(!d.contains("aptitude")){d.putInt("aptitude",Math.floorMod(p.getUUID().hashCode(),3));db.setDirty();}
        if(db.systemus){
            if(d.getStringOr("word","").isBlank()){Soul.assign(d,Soul.claimed(db.players));db.setDirty();}
            if(Cultivation.enforce(d,true)){
                db.setDirty();
                tell(p,"SYSTEMUS • A Monarch has attached to your soul.");
            }
        }
        return d;
    }
    static void replaceJournal(ServerPlayer p,CompoundTag next){
        var db=get(p);db.players.put(p.getStringUUID(),next);db.setDirty();
    }
    record Stat(CompoundTag data,String key){
        int base(){return Tao.capacity(data.getIntOr(key,0));}
        int room(){return Tao.CAP-base();}
        void grow(int gain){data.putInt(key,base()+gain);}
    }
    record Balance(Stat tao,int available,int waitSeconds){}
    static Balance balance(ServerPlayer p,CompoundTag journal){
        Stat tao=new Stat(journal,"tao");
        long used=0,gain=0,now=clock(p);
        int wait=0;
        ListTag draws=journal.getListOrEmpty("draws");
        for(int i=draws.size()-1;i>=0;i--){
            CompoundTag entry=draws.getCompoundOrEmpty(i);
            long left=remaining(now,entry.getLongOr("tick",0L));
            if(left<=0){draws.remove(i);continue;}
            used+=entry.getIntOr("draw",0);gain+=entry.getIntOr("gain",0);
            wait=(int)((left+19)/20);
        }
        journal.put("draws",draws);
        return new Balance(tao,allowance(tao.base(),gain,used),wait);
    }
    static final class Session {
        ItemStack gem;
        CompoundTag snapshot;
        int token,path,draw,seed;
        long down=-1;
        Session(ItemStack item){gem=item;snapshot=tag(item);token=RNG.nextInt();}
    }
    static final Map<UUID,Session> active=new HashMap<>();
    static void cancel(ServerPlayer p){active.remove(p.getUUID());}
    static void abort(ServerPlayer p,String msg){
        cancel(p);PacketDistributor.sendToPlayer(p,new Signal(0,0,0,0,0,0,0,0));tell(p,msg);
    }
    static void open(ServerPlayer p,ItemStack item){
        sessions.remove(p.getUUID());cancel(p);
        Session s=new Session(item);
        int charge=s.snapshot.getIntOr("mp",0);
        if(charge<=0||charge>10000000){tell(p,"No energy remains.");return;}
        Meditation book=get(p);
        String key=p.getStringUUID();
        CompoundTag log=journal(p);
        Balance b=balance(p,log);
        if(b==null){tell(p,"Unable to read your reserves.");return;}
        book.players.put(key,log);book.setDirty();
        if(b.available==0){
            tell(p,b.waitSeconds>0?"Next charge in "+((b.waitSeconds+59)/60)+" min":"Your reserves need time to recover.");return;
        }
        int limit=Math.min(charge,b.available);
        int draw=Math.min(limit,b.tao.room());
        if(draw==0){tell(p,"Your Tao is at capacity.");return;}
        active.put(p.getUUID(),s);
        PacketDistributor.sendToPlayer(p,new Signal(10,s.token,s.snapshot.getIntOr("tier",0),log.getIntOr("round",0),
            charge,Math.min(charge,b.available),draw,0));
    }
    static void breathe(ServerPlayer p,Session s,CompoundTag log){
        s.down=-1;s.token=RNG.nextInt();
        if(!log.contains("pulse"))log.putInt("pulse",RNG.nextInt());
        s.seed=log.getIntOr("pulse",0);
        PacketDistributor.sendToPlayer(p,new Signal(11,s.token,s.snapshot.getIntOr("tier",0),log.getIntOr("round",0),
            s.path,log.getIntOr("sum",0),s.seed,s.draw,log.contains("inhale")?1:0));
    }
    static boolean receive(ServerPlayer p,Signal packet){
        Session s=active.get(p.getUUID());
        if(s==null)return false;
        if(s.token!=packet.token())return true;
        if(packet.mode()==-1){cancel(p);return true;}
        if(!p.isAlive()||p.isSpectator()||p.getMainHandItem()!=s.gem||!s.gem.is(GEM.get())
                ||!s.snapshot.equals(tag(s.gem))){
            abort(p,"Meditation interrupted. No energy spent.");return true;
        }
        Meditation book=get(p);
        CompoundTag log=journal(p);
        if(packet.mode()==10&&s.path==0&&packet.x()==1){
            Balance b=balance(p,log);
            if(b==null){abort(p,"Attributes unavailable.");return true;}
            s.path=packet.x();
            s.draw=Math.min(s.snapshot.getIntOr("mp",0),Math.min(b.available,b.tao.room()));
            if(s.draw<=0){abort(p,"No charge available.");return true;}
            breathe(p,s,log);book.setDirty();return true;
        }
        if(s.path==0)return true;
        if(packet.mode()==13&&packet.x()==(log.contains("inhale")?1:0)&&s.down<0){s.down=System.nanoTime();return true;}
        if(packet.mode()!=14||s.down<0)return true;
        long server=(System.nanoTime()-s.down)/1000000;
        if(!Technique.validFrame(packet.x(),server,p.connection.latency(),true)){
            tell(p,"Timing interrupted • repeat this breath");breathe(p,s,log);return true;
        }
        long elapsed=packet.x();
        int half=accuracy(elapsed,s.seed);
        if(!log.contains("inhale")){
            log.putInt("inhale",half);log.remove("pulse");
            breathe(p,s,log);book.setDirty();return true;
        }
        int score=paired(log.getIntOr("inhale",0),half),round=log.getIntOr("round",0)+1,sum=log.getIntOr("sum",0)+score;
        book.setDirty();
        if(round<ROUNDS){
            log.remove("inhale");log.putInt("round",round);log.putInt("sum",sum);log.remove("pulse");
            sound(p,p.blockPosition(),score==10000?SoundEvents.AMETHYST_BLOCK_CHIME:score>0?SoundEvents.AMETHYST_BLOCK_HIT:SoundEvents.STONE_HIT);
            breathe(p,s,log);return true;
        }
        Balance b=balance(p,log);
        if(b==null){abort(p,"Attributes unavailable.");return true;}
        Stat target=b.tao;
        int drain=Math.min(s.draw,Math.min(b.available,target.room()));
        if(drain<=0){abort(p,"No charge available.");return true;}
        int gain=amount(drain,sum),left=s.snapshot.getIntOr("mp",0)-drain;
        cancel(p);
        if(gain>0)target.grow(gain);
        CompoundTag record=new CompoundTag();
        record.putLong("tick",clock(p));record.putInt("draw",drain);record.putInt("gain",gain);
        log.getListOrEmpty("draws").add(record);
        log.remove("inhale");log.remove("pulse");log.remove("sum");log.remove("round");
        int tier=s.snapshot.getIntOr("tier",0);
        if(left==0)s.gem.shrink(1);
        else{
            ItemStack original=s.gem;
            if(original.getCount()>1)s.gem=original.split(1);
            s.snapshot.putBoolean("drained",true);
            s.snapshot.putInt("mp",left);
            label(s.gem,s.snapshot,NAME[tier]+" • "+grade(s.snapshot.getIntOr("quality",0))+" • "+left+" energy");
            if(original!=s.gem)Lapidary.give(p,s.gem);
        }
        burst(p,p.blockPosition(),gain>0);
        PacketDistributor.sendToPlayer(p,new Signal(12,model(tier,s.snapshot.getIntOr("quality",0)),tier,gain,s.path,sum/ROUNDS,drain,left));
        return true;
    }
}
