package eternia.progress;

/** Ownership takes priority over the resource consumed when casting. */
enum SkillCategory {
    ABILITY("Ability"), TAO("Tao"), PHYSICAL("Physical"), SPELL("Spells");

    final String title;
    SkillCategory(String title) { this.title = title; }

    static SkillCategory of(boolean fromAbility, boolean intrinsic, boolean spell, Ability.Fuel fuel) {
        if (fromAbility || intrinsic) return ABILITY;
        if (spell) return SPELL;
        return switch (fuel) {
            case MANA -> SPELL;
            case TAO -> TAO;
            case STAMINA -> PHYSICAL;
        };
    }
}
