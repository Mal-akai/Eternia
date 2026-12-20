package eternia.artisans;

import java.util.*;
import net.minecraft.nbt.CompoundTag;

/** Soul identity references stable Word IDs; the definition lives in the data registry. */
final class Soul {
    private static final Map<String,Soul> BY_NAME=new LinkedHashMap<>();
    private static final Map<Integer,Soul> BY_ID=new HashMap<>();
    private static final Soul UNKNOWN=new Soul(null);
    // Old prototype names occurred in player journals and paid rune records. They are read aliases, never separate Words.
    private static final Map<String,String> LEGACY_KEYS=Map.of("BREATH","BREATHE","MOTION","PROPEL","REVELATION","UNCOVER","STILLNESS","STILL","MUSIC","RESONATE");
    static {
        for(var word:WordRegistry.DATA.words().values()){
            Soul s=new Soul(word);BY_NAME.put(word.key(),s);
        }
        WordRegistry.DATA.byId().forEach((id,word)->BY_ID.put(id,BY_NAME.get(word.key())));
    }
    private static final Soul[] ROLLABLE=WordRegistry.DATA.rollingPool().stream().map(w->BY_NAME.get(w.key())).toArray(Soul[]::new);
    static final Soul KINDLE=BY_NAME.get("KINDLE"),BREATHE=BY_NAME.get("BREATHE"),SHELTER=BY_NAME.get("SHELTER"),
        PROPEL=BY_NAME.get("PROPEL"),UNCOVER=BY_NAME.get("UNCOVER"),STILL=BY_NAME.get("STILL"),RESONATE=BY_NAME.get("RESONATE");
    // Source compatibility while callers migrate names; all constants reference the same canonical objects.
    static final Soul BREATH=BREATHE,MOTION=PROPEL,REVELATION=UNCOVER,STILLNESS=STILL,MUSIC=RESONATE;
    final WordRegistry.Word definition;
    final String affinity;
    final Formula expression;
    Soul(WordRegistry.Word definition){
        this.definition=definition;
        affinity=definition==null?"Unknown":definition.affinity();
        var a=definition==null?null:WordRegistry.DATA.abilities().get(definition.primaryNative());
        expression=a==null?null:a.formula();
    }
    String name(){return definition==null?"UNKNOWN":definition.key();}
    @Override public String toString(){return name();}
    int id(){return definition==null?-1:definition.id();}
    static Soul[] values(){return ROLLABLE.clone();}
    static Soul byName(String name){if(name==null)return null;String k=name.toUpperCase(Locale.ROOT);return BY_NAME.get(LEGACY_KEYS.getOrDefault(k,k));}
    static Soul byId(int id){return BY_ID.get(id);}
    static WordRegistry.Stage stage(CompoundTag d){return WordRegistry.Stage.read(d);}
    static boolean revealed(CompoundTag d){return stage(d)!=WordRegistry.Stage.LATENT;}
    String label(CompoundTag d){return (revealed(d)?name():"Hidden Word")+" / "+affinity;}
    static String uiLabel(int id){
        if(id<=-2){
            int index=-id-2;var f=Formula.values();
            return index>=0&&index<f.length?"Hidden Word / "+f[index].element:"Unknown Word";
        }
        var s=byId(id);return s==null?"Unknown Word":s.name()+" / "+s.affinity;
    }
    int displayId(CompoundTag d){
        if(revealed(d))return id();
        for(var f:Formula.values())if(aligned(this,f))return -2-f.ordinal();
        return -1;
    }
    boolean accepts(Formula f){
        if(definition==null)return false;
        for(String link:definition.nativeAbilities()){
            var a=WordRegistry.DATA.abilities().get(link);
            if(a!=null&&a.scope()==WordRegistry.Scope.NATIVE_AFFINITY&&a.formula()==f&&WordRegistry.nativeAllowed(definition,a,WordRegistry.Stage.LATENT))return true;
        }
        return false;
    }
    boolean canExpress(CompoundTag d){
        var a=definition==null?null:WordRegistry.DATA.abilities().get(definition.primaryNative());
        return expression!=null&&WordRegistry.nativeAllowed(definition,a,stage(d));
    }
    String monarchPolicy(){return definition==null?"STANDARD":definition.monarchPolicy();}
    static Soul read(CompoundTag d){
        if(!d.contains("word")||d.getStringOr("word","").isBlank())return null;
        // Unknown saved keys stay intact. Never silently change a soul because a data entry disappeared.
        var known=byName(d.getStringOr("word",""));
        return known==null?UNKNOWN:known;
    }
    static Soul assign(CompoundTag d){return assign(d,Set.of());}
    /**
     * Rolls a Word for a new soul. Every Word has one owner per world (Noxys, 20 Dec 2026): Words already held by
     * someone in {@code taken} are skipped. If every rollable Word is held, a held one is reused and logged.
     */
    static Soul assign(CompoundTag d,Set<String> taken){
        var old=read(d);if(old!=null)return old;
        var free=Arrays.stream(ROLLABLE).filter(s->!taken.contains(s.name())).toArray(Soul[]::new);
        if(free.length==0)org.slf4j.LoggerFactory.getLogger("Eternia").warn("Every rollable Word is already held; reusing one. Add more verbs to the roll pool.");
        var from=free.length>0?free:ROLLABLE;
        var s=from[java.util.concurrent.ThreadLocalRandom.current().nextInt(from.length)];
        d.putString("word",s.name());return s;
    }
    /** Words held by any soul in this world's journal. */
    static Set<String> claimed(CompoundTag players){
        var out=new HashSet<String>();
        for(String k:players.keySet()){String w=players.getCompoundOrEmpty(k).getStringOr("word","");if(!w.isBlank()){var known=byName(w);out.add(known==null?w.toUpperCase(Locale.ROOT):known.name());}}
        return out;
    }
    static Soul reroll(Soul previous){
        var list=Arrays.stream(ROLLABLE).filter(s->s!=previous).toArray(Soul[]::new);
        return list[java.util.concurrent.ThreadLocalRandom.current().nextInt(list.length)];
    }
    static Soul of(net.minecraft.server.level.ServerPlayer p){
        var d=Meditation.journal(p);var before=read(d);var soul=assign(d);
        if(before==null)Meditation.get(p).setDirty();
        else if(soul!=UNKNOWN&&!soul.name().equals(d.getStringOr("word",""))){
            d.putString("word",soul.name());Meditation.get(p).setDirty();
        }
        return soul;
    }
    static boolean aligned(Soul s,Formula f){return s!=null&&s.affinity.equals(f.element);}
    static boolean allowed(Soul s,Formula f){return s!=null&&s.accepts(f);}
    static int budget(int cap){return Math.min(126,2+Math.max(0,cap-200)/50);}
    static int rank(int mask,int branch){return (mask>>(branch*2))&3;}
    static int used(int mask){return rank(mask,0)+rank(mask,1)+rank(mask,2);}
    static boolean valid(int mask,int cap){
        if(mask<0||mask>=64||used(mask)>budget(cap))return false;
        for(int i=0;i<3;i++)if(rank(mask,i)>2)return false;
        return true;
    }
    static int rank(CompoundTag d,int branch){return rank(d.getIntOr("allocation",0),branch);}
    static boolean authorises(CompoundTag stored,Formula f){
        return stored.read("writer",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&stored.getStringOr("formula","").equals(f.name())
            &&stored.getIntOr("paid",0)==f.cost&&("magika".equals(stored.getStringOr("source",""))||allowed(read(stored),f));
    }
}
