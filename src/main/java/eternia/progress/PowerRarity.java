package eternia.progress;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** User-confirmed Eternia rarity ladder. Metadata only; no masteries, roll odds or numbers are implied. */
public enum PowerRarity {
    /** Canon ladder (GOD/Noxys, 23 Dec 2026): Common is universal skills only; abilities run Rare up to Transcendent. */
    COMMON("Common",0xd7d7d7), RARE("Rare",0x6eadff), EPIC("Epic",0xc18bff), UNIQUE("Unique",0x75da88),
    LEGENDARY("Legendary",0xffbd64), MYTHIC("Mythic",0xff6677), TRANSCENDENT("Transcendent",0x9af7f4);

    private final String label;
    private final int color;
    PowerRarity(String label,int color){this.label=label;this.color=color;}
    public String label(){return label;}
    public int color(){return color;}
    public record Rating(PowerRarity rarity,String status) {
        public String label(){return rarity.label+(status.startsWith("CONFIRMED")?"":" (draft)");}
    }
    private static JsonObject ratings;
    private static synchronized JsonObject ratings() {
        if(ratings==null) {
            try(var stream=PowerRarity.class.getResourceAsStream("/eternia/registry/power_rarities.json")){
                ratings=stream==null?new JsonObject():JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
            }catch(Exception ex){ratings=new JsonObject();}
        }
        return ratings;
    }
    private static Rating find(String group,String id){
        JsonObject data=ratings(),entries=data.has(group)?data.getAsJsonObject(group):null;
        if(entries==null||!entries.has(id))return null;
        var o=entries.getAsJsonObject(id);
        try{return new Rating(valueOf(o.get("rarity").getAsString().toUpperCase(Locale.ROOT)),o.get("status").getAsString());}
        catch(Exception ex){return null;}
    }
    /** Asked many times a tick for every player (see Buffs), so each answer is kept. */
    private static final java.util.Map<String,java.util.Optional<Rating>> ABILITIES=new java.util.concurrent.ConcurrentHashMap<>();
    public static Rating ability(String id){
        var known=ABILITIES.get(id);
        if(known==null){known=java.util.Optional.ofNullable(find("abilities",id));if(known.isPresent())ABILITIES.put(id,known);}
        return known.orElse(null);
    }
    public static Rating skill(String id){return find("skills",id);}
    public static String label(Rating rating){return rating==null?"Unrated":rating.label();}
}
