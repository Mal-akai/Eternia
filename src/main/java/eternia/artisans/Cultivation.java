package eternia.artisans;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

// The soul, workers, bound anatomy, and spendable reserves are independent ledgers.
final class Cultivation {
    static final int RATE=10,RANK_COST=50,CIRCUIT_COST=50,SKILL_COST=50,POINT_CAP=1000000;
    static final java.util.Map<ServerPlayer,net.minecraft.world.phys.Vec3> positions=new java.util.WeakHashMap<>();
    static int aptitude(CompoundTag d){return d.contains("aptitude")?Math.clamp(d.getIntOr("aptitude",0),0,2):1;}
    static String aptitudeName(CompoundTag d){return switch(aptitude(d)){case 0->"Physical";case 2->"Magika";default->"Balanced";};}
    static int workoutGain(CompoundTag d){return eternia.race.Birth.HALFLING.equals(birth(d))?5:3-aptitude(d);}
    static int channelGain(CompoundTag d){return eternia.race.Birth.ELF.equals(birth(d))?5:1+aptitude(d);}
    /** What humankind was born as: elves are all mana, halflings all body. It stays with the soul when the body turns. */
    static String birth(CompoundTag d){return d.getStringOr(eternia.race.Birth.AS,"");}
    static int conversionLimit(CompoundTag d){return 5<<aptitude(d);}
    static boolean monarch(CompoundTag d){return d.getBooleanOr("monarch",false);}
    // Policy is authoritative soul data, never a character-selection option.
    enum MonarchPolicy { STANDARD, BLOCKED, DESTROYABLE }
    static MonarchPolicy policy(CompoundTag d){
        if(d.contains("monarchPolicy")){
            try{return MonarchPolicy.valueOf(d.getStringOr("monarchPolicy",""));}catch(IllegalArgumentException ignored){}
        }
        var word=Soul.read(d);
        return word==null?MonarchPolicy.STANDARD:MonarchPolicy.valueOf(word.monarchPolicy());
    }
    static boolean destroyed(CompoundTag d){return d.getBooleanOr("monarchDestroyed",false);}
    static boolean enforce(CompoundTag d,boolean active){
        if(!active||monarch(d)||destroyed(d)||policy(d)==MonarchPolicy.BLOCKED)return false;
        Soul.assign(d); // identity precedes attachment
        return join(d);
    }
    static boolean destroyAllowed(CompoundTag d){
        return monarch(d)&&policy(d)==MonarchPolicy.DESTROYABLE;
    }
    static boolean shatter(CompoundTag d){
        if(!destroyAllowed(d))return false;
        return sever(d);
    }
    static int natural(CompoundTag d){return Math.clamp(d.getIntOr("naturalPP",0),0,POINT_CAP);}
    static int fused(CompoundTag d){return monarch(d)?Math.clamp(d.getIntOr("fusedPP",0),0,POINT_CAP):0;}
    static int workers(CompoundTag d){return monarch(d)?Math.clamp(d.getIntOr("workers",0),0,POINT_CAP):0;}
    static int naturalExpression(CompoundTag d){return d.getIntOr("nativeExpression",0);}
    static int physicalSkill(int skills){return Soul.rank(skills,0);}
    static int magicalSkills(int skills){return Soul.rank(skills,1)+Soul.rank(skills,2);}
    /** Body ranks given for free by the background and the body, so they never count as paid for with points.
     *  Characters made before these were counted (they have a background) were given two. */
    static int granted(CompoundTag d){
        return Math.clamp(d.getIntOr("grantedRanks",d.contains("background")?2:0),0,Body.used(d.getIntOr("naturalBody",0)));
    }
    static int naturalSpent(CompoundTag d){
        return RANK_COST*(Body.used(d.getIntOr("naturalBody",0))-granted(d)+d.getIntOr("naturalStride",0)+naturalExpression(d))+d.getIntOr("treeNatural",0);
    }
    static int physicalSpent(CompoundTag d){
        return RANK_COST*(Body.used(d.getIntOr("body",0))-granted(d)+physicalSkill(d.getIntOr("allocation",0))+naturalExpression(d))+d.getIntOr("treeNatural",0)+d.getIntOr("treeFused",0);
    }
    static int naturalFree(CompoundTag d){return Math.max(0,natural(d)-naturalSpent(d));}
    static int fusedFree(CompoundTag d){return Math.max(0,fused(d)-Math.max(0,physicalSpent(d)-naturalSpent(d)));}
    // A rank comes from a single source. Partial natural/fused balances cannot be combined.
    static int freeRanks(CompoundTag d){return naturalFree(d)/RANK_COST+fusedFree(d)/RANK_COST;}
    /** Systemus assistance (#42/#45): while it seals a soul it also supplies a base Stamina and Mana pool, so a new
     *  character can use skills from the first day. PROVISIONAL sizes. Once the seal is gone the soul supplies its own ({@link eternia.power.Scaling#pool}). */
    static final int ASSIST_STAMINA=60, ASSIST_MANA=60;
    static int staminaMax(CompoundTag d){return (int)Math.min(100000,(40L+natural(d)+fused(d)+(Tao.sealed(d)?ASSIST_STAMINA:eternia.power.Scaling.pool(Tao.free(d)))+d.getIntOr("treeStamina",0))*(d.getStringOr("race","").equals(eternia.race.Vampire.VAMPIRE)?1:eternia.race.Birth.stamina(birth(d))));}
    static int stamina(CompoundTag d){return Math.clamp(d.getIntOr("stamina",0),0,staminaMax(d));}
    /** Magika Points built into circuits. They still hold Mana, as spent Physical Points still hold Stamina. */
    static int bound(CompoundTag d){return monarch(d)?CIRCUIT_COST*Circuits.used(d.getIntOr("circuits",0))+SKILL_COST*magicalSkills(d.getIntOr("allocation",0)):0;}
    static int manaMax(CompoundTag d){return eternia.race.Demon.mana(d,(int)Math.round((workers(d)+bound(d)+(Tao.sealed(d)?ASSIST_MANA:eternia.power.Scaling.pool(Tao.free(d)))+d.getIntOr("treeMana",0)+Circuits.mana(d))*eternia.race.Birth.mana(birth(d))*eternia.race.DragonBlood.mana(d))+d.getIntOr("labMana",0));}
    static int mana(CompoundTag d){return Math.clamp(d.getIntOr("manaBalance",0),0,manaMax(d));}
    static boolean init(CompoundTag d){
        if(d.getIntOr("cultivationVersion",0)==1)return false;
        // Old prototype points were refundable and never represented workers. Preserve body training
        // as legacy natural ranks, discard prototype magical investment rather than invent workers.
        int body=d.getIntOr("body",0);
        if(!ranksValid(body))body=0;
        int stride=Math.min(2,Soul.rank(d.getIntOr("allocation",0),0));
        d.putInt("naturalPP",RANK_COST*(Body.used(body)+stride));
        d.putInt("naturalBody",body);d.putInt("naturalStride",stride);
        d.putInt("body",body);d.putInt("allocation",stride);d.putInt("circuits",0);
        d.putInt("nativeExpression",0);d.putInt("stamina",staminaMax(d));
        d.putInt("cultivationVersion",1);return true;
    }
    static boolean ranksValid(int mask){
        for(int i=0;i<8;i++)if(Body.rank(mask,i)>10)return false;
        return true;
    }
    static boolean skillsValid(int mask){return mask>=0&&mask<64&&Soul.rank(mask,0)<=2&&Soul.rank(mask,1)<=2&&Soul.rank(mask,2)<=2;}
    static boolean increasing(int before,int after,int fields,int bits){
        int mask=(1<<bits)-1;
        for(int i=0;i<fields;i++)if(((after>>>(bits*i))&mask)<((before>>>(bits*i))&mask))return false;
        return true;
    }
    static boolean invest(CompoundTag d,int body,int skills,int circuits){
        int oldBody=d.getIntOr("body",0),oldSkills=d.getIntOr("allocation",0),oldCircuits=d.getIntOr("circuits",0);
        boolean mon=monarch(d);
        if(Tao.ascended(d))return false;
        if(!ranksValid(body)||!skillsValid(skills)||!Circuits.valid(circuits)||
            !increasing(oldBody,body,8,4)||!increasing(oldSkills,skills,3,2)||!increasing(oldCircuits,circuits,6,4))return false;
        if(!mon&&(circuits!=0||Soul.rank(skills,2)!=0))return false;
        int physical=Body.used(body)-Body.used(oldBody)+physicalSkill(skills)-physicalSkill(oldSkills);
        int expr=Soul.rank(skills,1)-Soul.rank(oldSkills,1);
        int naturalOnly=mon?0:expr;
        int workerCost=mon?CIRCUIT_COST*(Circuits.used(circuits)-Circuits.used(oldCircuits))+SKILL_COST*(magicalSkills(skills)-magicalSkills(oldSkills)):0;
        if(naturalOnly*RANK_COST>naturalFree(d)||physical>freeRanks(d)-naturalOnly||workerCost>workers(d))return false;
        int availableNatural=(naturalFree(d)/RANK_COST)-naturalOnly;
        int newNaturalBody=d.getIntOr("naturalBody",0);
        for(int i=0;i<8;i++){
            int n=Math.min(availableNatural,Body.rank(body,i)-Body.rank(oldBody,i));availableNatural-=n;
            newNaturalBody=Circuits.replace(newNaturalBody,i,Body.rank(newNaturalBody,i)+n);
        }
        int n=Math.min(availableNatural,physicalSkill(skills)-physicalSkill(oldSkills));
        d.putInt("naturalStride",d.getIntOr("naturalStride",0)+n);
        d.putInt("naturalBody",newNaturalBody);d.putInt("body",body);
        if(!mon)d.putInt("nativeExpression",Soul.rank(skills,1));
        d.putInt("allocation",skills);d.putInt("circuits",circuits);
        d.putInt("workers",workers(d)-workerCost);d.putInt("manaBalance",mana(d));
        return true;
    }
    static boolean convert(CompoundTag d,int amount){
        int max=Tao.max(d),left=Tao.current(d);
        if(!monarch(d)||Tao.ascended(d)||amount<=0||amount>=max||amount>left||amount>(POINT_CAP-workers(d))/RATE)return false;
        int previous=mana(d);
        d.putInt("tao",max-amount);d.putInt("taoLeft",left-amount);
        d.putInt("workers",workers(d)+amount*RATE);
        d.putInt("manaBalance",previous); // creating processors does not also create free fuel
        return true;
    }
    static boolean fuse(CompoundTag d,int amount){
        if(!monarch(d)||Tao.ascended(d)||amount<=0||amount>workers(d)||amount>POINT_CAP-fused(d))return false;
        d.putInt("workers",workers(d)-amount);d.putInt("fusedPP",fused(d)+amount);
        d.putInt("manaBalance",mana(d));return true;
    }
    /** Every rank this soul has trained, spent or not: what Systemus weighs, and what ascending boils down into Tao. */
    static int ranks(CompoundTag d){
        return Math.min(eternia.power.Scaling.MOST_RANKS,Body.used(d.getIntOr("body",0))+Circuits.used(d.getIntOr("circuits",0))+Soul.used(d.getIntOr("allocation",0))
            +freeRanks(d)+workers(d)/CIRCUIT_COST);
    }
    /** The reset: every rank and point becomes maximum Tao, and Systemus' seal is gone for good. Returns the new maximum. */
    static int ascend(CompoundTag d){
        int tao=Math.min(Tao.CAP,eternia.power.Scaling.ascended(ranks(d))+(Tao.sealed(d)?0:Tao.capacity(d.getIntOr("tao",0))));
        for(String k:new String[]{"body","naturalBody","naturalStride","naturalPP","fusedPP","workers","circuits","allocation","nativeExpression","grantedRanks",
            "treeNodes","treeNatural","treeFused","assimilation","assimilateAge","overAge"})d.remove(k);
        d.putBoolean("sealed",false);d.putBoolean("ascended",true);d.putInt("tao",tao);d.putInt("taoLeft",tao);
        return tao;
    }
    static boolean payMana(CompoundTag d,int amount){
        if(amount<0||mana(d)<amount)return false;
        d.putInt("manaBalance",mana(d)-amount);return true;
    }
    /** Ticks without running, skills or fight moves after which Stamina comes back: a twentieth each second, so 20 seconds from empty to full. */
    static final int REST=30;
    static boolean payStamina(CompoundTag d,int amount){
        if(amount<0||stamina(d)<amount)return false;
        d.putInt("stamina",stamina(d)-amount);return true;
    }
    static boolean join(CompoundTag d){
        if(monarch(d)||destroyed(d)||policy(d)==MonarchPolicy.BLOCKED)return false;
        // Native Word mastery remains stored but is dormant on the Monarch route.
        d.putInt("allocation",physicalSkill(d.getIntOr("allocation",0)));d.putBoolean("monarch",true);return true;
    }
    static boolean sever(CompoundTag d){
        if(!monarch(d))return false;
        d.putBoolean("monarch",false);d.putBoolean("monarchDestroyed",true);
        PlayerPoints.dropFusedNodes(d);
        d.putInt("workers",0);d.putInt("fusedPP",0);d.putInt("manaBalance",0);d.putInt("circuits",0);
        d.putInt("body",d.getIntOr("naturalBody",0));
        d.putInt("allocation",d.getIntOr("naturalStride",0)|(naturalExpression(d)<<2));
        d.putInt("stamina",stamina(d));return true;
    }
    static void train(ServerPlayer p,CompoundTag d,int cost){
        if(!Energy.survival(p)||!payStamina(d,cost))return;
        if(cost>0)d.putLong("lastExertion",Meditation.clock(p));
        Training.exercise(p,Training.Kind.BODY);
    }
    static void notifyRank(ServerPlayer p, CompoundTag d, int before) {
        if (PlayerPoints.systemus(p) && freeRanks(d) > before) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
            "Physical rank ready • " + freeRanks(d) + " available in Character").withColor(0xff9fe3a8));
    }
    // Called once per second of actual travel. Rest and relogging never count.
    static void sprint(ServerPlayer p, CompoundTag d) {
        if (!payStamina(d,2)) { p.setSprinting(false); return; }
        d.putLong("lastExertion", Meditation.clock(p));
        if (PlayerPoints.systemus(p) && !Tao.sealed(d) && natural(d) < POINT_CAP) {
            int seconds = d.getIntOr("sprintSeconds",0) + 1;
            if (seconds >= 300 && Tao.ascended(d)) { Tao.exercise(d, eternia.power.Scaling.POINT_ENERGY); seconds = 0; }
            if (seconds >= 300) {
                int before = freeRanks(d);
                d.putInt("naturalPP",natural(d)+1);
                notifyRank(p,d,before);
                seconds = 0;
            }
            d.putInt("sprintSeconds",seconds);
        }
        Meditation.get(p).setDirty();
    }
    static void tick(ServerPlayer p,CompoundTag d){
        var before=positions.put(p,p.position());
        double travel=before==null?0:p.position().subtract(before).horizontalDistanceSqr();
        boolean mobile=p.isSprinting()&&p.onGround()&&!p.isPassenger()&&travel>0.16&&travel<100;
        if(mobile)sprint(p,d);
        else if(Meditation.clock(p)-d.getLongOr("lastExertion",0L)>=REST&&p.getFoodData().getFoodLevel()>0)
            d.putInt("stamina",Math.min(staminaMax(d),stamina(d)+Math.max(4,staminaMax(d)/20)));
        // Mana refills slowly on its own, a hundredth each second (Monarch workers refine their own share below).
        // In a Mana void nothing comes back: whatever a body gathers runs straight out of it.
        boolean hollow=eternia.science.Voids.over(p);
        if(!hollow&&mana(d)<manaMax(d))d.putInt("manaBalance",Math.min(manaMax(d),mana(d)+Math.max(2,manaMax(d)/100)));
        mend(p,d);
        if(monarch(d)&&Tao.max(d)>50&&p.tickCount%(1200>>aptitude(d))==0)convert(d,1);
        if(!hollow&&monarch(d)&&mana(d)<manaMax(d)&&Tao.current(d)>0&&p.tickCount%(aptitude(d)==0?160:aptitude(d)==1?100:60)==0){
            // Existing workers refine SEPARATE spendable fuel from current Tao; no new workers
            // are created by this transaction and no maximum Tao is restored.
            int restored=Math.min(RATE,manaMax(d)-mana(d));
            d.putInt("taoLeft",Tao.current(d)-1);
            d.putInt("manaBalance",mana(d)+restored);
        }
    }
    /** The soul closing the wounds of a rested body right now. It is no choice of the player's, so it breaks no contract. */
    static boolean mending;
    /** Health grows far past what food can heal, so a free soul mends its part of it once the fight is over. */
    static void mend(ServerPlayer p,CompoundTag d){
        double extra=eternia.power.Scaling.health(Tao.free(d))*p.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if(extra<=0||p.getHealth()>=p.getMaxHealth()||p.getFoodData().getFoodLevel()<=0
            ||p.getLastHurtByMob()!=null&&p.tickCount-p.getLastHurtByMobTimestamp()<eternia.power.Scaling.MEND_WAIT
            ||p.getLastHurtMob()!=null&&p.tickCount-p.getLastHurtMobTimestamp()<eternia.power.Scaling.MEND_WAIT)return;
        mending=true;
        try{p.heal((float)(extra*eternia.power.Scaling.MEND));}finally{mending=false;}
    }
    static int convert(ServerPlayer p,int amount,boolean fusion){
        var d=Meditation.journal(p);
        if(!fusion&&(amount>conversionLimit(d)||Meditation.clock(p)<d.getLongOr("nextCultivate",0L))){
            Artisans.tell(p,"Monarch cultivation limit "+conversionLimit(d)+" Tao per 15 seconds.");return 0;
        }
        if(!Energy.survival(p)||!(fusion?fuse(d,amount):convert(d,amount))){Artisans.tell(p,"Insufficient reserves or no Monarch.");return 0;}
        if(!fusion)d.putLong("nextCultivate",Meditation.clock(p)+300);
        Meditation.get(p).setDirty();Body.apply(p,d);Energy.sync(p);
        Artisans.tell(p,fusion?"Workers permanently fused into your body.":"Monarch consumed "+amount+" maximum and current Tao.");
        return 1;
    }
    static int temper(ServerPlayer p){
        var d=Meditation.journal(p);long now=Meditation.clock(p);
        if(Tao.ascended(d)){Artisans.tell(p,"Your soul carries your body now. It grows with your Tao.");return 0;}
        if(!Energy.survival(p)||monarch(d)||Tao.max(d)<300||Tao.current(d)<10||now<d.getLongOr("temperReady",0L)){
            Artisans.tell(p,"Native body tempering requires 300 maximum Tao, 10 current Tao and a 30-second recovery.");return 0;
        }
        d.putInt("taoLeft",Tao.current(d)-10);
        d.putInt("naturalPP",Math.min(POINT_CAP,natural(d)+5*workoutGain(d)));
        d.putLong("temperReady",now+600);Meditation.get(p).setDirty();Energy.sync(p);
        Artisans.tell(p,"Native Tao tempered your body. +"+5*workoutGain(d)+" natural development.");return 1;
    }
    static int shatter(ServerPlayer p){
        var d=Meditation.journal(p);
        if(!Energy.survival(p)||!shatter(d)){Artisans.tell(p,"Your soul does not possess the authority to destroy its Monarch.");return 0;}
        refreshAfterLoss(p);
        Artisans.tell(p,"Your Monarch has been destroyed. Its investments are lost; natural development remains.");
        return 1;
    }
    static void refreshAfterLoss(ServerPlayer p){
        Meditation.get(p).setDirty();Body.apply(p,Meditation.journal(p));Energy.sync(p);Resistance.sync(p);
    }
    static int sever(ServerPlayer p){
        var d=Meditation.journal(p);if(!sever(d))return 0;
        refreshAfterLoss(p);
        Artisans.tell(p,"Monarch severed. Its workers and their investments are lost; natural training remains.");return 1;
    }
}
