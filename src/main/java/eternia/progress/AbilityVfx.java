package eternia.progress;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerPlayer;

/** Small, server-emitted cast signatures. Never damage, teleport, or alter terrain. */
final class AbilityVfx {
    private AbilityVfx() {}

    static void play(ServerPlayer p, String id) {
        SimpleParticleType color = switch (id) {
            case "ember_dart" -> ParticleTypes.SMALL_FLAME;
            case "frost_guard", "spell_rime_pin" -> ParticleTypes.SNOWFLAKE;
            case "spell_flowbind", "spell_current_step", "spell_quench" -> ParticleTypes.SPLASH;
            case "spell_shard_rise", "spell_stone_brace" -> ParticleTypes.CRIT;
            case "spell_wind_shear", "spell_soft_landing", "dash", "technique_backstep" -> ParticleTypes.CLOUD;
            case "spell_arc_needle" -> ParticleTypes.ELECTRIC_SPARK;
            case "spell_bitter_dart" -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case "spell_shadow_press" -> ParticleTypes.SMOKE;
            case "spell_dawn_mend", "spell_antidote_veil", "second_wind" -> ParticleTypes.HAPPY_VILLAGER;
            case "tao_pulse", "spell_lumen_mark" -> ParticleTypes.END_ROD;
            default -> ParticleTypes.CRIT;
        };
        boolean guard = id.equals("iron_skin") || id.equals("frost_guard") || id.equals("spell_stone_brace");
        boolean sweep = id.equals("technique_sweeping_step") || id.equals("technique_low_sweep") || id.equals("technique_edge_alignment");
        boolean ground = id.equals("ground_slam") || id.equals("technique_falling_form");
        boolean pulse = id.equals("tao_pulse");
        double yaw = Math.atan2(p.getLookAngle().z, p.getLookAngle().x);
        // Guard walls climb around the body, strikes trace forward arcs; pulses trace the ground.
        for (int i = 0; i < 16; i++) {
            double f = i / 15.0;
            double angle = sweep ? yaw + (f - 0.5) * Math.PI : f * Math.PI * 2;
            double radius = sweep ? 1.2 : ground || pulse ? 1.1 : guard ? 0.65 : 0.45 + 0.45 * f;
            double y = sweep ? (id.equals("technique_low_sweep") ? 0.35 : 0.85)
                : ground || pulse ? 0.15 : guard ? 0.2 + 1.5 * f : 0.3 + 1.2 * f;
            Abilities.level(p).sendParticles(color, p.getX() + Math.cos(angle) * radius,
                p.getY() + y, p.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }
}
