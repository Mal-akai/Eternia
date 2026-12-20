package eternia.dragonkind;
import java.util.Map;
/** Reusable skeletons with affinity-specific anatomy, independent of elemental combat. */
final class DragonAnatomy {
 record Form(String rig,float width,float height,float length){}
 private static final Map<String,Form> FORMS=Map.ofEntries(
  Map.entry("inferno",new Form("inferno",1,1,1)),Map.entry("withered",new Form("withered",1,1,1)),
  Map.entry("glacial",new Form("glacial",1,1,1)),Map.entry("tempest",new Form("tempest",.89f,.96f,1.06f)),
  Map.entry("earth",new Form("inferno",1.12f,.96f,.98f)),Map.entry("light",new Form("tempest",.78f,1.14f,1.10f)),
  Map.entry("water",new Form("glacial",.64f,.82f,1.43f)),Map.entry("lightning",new Form("tempest",.82f,.89f,1.18f)),
  Map.entry("thunder",new Form("withered",1.13f,.94f,.90f)),Map.entry("acid",new Form("glacial",.82f,.91f,1.17f)),
  Map.entry("psychic",new Form("tempest",.80f,1.12f,.91f)),Map.entry("poison",new Form("withered",.90f,.76f,1.21f)));
 static Form get(String art){var f=FORMS.get(art);return f==null?new Form(art,1,1,1):f;}
 private static float[] s(float x,float y,float z){return new float[]{x,y,z};}
 private static final Map<String,Map<String,float[]>> PARTS=Map.ofEntries(
  Map.entry("earth",Map.of("neck1",s(1.04f,1,.97f),"wing",s(.94f,1,1),"leg",s(1.06f,1,1.05f))),
  Map.entry("light",Map.of("wing",s(1.18f,.90f,1.18f),"head",s(.85f,1.05f,1))),
  Map.entry("tempest",Map.of("wing",s(1.13f,.84f,1.14f),"head",s(.9f,.9f,1))),
  Map.entry("water",Map.of("tail1",s(.74f,.72f,1.2f),"arm",s(1.15f,.78f,1),"head",s(.80f,.82f,1.12f))),
  Map.entry("lightning",Map.of("wing",s(1.2f,.83f,.82f),"tail1",s(.72f,.72f,1.2f))),
  Map.entry("thunder",Map.of("head",s(1.23f,1.18f,1),"neck1",s(1.15f,1.2f,.88f))),
  Map.entry("acid",Map.of("head",s(1.14f,.90f,1.25f),"arm",s(.92f,1,1))),
  Map.entry("psychic",Map.of("head",s(1.18f,1.28f,.94f),"wing",s(1.06f,1.1f,.86f))),
  Map.entry("poison",Map.of("head",s(.82f,.88f,1.18f),"neck1",s(.85f,.85f,1.12f))));
 // Only scale appendage roots; avoid exponential scaling along joint chains.
 static float[] part(String art,String key){
  var parts=PARTS.get(art);if(parts==null)return null;
  String group=switch(key){case "leftwing","rightwing"->"wing";case "leftarm","rightarm"->"arm";case "leftfrontleg","rightfrontleg","leftbackleg","rightbackleg"->"leg";default->key;};
  return parts.get(group);
 }
 static String rig(String art){return get(art).rig();}
}
