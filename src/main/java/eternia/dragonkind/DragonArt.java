package eternia.dragonkind;

/** Native visual families. Each preserves the exact pre-existing rig and animation contract. */
final class DragonArt {
    private DragonArt() {}
    static String model(String art) {
        if (art == null) return "graybox_dragon";
        return switch (art) {
            case "inferno", "withered", "earth" -> "dragon_plated";
            case "light", "glacial", "lightning", "thunder" -> "dragon_crested";
            case "tempest", "water", "acid", "psychic", "poison" -> "dragon_streamlined";
            default -> "graybox_dragon";
        };
    }
    static String texture(String art) {
        return model(art).equals("graybox_dragon")
            ? "textures/entity/graybox_dragon.png"
            : "textures/entity/dragonkind/" + art + ".png";
    }
}
