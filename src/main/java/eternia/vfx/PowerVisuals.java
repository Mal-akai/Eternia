package eternia.vfx;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eternia.power.Vfx;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Visual-only authoring layer. Gameplay chooses targets and effects; we snapshot the accepted geometry BEFORE
 * applying effects, so knocks, kills and teleports cannot move/erase the visual target. No changes to damage,
 * cost, hit detection, cooldowns, range, duration or persistent stats.
 */
public final class PowerVisuals {
    private PowerVisuals() {}
    private static JsonObject entries;
    private static final Map<ServerPlayer, Long> RENDERED = new WeakHashMap<>(), LAST_PREVIEW = new WeakHashMap<>();
    public record Frame(ServerLevel level, Vec3 origin, Vec3 eye, Vec3 look, Vec3 focus, List<Vec3> targets,
                        String motif, String shape, int color, boolean spell, float range, float radius, int style) {}

    private static JsonObject entries() {
        if (entries == null) {
            try (var stream=PowerVisuals.class.getResourceAsStream("/eternia/registry/power_visuals.json")) {
                entries = stream==null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("recipes");
            } catch(Exception e) { entries=new JsonObject(); }
        }
        return entries;
    }
    static String string(JsonObject o, String key, String fallback) {
        return o!=null && o.has(key) ? o.get(key).getAsString() : fallback;
    }
    private static JsonObject recipe(String id) {
        var root=entries();
        return root.has(id) ? root.getAsJsonObject(id) : null;
    }
    public static boolean authored(String id) {
        String m=string(recipe(id),"motif","");
        return m.equals("AUTHORED") || m.equals("NATIVE");
    }
    public static Iterable<String> previewIds() { return entries().keySet(); }
    /** Pure visual studio. The command itself requires the existing gamemaster permission. */
    public static int preview(ServerPlayer p,String id) {
        long now=p.level().getGameTime();
        if (now-LAST_PREVIEW.getOrDefault(p,now-10)<6) return 0;
        JsonObject r=recipe(id);
        if(r==null){
            Frame hard=hardcoded(p,id);
            if(hard==null) return 0;
            play(p,hard);consume(p);LAST_PREVIEW.put(p,now);return 1;
        }
        if(authored(id))return 0;
        String shape=string(r,"shape","self"),motif=string(r,"motif","AURA");
        float range=r.get("rangeBlocks").getAsFloat(),radius=r.get("radiusBlocks").getAsFloat();
        Vec3 eye=p.getEyePosition().add(0,-.28,0),origin=p.position(),look=p.getLookAngle(),focus=origin;
        LivingEntity target=null;
        if(shape.equals("aimed")||shape.equals("aimed_area")){
            target=Vfx.aimed(p,range);
            focus=target==null?p.level().clip(new ClipContext(eye,eye.add(look.scale(range)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation():
                shape.equals("aimed_area")?target.position():target.getBoundingBox().getCenter();
        }
        String classification=string(r,"visualClass","ABILITY");
        Vfx.Theme theme=Vfx.resolve(classification.equals("PHYSICAL")?Vfx.Theme.PHYSICAL:Vfx.Theme.valueOf(string(r,"theme","TAO").toUpperCase(Locale.ROOT)),
            id.replace('_',' '),motif,id,p);
        int rgb=override(id,r,Vfx.shade(theme,Vfx.heat(id,id.replace('_',' '))));
        List<Vec3> points=target==null?List.of(origin.add(0,1,0)):List.of(target.getBoundingBox().getCenter());
        if(motif.equals("CHAIN")) points=List.of(origin.add(look.scale(3)).add(0,1,0),origin.add(look.scale(5)).add(1,1,0),origin.add(look.scale(7)).add(-1,1,0));
        play(p,new Frame((ServerLevel)p.level(),origin,eye,look,focus,points,motif,shape,rgb,classification.equals("SPELL"),Math.min(64,range),Math.min(48,radius),theme.ordinal()));
        consume(p);LAST_PREVIEW.put(p,now);return 1;
    }
    /** Used once by the enclosing Ability/Word dispatcher to suppress its old generic fallback. */
    public static boolean consume(ServerPlayer p) {
        Long time=RENDERED.remove(p);
        return time!=null && time==p.level().getGameTime();
    }

    public static Frame capture(ServerPlayer p, JsonObject data, String key, boolean physical, String shape,
                                double range, double radius, LivingEntity focus, List<LivingEntity> targets) {
        JsonObject recipe=recipe(key);
        Vfx.Theme theme=Vfx.Theme.valueOf(string(data,"theme","TAO").toUpperCase(Locale.ROOT));
        String classification=string(recipe,"visualClass",key.startsWith("spell_")?"SPELL":physical?"PHYSICAL":"ABILITY");
        boolean spell=classification.equals("SPELL");
        String motif=string(recipe,"motif",infer(data, shape, theme, physical));
        if (!spell && (physical || classification.equals("PHYSICAL"))) theme=Vfx.Theme.PHYSICAL;
        theme=Vfx.resolve(theme,key.replace('_',' ')+" "+string(data,"name","")+" "+string(data,"desc",""),motif,key,p);
        int color=override(key,recipe,Vfx.shade(theme,Vfx.heat(key,key.replace('_',' ')+" "+string(data,"name","")+" "+string(data,"desc",""))));
        Vec3 center = focus==null ? (shape.equals("line")||shape.equals("aimed_area") ? Vfx.lookPoint(p,range) : p.position()) : shape.equals("aimed_area") ? focus.position() : focus.getBoundingBox().getCenter();
        return new Frame((ServerLevel)p.level(),p.position(),p.getEyePosition().add(0,-.28,0),p.getLookAngle(),center,
            targets.stream().limit(8).map(e->e.getBoundingBox().getCenter()).toList(),motif,shape,color,spell,
            (float)Math.clamp(range,0,64),(float)Math.clamp(radius,0,48),theme.ordinal());
    }
    /** Only The One's authored legendary scenes keep a hand-picked colour; everything else follows its element. */
    private static int override(String id,JsonObject recipe,int color){
        if(id!=null&&id.startsWith("legend_")&&recipe!=null&&recipe.has("color"))
            try{return Integer.parseInt(recipe.get("color").getAsString().substring(1),16);}catch(Exception ignored){}
        return color;
    }

    // Newly added packages can render accurately before an explicit visual authoring pass.
    private static String infer(JsonObject d,String shape,Vfx.Theme theme,boolean physical) {
        var ops=new java.util.HashSet<String>();
        if(d.has("do")) for(var op:d.getAsJsonArray("do")) ops.add(op.getAsJsonArray().get(0).getAsString());
        String n=(string(d,"name","")+" "+string(d,"desc","")).toLowerCase(Locale.ROOT);
        boolean heal=ops.contains("heal")||ops.contains("selfheal"),ward=ops.contains("shield")||n.matches(".*(ward|guard|shield|barrier|brace).*");
        if(shape.equals("self")) return ops.contains("blink")?"BLINK":ops.contains("dash")?"RUSH":ward?"WARD":heal?"MEND":
            ops.contains("cleanse")?"DISPEL": n.matches(".*(invisib|conceal|hide|suppress).*")?"FADE":n.matches(".*(sense|detect|sight|apprais).*")?"SENSE":"AURA";
        if(shape.equals("allies"))return heal?"MEND_GROUP":ward?"WARD_GROUP":ops.contains("cleanse")?"DISPEL_GROUP":"BLESS_GROUP";
        if(shape.equals("line"))return "RAY";
        if(shape.equals("cone"))return physical?"SLASH_FAN":"FAN";
        if(shape.equals("area")||shape.equals("aimed_area"))return n.matches(".*(sense|detect|reveal).*")&&!ops.contains("damage")?"SCAN":
            n.matches(".*(pull|vortex|gravity|compress|crush).*")?"VORTEX":theme==Vfx.Theme.ICE?"FROST":theme==Vfx.Theme.FIRE?"FLAME":physical?"WAVE":"FIELD";
        if(heal)return "MEND";
        if(n.matches(".*(drain|absorb|siphon|consume).*"))return "DRAIN";
        if(n.matches(".*(bind|snare|restrain).*")&&!ops.contains("damage"))return "BIND";
        if(physical)return "STRIKE";
        return switch(theme){case FIRE->"EMBER";case ICE->"LANCE";case LIGHTNING->"ARC";case WATER->"JET";case EARTH->"STONE";case SOUND->"RESONATE";default->"DART";};
    }
    private record Hard(String motif, String shape, Vfx.Theme theme, double range, double radius, boolean spell){}
    private static Hard h(String m,String s,Vfx.Theme t,double r,double size,boolean spell){return new Hard(m,s,t,r,size,spell);}
    /** Hardcoded abilities with known geometry (their source, not a made-up D&D value). Data skills use capture(). */
    private static final Map<String,Hard> HARD=Map.ofEntries(
        Map.entry("dash",h("RUSH","self",Vfx.Theme.PHYSICAL,0,0,false)),
        Map.entry("ground_slam",h("FRACTURE","area",Vfx.Theme.PHYSICAL,0,4.5,false)),
        Map.entry("iron_skin",h("WARD","self",Vfx.Theme.PHYSICAL,0,0,false)),
        Map.entry("ember_dart",h("EMBER","aimed",Vfx.Theme.FIRE,18,0,true)),
        Map.entry("frost_guard",h("WARD","self",Vfx.Theme.ICE,0,0,true)),
        Map.entry("tao_pulse",h("WAVE","area",Vfx.Theme.TAO,0,5,false)),
        Map.entry("second_wind",h("MEND","self",Vfx.Theme.TAO,0,0,false)),
        Map.entry("spell_flowbind",h("JET","aimed",Vfx.Theme.WATER,14,0,true)),
        Map.entry("spell_shard_rise",h("STONE","aimed",Vfx.Theme.EARTH,12,0,true)),
        Map.entry("spell_wind_shear",h("SLICE","aimed",Vfx.Theme.WIND,16,0,true)),
        Map.entry("spell_rime_pin",h("LANCE","aimed",Vfx.Theme.ICE,12,0,true)),
        Map.entry("spell_arc_needle",h("ARC","aimed",Vfx.Theme.LIGHTNING,18,0,true)),
        Map.entry("spell_bitter_dart",h("DART","aimed",Vfx.Theme.NATURE,12,0,true)),
        Map.entry("spell_shadow_press",h("DART","aimed",Vfx.Theme.DARK,14,0,true)),
        Map.entry("spell_dawn_mend",h("MEND","self",Vfx.Theme.LIGHT,0,0,true)),
        Map.entry("magic_sense",h("SENSE","self",Vfx.Theme.TAO,0,0,false)),
        Map.entry("tao_sight",h("SENSE","self",Vfx.Theme.TAO,0,0,false)),
        Map.entry("tao_enhancement",h("AURA","self",Vfx.Theme.TAO,0,0,false)),
        Map.entry("tao_armor",h("WARD","self",Vfx.Theme.TAO,0,0,false)),
        Map.entry("tao_imbuement",h("IMBUE","self",Vfx.Theme.TAO,0,0,false)),
        Map.entry("tao_suppression",h("FADE","self",Vfx.Theme.TAO,0,0,false))
    );
    public static Frame hardcoded(ServerPlayer p,String id) {
        Hard h=HARD.get(id);
        if (id.equals("tao_pressure")) h=h("VORTEX","area",Vfx.Theme.TAO,0,Math.min(12,3+eternia.life.Souls.of(p).capacity()/500.0),false);
        if (id.equals("tao_emission")) h=h("RAY","aimed",Vfx.Theme.TAO,Math.min(48,16+eternia.life.Souls.of(p).capacity()/100.0),0,false);
        if (h==null) return null;
        Vec3 eye=p.getEyePosition().add(0,-.28,0), at=p.position();
        if(h.shape().equals("aimed")){
            LivingEntity target=Vfx.aimed(p,h.range());
            at=target==null?p.level().clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(h.range())),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation():target.getBoundingBox().getCenter();
        }
        Vfx.Theme theme=Vfx.resolve(h.theme(),id.replace('_',' '),h.motif(),id,p);
        return new Frame((ServerLevel)p.level(),p.position(),eye,p.getLookAngle(),at,List.of(),h.motif(),h.shape(),Vfx.shade(theme,Vfx.heat(id,id.replace('_',' '))),h.spell(),(float)h.range(),(float)h.radius(),theme.ordinal());
    }

    public static void play(ServerPlayer p, Frame f) {
        if (p.level()!=f.level()) return;
        RENDERED.put(p,p.level().getGameTime());
        Vec3 origin=f.origin(), eye=f.eye(), at=f.focus();
        if (f.spell()) fx(f,origin,SpellFx.CIRCLE,1.55f,20,null,0);
        float radius=Math.max(.35f,f.radius());
        Vec3 area=f.shape().equals("aimed_area")?at:origin;
        Vec3 body=f.shape().equals("self")?origin:at.add(0,-.8,0);
        switch(f.motif()) {
            case "EMBER","LANCE","ARC","JET","STONE","DART","RAY","SLICE","RESONATE","TRANSFER","DRAIN" -> {
                int kind=switch(f.motif()){
                    case "EMBER"->SpellFx.EMBER; case "LANCE"->SpellFx.LANCE; case "ARC"->SpellFx.ARC;
                    case "JET"->SpellFx.JET; case "STONE"->SpellFx.STONE; case "RAY"->SpellFx.BEAM;
                    case "RESONATE"->SpellFx.RESONATE; case "SLICE"->SpellFx.LANCE; case "TRANSFER","DRAIN"->SpellFx.JET;
                    default->SpellFx.DART;
                };
                boolean reverse=f.motif().equals("DRAIN");
                Vec3 start=reverse?at:eye,end=reverse?eye:at;
                line(f,start,end,kind,f.shape().equals("line")?.3f:f.motif().equals("RAY")?.15f:.24f,16);
            }
            case "FAN","SLASH_FAN","SCAN_FAN" -> {
                int kind=f.motif().equals("SLASH_FAN")?SpellFx.SLASH_FAN:f.motif().equals("SCAN_FAN")?SpellFx.SCAN_FAN:SpellFx.FAN;
                Vec3 dir=new Vec3(f.look().x,0,f.look().z);
                if(dir.lengthSqr()<.0001)dir=new Vec3(0,0,1);
                fx(f,origin.add(0,.2,0),kind,radius,18,dir,0);
            }
            case "WAVE","FRACTURE","FROST","FLAME","CLOUD","VORTEX","SCAN","FIELD","STORM","METEOR" -> {
                int kind=switch(f.motif()){
                    case "WAVE"->SpellFx.WAVE; case "FRACTURE"->SpellFx.FRACTURE; case "FROST"->SpellFx.FROST;
                    case "FLAME"->SpellFx.FLAME; case "CLOUD"->SpellFx.CLOUD; case "VORTEX"->SpellFx.VORTEX;
                    case "SCAN"->SpellFx.SCAN; case "STORM"->SpellFx.STORM; case "METEOR"->SpellFx.METEOR; default->SpellFx.FIELD;
                };
                fx(f,area,kind,radius,kind==SpellFx.SCAN?20:26,null,0);
            }
            case "CHAIN" -> {
                Vec3 previous=eye;
                for(Vec3 target:f.targets()){
                    line(f,previous,target,SpellFx.ARC,.12f,14);
                    previous=target;
                }
            }
            case "WARD","WARD_GROUP" -> individual(f,body,SpellFx.WARD,1.3f,26);
            case "MEND","MEND_GROUP" -> individual(f,body,SpellFx.MEND,1.2f,26);
            case "DISPEL","DISPEL_GROUP" -> individual(f,body,SpellFx.DISPEL,1.15f,20);
            case "BLESS_GROUP" -> individual(f,body,SpellFx.AURA,1.1f,20);
            case "BIND" -> fx(f,body,SpellFx.BIND,1f,24,null,0);
            case "MARK","SENSE" -> fx(f,f.shape().equals("self")?origin.add(0,1.6,0):at,SpellFx.MARK,.7f,20,null,0);
            case "STRIKE" -> {
                Vec3 side=new Vec3(f.look().z,0,-f.look().x);
                fx(f,at,SpellFx.STRIKE,.8f,10,side,0);
            }
            case "SHATTER" -> fx(f,at,SpellFx.SHATTER,1.25f,18,null,0);
            case "RUSH","BLINK" -> {
                Vec3 end=p.position();
                if(f.motif().equals("BLINK")){
                    fx(f,origin.add(0,1,0),SpellFx.FADE,1f,14,null,0);
                    fx(f,end.add(0,1,0),SpellFx.DISPEL,1f,14,null,0);
                }else {
                    Vec3 movement=end.subtract(origin);
                    if(movement.lengthSqr()<.1) movement=p.getDeltaMovement().scale(2);
                    if(movement.lengthSqr()<.01) movement=f.look().scale(1.3);
                    line(f,origin.add(0,.8,0),origin.add(0,.8,0).add(movement),SpellFx.RUSH,.6f,12);
                }
            }
            case "IMBUE" -> fx(f,eye.add(f.look().scale(.5)),SpellFx.IMBUE,.7f,20,f.look(),0);
            case "FADE_GROUP" -> individual(f,body,SpellFx.FADE,1f,22);
            case "FADE" -> fx(f,origin.add(0,1,0),SpellFx.FADE,1f,22,null,0);
            default -> fx(f,body,SpellFx.AURA,1f,20,null,0);
        }
    }
    private static void individual(Frame f,Vec3 at,int kind,float size,int life){
        if(f.shape().equals("allies")||f.shape().equals("area")||f.shape().equals("aimed_area")){
            for(Vec3 target:f.targets()) fx(f,target.add(0,-.8,0),kind,size,life,null,0);
        }else fx(f,at,kind,size,life,null,0);
    }
    private static void line(Frame f,Vec3 start,Vec3 end,int kind,float width,int life){
        Vec3 dir=end.subtract(start);
        if(dir.lengthSqr()<.002)return;
        fx(f,start,kind,width,life,dir,(float)Math.min(64,dir.length()));
    }
    private static void fx(Frame f,Vec3 at,int kind,float size,int life,Vec3 direction,float length){
        SpellFx.spawn(f.level(),at,kind,f.color(),size,life,direction,length,f.style());
    }
}
