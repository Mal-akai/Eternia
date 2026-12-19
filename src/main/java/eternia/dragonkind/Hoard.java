package eternia.dragonkind;
import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;

record Hoard(Block stone,Block vein,Block light,Block prize){
 static Hoard of(String art){
  return switch(art){
   case "glacial"->new Hoard(PACKED_ICE,BLUE_ICE,SEA_LANTERN,DIAMOND_BLOCK);
   case "earth"->new Hoard(TUFF,RAW_IRON_BLOCK,OCHRE_FROGLIGHT,EMERALD_BLOCK);
   case "tempest"->new Hoard(CALCITE,QUARTZ_BLOCK,PEARLESCENT_FROGLIGHT,LAPIS_BLOCK);
   case "light"->new Hoard(SMOOTH_QUARTZ,GOLD_BLOCK,GLOWSTONE,DIAMOND_BLOCK);
   case "withered"->new Hoard(BLACKSTONE,OBSIDIAN,CRYING_OBSIDIAN,ANCIENT_DEBRIS);
   case "water"->new Hoard(PRISMARINE,DARK_PRISMARINE,SEA_LANTERN,SPONGE);
   case "lightning"->new Hoard(Kit.CUT_COPPER,RAW_COPPER_BLOCK,GLOWSTONE,REDSTONE_BLOCK);
   case "thunder"->new Hoard(DEEPSLATE,IRON_BLOCK,SEA_LANTERN,LAPIS_BLOCK);
   case "acid"->new Hoard(Kit.OXIDIZED_COPPER,SLIME_BLOCK,VERDANT_FROGLIGHT,EMERALD_BLOCK);
   case "psychic"->new Hoard(PURPUR_BLOCK,AMETHYST_BLOCK,PEARLESCENT_FROGLIGHT,DIAMOND_BLOCK);
   case "poison"->new Hoard(MOSS_BLOCK,MOSSY_COBBLESTONE,VERDANT_FROGLIGHT,SLIME_BLOCK);
   default->new Hoard(BASALT,BLACKSTONE,SHROOMLIGHT,RAW_GOLD_BLOCK);
  };
 }
 Block choose(int x,int y,int z,int seed,boolean pile){
  int n=Hollow.noise(seed,x,z);
  if(pile)return y==3?prize:y==2?light:n%5<2?vein:n%5==2?IRON_BLOCK:GOLD_BLOCK;
  if(y>=0)return y==10||y==3?light:y%3==0?vein:stone;
  int fleck=Hollow.noise(seed,x>>2,z>>2);
  return n%29==0?light:fleck%6==0?GOLD_BLOCK:fleck%6==1?vein:n%8==0?Kit.COPPER:stone;
 }
}
