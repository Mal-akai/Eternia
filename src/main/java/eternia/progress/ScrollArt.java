package eternia.progress;

final class ScrollArt {
    static String seal(String id) {
        return switch (id) {
            case "field_rime", "spell_blizzard", "spell_frost_nova", "spell_ice_lance" -> "frost";
            case "field_break", "spell_chain_lightning", "spell_lightning_bolt" -> "storm";
            case "field_kiln", "spell_fire_bolt", "spell_flame_wall", "spell_heat_sense", "spell_meteor", "universal_heat_sense" -> "flame";
            case "field_dive", "spell_water_jet", "spell_water_walk" -> "water";
            case "art_whirlwind", "field_catch", "spell_feather_fall", "spell_wind_cutter", "technique_falling_form", "universal_soft_landing" -> "wind";
            case "art_ground_pound", "art_iron_body", "field_quarry", "ground_slam", "spell_stone_bullet", "universal_patient_hands", "universal_stone_breath" -> "stone";
            case "art_intimidate", "field_veil", "spell_poison_cloud", "spell_shadow_bind", "spell_soul_drain", "technique_measured_feint" -> "shade";
            case "field_trail", "magic_sense", "spell_danger_sense", "spell_greater_colonoscopy", "spell_lesser_colonoscopy", "spell_night_eye", "universal_danger_sense", "universal_echo_sense", "universal_night_sense", "universal_residue_sense" -> "sight";
            case "art_last_stand", "art_second_skin", "field_tuck", "iron_skin", "spell_barrier", "universal_braced_guard", "universal_measured_counter", "universal_shield_advance" -> "guard";
            case "art_backstep", "art_leap", "art_lunge", "dash", "field_switchback", "spell_blink", "spell_haste", "technique_sweeping_step", "universal_backstep", "universal_enduring_stride", "universal_leaping_step", "universal_lunge" -> "step";
            case "art_adrenaline", "art_battle_cry", "art_meditate", "field_rally", "spell_cure", "spell_gravity", "spell_holy_light" -> "spirit";
            case "art_cleave", "art_hamstring", "art_rising_strike", "art_skull_bash", "field_knock", "technique_driving_blow", "technique_shoulder_drive", "universal_broad_sweep", "universal_hammer_palm", "universal_leg_hook", "universal_palm_strike", "universal_quickfoot" -> "strike";
            default -> "spirit";
        };
    }
}
