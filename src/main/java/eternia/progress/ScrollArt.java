package eternia.progress;

final class ScrollArt {
    static String seal(String id) {
        return switch (id) {
            case "field_rime", "spell_blizzard", "spell_glacier_stamp", "spell_frost_nova", "spell_ice_lance", "spell_rime_splinter" -> "frost";
            case "field_break", "spell_static_bloom", "spell_indoor_voice", "spell_arc_needle", "spell_hammer_echo", "spell_curse_of_the_squeaky_boots" -> "storm";
            case "field_kiln", "spell_campfire_spark", "spell_ember_pin", "spell_flame_wall", "spell_heat_sense", "spell_meteor", "spell_overclocked_scales", "universal_heat_sense", "spell_infernal_itch" -> "flame";
            case "field_dive", "spell_river_gills", "spell_water_jet", "spell_water_walk", "spell_borrowed_breath" -> "water";
            case "art_whirlwind", "field_catch", "spell_wind_cradle", "spell_recreational_sneezing", "spell_wind_cutter", "technique_falling_form", "universal_soft_landing", "spell_wingbeat" -> "wind";
            case "art_ground_pound", "art_iron_body", "field_quarry", "ground_slam", "spell_root_tide", "spell_floor_tax", "spell_stone_bullet", "spell_scaleweave", "universal_patient_hands", "universal_stone_breath", "spell_power_word_trip", "spell_hex_of_heavy_pockets" -> "stone";
            case "art_intimidate", "field_veil", "spell_debt_of_ashes", "spell_veiled_footfall", "spell_poison_cloud", "spell_shadow_bind", "spell_soul_drain", "technique_measured_feint", "spell_dreadful_manners", "spell_emotional_damage" -> "shade";
            case "field_trail", "magic_sense", "spell_danger_sense", "spell_glimmer_sight", "spell_greater_colonoscopy", "spell_lesser_colonoscopy", "spell_lesser_public_humiliation", "spell_night_eye", "universal_danger_sense", "universal_echo_sense", "universal_night_sense", "universal_residue_sense", "spell_pocket_lighthouse" -> "sight";
            case "art_last_stand", "art_second_skin", "field_tuck", "iron_skin", "spell_barrier", "spell_mountain_hide", "spell_mutual_aid", "universal_braced_guard", "universal_measured_counter", "universal_shield_advance", "spell_infernal_sanctuary", "spell_verdant_bulwark" -> "guard";
            case "art_backstep", "art_leap", "art_lunge", "dash", "field_switchback", "spell_aions_tactical_withdrawal", "spell_foldstep", "spell_quicken_circuit", "spell_wayfarers_pulse", "technique_sweeping_step", "universal_backstep", "universal_enduring_stride", "universal_leaping_step", "universal_lunge" -> "step";
            case "art_adrenaline", "art_battle_cry", "art_meditate", "field_rally", "spell_favour_of_cinders", "spell_cure", "spell_gravity", "spell_holy_light", "spell_sapbound_renewal", "spell_a_favour_from_below", "spell_blessing_of_the_bold" -> "spirit";
            case "art_cleave", "art_hamstring", "art_rising_strike", "art_skull_bash", "field_knock", "spell_prism_shear", "technique_driving_blow", "technique_shoulder_drive", "universal_broad_sweep", "universal_hammer_palm", "universal_leg_hook", "universal_palm_strike", "universal_quickfoot" -> "strike";
            default -> "spirit";
        };
    }
}
