package eternia.dragonkind;
import java.util.*;
/** Canonical Tao identities. Legacy registry IDs are not lore names. */
public enum TaoAffinity {
 LIGHT("light"), DARKNESS("withered"), FIRE("inferno"), AIR("tempest"), EARTH("earth"), LIGHTNING("lightning"), WATER("water"), ICE("glacial"), THUNDER("thunder"), ACID("acid"), PSYCHIC("psychic"), POISON("poison");
 public final String id;
 TaoAffinity(String id){this.id=id;}
 public String key(){return name().toLowerCase(Locale.ROOT);}
 public String label(){return key().substring(0,1).toUpperCase(Locale.ROOT)+key().substring(1);}
 public static TaoAffinity find(String key){for(var a:values())if(a.id.equalsIgnoreCase(key)||a.key().equalsIgnoreCase(key))return a;return null;}
 public static String profileId(String key){var a=find(key);return a==null?key:a.id;}
 private static final Set<TaoAffinity> LIGHT_SET=EnumSet.of(FIRE,AIR,EARTH,LIGHTNING,WATER), DARK_SET=EnumSet.of(ICE,THUNDER,ACID,PSYCHIC,POISON);
 private static final Map<TaoAffinity,TaoAffinity> RESTORE=Map.of(WATER,EARTH,EARTH,AIR,AIR,FIRE,FIRE,LIGHTNING,LIGHTNING,WATER);
 private static final Map<TaoAffinity,TaoAffinity> HINDER=Map.of(ICE,FIRE,THUNDER,AIR,ACID,EARTH,PSYCHIC,LIGHTNING,POISON,WATER);
 private static final Map<TaoAffinity,TaoAffinity> IMMUNE=Map.of(FIRE,ACID,EARTH,POISON,WATER,ICE,LIGHTNING,THUNDER,AIR,PSYCHIC);
 public boolean restores(TaoAffinity other){return other!=null&&(RESTORE.get(this)==other||this==LIGHT&&(LIGHT_SET.contains(other)||other==DARKNESS)||this==DARKNESS&&(DARK_SET.contains(other)||other==LIGHT));}
 public boolean buffs(TaoAffinity other){return restores(other)&&!primePair(other);}
 public boolean hinders(TaoAffinity other){return other!=null&&(HINDER.get(this)==other||primePair(other));}
 public boolean immuneTo(TaoAffinity attacker){return attacker!=null&&IMMUNE.get(this)==attacker;}
 public boolean primePair(TaoAffinity other){return this==LIGHT&&other==DARKNESS||this==DARKNESS&&other==LIGHT;}
 /** Per-component contact result. Prime clashes are mutually hindering, not multiplied twice. */
 public double contactDamageTo(TaoAffinity defender){if(defender==null)return 1;if(defender.immuneTo(this))return 0;if(this==defender)return .5;if(hinders(defender))return 2;if(defender.hinders(this))return .5;return 1;}
 public double restoredCostMultiplier(TaoAffinity other){return restores(other)?.5:1;}
 public record Contact(TaoAffinity attacking,TaoAffinity defending,double damage,boolean restores,boolean buffs){}
 /** Expose pairwise results rather than invent a composite conflict resolution rule. */
 public static List<Contact> contacts(Set<TaoAffinity> attackers,Set<TaoAffinity> defenders){var result=new ArrayList<Contact>();for(var a:attackers)for(var b:defenders)result.add(new Contact(a,b,a.contactDamageTo(b),a.restores(b),a.buffs(b)));return List.copyOf(result);}
 /** The Tao affinity of a creature: dragons by species, players by their Word's affinity; null if none. */
 public static TaoAffinity of(net.minecraft.world.entity.LivingEntity e){
  if(e instanceof InfernoDragon d)return find(d.profile.id());
  // Living-world creatures carry the element of their own elemental attack (fire slug, ice horn, light stag...).
  if(e instanceof eternia.creature.Beast b){
   for(String a:b.def.attacks()){int i=a.indexOf(':');if(i>0)return of(eternia.creature.Beast.elementOf(a.substring(i+1)));}
   return null;
  }
  if(e instanceof net.minecraft.server.level.ServerPlayer p){
   String a=eternia.artisans.PlayerWord.affinity(eternia.artisans.PlayerWord.held(p));
   return "sound".equalsIgnoreCase(a)?THUNDER:find(a);
  }
  return null;
 }
 /** The Tao affinity carried by a damage element (eternia.power.Element), or null. */
 public static TaoAffinity of(eternia.power.Element e){
  return switch(e){case FIRE->FIRE;case WATER->WATER;case ICE->ICE;case WIND->AIR;case EARTH->EARTH;case LIGHTNING->LIGHTNING;
   case LIGHT->LIGHT;case DARKNESS->DARKNESS;case SOUND->THUNDER;default->null;};
 }
}
