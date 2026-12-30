package eternia.dragonkind;

import com.google.gson.*;
import com.google.gson.stream.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;

public final class Profiles {
    static final List<String> AGES = List.of("hatchling","juvenile","adult","ancient","primordial");
    static final List<String> LEGACY = List.of("inferno","withered","glacial","tempest","light","earth");
    static final List<String> TYPES = List.of("inferno","withered","glacial","tempest","light","earth","water","lightning","thunder","acid","psychic","poison");
    static final Path DIR = Path.of("config","eternia_dragonkind","dragons");
    static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    static final List<String> SPECIES=TYPES;
    static String displayName(String id){var a=TaoAffinity.find(id);return a==null?id:a.label()+" Dragon";}
    static List<String> commandSpecies(){return live.keySet().stream().map(id->{var a=TaoAffinity.find(id);return a==null?id:a.key();}).distinct().sorted().toList();}
    static boolean opposed(String a,String b){var x=TaoAffinity.find(a);var y=TaoAffinity.find(b);return x!=null&&y!=null&&(x.hinders(y)||y.hinders(x)||x==TaoAffinity.FIRE&&y==TaoAffinity.WATER||x==TaoAffinity.WATER&&y==TaoAffinity.FIRE);}
    record Stage(int hp,int soul,int mp,int ap,float armor,float attack,float reduction,float scale,int growTicks) {}
    record Drop(String item,int min,int max,float chance) {}
    record Species(String id,String name,String art,String power,float flight,int cooldown,int range,
                   float multiplier,float pierce,float barrier,float hitCap,float regen,int particles,
                   List<Stage> stages,List<Drop> drops) {}
    static volatile Map<String,Species> live = defaults();
    static Map<String,Species> defaults() {
        Map<String,Species> out = new TreeMap<>();
        for(String type:SPECIES) try(var stream=Profiles.class.getResourceAsStream("/defaults/"+type+".json")){
            out.put(type,parse(new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8),type));
        } catch(IOException ex){ throw new UncheckedIOException(ex); }
        return Collections.unmodifiableMap(out);
    }
    /** One kind of dragon for the Bestiary, from its first age to its last. */
    public record Range(String title,int weakest,int strongest,int gentlest,int fiercest){}
    public static List<Range> ranges(){
        return SPECIES.stream().map(id->{
            var stages=live.get(id).stages();var first=stages.getFirst();var last=stages.getLast();
            return new Range(TaoAffinity.find(id).label(),first.hp(),last.hp(),(int)first.attack(),(int)last.attack());
        }).toList();
    }
    /** The numbers dragons had before they were fitted to what players can do (docs/SCALING.md). */
    private static final Map<String,List<Stage>> RETIRED=retired();
    static Map<String,List<Stage>> retired(){
        try(var in=new InputStreamReader(Profiles.class.getResourceAsStream("/defaults/retired/stages.json"),java.nio.charset.StandardCharsets.UTF_8)){
            return JSON.fromJson(in,new com.google.gson.reflect.TypeToken<Map<String,List<Stage>>>(){}.getType());
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    /** A file nobody changed gets today's stages, a changed one keeps its own. */
    static List<Stage> current(String id,List<Stage> saved){
        return saved.equals(RETIRED.get(id))?defaults().get(id).stages():saved;
    }
    static synchronized String load(Path path,boolean apply) throws IOException {
        Files.createDirectories(path);
        var builtins=defaults();
        for(var entry:builtins.entrySet()){
            Path file=path.resolve(entry.getKey()+".json");
            if(Files.notExists(file)) Files.writeString(file,JSON.toJson(entry.getValue()),StandardOpenOption.CREATE_NEW);
        }
        var next=new TreeMap<String,Species>();
        try(var files=Files.newDirectoryStream(path,"*.json")){
            for(Path file:files) try{
                check(Files.size(file)<=65536 && next.size()<128,"size or species limit");
                String id=file.getFileName().toString().replaceFirst("[.]json$","");
                var loaded=parse(Files.readString(file),id);
                // Keep existing config files intact; restore stock drops only for unmodified retired profiles.
                var migrated=JSON.toJsonTree(loaded).getAsJsonObject();
                if(TYPES.contains(id))migrated.addProperty("name",displayName(id));
                var drops=JSON.toJsonTree(loaded.drops());
                if(LEGACY.contains(id)){
                    var stock=builtins.get(id).drops();
                    if(loaded.drops().equals(stock.stream().filter(d->!d.item().startsWith("eternia_dragonkind:")).toList()))
                        drops=JSON.toJsonTree(stock);
                }
                // Six newer affinities previously shipped empty stock loot lists; populate only
                // those empty lists so their wings are craftable. Preserve nonempty custom tables.
                if(TYPES.contains(id)&&!LEGACY.contains(id)&&loaded.drops().isEmpty())
                    drops=JSON.toJsonTree(builtins.get(id).drops());
                migrated.add("drops",drops);migrated.add("stages",JSON.toJsonTree(current(id,loaded.stages())));loaded=parse(migrated.toString(),id);
                next.put(id,loaded);
            } catch(RuntimeException ex){throw new IOException(file+": "+ex.getMessage(),ex);}
        }
        check(next.keySet().containsAll(SPECIES),"missing built-in");
        if(apply) live=Collections.unmodifiableMap(next);
        return String.join(", ",next.keySet());
    }
    static void check(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}
    static void keys(JsonObject obj,Class<?> type){
        for(var field:type.getRecordComponents()){
            var value=obj.get(field.getName());
            check(value!=null && !value.isJsonNull(),"missing "+field.getName());
            if(field.getType()==String.class)check(value.getAsJsonPrimitive().isString(),field.getName()+" needs text");
            if(field.getType().isPrimitive())check(value.getAsJsonPrimitive().isNumber(),field.getName()+" needs number");
        }
        check(obj.size()==type.getRecordComponents().length,"unknown field in "+type.getSimpleName());
    }
    // Gson 2.10 tree parsing accepts comments and duplicate keys. Reject them first.
    private static void scan(JsonReader in,int depth) throws IOException {
        check(depth<=6,"unexpected nesting");
        switch(in.peek()){
            case BEGIN_OBJECT -> {
                in.beginObject();
                var seen=new HashSet<String>();
                while(in.hasNext()){
                    String key=in.nextName();
                    check(seen.add(key),"duplicate "+key);
                    scan(in,depth+1);
                }
                in.endObject();
            }
            case BEGIN_ARRAY -> {
                in.beginArray();
                while(in.hasNext())scan(in,depth+1);
                in.endArray();
            }
            case NUMBER,STRING -> in.nextString();
            default -> throw new IOException("Unexpected token at "+in.getPath());
        }
    }
    static Species parse(String raw,String id){
        try(var reader=new JsonReader(new StringReader(raw))){
            scan(reader,0);
            check(reader.peek()==JsonToken.END_DOCUMENT,"trailing content");
        }catch(IOException ex){throw new IllegalArgumentException(ex.getMessage(),ex);}
        var o=JsonParser.parseString(raw).getAsJsonObject();
        keys(o,Species.class);
        for(var s:o.getAsJsonArray("stages"))keys(s.getAsJsonObject(),Stage.class);
        for(var d:o.getAsJsonArray("drops"))keys(d.getAsJsonObject(),Drop.class);
        Species p=JSON.fromJson(o,Species.class);
        check(id.matches("[a-z][a-z0-9_]{0,31}")&&id.equals(p.id),"id must match filename");
        check(!p.name.isBlank()&&p.name.length()<=48&&p.art.matches("[a-z][a-z0-9_]{0,31}"),"name/art");
        check(List.of("fire","decay","frost","gust","radiance","quake","water","lightning","thunder","acid","psychic","poison").contains(p.power),"power");
        check(p.flight>0&&p.flight<=2&&p.cooldown>=20&&p.cooldown<=1200&&p.range>=8&&p.range<=64,"flight/cooldown/range");
        check(p.multiplier>0&&p.multiplier<=10&&p.pierce>=0&&p.pierce<=2&&p.barrier>=0&&p.barrier<=2,"attack");
        check(p.hitCap>0&&p.hitCap<=1&&p.regen>=0&&p.regen<=.05&&p.particles>=0&&p.particles<=8,"defense or particles");
        check(p.stages.size()==5&&p.drops.size()<=16,"need five stages and <=16 drops");
        for(Stage s:p.stages){
            check(s.hp>0&&s.hp<=1000000&&s.soul>0&&s.soul<=1000000&&s.mp>0&&s.ap>0,"hp/soul/mp/ap");
            check(s.armor>=0&&s.armor<=1000&&s.attack>0&&s.attack<=10000&&s.reduction>=0&&s.reduction<1&&s.scale>=.5&&s.scale<=4&&s.growTicks>=0,"armor/attack/reduction/scale/growTicks");
        }
        for(Drop d:p.drops)check(d.item.matches("[a-z0-9_]+:[a-z0-9_/]+")&&d.min>0&&d.max>=d.min&&d.max<=8&&d.chance>=0&&d.chance<=1,"drop "+d.item);
        return p;
    }
}
