package eternia.dragonkind;
import java.util.*;
/** Lore ranks. The first anatomy build retains five tested biological bands. */
public enum TaoRank {
 WYRMLING("Wyrmling",1000,"Dog-sized"), YOUNGLING("Youngling",1500,"Horse-sized"), ADEPT("Adept",2500,"Large Creature"), PRIME("Prime",3500,"Village-Level"), ALPHA("Alpha",4500,"Town-Level"), ELDER("Elder",5500,"City-Level"), NOBLE("Noble",6500,"Regional"), WARLORD("Warlord",7500,"Continental"), TITAN("Titan",9000,"Planetary"), KING_QUEEN("King/Queen",10000,"Universal");
 public final String label, scale; public final int minimumTao;
 TaoRank(String label,int minimumTao,String scale){this.label=label;this.minimumTao=minimumTao;this.scale=scale;}
 private static final List<TaoRank> BANDS=List.of(WYRMLING,YOUNGLING,PRIME,ELDER,TITAN);
 private static final List<String> LEGACY=List.of("hatchling","juvenile","adult","ancient","primordial");
 public static TaoRank forBand(int band){return BANDS.get(band);}
 public static int bandFor(String key){int old=LEGACY.indexOf(key.toLowerCase(Locale.ROOT));if(old>=0)return old;for(int i=0;i<BANDS.size();i++)if(BANDS.get(i).name().equalsIgnoreCase(key))return i;return -1;}
 public static List<String> commandNames(){return BANDS.stream().map(x->x.name().toLowerCase(Locale.ROOT)).toList();}
}
