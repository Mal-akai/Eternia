package eternia.progress;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.LinkedHashSet;

/**
 * Design metadata for Word authority, package specialization, source dependence and individual applications.
 * NOT a permission check or cast implementation. Never reveal latent source Word through ordinary UI;
 * the detailed lookup is intended for operator/designer review only.
 */
public final class PowerAuthority {
    private PowerAuthority() {}
    public record Entry(String id, String operation, String dependency, String word, String status,
                        String review, String scope, String generation, String specializes, java.util.List<String> applications) {
        public String label() { return operation.toLowerCase(Locale.ROOT).replace('_',' '); }
    }
    private static JsonObject words, packages, skills;
    private static JsonObject read(String name) {
        try(var stream=PowerAuthority.class.getResourceAsStream("/eternia/registry/"+name)) {
            return stream==null?new JsonObject():JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
        } catch(Exception ex) { return new JsonObject(); }
    }
    private static synchronized void load() {
        if(words!=null)return;
        var w=read("power_authority.json");
        var p=read("power_authority_packages.json");
        words=w.has("words")?w.getAsJsonObject("words"):new JsonObject();
        packages=p.has("packages")?p.getAsJsonObject("packages"):new JsonObject();
        skills=new JsonObject();
        for(String name:new String[]{"power_authority_skills_1.json","power_authority_skills_2.json","power_authority_skills_3.json","power_authority_skills_4.json","power_authority_skills_5.json"}) {
            var data=read(name);
            if(data.has("skills"))for(var e:data.getAsJsonObject("skills").entrySet())skills.add(e.getKey(),e.getValue());
        }
    }
    private static String get(JsonObject o,String key,String fallback){return o.has(key)?o.get(key).getAsString():fallback;}
    private static Entry find(JsonObject group,String id,String defaultWord){
        if(id==null||!group.has(id))return null;
        var o=group.getAsJsonObject(id);
        var applications=new java.util.ArrayList<String>();
        if(o.has("applications"))for(var app:o.getAsJsonArray("applications"))applications.add(app.getAsString());
        return new Entry(id,get(o,"operation","UNRESOLVED"),get(o,"dependency","UNRESOLVED"),
            get(o,"word",defaultWord),get(o,"status","APPLICATION_DRAFT"),get(o,"review","NOT_A_RUNTIME_CONTRACT"),
            get(o,"scope",""),get(o,"generation","NOT_ESTABLISHED"),get(o,"specializes",""),java.util.List.copyOf(applications));
    }
    public static Entry word(String key){load();return key==null?null:find(words,key.toUpperCase(Locale.ROOT),key.toUpperCase(Locale.ROOT));}
    public static Entry ability(String id){load();return find(packages,id,"");}
    public static Entry skill(String id){load();return find(skills,id,"");}
    /** Known identifiers for the gamemaster inspection command. No automatic unlocks or power grants. */
    public static Iterable<String> ids(){load();var out=new LinkedHashSet<String>();out.addAll(words.keySet());out.addAll(packages.keySet());out.addAll(skills.keySet());return out;}
    public static Entry inspect(String id){var e=ability(id);if(e==null)e=skill(id);if(e==null)e=word(id);return e;}
    public static String label(Entry entry){return entry==null?"Unclassified":entry.label();}
}
