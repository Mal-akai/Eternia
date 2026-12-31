package eternia.progress;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Transparent illustrations authored in tools/icon_glyphs; plates are generated in the existing art pipeline. */
final class SkillGlyphs {
    private static final Identifier ATLAS=Identifier.fromNamespaceAndPath("eternia","textures/gui/skill_batch_01.png");
    private static final String[] IDS={
        "art_whirlwind",
        "art_lunge",
        "art_backstep",
        "art_iron_body",
        "art_battle_cry",
        "art_intimidate",
        "art_cleave",
        "art_rising_strike",
        "art_skull_bash",
        "art_adrenaline",
        "art_leap",
        "art_ground_pound",
        "art_second_skin",
        "art_hamstring",
        "art_last_stand",
        "art_meditate",
        "spell_ember_pin",
        "spell_ice_lance",
        "spell_water_jet",
        "spell_stone_bullet",
        "spell_wind_cutter",
        "spell_flame_wall",
        "spell_frost_nova",
        "spell_holy_light",
        "spell_shadow_bind",
        "spell_barrier",
        "spell_foldstep",
        "spell_quicken_circuit",
        "spell_cure",
        "spell_gravity",
        "spell_static_bloom",
        "spell_meteor",
        "spell_blizzard",
        "spell_heat_sense",
        "spell_danger_sense",
        "spell_night_eye",
        "spell_water_walk",
        "spell_wind_cradle",
        "spell_poison_cloud",
        "spell_soul_drain",
        "dragon_eye",
        "dragon_claw",
        "dragon_wings",
        "dragon_tail",
        "dragon_breath",
        "dragons_presence",
        "dragonification",
        "demon_dematerialize",
        "demon_mana_sense",
        "demon_art_hellspark",
        "demon_art_pickpocket",
        "demon_art_dread",
        "demon_art_step",
        "demon_magic_sight",
        "demon_art_grave",
        "demon_art_nightfall",
        "demon_exorcism",
        "demon_possess",
        "demon_command",
        "demon_threshold",
        "demon_deal",
        "demon_judge",
        "demon_soul_sight",
        "demon_death_ward",
        "demon_humility",
        "demon_charity",
        "demon_chastity",
        "demon_kindness",
        "demon_temperance",
        "demon_patience",
        "demon_diligence",
        "demon_pride",
        "demon_greed",
        "demon_lust",
        "demon_envy",
        "demon_gluttony",
        "demon_wrath",
        "demon_sloth",
        "demon_wish",
        "demon_prank",
        "demon_beast",
        "spell_rime_splinter",
        "spell_wayfarers_pulse",
        "spell_campfire_spark",
        "spell_hammer_echo",
        "spell_aions_tactical_withdrawal",
        "spell_floor_tax",
        "spell_lesser_public_humiliation",
        "spell_recreational_sneezing",
        "spell_glimmer_sight",
        "spell_river_gills",
        "spell_root_tide",
        "spell_sapbound_renewal",
        "spell_prism_shear",
        "spell_veiled_footfall",
        "spell_favour_of_cinders",
        "spell_debt_of_ashes",
        "spell_mutual_aid",
        "spell_glacier_stamp",
        "magic_sense"
    };
    private static final Map<String,Integer> TILES=new LinkedHashMap<>();
    static {for(int i=0;i<IDS.length;i++)TILES.put(IDS[i],i);}
    static boolean draw(GuiGraphicsExtractor g,String id,int x,int y,int size){
        var tile=TILES.get(id);
        if(tile==null)return false;
        AbilityIcons.plate(g,ATLAS,x,y,size,tile%10,tile/10,10,10);
        return true;
    }
    static String test(){
        if(TILES.size()!=100)throw new IllegalStateException("Skill glyph atlas has duplicate IDs");
        for(var id:IDS)if(!Abilities.ALL.containsKey(id))throw new IllegalStateException("Unregistered skill icon: "+id);
        if(Minecraft.getInstance().getResourceManager().getResource(ATLAS).isEmpty())throw new IllegalStateException("Missing skill glyph atlas");
        return "100 known skills and loaded atlas";
    }
}
