package eternia.vesper;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

/** Stable IDs are saved with the soul. Each category has fixed odds independent of its catalogue size. */
final class Fates {
    enum Kind {
        QUIRK(3000), BLESSING(2500), CURSE(2500), MUTATION(1500), SOUL(480), DIVINE(10), DEATH(10);
        final int weight;
        Kind(int weight) { this.weight = weight; }
    }
    record Stat(Holder<Attribute> attribute, double value, boolean multiplier) {}
    record Effect(Holder<MobEffect> effect, int amplifier) {}
    record Fate(String id, String name, String description, Kind kind, List<Stat> stats, List<Effect> effects, int look) {}
    static Stat add(Holder<Attribute> a, double v) { return new Stat(a,v,false); }
    static Stat mult(Holder<Attribute> a, double v) { return new Stat(a,v,true); }
    static Fate stat(String id,String name,String desc,Kind k,Stat... stats) { return new Fate(id,name,desc,k,List.of(stats),List.of(),0); }
    static Fate effect(String id,String name,String desc,Kind k,Holder<MobEffect> effect,int amplifier) {
        return new Fate(id,name,desc,k,List.of(),List.of(new Effect(effect,amplifier)),0);
    }
    static Fate shape(String id,String name,String desc,int look,Stat... stats) { return new Fate(id,name,desc,Kind.MUTATION,List.of(stats),List.of(),look); }
    static final List<Fate> ALL = List.of(
        stat("fate_mark","Fate's Mark","A permanent mark upon your soul.",Kind.QUIRK),
        stat("odd_stride","Odd Stride","Your stride is slightly faster.",Kind.QUIRK,mult(Attributes.MOVEMENT_SPEED,.03)),
        stat("heavy_steps","Heavy Steps","Your footsteps carry more weight; +2% knockback resistance.",Kind.QUIRK,add(Attributes.KNOCKBACK_RESISTANCE,.02)),
        stat("long_fingers","Long Fingers","Your hands reach a little farther.",Kind.QUIRK,add(Attributes.BLOCK_INTERACTION_RANGE,.25)),
        stat("small_hands","Small Hands","Your hands reach a little less far.",Kind.QUIRK,add(Attributes.BLOCK_INTERACTION_RANGE,-.25)),
        stat("tall_tale","Tall Tale","You are slightly taller.",Kind.QUIRK,mult(Attributes.SCALE,.08)),
        stat("short_story","Short Story","You are slightly shorter.",Kind.QUIRK,mult(Attributes.SCALE,-.08)),
        stat("spring_heel","Spring Heel","Your jumps are slightly higher.",Kind.QUIRK,mult(Attributes.JUMP_STRENGTH,.05)),
        stat("soft_landing","Soft Landing","Fall an extra block safely.",Kind.QUIRK,add(Attributes.SAFE_FALL_DISTANCE,1)),
        stat("steady_hand","Steady Hand","Mine 5% faster.",Kind.QUIRK,mult(Attributes.BLOCK_BREAK_SPEED,.05)),
        stat("iron_heart","Iron Heart","Gain four permanent hearts.",Kind.BLESSING,add(Attributes.MAX_HEALTH,8)),
        stat("fleetfoot","Fleetfoot","Move 20% faster.",Kind.BLESSING,mult(Attributes.MOVEMENT_SPEED,.2)),
        stat("smiths_hand","Smith's Hand","Mine 30% faster.",Kind.BLESSING,mult(Attributes.BLOCK_BREAK_SPEED,.3)),
        stat("blade_born","Bladeborn","Gain three melee attack damage.",Kind.BLESSING,add(Attributes.ATTACK_DAMAGE,3)),
        stat("stone_skin","Stone Skin","Gain four armor.",Kind.BLESSING,add(Attributes.ARMOR,4)),
        stat("anchor","Anchor","Gain 20% knockback resistance.",Kind.BLESSING,add(Attributes.KNOCKBACK_RESISTANCE,.2)),
        effect("owl_sight","Owl Sight","See in the dark permanently.",Kind.BLESSING,MobEffects.NIGHT_VISION,0),
        effect("gills","Gills","Breathe underwater permanently.",Kind.BLESSING,MobEffects.WATER_BREATHING,0),
        effect("emberblood","Emberblood","Become resistant to fire.",Kind.BLESSING,MobEffects.FIRE_RESISTANCE,0),
        stat("frail","Frail","Lose three hearts.",Kind.CURSE,add(Attributes.MAX_HEALTH,-6)),
        stat("lead_feet","Lead Feet","Move 25% slower.",Kind.CURSE,mult(Attributes.MOVEMENT_SPEED,-.25)),
        stat("weak_grip","Weak Grip","Deal 30% less melee damage.",Kind.CURSE,mult(Attributes.ATTACK_DAMAGE,-.3)),
        stat("brittle","Brittle","Lose three armor.",Kind.CURSE,add(Attributes.ARMOR,-3)),
        stat("dull_hands","Dull Hands","Mine 40% slower.",Kind.CURSE,mult(Attributes.BLOCK_BREAK_SPEED,-.4)),
        stat("shallow_step","Shallow Step","Jump 25% lower.",Kind.CURSE,mult(Attributes.JUMP_STRENGTH,-.25)),
        effect("bottomless","Bottomless Hunger","Permanent Hunger I.",Kind.CURSE,MobEffects.HUNGER,0),
        effect("fog","Veil of Fog","Permanent Mining Fatigue I.",Kind.CURSE,MobEffects.MINING_FATIGUE,0),
        stat("glass_bones","Glass Bones","Lose two blocks of safe fall distance.",Kind.CURSE,add(Attributes.SAFE_FALL_DISTANCE,-2)),
        shape("rabbit","Rabbitkin","Shrink, grow rabbit ears and a cotton tail; leap higher but lose strength.",3,mult(Attributes.SCALE,-.55),mult(Attributes.JUMP_STRENGTH,.6),mult(Attributes.ATTACK_DAMAGE,-.45)),
        shape("tail","Fox Tail","Grow a russet tail and gain a little agility.",4,mult(Attributes.MOVEMENT_SPEED,.08)),
        shape("giant","Giantblood","Grow much larger and stronger, but move slower.",0,mult(Attributes.SCALE,.45),add(Attributes.ATTACK_DAMAGE,4),mult(Attributes.MOVEMENT_SPEED,-.12)),
        shape("tiny","Thumbkin","Become tiny, quick and fragile.",0,mult(Attributes.SCALE,-.45),mult(Attributes.MOVEMENT_SPEED,.15),add(Attributes.MAX_HEALTH,-4)),
        shape("long_ears","Hare Ears","Grow long ears and gain sharper mobility.",1,mult(Attributes.MOVEMENT_SPEED,.1),mult(Attributes.JUMP_STRENGTH,.15)),
        shape("brute","Brute Form","Wider reach and tougher skin, at the cost of speed.",0,add(Attributes.ENTITY_INTERACTION_RANGE,.75),add(Attributes.ARMOR,3),mult(Attributes.MOVEMENT_SPEED,-.1)),
        stat("titan","Titan Soul","Gain ten hearts, ten damage and eight armor.",Kind.SOUL,add(Attributes.MAX_HEALTH,20),add(Attributes.ATTACK_DAMAGE,10),add(Attributes.ARMOR,8)),
        stat("wind_soul","Wind Soul","Move 55% faster, jump 50% higher and land safely from farther.",Kind.SOUL,mult(Attributes.MOVEMENT_SPEED,.55),mult(Attributes.JUMP_STRENGTH,.5),add(Attributes.SAFE_FALL_DISTANCE,7)),
        effect("renewal","Soul of Renewal","Permanent Regeneration II.",Kind.SOUL,MobEffects.REGENERATION,1),
        effect("adamant","Adamant Soul","Permanent Resistance II.",Kind.SOUL,MobEffects.RESISTANCE,1),
        stat("sovereign","Sovereign Body","Gain fifty hearts, twenty damage and fifteen armor.",Kind.DIVINE,add(Attributes.MAX_HEALTH,100),add(Attributes.ATTACK_DAMAGE,20),add(Attributes.ARMOR,15)),
        new Fate("immortal_flame","Divine Flame","Permanent fire immunity, Regeneration III and Resistance III.",Kind.DIVINE,List.of(),List.of(new Effect(MobEffects.FIRE_RESISTANCE,0),new Effect(MobEffects.REGENERATION,2),new Effect(MobEffects.RESISTANCE,2)),0),
        stat("final_death","The Final Draught","Your current incarnation ends. You must begin a new life.",Kind.DEATH)
    );
    static Fate find(String id) { return ALL.stream().filter(f -> f.id.equals(id)).findFirst().orElse(null); }
    static Kind category(int ticket) {
        if(ticket<0||ticket>=10000) throw new IllegalArgumentException("ticket");
        for(var k:Kind.values()) { ticket-=k.weight; if(ticket<0)return k; }
        throw new IllegalStateException("Bad fate weights");
    }
    static Fate roll(int ticket,net.minecraft.util.RandomSource random,Set<String> owned) {
        Kind k=category(ticket);
        var pool=ALL.stream().filter(f->f.kind==k&&!owned.contains(f.id)).toList();
        if(pool.isEmpty()) pool=ALL.stream().filter(f->f.kind==k).toList();
        return pool.get(random.nextInt(pool.size()));
    }
    static String smoke() {
        if(ALL.stream().map(Fate::id).distinct().count()!=ALL.size()) throw new IllegalStateException("Duplicate fate");
        var counts=new EnumMap<Kind,Integer>(Kind.class);
        for(int i=0;i<10000;i++) counts.merge(category(i),1,Integer::sum);
        for(var k:Kind.values()) if(counts.get(k)!=k.weight||ALL.stream().noneMatch(f->f.kind==k))throw new IllegalStateException("Fate distribution "+k);
        return "Gribble catalogue OK: "+ALL.size()+" outcomes; "+counts;
    }
}
