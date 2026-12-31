package eternia.city;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Floor plans of every furnished room in Veyr, drawn as text: one word for each block of floor, back wall at the top.
 * This class knows nothing about Minecraft, so `java RoomPlans.java` checks all plans in a second. {@link Rooms} builds them.
 *
 * <p>A word ends in the way its front looks: ^ to the back wall, v to the front, &lt; and &gt; to the sides. Words:
 * <pre>
 * .  free floor       S  stairs, not touched      o  hole in the floor     r  railing
 * T table  C counter  R drawer cabinet  P plinth, then what lies on it (small letters, see TOPS) and what hangs above (HUNG)
 * D desk  M map table  A drafting table  H chair  B bench  O stool  Y settee  W wardrobe  V washstand  Q screen  N noticeboard
 * L lectern  E display case  K1..K5 bookcase  Zt tools  Zw weapons  X house crest at eye height  Xb house banner
 * b:red ^ and f:red ^  head and foot of a bed    ~red  carpet (~1 ~2: the household's colours)    *plant  a planter    ,plant  a plant in the ground
 * Kh:arch  bookcase under the crest of a house   Ex:dessa  an exhibit with its plaque
 * =a/b/c  these blocks on top of each other, "-" for a gap, "_a" for the floor itself; ALIAS holds short names for some
 * </pre>
 */
final class RoomPlans {
    private RoomPlans() {}

    static final Map<Character, String> TOPS = Map.ofEntries(Map.entry('b', "stacked_books"), Map.entry('p', "ceramic_plate_stack"), Map.entry('m', "clay_amphora"), Map.entry('k', "wicker_basket"), Map.entry('l', "lantern"),
        Map.entry('j', "spice_jar_tray"), Map.entry('s', "merchant_balance"), Map.entry('n', "civic_noticeboard"), Map.entry('c', "copper_cookpot"), Map.entry('f', "copper_pan"), Map.entry('u', "cutting_board"),
        Map.entry('t', "folded_linen"), Map.entry('y', "physicians_tray"), Map.entry('r', "bread_crate"), Map.entry('a', "apple_crate"), Map.entry('g', "garden_crate"), Map.entry('h', "fish_crate"), Map.entry('v', "*flower"),
        Map.entry('d', "decorated_pot"), Map.entry('o', "bell"));
    static final Map<Character, String> HUNG = Map.of('K', "kitchen_pot_rack", 'M', "bronze_wall_mirror", 'X', "@crest", 'G', "@banner", 'F', "cedar_wall_shelf");
    static final Map<Character, String> BASES = Map.of('T', "cedar_table", 'C', "cedar_counter", 'R', "cedar_drawer_cabinet", 'P', "memorial_plinth", 'V', "porcelain_washstand");
    static final Map<Character, String> SINGLE = Map.ofEntries(Map.entry('D', "writing_desk"), Map.entry('M', "cartographers_table"), Map.entry('A', "architects_drafting_table"), Map.entry('H', "council_chair"), Map.entry('B', "cedar_bench"),
        Map.entry('O', "cedar_stool"), Map.entry('Y', "ivory_settee"), Map.entry('W', "cedar_wardrobe"), Map.entry('Q', "linen_privacy_screen"), Map.entry('N', "civic_noticeboard"), Map.entry('L', "charter_lectern"), Map.entry('E', "ceremonial_display_case"), Map.entry('r', "bronze_railing"));
    static final Map<String, String> ALIAS = Map.ofEntries(Map.entry("rug", "woven_rug"), Map.entry("roy", "royal_carpet"), Map.entry("bar", "harbor_barrels"), Map.entry("rop", "harbour_rope_coil"), Map.entry("com", "composter"),
        Map.entry("wat", "water_cauldron"), Map.entry("Ov", "bricks/smoker/bricks/bricks/bricks"), Map.entry("OvU", "bricks/bricks/bricks/bricks"), Map.entry("OvH", "bricks/smoker/bricks/bricks"), Map.entry("OvO", "bricks/smoker/bricks/bricks/campfire"), Map.entry("SkA", "hay_block/apple_crate"), Map.entry("SkB", "garden_crate/bread_crate"),
        Map.entry("mud", "_packed_mud"), Map.entry("Dum", "hay_block/target"), Map.entry("Smp", "stone_bricks/polished_granite/polished_diorite"), Map.entry("Smq", "veyr_ashlar/polished_andesite/calcite"),
        Map.entry("mA", "smooth_stone/limestone_column_base/limestone_column_capital"), Map.entry("mB", "smooth_stone/limestone_balustrade/veyr_frieze"), Map.entry("mC", "smooth_stone/veyr_ashlar/terracotta_roof_tile/terracotta_roof_ridge"),
        Map.entry("cp", "limestone_column_base/limestone_column"), Map.entry("cq", "limestone_column_capital"), Map.entry("Col", "limestone_column_base/limestone_column/limestone_column/limestone_column/limestone_column/limestone_column/limestone_column/limestone_column_capital"),
        Map.entry("Fg", "bricks/blast_furnace/bricks/bricks/bricks"), Map.entry("lav", "lava_cauldron"), Map.entry("anv", "anvil"), Map.entry("smi", "smithing_table"), Map.entry("sto", "stonecutter"), Map.entry("irn", "raw_iron_block"), Map.entry("cop", "cut_copper"), Map.entry("coa", "coal_block"),
        Map.entry("Loo", "loom"), Map.entry("Tr", "cedar_trellis/cedar_trellis/cedar_trellis"), Map.entry("Tr1", "cedar_trellis"), Map.entry("Kn", "gilded_marble/marble_knight_base/marble_knight"), Map.entry("Orr", "memorial_plinth/amethyst_cluster"), Map.entry("Tel", "bronze_lamp_post/end_rod"),
        Map.entry("bru", "bronze_brazier"), Map.entry("hay", "hay_block"), Map.entry("fou", "limestone_fountain_basin"),
        // outside
        Map.entry("g", "_grass_block"), Map.entry("pp", "_veyr_limestone"), Map.entry("pm", "_royal_marble"), Map.entry("po", "_veyr_mosaic"), Map.entry("pb", "_bricks"), Map.entry("ps", "_smooth_stone"), Map.entry("pd", "_dark_prismarine"), Map.entry("pl", "_sea_lantern"),
        Map.entry("wa", "_water"), Map.entry("wh", "_farmland/wheat"), Map.entry("ca", "_farmland/carrots"), Map.entry("pt", "_farmland/potatoes"), Map.entry("be", "_farmland/beetroots"), Map.entry("hg", "_grass_block/trimmed_hedge"),
        Map.entry("lamp", "bronze_lamp_post/bronze_pole/bronze_street_lamp"), Map.entry("Amt", "polished_deepslate/amethyst_block/amethyst_cluster"), Map.entry("aL", "veyr_ashlar/veyr_ashlar/veyr_ashlar/veyr_ashlar/veyr_frieze"), Map.entry("aR", "veyr_ashlar/veyr_ashlar/veyr_ashlar/veyr_ashlar/veyr_frieze"),
        Map.entry("aM", "-/-/-/-/veyr_frieze"), Map.entry("aW", "veyr_ashlar/veyr_ashlar"), Map.entry("whl", "stripped_dark_oak_log/spruce_planks/white_wool/white_wool"), Map.entry("wgn", "-/spruce_planks/-/white_wool"), Map.entry("wgb", "-/spruce_planks/harbor_barrels/white_wool"),
        Map.entry("Awn", "spruce_fence/spruce_fence/spruce_fence/crimson_awning"), Map.entry("awn", "-/-/-/crimson_awning"), Map.entry("awA", "anvil/-/-/crimson_awning"), Map.entry("awF", "blast_furnace/bricks/-/crimson_awning"),
        Map.entry("bfg", "bronze_lamp_post/bronze_pole/bronze_pole/@banner"), Map.entry("fish", "fish_crate"), Map.entry("not", "note_block"), Map.entry("amy", "amethyst_block"), Map.entry("map", "cartography_table"), Map.entry("fle", "fletching_table"));

    /** What a Great House is built of and how its hall is furnished. Floors: field, second colour, border. */
    record House(String plaster, String base, String band, String floor, String inlay, String border, String upper, String beam, String light, String dark, String pillar, String ground, String up, String yardWest, String yardEast) {}

    static final Map<String, House> HOUSES = Map.of(
        "bastion", new House("ivory_plaster", "polished_deepslate", "blue_concrete", "smooth_stone", "polished_andesite", "polished_deepslate", "spruce_planks", "stripped_dark_oak_log", "blue", "light_gray", "stone_bricks", """
            Zwv Rtv Zwv Xv  Cbv Cnv PlXv PvXv PlXv Cnv Xbv Cbv Ztv Zwv Rtv Ztv
            Zt> .   .   .   Hv  Hv  Hv  Hv  Hv  Hv  .   .   .   .   .   Zw<
            Rt> .   .   H>  Mv  Mv  Tl  Mv  Mv  Tb  H<  .   .   .   .   Rt<
            Zw> .   .   .   H^  H^  H^  H^  H^  H^  .   .   .   .   .   Zt<
            Zt> .   =polished_andesite/amethyst_cluster . . . . . . . =mud =mud =mud =mud =mud Zt<
            S   .   .   .   .   .   .   ~1  ~1  .   =mud =mud =mud =mud =Dum< Rt<
            S   .   H>  D<  .   .   .   ~1  ~1  .   =mud =mud =mud =mud =mud =Dum<
            S   .   Cb> Cl> .   .   .   ~1  ~1  .   =mud =mud =mud =mud =mud =Dum<
            S   .   H>  D<  .   .   .   ~1  ~1  .   =mud =mud =mud =mud =Dum< Rt<
            S   .   .   .   .   .   .   ~1  ~1  .   =mud =mud =mud =mud =mud Zt<
            S   .   Xb^ Cn^ Rt^ Cb^ X^  ~1  ~1  X^  Cn^ B^  B^  Xb^ Rt^ Zw^""", """
            b:blue^ Rlv b:blue^ Wv b:blue^ Wv Xbv . . Xbv Zwv Cbv Ztv Zwv Rtv Zwv
            f:blue^ .   f:blue^ .  f:blue^ .  .   . . .   .   .   .   .   .   Zt<
            Rt> .   .   .   .   Q<  .   ~1  ~1  .   .   Hv  Hv  Hv  .   Rt<
            VM> .   .   .   .   Q<  .   ~1  ~1  .   H>  Mv  Tl  Mv  H<  Cn<
            W>  .   .   .   .   Q<  .   ~1  ~1  .   H>  Tb  Mv  Tb  H<  K3<
            .   .   .   .   .   .   .   ~1  ~1  .   .   H^  H^  H^  .   Rb<
            S   r>  .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   Zw<
            S   r>  .   Y>  Tp  Y<  .   ~1  ~1  .   .   Yv  Yv  .   .   PlX<
            S   r>  .   ~2  ~2  ~2  .   ~1  ~1  .   Y>  Tm  Tb  Y<  .   Rt<
            S   r>  .   Y>  Tb  Y<  .   ~1  ~1  .   .   Y^  Y^  .   .   Zt<
            S   r>  K3  Cb^ Rv^ Xb^ *olive_shrub . . *olive_shrub Xb^ Rb^ K3 Cl^ Rv^ *parlor_palm""", """
            =mud =mud =mud =mud =mud =mud =mud =mud Bv
            =mud =Dumv =mud =Dumv =mud =Dumv =mud =mud =mud
            =mud =mud =mud =mud =mud =mud =mud =mud B<
            =mud =mud =mud =mud =mud =mud =mud =mud B<
            =mud =mud =mud =mud =mud =mud =mud =mud B<
            Zt> =mud =mud =mud =mud =mud =mud =mud =mud
            Zw> Zt^ Zw^ Zt^ =hay B^ B^ B^ =bfg^""", """
            =bfg^ =ps =ps =ps =ps =ps =ps =ps =bfg^
            =ps =ps =ps =ps =ps =ps =ps =ps =ps
            =ps =ps =aL^ =aM =aM =aR^ =ps =ps B<
            =ps =ps =aW =ps =ps =aW =ps =ps B<
            =ps =ps =ps =ps =ps =ps =ps =ps =ps
            =ps PlX^ =ps =ps =ps =ps =ps PvX^ =ps
            =hg =hg =hg =hg =hg =hg =hg =hg =hg"""),
        "lantern", new House("ivory_plaster", "dark_prismarine", "purple_concrete", "dark_oak_planks", "amethyst_block", "polished_blackstone", "dark_oak_planks", "stripped_dark_oak_log", "purple", "yellow", "gilded_marble", """
            K5  Rbv K5  K5  Cbv K4  PlXv K3 K3 PlXv K4  Cbv K5  K5  Rbv K5
            K5  .   .   .   .   .   .   .   .   .   .   .   .   .   .   K5
            Cb> .   Hv  Hv  Hv  .   ~2  ~2  ~2  ~2  .   Hv  Hv  Hv  .   Cs<
            K5  .   Tb  Tl  Mv  .   ~2  ~1  ~1  ~2  .   Tl  Tb  Ts  .   K5
            K5  .   H^  H^  H^  .   ~2  .   .   ~2  .   H^  H^  H^  .   K5
            S   .   .   .   .   .   ~2  L^  .   ~2  .   .   .   .   .   Cb<
            S   .   K2  K2  .   .   B^  .   .   B^  .   .   K2  K2  .   K5
            S   .   .   .   .   .   B^  ~1  ~1  B^  .   .   .   .   .   K5
            S   .   K2  K2  .   .   B^  ~1  ~1  B^  .   .   K2  K2  .   Rb<
            S   .   .   .   .   .   .   ~1  ~1  .   .   =Orr .  E   .   K5
            S   .   K4  Cn^ Cs^ K4  X^  ~1  ~1  X^  K4  Cs^ Cn^ K4  Rb^ K4""", """
            K4  Rbv K4  K4  Cbv K4  K4  K4  K4  K4  K4  Cbv K4  K4  Rbv K4
            K4  .   .   .   .   .   .   .   .   .   .   .   .   .   .   K4
            Cs> .   Dv  .   .   rv  rv  rv  rv  rv  rv  .   .   Dv  .   Cs<
            K4  .   H^  .   r>  o   o   o   o   o   o   r<  .   H^  .   K4
            K4  .   .   .   r>  o   o   o   o   o   o   r<  .   .   .   K4
            .   .   .   .   r>  o   o   o   o   o   o   r<  .   .   .   Cb<
            S   r>  .   .   r>  o   o   o   o   o   o   r<  .   H>  A<  K4
            S   r>  .   .   .   r^  r^  r^  r^  r^  r^  .   .   .   .   K4
            S   r>  .   Yv  Yv  .   .   ~1  ~1  .   .   .   =Tel^ .  .   Rb<
            S   r>  .   Tb  Tl  .   .   ~1  ~1  .   .   .   .   E   .   K4
            S   r>  K4  Cb^ Rb^ K4  *monstera . . *monstera K4 Rb^ Cb^ K4 Rb^ K4""", """
            =Amt =pd =pd =pd =pd =pd =pd =pd =Amt
            =pd =pd =pd =pd Lv =pd =pd =pd =pd
            =pd =pl =pd =pd =pd =pd =pd =pl =pd
            =pd B^ B^ B^ =pd B^ B^ B^ =pd
            =pd =pd =pd =pd =pd =pd =pd =pd =pd
            =pd B^ B^ B^ =pd B^ B^ B^ =pd
            =lamp ,lavender ,lavender ,lavender =pd ,lavender ,lavender ,lavender =lamp""", """
            =lamp =pd =pd =pd =pl =pd =pd =pd =lamp
            =pd =pd =pl =pd =pd =pd =pl =pd =pd
            =pd =pl =pd =pd =po =pd =pd =pl =pd
            =pl =pd =pd =po =Orr =po =pd =pd =pl
            =pd =pl =pd =pd =po =pd =pd =pl =pd
            =pd =pd =pl =pd =pd =pd =pl =pd =pd
            =Amt B^ =pd =pd =pl =pd =pd B^ =Amt"""),
        "mercy", new House("rose_plaster", "royal_marble", "lime_terracotta", "smooth_quartz", "pink_terracotta", "royal_marble", "birch_planks", "stripped_birch_log", "pink", "white", "royal_marble", """
            b:pink^ Ryv b:white^ Rlv b:pink^ Ryv Xbv CnXv PlXv CjFv Xbv Ctv CmFv CyFv Cvv Wv
            f:pink^ .   f:white^ .   f:pink^ Q<  .   .   .   .   .   Hv  Hv  .   .   W<
            .   .   .   .   .   Q<  .   ~1  ~1  .   H>  Ty  Tj  H<  .   V<
            VM> .   .   .   .   Q<  .   ~1  ~1  .   H>  Tb  Tt  H<  .   Rt<
            Rt> .   .   .   .   .   .   .   .   .   .   H^  H^  .   .   VM<
            S   .   .   .   .   .   ~2  ~1  ~1  ~2  .   .   .   .   .   Rv<
            S   .   Y>  Tv  Y<  .   .   ~1  ~1  .   .   *lavender . . f:white> b:white>
            S   .   ~2  ~2  ~2  .   .   ~1  ~1  .   .   .   .   Q^  Q^  Ry<
            S   .   Y>  Tm  Y<  .   .   ~1  ~1  .   .   *white_jasmine . . f:pink> b:pink>
            S   .   .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   Rt<
            S   .   *olive_shrub Ct^ Rv^ Cn^ X^ ~1 ~1 X^ Cn^ Rt^ Cj^ Cy^ Rv^ *parlor_palm""", """
            b:white^ Rtv b:pink^ Wv Rvv K3 Xbv . . Xbv K3 Cjv CyFv CmFv Cjv CtFv
            f:white^ .  f:pink^ .  .  .  .  . . .  .  .  .  .  .  Cm<
            Rl> .   .   .   Q<  .   .   ~1  ~1  .   .   Ov  Ov  Ov  .   Cj<
            VM> .   .   .   Q<  .   .   ~1  ~1  .   .   Ty  Tj  Tm  .   CyF<
            W>  .   .   .   Q<  .   .   ~1  ~1  .   .   O^  O^  O^  .   CtF<
            .   .   .   .   .   .   ~2  ~1  ~1  ~2  .   .   .   .   .   Rv<
            S   r>  .   *lavender . *hibiscus . ~1 ~1 . . Dv Dv Dv . Rb<
            S   r>  .   ~2  ~2  ~2  .   ~1  ~1  .   .   H^  H^  H^  .   *monstera
            S   r>  .   Y>  Tv  Y<  .   ~1  ~1  .   .   .   .   .   .   Rv<
            S   r>  .   .   .   .   .   ~1  ~1  .   .   Y>  Tp  Y<  .   *parlor_palm
            S   r>  *hibiscus K2 Rb^ K2 *monstera . . *monstera K2 Rv^ Cl^ K2 Rv^ *garden_hosta""", """
            =hg =hg =hg =hg =pp =hg =hg =hg =hg
            =hg ,lavender ,lavender ,lavender =pp ,garden_hosta ,garden_hosta ,garden_hosta =hg
            =hg ,lavender ,white_jasmine ,lavender =pp ,garden_hosta ,hibiscus ,garden_hosta =hg
            =pp =pp =pp =pp =fou =pp =pp =pp =pp
            =hg ,white_jasmine ,white_jasmine ,white_jasmine =pp ,hibiscus ,hibiscus ,hibiscus =hg
            =hg ,olive_shrub ,white_jasmine ,olive_shrub =pp ,olive_shrub ,lavender ,olive_shrub =hg
            =hg =hg =hg =hg =pp =hg =hg =hg =hg""", """
            =hg =pm =pm Bv Bv Bv =pm =pm =hg
            =pm =pm =pm =pm =pm =pm =pm =pm =pm
            =pm =pm =wa =wa =wa =wa =wa =pm =pm
            B> =pm =wa =wa =fou =wa =wa =pm B<
            =pm =pm =wa =wa =wa =wa =wa =pm =pm
            =pm =pm =pm =pm =pm =pm =pm =pm =pm
            =hg *white_jasmine =pm B^ B^ B^ =pm *white_jasmine =hg"""),
        "hearth", new House("ochre_plaster", "bricks", "orange_terracotta", "oak_planks", "spruce_planks", "bricks", "oak_planks", "stripped_spruce_log", "yellow", "orange", "bricks", """
            =Ovv Ccv =Ovv CuKv Cfv CjKv Xbv Cnv PlXv Xbv =SkA Cgv =SkB =SkA Crv =SkB
            Cr> .   .   .   Bv  Bv  Bv  Bv  Bv  Bv  Bv  Bv  Bv  .   .   Cg<
            Ck> .   .   H>  Tp  Tm  Tk  Tp  Tl  Tr  Tp  Ta  Tp  H<  .   Cr<
            Cl> .   .   .   B^  B^  B^  B^  B^  B^  B^  B^  B^  .   .   =SkA
            =wat .  .   .   .   .   .   .   .   .   .   .   .   .   .   =com
            S   .   .   .   .   .   ~2  ~1  ~1  ~2  .   .   .   .   .   Rv<
            S   .   Y>  Tm  Y<  .   .   ~1  ~1  .   .   H>  Tp  H<  .   =SkB
            S   .   =rug =rug =rug . .  ~1  ~1  .   .   .   .   .   .   =SkA
            S   .   Y>  Tp  Y<  .   .   ~1  ~1  .   .   H>  Tk  H<  .   Rg<
            S   .   .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   =SkB
            S   .   *hibiscus Cn^ Rv^ Cg^ X^ ~1 ~1 X^ Cn^ Rr^ B^ B^ Rv^ =SkA""", """
            =OvUv Rlv =OvUv b:yellow^ Rlv b:orange^ Xbv . . Xbv =SkA Cgv =SkB =SkA Cgv =SkB
            W>  .   .   f:yellow^ . f:orange^ . . . . . .  .   .   .   =SkA
            Rl> .   .   .   .   .   .   ~1  ~1  .   .   Hv  Hv  Hv  .   Cg<
            W>  .   Q^  Q^  Q^  Q^  .   ~1  ~1  .   H>  Tb  Tg  Tl  H<  =SkB
            VM> .   .   .   .   .   .   ~1  ~1  .   .   H^  H^  H^  .   =SkA
            .   .   .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   Rg<
            S   r>  .   .   .   .   .   ~1  ~1  .   .   =Loov . Cl<  .   Rt<
            S   r>  .   Y>  Tv  Y<  .   ~1  ~1  .   .   .   .   .   .   CtF<
            S   r>  .   =rug =rug =rug . ~1 ~1  .   .   Hv  Hv  Hv  .   Rl<
            S   r>  .   Y>  Tb  Y<  .   ~1  ~1  .   .   Tp  Tm  Tj  .   =SkB
            S   r>  K2  Cb^ Rv^ K2 *hibiscus . . *hibiscus =SkB Rg^ Cg^ =SkA Rv^ =SkB""", """
            =wh =wh =wh =pp =ca =ca =ca =pp =com
            =wh =wa =wh =pp =ca =wa =ca =pp =SkA
            =wh =wh =wh =pp =ca =ca =ca =pp =SkB
            =pp =pp =pp =pp =pp =pp =pp =pp =pp
            =pt =pt =pt =pp =be =be =be =pp =SkA
            =pt =wa =pt =pp =be =wa =be =pp =hay
            =pt =pt =pt =pp =be =be =be =pp =SkB""", """
            =pb =pb =pb =pb =pb =pb =pb =pb =pb
            =pb Bv  Bv  Bv  Bv  Bv  =pb =pb Cu<
            =pb Tp  Tr  Tm  Tk  Tp  =pb =pb =OvO<
            =pb B^  B^  B^  B^  B^  =pb =pb Cc<
            =pb =pb =pb =pb =pb =pb =pb =pb =OvO<
            =pb Tk  B<  =pb B>  Tp  B<  =pb Cr<
            *hibiscus =pb =pb =pb =pb =pb =pb =pb *hibiscus"""),
        "measure", new House("sage_plaster", "gilded_marble", "yellow_terracotta", "royal_marble", "veyr_mosaic", "dark_prismarine", "veyr_limestone", "stripped_dark_oak_log", "yellow", "cyan", "gilded_marble", """
            K4  Rsv K4  Cnv Csv K4  PsXv PlXv PsXv K4  Cnv Csv K4  K4  Rbv K4
            K4  .   .   .   .   .   .   .   .   .   .   .   .   .   .   K4
            Rb> .   Dv  .   Dv  .   .   .   .   .   .   Dv  .   Dv  .   Rb<
            K4  .   H^  .   H^  .   ~2  ~1  ~1  ~2  .   H^  .   H^  .   K4
            Rs> .   .   .   .   .   .   .   .   .   .   .   .   .   .   K4
            S   .   Csv Cbv Clv Csv Cbv Csv .   Csv Clv Cbv Csv Cnv .   Rs<
            S   .   .   .   .   .   .   .   .   .   .   .   .   .   .   E
            S   .   .   .   .   .   ~2  ~1  ~1  ~2  .   Ps  .   Ps  .   E
            S   .   B>  Tv  B<  .   .   ~1  ~1  .   .   .   .   .   .   Rs<
            S   .   .   .   .   .   .   ~1  ~1  .   .   Ps  .   Ps  .   E
            S   .   *olive_shrub Cn^ Rs^ Cb^ X^ ~1 ~1 X^ Cn^ Rv^ B^ B^ Rs^ *young_cypress""", """
            K4  Rbv K4  K4  Rbv K4  Xbv .   .   Xbv K4  Rsv K4  E   Rsv E
            K4  .   .   .   .   .   .   .   .   .   .   .   .   .   .   E
            Rb> .   K3  K3  .   Hv  Hv  Hv  Hv  Hv  .   .   .   E   .   Rs<
            K4  .   .   .   H>  Tb  Ts  Tl  Tb  Tp  H<  .   .   .   .   E
            K4  .   K3  K3  .   H^  H^  H^  H^  H^  .   .   .   E   .   K4
            .   .   .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   Rb<
            S   r>  .   .   .   .   .   ~1  ~1  .   .   Dv  .   Dv  .   K4
            S   r>  .   Y>  Tm  Y<  .   ~1  ~1  .   .   H^  .   H^  .   K4
            S   r>  .   ~2  ~2  ~2  .   ~1  ~1  .   .   .   .   .   .   Rs<
            S   r>  .   Y>  Tb  Y<  .   ~1  ~1  .   .   Ps  .   Ps  .   K4
            S   r>  K4  Cb^ Rv^ Cs^ *monstera . . *monstera Cs^ Rb^ Cb^ K4 Rb^ K4""", """
            =hg =hg =hg =hg =pm =hg =hg =hg =hg
            =hg =pm =po =pm =po =pm =po =pm =hg
            =hg =po =pm =po =pm =po =pm =po =hg
            =pm =pm =po Ps  =po Ps  =po =pm =pm
            =hg =po =pm =po =pm =po =pm =po =hg
            =hg =pm =po =pm =po =pm =po =pm =hg
            =hg =hg =hg =hg =pm =hg =hg =hg =hg""", """
            =hg =hg =hg =hg =pm =hg =hg =hg =hg
            =hg *young_cypress =pm =pm =pm =pm =pm *young_cypress =hg
            =hg =pm =pm =po =po =po =pm =pm =hg
            =pm =pm =pm =po =Knv =po =pm =pm =pm
            =hg =pm =pm =po =po =po =pm =pm =hg
            =hg *young_cypress =pm B^ =pm B^ =pm *young_cypress =hg
            =hg =hg =hg =hg =pm =hg =hg =hg =hg"""),
        "arch", new House("veyr_limestone", "veyr_ashlar", "cyan_concrete", "smooth_sandstone", "polished_granite", "polished_andesite", "spruce_planks", "stripped_spruce_log", "cyan", "white", "veyr_ashlar", """
            =Smp Rbv =Smq Cnv Av Cnv Xbv PlXv PvXv Cnv =Smp Av =Smq =Smp Rbv =Smq
            Zt> .   .   .   H^  .   .   .   .   .   .   H^  .   .   .   Zt<
            Rb> .   Hv  Hv  Hv  .   .   .   .   .   .   .   .   .   .   Rv<
            Zt> .   Av  Tl  Av  .   ~2  ~1  ~1  ~2  .   =mA =mBv =mBv =mA =Smp
            =Smp .  H^  H^  H^  .   ~2  .   .   ~2  .   =mBv =mC> =mC> =mBv =Smq
            S   .   .   .   .   .   ~2  ~1  ~1  ~2  .   =mA =mBv =mBv =mA Rb<
            S   .   .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   Zt<
            S   .   .   .   .   .   .   ~1  ~1  .   .   H>  Av  H<  .   =Smq
            S   .   .   .   =Col .  .   ~1  ~1  .   .   H>  Tb  H<  .   Rv<
            S   .   =cq .   .   .   .   ~1  ~1  .   .   .   .   .   .   Zt<
            S   .   =Smq Cn^ A^ Cb^ X^  ~1  ~1  X^  Cn^ Rv^ B^  B^  Rv^ =Smp""", """
            K3  Rbv =Smp Cnv Av Cnv Xbv .   .   Xbv Cnv Av  Cnv =Smq Rbv K3
            Rb> .   .   .   H^  .   .   .   .   .   .   H^  .   .   .   Zt<
            Rb> .   Hv  Hv  Hv  .   .   ~1  ~1  .   .   Hv  Hv  Hv  .   Rv<
            K3  .   Av  Mv  Av  .   .   ~1  ~1  .   H>  Tb  Av  Tl  H<  K3
            K3  .   H^  H^  H^  .   .   ~1  ~1  .   .   H^  H^  H^  .   K3
            .   .   .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   Rb<
            S   r>  .   rv  rv  rv  .   ~1  ~1  .   .   =cp .   =cq .   =Smp
            S   r>  r>  o   o   o   r<  ~1  ~1  .   .   .   .   .   .   =Smq
            S   r>  r>  o   o   o   r<  ~1  ~1  .   .   =mA =mBv =mA .  Rv<
            S   r>  r>  o   o   o   r<  ~1  ~1  .   .   =mBv =mC> =mBv . Zt<
            S   r>  =Smp Rb^ Rb^ Cb^ *monstera . . *monstera =Smq =mA =mBv =mA Rv^ K3""", """
            =Smp =Smq =ps =polished_granite =polished_granite =ps =calcite/calcite =ps Zt<
            =Smq =ps =ps =ps =ps =ps =ps =ps =ps
            =ps =ps =cp =ps =cq =ps =cp =ps =sto<
            =ps =ps =ps =ps =ps =ps =ps =ps =ps
            =veyr_ashlar/veyr_ashlar =veyr_ashlar =ps =polished_diorite/polished_diorite =polished_diorite =ps =bricks/bricks =bricks =ps
            =veyr_ashlar =ps =ps =ps =ps =ps =ps =ps =ps
            =hg =hg =hg =hg =ps =hg =hg =hg =hg""", """
            =ps =ps =ps =ps =ps =ps =ps =ps A<
            =ps =ps =ps =ps =ps =ps =ps =ps H<
            =ps =aL^ =aM =aR^ =ps =aL^ =aM =ps =ps
            =ps =ps =ps =ps =ps =ps =ps =ps =Smp
            =ps =veyr_ashlar =ps =cq =ps =cp =ps =ps =ps
            =ps =ps =ps =ps =ps =ps =ps =ps =Smq
            =hg =hg =hg =hg =ps =hg =hg =hg =hg"""),
        "anvil", new House("bricks", "polished_blackstone", "red_terracotta", "stone_bricks", "bricks", "polished_deepslate", "spruce_planks", "stripped_dark_oak_log", "orange", "gray", "polished_blackstone", """
            =Fgv Rkv =Fgv Ztv Cnv Ztv Xbv PlXv Xbv Ztv =Fgv =lav =Fgv =lav Rkv =Fgv
            Zt> .   .   .   .   .   .   .   .   .   .   .   .   .   .   Zt<
            Rk> .   =anv> . =smi .  .   .   .   .   =anv> . =sto> .  =wat Rt<
            Zt> .   .   .   .   .   ~2  ~1  ~1  ~2  .   .   .   .   .   Zw<
            Ck> .   Td  Tl  Ts  .   .   .   .   .   Ts  Tl  Td  Tk  .   Zt<
            S   .   .   .   .   .   ~2  ~1  ~1  ~2  .   .   .   .   .   Rk<
            S   .   =irn =irn . .   .   ~1  ~1  .   .   =cop =cop =irn . Zt<
            S   .   =coa .  .   .   .   ~1  ~1  .   .   .   .   .   .   =coa
            S   .   .   .   =anv> . .   ~1  ~1  .   .   .   =sto> . .   Rk<
            S   .   =irn =coa . .   .   ~1  ~1  .   .   .   .   .   .   Zt<
            S   .   Zt^ Cn^ Rl^ Cu^ X^  ~1  ~1  X^  Cn^ Rk^ Zt^ Cb^ Rl^ Zt^""", """
            =OvUv Rbv =OvUv Cnv Av Cnv Xbv . . Xbv =OvUv Rkv =OvUv Ztv Rkv =OvUv
            Zt> .   .   .   H^  .   .   .   .   .   .   .   .   .   .   Zt<
            Rk> .   Hv  Hv  Hv  .   .   ~1  ~1  .   rv  rv  rv  rv  .   Rl<
            Zt> .   Td  Tl  Tb  .   .   ~1  ~1  r>  o   o   o   o   r<  Zt<
            Cb> .   H^  H^  H^  .   .   ~1  ~1  r>  o   o   o   o   r<  Cu<
            .   .   .   .   .   .   .   ~1  ~1  r>  o   o   o   o   r<  Rk<
            S   r>  .   .   .   .   .   ~1  ~1  .   r^  r^  r^  r^  .   Zt<
            S   r>  .   =smi . =sto> .  ~1  ~1  .   .   .   .   .   .   Zt<
            S   r>  .   .   .   .   .   ~1  ~1  .   H>  Av  Tl  H<  .   Rb<
            S   r>  .   Y>  Tp  Y<  .   ~1  ~1  .   H>  Tb  Av  H<  .   =cop
            S   r>  =cop Cb^ Rk^ Zt^ *parlor_palm . . *parlor_palm Zt^ Rb^ Cu^ Zt^ Rk^ =irn""", """
            =Awn^ =awF^ =awn^ =awA^ =Awn^ =ps =ps =ps =irn
            =ps =ps =ps =ps =ps =ps =ps =ps =irn/irn
            =wat =ps =anv> =ps Zt> =ps =ps =ps =coa
            =ps =ps =ps =ps =ps =ps =ps =ps =coa
            =ps =ps =ps =ps =ps =ps =ps =ps =ps
            Zt^ =cop =cop =ps =irn =ps Tk =ps B<
            =hg =hg =hg =hg =ps =hg =hg =hg =hg""", """
            =coa =ps =ps =ps =ps =Awn^ =awA^ =awF^ =Awn^
            =coa/coa =ps =ps =ps =ps =ps =ps =ps =ps
            =coa =ps =ps =ps =ps =ps =anv^ =ps =wat
            =ps =ps =cut_copper/cut_copper =ps =ps =ps =ps =ps Zt<
            =ps =ps =ps =ps =ps =ps =ps =ps =ps
            B> =ps =irn =irn/irn =ps =cop =ps =ps Zt^
            =hg =hg =hg =hg =ps =hg =hg =hg =hg"""),
        "horizon", new House("sage_plaster", "dark_prismarine", "prismarine_bricks", "birch_planks", "prismarine_bricks", "dark_oak_planks", "oak_planks", "stripped_oak_log", "green", "cyan", "stripped_oak_log", """
            K3  Rbv K3  Cnv Mv  Cnv Xbv PlXv Xbv Cnv K3 Mv  Cnv K3  Rkv K3
            =bar> . .   .   .   .   .   .   .   .   .   .   .   .   .   =bar<
            Rk> .   Hv  Hv  Hv  .   .   .   .   .   .   Hv  Hv  Hv  .   Rg<
            =rop .  Mv  Tl  Mv  .   .   .   .   .   .   Mv  Tb  Mv  .   =rop
            =bar> . H^  H^  H^  .   .   .   .   .   .   H^  H^  H^  .   =bar<
            S   .   .   .   .   .   .   .   .   .   .   .   .   .   .   Rb<
            S   .   Y>  Tp  Y<  .   .   ~1  ~1  Cb< .   .   .   .   .   =rop
            S   .   ~2  ~2  ~2  .   .   ~1  ~1  Cl< .   .   D>  H<  .   =bar<
            S   .   Y>  Tm  Y<  .   .   ~1  ~1  Ck< .   .   .   .   .   Rg<
            S   .   .   .   .   .   .   ~1  ~1  Cn< .   .   =bar^ =rop . =bar<
            S   .   =rop Cn^ Rv^ =bar^ X^ ~1 ~1 X^ =bar^ Rk^ Cn^ =rop Rg^ =bar^""", """
            b:green^ Rlv b:cyan^ Wv b:green^ Wv Xbv . . Xbv K3 Mv Cnv K3 Rbv K3
            f:green^ .  f:cyan^ .  f:green^ .  .  . . .  .  .  .  .  .  K3
            Rl> .   .   .   .   Q<  .   .   .   .   Hv  Hv  Hv  Hv  .   Rb<
            VM> .   .   .   .   Q<  .   ~1  ~1  .   Mv  Mv  Mv  Mv  .   K3
            W>  .   .   .   .   Q<  .   ~1  ~1  .   Mv  Tl  Mv  Tb  .   =bar<
            .   .   .   .   .   .   .   ~1  ~1  .   H^  H^  H^  H^  .   Rk<
            S   r>  .   .   .   .   .   ~1  ~1  .   .   .   .   .   .   =rop
            S   r>  .   Y>  Tv  Y<  .   ~1  ~1  .   .   Y>  Tp  Y<  .   =bar<
            S   r>  .   ~2  ~2  ~2  .   ~1  ~1  .   .   ~2  ~2  ~2  .   Rg<
            S   r>  .   Y>  Tb  Y<  .   ~1  ~1  .   .   Y>  Tm  Y<  .   =bar<
            S   r>  *monstera Cb^ Rv^ K3 *olive_shrub . . *olive_shrub K3 Mv Cn^ =bar^ Rk^ =rop""", """
            =pp =pp =pp =pp =pd =pp =pp =pp =pp
            =pp =pd =pp =pp =pd =pp =pp =pd =pp
            =pp =pp =pd =pp =po =pp =pd =pp =pp
            =pd =pd =pd =po =lamp =po =pd =pd =pd
            =pp =pp =pd =pp =po =pp =pd =pp =pp
            =pp =pd =pp =pp =pd =pp =pp =pd =pp
            B> =pp =pp =pp =pd =pp =pp =pp B<""", """
            =pp =pp =pp =pp =pp =pp =pp =pp =hay
            =pp =whl =wgb> =whl =pp =pp =pp =pp =hay/hay
            =pp =wgn =wgn =wgn =pp =pp =hay =pp =hay
            =pp =whl =wgn =whl =pp =pp =wat =pp =pp
            =pp =pp =pp =pp =pp =pp =pp =pp =bar<
            =pp =bar^ =rop =pp Mv =pp B^ B^ =bar<
            =hg =hg =hg =hg =pp =hg =hg =hg =hg"""));

    // ---- the palace: both wings, 17 x 15. The hall in between is in Quarters.throne; HALL_AISLE furnishes its sides (inner edge left, mirrored in the west). ----

    static final String BANQUET = """
        *monstera Cpv Xbv E Cvv Cmv Xbv E Cvv Cpv Xbv E Cmv Cvv Xbv Rpv *parlor_palm
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        .   .   Hv  Hv  Hv  Hv  Hv  Hv  Hv  Hv  Hv  Hv  Hv  Hv  .   .   Ct<
        .   H>  Tp  Tm  Tr  Tp  Tl  Tk  Tp  Tv  Tp  Tl  Tr  Tp  H<  .   Cm<
        .   H>  Tp  Tk  Tp  Tl  Tp  Tv  Tm  Tp  Tr  Tp  Tl  Tp  H<  .   Cp<
        .   .   H^  H^  H^  H^  H^  H^  H^  H^  H^  H^  H^  H^  .   .   Ct<
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> .
        =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> .
        Cp^ Cr^ Ck^ Ca^ .   .   Ct^ Cp^ Cm^ =Tr .   Yv  Yv  Yv  .   .   *hibiscus
        Cr> .   .   .   .   .   .   .   .   =Tr .   Tm  Tp  Tv  .   .   .
        Cg> .   Cuv Cjv Cfv Ckv .   .   .   =Tr .   Y^  Y^  Y^  .   .   .
        =wat .  .   .   .   .   .   .   =SkA =Tr .  .   .   .   .   .   .
        =SkB .  .   .   .   .   .   .   =SkB =Tr .  .   .   .   .   .   .
        =SkA Cg^ =Ov^ CuK^ Cf^ Cu^ CcK^ =Ov^ Cj^ Cr^ S S S S S S .""";
    static final String COUNCIL = """
        *parlor_palm Kh:hearthv Kh:archv Rbv Cbv Kh:measurev Kh:lanternv Rbv Csv Kh:mercyv Kh:bastionv Cbv Rvv Kh:anvilv Kh:horizonv Rbv *parlor_palm
        .   .   .   .   .   Hv  .   Hv  .   Hv  .   Hv  .   .   .   .   .
        .   .   .   .   Tp  Tb  Tl  T   Tb  T   Tl  Tb  Tp  .   .   .   Cl<
        .   L>  .   H>  T   Mv  Mv  Mv  Mv  Mv  Mv  Mv  T   H<  .   .   Cb<
        .   .   .   .   Tp  Tb  Tl  Tb  T   Tb  Tl  T   Tp  .   .   .   Cv<
        .   .   .   .   .   H^  .   H^  .   H^  .   H^  .   .   .   .   .
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   D<  Rb<
        . =roy> =roy> =roy> =roy> =roy> =roy> =roy> . =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy>
        . =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy>
        .   .   .   .   .   .   Q<  .   .   B>  .   B>  .   .   .   .   *monstera
        Rs> .   .   .   .   .   Q<  .   .   B>  .   B>  .   Cb< H<  .   K3
        Rb> .   .   D^  Cs^ .   Q<  .   .   B>  .   B>  .   Cs< H<  .   K3
        K3  .   .   .   .   .   Q<  .   .   B>  .   B>  .   Cl< H<  .   K3
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   *parlor_palm
        .   S   S   S   S   S   S   Rb^ Cs^ Cn^ K3  Rv^ Rb^ K3  Cn^ Rv^ *hibiscus""";
    static final String ROYAL = """
        *white_jasmine Rlv Wv RlMv b:red^ b:red^ RlMv Dv Cbv Rbv K4 K4 Av Av K4 K4 *monstera
        .   .   .   .   f:red^ f:red^ . H^ .   .   .   .   H^  H^  .   .   .
        VM> .   .   ~red ~red ~red ~red . . =Tr .   .   .   .   .   .   K4
        W>  .   .   ~red ~red ~red ~red . . =Tr .   H>  Av  Mv  Tb  H<  K4
        Rv> .   .   .   .   .   .   .   .   =Tr .   H>  Mv  Av  Tl  H<  K4
        .   .   .   .   .   .   .   .   .   .   .   .   H^  H^  .   .   Rb<
        .   Q^  Q^  Q^  Q^  Q^  Q^  .   .   .   .   .   .   .   .   .   .
        =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy>
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        *parlor_palm . Yv Yv Yv .   .   .   .   .   .   Hv  Hv  .   .   .   .
        .   Y>  Tp  Tv  Tm  Y<  .   =rug =rug . .   Tp  Tv  .   .   .   *hibiscus
        .   .   Y^  Y^  Y^  .   .   =rug =rug . .   H^  H^  .   .   .   .
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        Rb> .   .   .   .   .   .   .   .   .   .   r^  r^  r^  r^  r^  .
        *monstera Rv^ K3 K3 Cv^ Cb^ K3 Xb^ Rv^ . .  o   o   o   o   o   .""";
    static final String GALLERY = """
        *young_cypress Ex:evarav PtGv Cvv Cbv Ex:dessav PkGv Rvv Cmv Ex:belisv PsGv Cvv Cbv Ex:marekv PbGv Rvv *young_cypress
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        .   ~red ~red . .   ~cyan ~cyan . . ~yellow ~yellow . . ~blue ~blue . .
        .   ~red ~red . .   ~cyan ~cyan . . ~yellow ~yellow . . ~blue ~blue . Ex:ilyan<
        .   B^  B^  .   .   B^  B^  .   .   B^  B^  .   .   B^  B^  .   .
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        .   .   .   =Kn^ .  .   .   =Kn^ .  .   .   =Kn^ .  .   .   =Kn^ .
        =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy>
        =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy> =roy>
        .   .   .   E   .   .   .   E   .   .   .   E   .   .   .   E   .
        .   Y>  Tv  Y<  .   Y>  Mv  Y<  .   Y>  Ts  Y<  .   Y>  Tb  Y<  .
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
        .   r^  r^  r^  r^  r^  .   .   .   .   .   .   .   .   .   .   .
        .   o   o   o   o   o   .   Rv^ Cb^ K3  Xb^ Rv^ Rb^ K3  Xb^ Cv^ *parlor_palm""";
    static final String HALL_AISLE = """
        PvXv Xbv Cbv Xbv *monstera
        .   .   .   .   Rb<
        .   Dv  Dv  .   Cb<
        .   H^  H^  .   K3
        .   .   .   .   =Kn<
        .   ~red ~red ~red Cv<
        .   ~red Tl ~red Xb<
        .   ~red Yv ~red Rb<
        .   .   .   .   *parlor_palm
        .   .   .   .   .
        .   .   .   .   .
        .   .   .   .   *parlor_palm
        .   .   .   .   Xb<
        .   B<  .   B<  Cl<
        .   B<  .   B<  =Kn<
        .   .   .   .   Cv<
        .   B<  .   B<  Xb<
        .   B<  .   B<  Rb<
        .   .   .   .   =Kn<
        .   .   .   .   .
        *young_cypress Rv^ Rv^ B^ *monstera""";

    // ---- homes, shops and services: 8 x 7, back wall at the top, the door in the middle at the bottom ----

    /** Households on one floor. */
    static final String[] HOMES = {"""
        b:red^ Rlv b:white^ Wv CuKv Cfv =OvHv Cjv
        f:red^ .   f:white^ .  .   .   .   Cr<
        .   .   Q^  .   .   .   .   =SkB
        ~1  ~1  .   .   .   H>  Tp  H<
        Y>  Tm  .   .   .   H>  Tr  H<
        ~1  ~1  .   .   .   .   .   =SkA
        Rb^ Rv^ B^  .   .   Cn^ Rv^ *hibiscus""", """
        Zt  Ckv Zt  Cbv =Loov Ctv Wv b:brown^
        Rb> .   .   .   .   .   .   f:brown^
        Td  .   O<  .   .   .   Q>  .
        Tk  .   O<  .   .   ~1  ~1  VM<
        Cl> .   .   .   .   ~1  ~1  Rt<
        .   .   Yv  .   .   .   .   b:white^
        *olive_shrub Rv^ Tb . . K1 Rl^ f:white^""", """
        K3  Rbv K3  Dv  Dv  K3  Rvv b:blue^
        K3  .   .   H^  H^  .   .   f:blue^
        Cb> .   .   .   .   .   Q>  .
        K3  .   ~1  ~1  .   .   .   W<
        Y>  .   Tb  ~1  .   H>  Tp  H<
        Y>  .   ~1  ~1  .   .   .   CcK<
        *monstera Cv^ Xb^ . . CuK^ Cf^ =OvH^""", """
        =OvHv Cfv CuKv Ccv Rpv =SkA Cgv =SkB
        Cj> .   .   .   .   .   .   =SkA
        .   Bv  Bv  Bv  .   .   .   =com
        H>  Tp  Tr  Tm  .   .   .   Q^
        .   B^  B^  B^  .   .   .   b:yellow^
        Rl> .   .   .   .   .   .   f:yellow^
        b:orange< f:orange< . . . . Rv^ W^""", """
        b:green^ b:green^ Rlv K2 *monstera Cvv Rvv *lavender
        f:green^ f:green^ .  .  .  .  .   *hibiscus
        .   .   .   .   .   .   Yv  Yv
        W>  .   ~1  ~1  .   .   Tv  Tm
        Rl> .   ~1  ~1  .   .   ~2  ~2
        .   .   .   .   .   .   .   Cp<
        Cg^ Cv^ B^  .   .   Cr^ Cc^ =OvH^"""};
    /** Living rooms of the houses with a second floor. */
    static final String[] PARLOURS = {"""
        =OvHv Ccv CuKv Cfv K3 K3 Rbv K3
        Cj> .   .   .   .   .   .   Rv<
        .   Bv  Bv  Bv  .   .   .   *monstera
        H>  Tp  Tl  Tm  .   .   .   Y<
        .   B^  B^  B^  .   .   Tb  Y<
        .   .   .   .   .   ~1  ~1  Y<
        Rv^ Cb^ *hibiscus . . B^ Rv^ *olive_shrub""", """
        K3  Rbv K3  Yv  Yv  K3  Rbv K3
        Cv> .   .   ~1  ~1  .   .   Cb<
        .   .   .   Tb  Tm  .   .   .
        H>  Tp  .   ~1  .   .   Y>  ~2
        H>  Tr  .   ~1  ~1  .   Tv  ~2
        .   .   .   .   .   .   .   =rug
        =OvH^ Cu^ CjK^ . . Cn^ Rv^ *parlor_palm""", """
        =bar Cgv =rop Cnv Xbv =bar Rvv =rop
        Cl> .   .   .   .   .   .   =bar<
        .   .   .   .   .   .   .   .
        Y>  ~1  .   .   .   Hv  Hv  Hv
        Y>  Tm  .   .   .   Tp  Tl  Tr
        Y>  ~1  .   .   .   H^  H^  H^
        Rv^ Cb^ =rop . . CuK^ Cc^ =OvH^"""};
    /** Bedrooms above. The outside stair arrives on the right in the second row; the balcony is below. */
    static final String[] BEDROOMS = {"""
        b:blue^ b:blue^ Rlv Wv b:white^ Rlv Rvv *monstera
        f:blue^ f:blue^ .   .  f:white^ .  .   .
        .   .   .   .   .   .   .   .
        VM> .   ~1  ~1  .   .   .   Cb<
        Rl> .   ~1  ~1  .   .   Yv  Yv
        .   .   .   .   .   .   Tb  Tv
        Rv^ W^  .   .   .   .   Rl^ *lavender""", """
        Wv  Rlv b:red^ b:red^ Rlv K3 Rvv *hibiscus
        W>  .   f:red^ f:red^ . . .   .
        Q^  Q^  .   .   .   .   .   .
        b:yellow^ . . ~1 ~1 .   .   D<
        f:yellow^ . . ~1 ~1 .   .   Rb<
        .   .   .   .   .   .   .   VM<
        Rl^ Cv^ B^  .   .   .   Rv^ *olive_shrub""", """
        K3  Rbv Dv  Av  b:green^ b:green^ Rlv *parlor_palm
        K3  .   H^  H^  f:green^ f:green^ .   .
        Cb> .   .   .   .   .   .   .
        .   .   ~1  ~1  ~1  .   .   W<
        b:cyan< f:cyan< ~1 ~1 ~1 .  .   W<
        Rl> .   .   .   .   .   .   Rt<
        *monstera Rv^ .  .   .   .   Cv^ *white_jasmine"""};

    /** Shops in the order of CityPlan.Shop. Whoever sells stands behind the counter, fourth from the left in the second row. */
    static final Map<String, String> SHOPS = Map.ofEntries(
        Map.entry("TAILOR", """
            =red_wool/yellow_wool Ctv =blue_wool/white_wool CtFv CtFv =lime_wool/pink_wool Ctv =cyan_wool/orange_wool
            =Loo> .   .   .   .   .   .   Wv
            =Loo> .   .   .   .   .   .   W<
            .   Ctv Ckv Clv Ctv Csv .   .
            Rt> .   .   ~1  ~1  .   .   VM<
            Q>  .   .   ~1  ~1  .   .   Q<
            =white_wool/red_wool Rt^ Y^ . . Y^ Rt^ =purple_wool/yellow_wool"""),
        Map.entry("JEWELER", """
            =amy Csv E   PlFv PvFv E  Csv =amy
            E   .   .   .   .   .   .   E
            Zt> .   .   .   .   .   .   Zt<
            .   Csv Clv Csv Cvv Csv .   .
            E   .   .   ~1  ~1  .   .   E
            .   .   .   ~1  ~1  .   .   .
            =Orr Rv^ Y^ .   .   Y^  Rv^ =Orr"""),
        Map.entry("BOOKS", """
            K3  Cbv K4  K4  K4  K4  Cbv K3
            K4  .   .   .   .   .   .   K4
            K4  .   .   .   .   .   .   K4
            .   Cbv Clv Cbv Cvv Cbv .   .
            Rb> .   .   ~1  ~1  .   .   Rb<
            K2  .   .   ~1  ~1  .   K2  K2
            K3  Rb^ Y^  .   .   Tb  Rl^ K3"""),
        Map.entry("ARMS", """
            Zw  Csv Zw  Zw  Zt  Zw  Csv Zw
            Zt> .   .   .   .   .   .   =smi
            Zt> .   .   .   .   .   .   =sto<
            .   Csv Clv Ckv Cnv Csv .   .
            Rt> .   .   ~1  ~1  .   .   Zw<
            .   .   .   ~1  ~1  .   .   =Dum<
            =hay Rt^ B^ .   .   B^  Rk^ =Dum^"""),
        Map.entry("FLORIST", """
            *monstera Cvv *hibiscus *lavender *bougainvillea *white_jasmine Cvv *parlor_palm
            *olive_shrub . . . .   .   .   *garden_hosta
            *lavender . . . .   .   .   *hibiscus
            .   Cvv Cgv Ckv Cvv Cvv .   .
            *white_jasmine . . ~1 ~1 . . *lavender
            =SkA .  .   ~1  ~1  .   .   Tv
            *young_cypress Rv^ *hibiscus . . *lavender Rv^ *young_cypress"""),
        Map.entry("FISH", """
            =fish/fish Chv =bar Chv =fish/fish =bar Chv =fish/fish
            =wat .  .   .   .   .   .   =bar<
            =rop .  .   .   .   .   .   =fish
            .   Chv Csv Cuv Chv Clv .   .
            =bar> . .   ~1  ~1  .   .   =rop
            =fish . .   ~1  ~1  .   .   =bar<
            =rop Rk^ B^ .   .   =bar^ Rh^ =fish/fish"""),
        Map.entry("POTTER", """
            =decorated_pot Cmv PdFv PmFv PdFv PmFv Cdv =decorated_pot
            =clay/clay . .  .   .   .   .   =OvH<
            =clay .  .   .   .   .   .   =bricks/bricks
            .   Cmv Cpv Clv Cdv Cpv .   .
            Td  .   .   ~1  ~1  .   .   Tm
            Tm  .   .   ~1  ~1  .   .   Td
            =decorated_pot Rd^ B^ . . B^ Rm^ =decorated_pot"""),
        Map.entry("BUTCHER", """
            =OvHv Cuv CuKv =hay CuKv =OvHv Crv =bar
            =SkA .  .   .   .   .   .   =wat
            =hay .  .   .   .   .   .   =bar<
            .   Cuv Csv Ckv Cuv Cpv .   .
            Ra> .   .   ~1  ~1  .   .   Rj<
            =SkB .  .   ~1  ~1  .   .   =SkA
            =bar^ Rj^ B^ .  .   B^  Rk^ =hay"""),
        Map.entry("MAPS", """
            K3  Mv  K3  Cnv Cnv K3  Mv  K3
            =map .  .   .   .   .   .   K3
            K3  .   .   .   .   .   .   =bar<
            .   Cbv Clv Mv  Mv  Csv .   .
            Rb> .   .   ~1  ~1  .   .   Rk<
            M>  .   .   ~1  ~1  .   H>  M<
            =rop Rb^ Y^ .   .   H>  M^  *parlor_palm"""),
        Map.entry("TOYS", """
            =red_wool/not Ckv =yellow_wool/lime_wool CdFv CkFv =blue_wool/pink_wool Cov =orange_wool/not
            =not .  .   .   .   .   .   =yellow_wool
            =lime_wool/red_wool . . . . . . =pink_wool/cyan_wool
            .   Ckv Cdv Clv Cov Ckv .   .
            Rk> .   .   ~1  ~2  .   .   Rd<
            =target . . ~2  ~1  .   .   =hay
            =purple_wool/not Rv^ B^ . . B^ Rk^ =white_wool/red_wool"""),
        Map.entry("TEA", """
            =OvHv Cjv CmFv CpFv CjFv CmFv Cjv =OvHv
            Cj> .   .   .   .   .   .   *white_jasmine
            =SkB .  .   .   .   .   .   Cg<
            .   Cmv Cpv Cjv Csv Clv .   .
            .   .   .   ~1  ~1  .   .   .
            Y>  Tp  .   ~1  ~1  .   Tm  Y<
            *monstera Tp^ Y^ . .   Y^  Tm  *hibiscus"""),
        Map.entry("LAMPS", """
            =lamp Clv PlFv PlFv PlFv PlFv Clv =lamp
            =soul_lantern . . . .  .   .   Zt<
            =sea_lantern/lantern . . . . . . =smi
            .   Clv Csv Clv Cvv Clv .   .
            =bru .  .   ~1  ~1  .   .   =bru
            =shroomlight/lantern . . ~1 ~1 . . =sea_lantern/soul_lantern
            =lamp Rl^ B^ .  .   B^  Rl^ =lamp"""));

    /** Public buildings. What people use there stays where it always was: the bounty board, the smithing stations, the beds of the infirmary. Bigger letters in Capital put those in afterwards; here they are S. */
    static final Map<String, String> SERVICES = Map.of(
        "GUILD", """
            =bfgv Rkv Zw  Cbv K3  K3  Rbv =bfgv
            Zt> .   S   .   .   .   .   Zw<
            Cn> .   .   .   .   .   .   Cl<
            .   .   Csv Cbv .   Clv Cnv .
            H>  Tm  H<  ~red ~red H> Tp H<
            .   ~red .  ~red ~red . ~red .
            Zw  Rl^ B^  .   .   B^  Rk^ Zw""",
        "BANK", """
            K3  Rsv K3  E   E   K3  Rsv K3
            E   .   .   .   .   .   .   E
            Csv Cbv Clv Csv .   .   .   K3
            .   .   .   .   .   .   .   Rs<
            Rv> .   .   ~yellow ~yellow . . D<
            .   .   .   ~yellow ~yellow . . H^
            *young_cypress Rv^ Y^ . . Y^ Rl^ *young_cypress""",
        "INN", """
            Cmv Cpv CuKv Ckv K3 =bar^ Rmv =OvHv
            =bar> . .   .   .   .   .   Cc<
            H>  Tm  H<  .   .   H>  Tp  H<
            .   .   .   =rug .  .   .   .
            H>  Tp  H<  =rug =rug H> Tl H<
            .   .   .   =rug =rug . .   .
            *hibiscus Rv^ Cn^ . . Y^ Rb^ *monstera""",
        "INN_UP", """
            Rlv b:red^ Q> K3 K3 Q< b:red^ Rlv
            W>  f:red^ .  .  .  .  f:red^ .
            .   .   .   .   .   .   .   .
            Q^  Q^  .   ~red ~red . Q^  Q^
            b:white^ Rl< . ~red ~red . Rl> b:white^
            f:white^ .   . ~red ~red . .   f:white^
            VM^ Rv^ .   .   .   .   Rt^ VM^""",
        "BAKERY", """
            Crv =smoker =furnace CuKv =OvHv =hay/hay Crv =SkB
            Cr> .   .   .   .   .   .   =SkA
            Cu> .   .   .   .   .   .   =SkB
            .   .   .   .   .   .   .   .
            Crv Clv Ckv .   .   H>  Tp  H<
            .   .   .   ~yellow ~yellow . . .
            Rr^ Ca^ =SkB .  .   B^  Cr^ *hibiscus""",
        "INFIRMARY", """
            Cyv b:white^ Cjv CtFv CyFv Cmv b:white^ Ctv
            VM> f:white^ .  .   .   .   f:white^ VM<
            Q^  .   .   .   .   .   .   Q^
            *lavender . .  .   .   .   .   *lavender
            H>  .   .   ~pink ~pink . . H<
            H>  .   .   ~pink ~pink . . H<
            Rt^ Ry^ Y^  .   .   Y^  Rv^ W^""",
        "LIBRARY", """
            K4  Rbv K4  K4  K4  K4  S   S
            K4  .   .   .   .   .   S   S
            K4  Hv  Hv  .   .   .   S   S
            Rb> Tb  Tl  .   .   .   S   S
            Cs> H^  H^  .   .   .   S   S
            .   .   .   ~purple ~purple . S S
            *white_jasmine Rb^ L^ . . . S S""",
        "MARKET", """
            =SkA Cgv =SkB Ckv CmFv =SkA Crv =bar
            =bar> . .   .   .   .   .   =SkB
            Ca> .   .   .   .   .   .   Ch<
            .   .   .   .   .   .   .   .
            .   Cgv Csv .   .   Cav Clv .
            .   .   .   ~cyan ~cyan . . .
            =SkA Rv^ =SkB . . =bar^ Rk^ =SkA""",
        "GRIBBLE", """
            =brewing_stand Cmv K3 PdFv K3 K2 Cjv =brewing_stand
            =slime_block . . .  .   .   .   =jack_o_lantern
            *monstera . .  .   .   .   .   =wat
            .   .   .   .   .   .   .   =amy/amethyst_cluster
            Cjv Cmv Csv .   ~lime ~purple . Td
            =decorated_pot . . ~purple ~lime . . =sponge
            =carved_pumpkin Rd^ O^ . . O^ Rj^ =honeycomb_block""",
        "FORGE", """
            S   S   S   S   S   S   S   S
            Zt> .   .   .   .   .   .   Zt<
            =coa .  .   .   .   .   .   =irn
            .   .   .   .   .   .   .   .
            =wat .  =anv> . .   .   Tk  Rk<
            Zt> .   .   .   .   .   .   Zw<
            =cop Rk^ B^ .   .   B^  Rl^ =coa""");

    // ---- reading a plan ----

    private static final Map<String, String[][]> READ = new java.util.concurrent.ConcurrentHashMap<>();
    static String[][] read(String plan) {
        return READ.computeIfAbsent(plan, p -> p.strip().lines().map(l -> l.strip().split("\\s+")).toArray(String[][]::new));
    }
    /** The word for this block of floor: column from the left, row from the back wall. */
    static String at(String plan, int column, int row) { return read(plan)[row][column]; }
    /** The same word in a room built the other way round. */
    static String mirrored(String word) {
        return word.endsWith("<") ? word.substring(0, word.length() - 1) + ">" : word.endsWith(">") ? word.substring(0, word.length() - 1) + "<" : word;
    }
    static boolean turned(String word) { return "^v<>".indexOf(word.charAt(word.length() - 1)) >= 0 && !word.startsWith("*") && !word.startsWith(",") && !word.startsWith("~") && (!word.startsWith("=") || !ALIAS.containsKey(word.substring(1))) && !(word.startsWith("=") && word.endsWith("v") && !ALIAS.containsKey(word.substring(1, word.length() - 1))) && word.length() > 1; }
    /** The blocks of a "=" word, from the floor up. */
    static String[] stack(String name) {
        var out = new java.util.ArrayList<String>();
        for (String part : name.split("/")) { String full = ALIAS.get(part); if (full == null) out.add(part); else out.addAll(List.of(full.split("/"))); }
        return out.toArray(String[]::new);
    }
    static boolean free(String word) {
        if (word.equals(".") || word.startsWith("~") || word.startsWith("=rug") || word.startsWith("=roy")) return true;
        if (!word.startsWith("=")) return false;
        String[] s = stack(turned(word) ? word.substring(1, word.length() - 1) : word.substring(1));
        return s.length == 1 && s[0].startsWith("_");
    }

    // ---- checks ----

    private static int checked;
    private static void check(String name, String plan, int width, int depth, int[] from, int[]... to) {
        var g = read(plan);
        if (g.length != depth) throw new AssertionError(name + " has " + g.length + " rows");
        for (int r = 0; r < depth; r++) {
            if (g[r].length != width) throw new AssertionError(name + " row " + r + " has " + g[r].length + " words");
            for (String w : g[r]) word(name, w);
        }
        checked++;
        if (from == null) return;
        var seen = new HashSet<Integer>(); var next = new ArrayDeque<int[]>(); next.add(from);
        while (!next.isEmpty()) {
            int[] c = next.poll();
            if (c[0] < 0 || c[1] < 0 || c[0] >= width || c[1] >= depth || !free(g[c[1]][c[0]]) || !seen.add(c[1] * 100 + c[0])) continue;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) next.add(new int[] {c[0] + d[0], c[1] + d[1]});
        }
        for (int[] t : to) if (!seen.contains(t[1] * 100 + t[0])) throw new AssertionError(name + ": nobody can walk to column " + t[0] + ", row " + t[1] + " (" + g[t[1]][t[0]] + ")");
    }
    private static void word(String plan, String w) {
        if (List.of(".", "S", "o").contains(w)) return;
        String n = turned(w) ? w.substring(0, w.length() - 1) : w;
        char c = n.charAt(0);
        boolean ok = switch (c) {
            case '*', ',', '~' -> n.length() > 1;
            case '=' -> n.length() > 1;
            case 'b', 'f' -> n.length() > 3 && n.charAt(1) == ':' && turned(w);
            case 'K' -> n.matches("K[1-5]") || n.startsWith("Kh:") && HOUSES.containsKey(n.substring(3));
            case 'E' -> n.equals("E") || n.startsWith("Ex:");
            case 'X' -> n.equals("X") || n.equals("Xb");
            case 'Z' -> n.equals("Zt") || n.equals("Zw");
            case 'T', 'C', 'R', 'P', 'V' -> n.substring(1).chars().allMatch(k -> TOPS.containsKey((char) k) || HUNG.containsKey((char) k));
            default -> n.length() == 1 && SINGLE.containsKey(c);
        };
        if (!ok) throw new AssertionError("unknown word " + w + " in " + plan);
    }
    static String test() {
        checked = 0;
        HOUSES.forEach((id, h) -> {
            check(id, h.ground, 16, 11, new int[] {7, 10}, new int[] {8, 10}, new int[] {7, 4}, new int[] {5, 7}, new int[] {10, 8}, new int[] {1, 10});
            check(id + " upstairs", h.up, 16, 11, new int[] {0, 5}, new int[] {7, 10}, new int[] {8, 10});
            check(id + " west yard", h.yardWest, 9, 7, null);
            check(id + " east yard", h.yardEast, 9, 7, null);
            for (int side = 0; side < 2; side++) if (!at(h.ground, side == 0 ? 6 : 9, 10).equals("X^")) throw new AssertionError(id + " needs its crests beside the door");
        });
        check("banquet", BANQUET, 17, 15, new int[] {16, 7}, new int[] {0, 7}, new int[] {5, 12}, new int[] {16, 14});
        check("council", COUNCIL, 17, 15, new int[] {0, 7}, new int[] {16, 7}, new int[] {8, 7}, new int[] {14, 6}, new int[] {3, 10}, new int[] {0, 14});
        check("royal rooms", ROYAL, 17, 15, new int[] {10, 14}, new int[] {16, 7}, new int[] {5, 2}, new int[] {12, 2});
        check("gallery", GALLERY, 17, 15, new int[] {6, 14}, new int[] {15, 3}, new int[] {1, 2}, new int[] {13, 2});
        check("palace hall", HALL_AISLE, 5, 21, new int[] {0, 19}, new int[] {4, 9}, new int[] {1, 15}, new int[] {1, 1});
        int[] door = {3, 6}, person = {4, 3}, seller = {3, 1};
        for (var h : HOMES) check("home", h, 8, 7, door, person, new int[] {4, 6});
        for (var h : PARLOURS) check("parlour", h, 8, 7, door, person, new int[] {4, 6});
        for (var h : BEDROOMS) check("bedroom", h, 8, 7, new int[] {7, 1}, door, new int[] {4, 6});
        SHOPS.forEach((k, s) -> check(k, s, 8, 7, door, seller, new int[] {4, 6}));
        SERVICES.forEach((k, s) -> { if (k.endsWith("_UP")) check(k, s, 8, 7, new int[] {7, 1}, door); else check(k, s, 8, 7, door, person); });
        if (SHOPS.size() != CityPlan.Shop.values().length) throw new AssertionError("a shop without furniture");
        return checked + " room plans OK";
    }
    /** Every block name in the plans, to look them up in the running game. */
    static java.util.Set<String> names() {
        var out = new java.util.TreeSet<String>(); var plans = new HashMap<String, String>();
        HOUSES.forEach((id, h) -> { plans.put(id, h.ground); plans.put(id + 1, h.up); plans.put(id + 2, h.yardWest); plans.put(id + 3, h.yardEast);
            out.addAll(List.of(h.plaster, h.base, h.band, h.floor, h.inlay, h.border, h.upper, h.beam, h.pillar, h.light + "_carpet", h.dark + "_carpet", "house_" + id + "_crest", "house_" + id + "_banner")); });
        plans.putAll(SHOPS); plans.putAll(SERVICES);
        int n = 0;
        for (var list : List.of(HOMES, PARLOURS, BEDROOMS, new String[] {BANQUET, COUNCIL, ROYAL, GALLERY, HALL_AISLE})) for (var p : list) plans.put("p" + n++, p);
        for (var p : plans.values()) for (var row : read(p)) for (var w : row) {
            String b = turned(w) ? w.substring(0, w.length() - 1) : w;
            if (b.startsWith("=")) for (String s : stack(b.substring(1))) out.add(s.startsWith("_") ? s.substring(1) : s);
            else if (b.startsWith("~") && b.length() > 2) out.add(b.substring(1) + "_carpet");
        }
        for (var m : List.of(TOPS, HUNG, BASES, SINGLE)) out.addAll(m.values());
        out.removeIf(s -> s.equals("-") || s.startsWith("@") || s.startsWith("*"));
        return out;
    }
    public static void main(String[] a) { System.out.println(test() + "; " + names().size() + " kinds of block"); }
}
