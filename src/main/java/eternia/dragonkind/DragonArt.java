package eternia.dragonkind;

/** Finds a dragon's model and textures from its species and build. All of them share one skeleton and one set of moves. */
public final class DragonArt {
    private DragonArt() {}
    static final String PLACEHOLDER = "graybox_dragon";

    private static String look(String art, Body body) {
        var element = TaoAffinity.find(art);
        return element == null ? null : body.key() + "_" + element.key();
    }
    /** Custom species without art of their own use the placeholder. */
    static String model(String art, Body body) {
        String look = look(art, body);
        return look == null ? PLACEHOLDER : "dragon_build/" + look;
    }
    static String texture(String art, Body body) {
        String look = look(art, body);
        return "textures/entity/" + (look == null ? PLACEHOLDER : "dragon_build/" + look) + ".png";
    }
    /** What a player in dragon form wears, and how big that build is next to the others. */
    public record Skin(String model, String texture, String glow, float size) {}
    public static Skin skin(String art, String build) {
        Body body = Body.find(build);
        if (body == null) body = Body.REAVER;
        return new Skin(model(art, body), texture(art, body), glow(art, body), body.size);
    }
    /** The parts that shine in the dark; null for the placeholder. */
    static String glow(String art, Body body) {
        String look = look(art, body);
        return look == null ? null : "textures/entity/dragon_build/" + look + "_glow.png";
    }
}
