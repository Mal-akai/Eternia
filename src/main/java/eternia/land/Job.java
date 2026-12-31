package eternia.land;

import eternia.world.Shaping;

/** Everything a machine or a rite can do to the land. Shown to players in this order. */
enum Job {
    MEADOW("Meadow", "Grass, flowers and a mild meadow air.", "minecraft:cornflower", "minecraft:wheat_seeds", 32, 500, Shaping.Kind.MEADOW),
    FOREST("Forest", "Young trees grow at once.", "minecraft:oak_sapling", "#sapling", 16, 600, Shaping.Kind.FOREST),
    DESERT("Desert", "Sand and cacti. {-Wild trees go.}", "minecraft:cactus", "minecraft:sand", 32, 600, Shaping.Kind.DESERT),
    MARSH("Marsh", "Mud, reeds and swamp oaks.", "minecraft:blue_orchid", "minecraft:clay_ball", 32, 600, Shaping.Kind.MARSH),
    SNOWFIELD("Snowfield", "Snow and spruces.", "minecraft:snowball", "minecraft:snowball", 32, 600, Shaping.Kind.SNOWFIELD),
    HILL("Hill", "The ground rises. A place for a castle.", "minecraft:dirt", "minecraft:dirt", 64, 900, Shaping.Kind.HILL),
    LAKE("Lake", "The ground sinks and fills with water.", "minecraft:water_bucket", "minecraft:clay_ball", 48, 900, Shaping.Kind.LAKE),
    LEVEL("Level ground", "Flat building land, as high as this block stands.", "minecraft:smooth_stone", "minecraft:cobblestone", 64, 900, Shaping.Kind.LEVEL),
    HEAL("Heal the land", "Craters, ash and old lava turn green. {+Fallout and Mana voids close.}", "minecraft:glow_berries", "minecraft:bone_meal", 32, 700, Shaping.Kind.HEAL),
    WARM("Warmth", "Snow melts and hard winters pass by.", "minecraft:campfire", "minecraft:blaze_powder", 4, 400, null),
    COOL("Cold", "Heatwaves pass by. Snow stays longer.", "minecraft:ice", "minecraft:ice", 16, 400, null),
    RAIN("Moisture", "The land drinks as after rain. {+Ends drought here.}", "minecraft:water_bucket", "minecraft:lily_pad", 8, 400, null),
    DRY("Dry air", "Endless rain passes by.", "minecraft:dead_bush", "minecraft:sponge", 1, 400, null),
    LULL("Lull a volcano", "The volcano falls asleep for **40 days**.", "minecraft:magma_block", "minecraft:magma_cream", 8, 1200, null);

    final String title, text, icon, gift; final int gifts, mana; final Shaping.Kind shape;
    Job(String title, String text, String icon, String gift, int gifts, int mana, Shaping.Kind shape) { this.title = title; this.text = text; this.icon = icon; this.gift = gift; this.gifts = gifts; this.mana = mana; this.shape = shape; }
    boolean weather() { return this == WARM || this == COOL || this == RAIN || this == DRY; }
    float heat() { return this == WARM ? 1.6f : this == COOL ? -1.6f : 0; }
    float wet() { return this == RAIN ? .9f : this == DRY ? -.9f : 0; }
    static Job of(String id) { for (var j : values()) if (j.name().equals(id)) return j; return null; }
}
