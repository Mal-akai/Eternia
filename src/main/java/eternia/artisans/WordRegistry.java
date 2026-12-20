package eternia.artisans;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Packaged data registry. Stable IDs and explicit ability links, never English-name inference. */
final class WordRegistry {
    enum Stage {
        LATENT, TRUE_SOUL, ENLIGHTENED;
        static Stage read(net.minecraft.nbt.CompoundTag d){
            try{return valueOf(d.getStringOr("wordStage",""));}catch(IllegalArgumentException ex){return LATENT;}
        }
    }
    enum Scope { NATIVE_AFFINITY, MAGIKA_SPELL, WORD_AUTHORITY, TECHNIQUE }
    enum Fuel { TAO, MANA, NTH, STAMINA }
    record Ability(String id,String title,Scope scope,String affinity,Fuel fuel,Stage minStage,String operation,boolean enabled,String description){
        Formula formula(){return operation==null||operation.isBlank()?null:Formula.valueOf(operation);}
        boolean usableAt(Stage stage){return enabled&&stage.ordinal()>=minStage.ordinal();}
    }
    record Word(int id,String key,String status,String owner,String meaning,String affinity,List<String> domains,boolean rollable,
                String monarchPolicy,List<String> nativeAbilities,String primaryNative){}
    record Catalog(Map<String,Word> words,Map<Integer,Word> byId,Map<String,Ability> abilities,List<Word> rollingPool){}
    static final Catalog DATA=load();
    private static <T> T read(String file,Class<T> type){
        try(var in=WordRegistry.class.getResourceAsStream("/eternia/registry/"+file)){
            if(in==null)throw new IllegalStateException("Missing Eternia registry "+file);
            try(var reader=new InputStreamReader(in,StandardCharsets.UTF_8)){
                var result=new Gson().fromJson(reader,type);
                if(result==null)throw new IllegalStateException("Empty registry "+file);
                return result;
            }
        }catch(IOException ex){throw new IllegalStateException(file,ex);}
    }
    static Catalog load(){return validate(read("words.json",Word[].class),read("abilities.json",Ability[].class));}
    static void require(boolean condition,String message){if(!condition)throw new IllegalStateException("Eternia Word registry: "+message);}
    static Catalog validate(Word[] words,Ability[] abilities){
        var names=new LinkedHashMap<String,Word>();var ids=new HashMap<Integer,Word>();var powers=new LinkedHashMap<String,Ability>();
        var pool=new ArrayList<Word>();
        for(var a:abilities){
            require(a!=null&&a.id()!=null&&a.id().matches("[a-z][a-z0-9_]*"),"invalid ability id");
            require(a.scope()!=null&&a.fuel()!=null&&a.minStage()!=null&&a.affinity()!=null&&a.title()!=null&&a.description()!=null,"missing ability fields "+a.id());
            require(powers.putIfAbsent(a.id(),a)==null,"duplicate ability "+a.id());
            Fuel expected=switch(a.scope()){case NATIVE_AFFINITY->Fuel.TAO;case MAGIKA_SPELL->Fuel.MANA;case WORD_AUTHORITY->Fuel.NTH;case TECHNIQUE->Fuel.STAMINA;};
            require(a.fuel()==expected,"wrong fuel for "+a.id());
            if(a.enabled()&&(a.scope()==Scope.NATIVE_AFFINITY||a.scope()==Scope.MAGIKA_SPELL)){
                require(a.formula()!=null&&a.formula().element.equals(a.affinity()),"invalid effect/affinity "+a.id());
            }
            if(a.enabled()&&a.scope()==Scope.WORD_AUTHORITY)require(false,"No conceptual Word handler exists yet: "+a.id());
        }
        for(var w:words){
            require(w!=null&&w.id()>=0&&w.key()!=null&&w.key().matches("[A-Z][A-Z0-9_]*"),"invalid Word");
            require(w.status()!=null&&Set.of("prototype","confirmed","historical","candidate").contains(w.status())&&w.owner()!=null&&w.meaning()!=null&&w.affinity()!=null&&w.domains()!=null&&w.nativeAbilities()!=null&&w.primaryNative()!=null,"missing/malformed Word fields "+w.key());
            require(Set.of("STANDARD","BLOCKED","DESTROYABLE").contains(w.monarchPolicy()),"invalid Monarch rule "+w.key());
            // Until actual character creation, only explicit prototype Words may roll.
            require(!w.rollable()||w.status().equals("prototype"),"unapproved Word in roll pool "+w.key());
            require(names.putIfAbsent(w.key(),w)==null&&ids.putIfAbsent(w.id(),w)==null,"duplicate Word key/id "+w.key());
            require(new HashSet<>(w.nativeAbilities()).size()==w.nativeAbilities().size(),"duplicate ability link "+w.key());
            for(String link:w.nativeAbilities()){
                var a=powers.get(link);
                require(a!=null&&(a.scope()==Scope.NATIVE_AFFINITY||a.scope()==Scope.WORD_AUTHORITY),"invalid native link "+w.key()+" / "+link);
                if(a.scope()==Scope.NATIVE_AFFINITY)require(w.affinity().equals(a.affinity()),"incompatible innate affinity "+w.key()+" / "+link);
            }
            if(!w.primaryNative().isBlank()){
                var a=powers.get(w.primaryNative());
                require(w.nativeAbilities().contains(w.primaryNative())&&a!=null&&a.scope()==Scope.NATIVE_AFFINITY&&a.enabled()&&a.formula()!=null,"invalid primary ability "+w.key());
            }
            if(w.rollable()){
                require(!w.primaryNative().isBlank(),"prototype rollable Word needs native expression "+w.key());pool.add(w);
            }
        }
        // The retired unrollable RESONATE candidate (1021) is a numeric read alias for the canonical live ID 6.
        // Keep only one registry Word/rollable identity; never allow this reserved ID to be reused.
        var resonate=names.get("RESONATE");
        if(resonate!=null&&resonate.id()==6){
            require(!ids.containsKey(1021),"retired RESONATE ID 1021 is reserved");
            ids.put(1021,resonate);
        }
        require(pool.size()>=2,"test roll pool must contain at least two Words");
        pool.sort(Comparator.comparingInt(Word::id));
        return new Catalog(Collections.unmodifiableMap(names),Collections.unmodifiableMap(ids),Collections.unmodifiableMap(powers),List.copyOf(pool));
    }
    static Ability spell(Formula f){return DATA.abilities().get("spell_"+f.name().toLowerCase(Locale.ROOT));}
    static boolean spellEnabled(Formula f){var a=spell(f);return a!=null&&a.enabled()&&a.scope()==Scope.MAGIKA_SPELL&&a.formula()==f;}
    static boolean enabled(String id){var a=DATA.abilities().get(id);return a!=null&&a.enabled();}
    static boolean nativeAllowed(Word w,Ability a,Stage stage){
        if(w==null||a==null||!a.usableAt(stage)||!w.nativeAbilities().contains(a.id()))return false;
        return a.scope()==Scope.NATIVE_AFFINITY?w.affinity().equals(a.affinity()):a.scope()==Scope.WORD_AUTHORITY;
    }
}
