package com.eternia.dungeons;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonContent {
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   private static Path loadedFolder;
   private static Map<String, DungeonContent.Theme> THEMES = Map.of();

   private static String text(JsonObject o, String field, String fallback) {
      JsonElement e = o.get(field);
      return e == null ? fallback : e.getAsString();
   }

   private static Identifier id(String value) {
      if (value.length() > 120) {
         throw new IllegalArgumentException("Resource name too long");
      } else {
         return Identifier.parse(value);
      }
   }

   private static Block block(String value) {
      Identifier resource = id(value);
      Block block = (Block)BuiltInRegistries.BLOCK.getOptional(resource).orElseThrow(() -> new IllegalArgumentException("Unknown block " + resource));
      if (block != Blocks.AIR
         && block != Blocks.BEDROCK
         && block != Blocks.TNT
         && block != Blocks.LAVA
         && block != Blocks.WATER
         && block != Blocks.FIRE
         && block != Blocks.END_PORTAL
         && block != DungeonBlocks.PORTAL.get()) {
         return block;
      } else {
         throw new IllegalArgumentException("Unsafe palette block " + resource);
      }
   }

   private static EntityType<?> entity(String value) {
      Identifier resource = id(value);
      EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE
         .getOptional(resource)
         .orElseThrow(() -> new IllegalArgumentException("Unknown mob " + resource));
      if (type.getCategory() == MobCategory.MISC) {
         throw new IllegalArgumentException("Non-mob entity is not an allowed dungeon monster: " + resource);
      } else {
         return type;
      }
   }

   /** A monster that is gone from the game becomes the theme's own: one old name must not close every dungeon of a world. */
   private static EntityType<?> monster(Path file, String value, EntityType<?> own) {
      if (value.isBlank()) return own;
      if (BuiltInRegistries.ENTITY_TYPE.getOptional(id(value)).isPresent()) return entity(value);
      LOG.warn("Dungeon theme {} names {}, which doesn't exist any more. It uses {} instead.", file.getFileName(), value, BuiltInRegistries.ENTITY_TYPE.getKey(own));
      return own;
   }

   static DungeonContent.Theme parse(Path file) throws IOException {
      try {
         if (Files.size(file) > 16384L) {
            throw new IllegalArgumentException("File exceeds 16 KB");
         } else {
            JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.get("version").getAsInt() != 1) {
               throw new IllegalArgumentException("Unsupported theme version");
            } else {
               String name = text(o, "id", file.getFileName().toString().replace(".json", ""));
               if (!name.matches("[a-z][a-z0-9_]{0,31}")) {
                  throw new IllegalArgumentException("Unsafe theme id");
               } else {
                  String title = text(o, "title", name.replace('_', ' '));
                  if (!title.isBlank() && title.length() <= 64) {
                     DungeonTheme visual = DungeonTheme.valueOf(text(o, "base_theme", "CRYPT").toUpperCase(Locale.ROOT));
                     int weight = o.has("weight") ? o.get("weight").getAsInt() : 1;
                     if (weight >= 1 && weight <= 100) {
                        EntityType<?> boss = monster(file, text(o, "boss", ""), visual.boss());
                        EntityType<?> minion = monster(file, text(o, "minion", ""), visual.minion());
                        Block primary = block(text(o, "primary_block", BuiltInRegistries.BLOCK.getKey(visual.primary).toString()));
                        Block secondary = block(text(o, "secondary_block", BuiltInRegistries.BLOCK.getKey(visual.secondary).toString()));
                        Block base = block(text(o, "base_block", BuiltInRegistries.BLOCK.getKey(primary).toString()));
                        Block accent = block(text(o, "accent_block", BuiltInRegistries.BLOCK.getKey(secondary).toString()));
                        JsonObject weights = o.has("palette_weights") ? o.getAsJsonObject("palette_weights") : new JsonObject();
                        int wBase = weights.has("base") ? weights.get("base").getAsInt() : 60;
                        int wPrimary = weights.has("primary") ? weights.get("primary").getAsInt() : 25;
                        int wSecondary = weights.has("secondary") ? weights.get("secondary").getAsInt() : 11;
                        int wAccent = weights.has("accent") ? weights.get("accent").getAsInt() : 4;
                        if (!DungeonPaletteWeights.valid(wBase, wPrimary, wSecondary, wAccent)) {
                           throw new IllegalArgumentException("Palette weights must be 0..100 and total exactly 100");
                        } else {
                           String chest = text(o, "chest_loot_table", "");
                           String barrel = text(o, "barrel_loot_table", "");
                           Identifier chestId = chest.isBlank() ? null : id(chest);
                           Identifier barrelId = barrel.isBlank() ? null : id(barrel);
                           String enemies = text(o, "enemy_family", visual.enemyFamily());
                           if (enemies.length() > 80) {
                              throw new IllegalArgumentException("Enemy family description too long");
                           } else {
                              DungeonArenaStyle arena = DungeonArenaStyle.parse(text(o, "boss_arena", DungeonArenaStyle.defaultFor(visual).name()));
                              DungeonEncounterKind encounter = DungeonEncounterKind.parse(text(o, "encounter_kind", "DUNGEON"));
                              if (!encounter.currentlySupported()) {
                                 throw new IllegalArgumentException("Encounter kind unsupported");
                              } else {
                                 int minRarity = DungeonRarity.parse(text(o, "min_rarity", "COMMON")).ordinal();
                                 int maxRarity = DungeonRarity.parse(text(o, "max_rarity", "LEGENDARY")).ordinal();
                                 if (minRarity > maxRarity) {
                                    throw new IllegalArgumentException("min_rarity exceeds max_rarity");
                                 } else if (encounter != DungeonEncounterKind.LABYRINTH || minRarity == 4 && maxRarity == 4) {
                                    boolean nativeDrops = o.has("allow_native_boss_drops") && o.get("allow_native_boss_drops").getAsBoolean();
                                    return new DungeonContent.Theme(
                                       name,
                                       title,
                                       visual,
                                       weight,
                                       boss,
                                       minion,
                                       base,
                                       primary,
                                       secondary,
                                       accent,
                                       wBase,
                                       wPrimary,
                                       wSecondary,
                                       wAccent,
                                       chestId,
                                       barrelId,
                                       enemies,
                                       arena,
                                       encounter,
                                       minRarity,
                                       maxRarity,
                                       nativeDrops
                                    );
                                 } else {
                                    throw new IllegalArgumentException("LABYRINTH can only use Legendary keys");
                                 }
                              }
                           }
                        }
                     } else {
                        throw new IllegalArgumentException("Theme weight must be 1..100");
                     }
                  } else {
                     throw new IllegalArgumentException("Invalid title");
                  }
               }
            }
         }
      } catch (RuntimeException var27) {
         throw new IOException("Invalid dungeon theme file: " + file.getFileName() + ": " + var27.getMessage(), var27);
      }
   }

   private static Path folder(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve("eternia-dungeons").resolve("themes");
   }

   public static synchronized void ensureLoaded(MinecraftServer server) throws IOException {
      Path current = folder(server);
      if (!current.equals(loadedFolder)) {
         reload(server);
      }
   }

   public static synchronized int reload(MinecraftServer server) throws IOException {
      Path dir = folder(server);
      Files.createDirectories(dir);
      seedDefaultExamples(dir);
      Map<String, DungeonContent.Theme> parsed = new TreeMap<>();

      try (Stream<Path> stream = Files.list(dir)) {
         List<Path> files = stream.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
         if (files.isEmpty() || files.size() > 64) {
            throw new IOException("Expected 1..64 theme JSON files");
         }

         for (Path file : files) {
            if (Files.isSymbolicLink(file) || !Files.isRegularFile(file)) {
               throw new IOException("Unsafe content path: " + file);
            }

            DungeonContent.Theme theme = parse(file);
            if (parsed.putIfAbsent(theme.id(), theme) != null) {
               throw new IOException("Duplicate theme id " + theme.id());
            }
         }
      }

      THEMES = Map.copyOf(parsed);
      loadedFolder = dir;
      LOG.info("Loaded {} validated dungeon content themes from {}", THEMES.size(), dir);
      return THEMES.size();
   }

   private static final String[] DEFAULT_NAMES = new String[]{"zombie_crypt", "skeleton_ossuary", "spider_nest", "overgrown_grotto"};
   /**
    * What the default files of older versions said: boss, minion, enemy family. First the vanilla monsters (until 27 Dec 2026),
    * then those that left the mod on 30 Dec 2026, then today's monsters under the old names. A file that still says exactly
    * one of these was never edited, so it may be brought up to date.
    */
   private static final String[][][] EARLIER = new String[][][]{
      {{"minecraft:zombie", "minecraft:husk", "Zombies • Husks"}, {"eternia:ghoul", "eternia:gelatinous_cube", "Ghouls • Gelatinous Cubes"},
         {"eternia:ghoul", "eternia:cave_lung", "Ghouls • Gelatinous Cubes"}},
      {{"minecraft:skeleton", "minecraft:stray", "Skeletons • Strays"}, {"eternia:gargoyle", "eternia:death_dog", "Gargoyles • Death Dogs"}},
      {{"minecraft:spider", "minecraft:cave_spider", "Spiders • Cave Spiders"}, {"eternia:ettercap", "eternia:phase_spider", "Ettercaps • Phase Spiders"}},
      {{"minecraft:drowned", "minecraft:zombie", "Drowned • Zombies"}, {"eternia:shambling_mound", "eternia:thornrunner", "Shambling Mounds • Thornrunners"},
         {"eternia:bog_crown", "eternia:thornrunner", "Shambling Mounds • Thornrunners"}}
   };

   static String defaultFile(int i, String boss, String minion, String family) {
      DungeonTheme base = DungeonTheme.values()[i];
      return "{\n  \"version\": 1,\n  \"id\": \""
         + DEFAULT_NAMES[i]
         + "\",\n  \"title\": \""
         + base.title
         + "\",\n  \"base_theme\": \""
         + base.name()
         + "\",\n  \"weight\": 10,\n  \"boss\": \""
         + boss
         + "\",\n  \"minion\": \""
         + minion
         + "\",\n  \"primary_block\": \""
         + BuiltInRegistries.BLOCK.getKey(base.primary)
         + "\",\n  \"secondary_block\": \""
         + BuiltInRegistries.BLOCK.getKey(base.secondary)
         + "\",\n  \"enemy_family\": \""
         + family
         + "\",\n  \"chest_loot_table\": \"\",\n  \"barrel_loot_table\": \"minecraft:chests/abandoned_mineshaft\"\n}\n";
   }

   static String defaultFile(int i) {
      DungeonTheme base = DungeonTheme.values()[i];
      return defaultFile(
         i, BuiltInRegistries.ENTITY_TYPE.getKey(base.boss()).toString(), BuiltInRegistries.ENTITY_TYPE.getKey(base.minion()).toString(), base.enemyFamily()
      );
   }

   /** Writes the default themes into a new world, and updates an older world's defaults if nobody edited them. */
   static void seedDefaultExamples(Path dir) throws IOException {
      boolean fresh;
      try (Stream<Path> existing = Files.list(dir)) {
         fresh = existing.noneMatch(p -> p.getFileName().toString().endsWith(".json"));
      }

      for (int i = 0; i < DEFAULT_NAMES.length; i++) {
         Path file = dir.resolve(DEFAULT_NAMES[i] + ".json");
         if (fresh) {
            Files.writeString(file, defaultFile(i), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
         } else if (Files.isRegularFile(file) && !Files.isSymbolicLink(file) && Files.size(file) <= 16384L) {
            String said = Files.readString(file, StandardCharsets.UTF_8);
            for (String[] old : EARLIER[i]) {
               if (said.equals(defaultFile(i, old[0], old[1], old[2]))) Files.writeString(file, defaultFile(i), StandardCharsets.UTF_8);
            }
         }
      }
   }

   public static synchronized DungeonContent.Theme choose(MinecraftServer server, long seed, DungeonRarity rarity) throws IOException {
      ensureLoaded(server);
      List<DungeonContent.Theme> values = THEMES.values()
         .stream()
         .filter(tx -> tx.availableFor(rarity))
         .sorted(Comparator.comparing(DungeonContent.Theme::id))
         .toList();
      if (values.isEmpty()) {
         throw new IOException("No enabled dungeon themes for rarity " + rarity);
      } else {
         int sum = values.stream().mapToInt(DungeonContent.Theme::weight).sum();
         int n = new Random(seed ^ 254650535693054L).nextInt(sum);

         for (DungeonContent.Theme t : values) {
            n -= t.weight();
            if (n < 0) {
               return t;
            }
         }

         throw new IllegalStateException("Empty content pool");
      }
   }

   public static synchronized DungeonContent.Theme choose(MinecraftServer server, long seed) throws IOException {
      return choose(server, seed, DungeonRarity.COMMON);
   }

   public static synchronized DungeonContent.Theme resolve(MinecraftServer server, String id) throws IOException {
      ensureLoaded(server);
      DungeonContent.Theme t = THEMES.get(id);
      if (t != null) {
         return t;
      } else {
         try {
            DungeonTheme visual = DungeonTheme.valueOf(id.toUpperCase(Locale.ROOT));

            String originalId = switch (visual) {
               case CRYPT -> "zombie_crypt";
               case OSSUARY -> "skeleton_ossuary";
               case WEBBED_DEPTHS -> "spider_nest";
               case LUSH_GROTTO -> "overgrown_grotto";
            };
            DungeonContent.Theme original = THEMES.get(originalId);
            if (original != null) {
               return original;
            }

            for (DungeonContent.Theme candidate : THEMES.values()) {
               if (candidate.visual() == visual) {
                  return candidate;
               }
            }
         } catch (IllegalArgumentException var8) {
         }

         return null;
      }
   }

   public static synchronized int count() {
      return THEMES.size();
   }

   public static synchronized void onStopped() {
      loadedFolder = null;
      THEMES = Map.of();
   }

   private DungeonContent() {
   }

   public record Theme(
      String id,
      String title,
      DungeonTheme visual,
      int weight,
      EntityType<?> boss,
      EntityType<?> minion,
      Block base,
      Block primary,
      Block secondary,
      Block accent,
      int baseWeight,
      int primaryWeight,
      int secondaryWeight,
      int accentWeight,
      Identifier chestLoot,
      Identifier barrelLoot,
      String enemies,
      DungeonArenaStyle arena,
      DungeonEncounterKind encounterKind,
      int minRarity,
      int maxRarity,
      boolean allowNativeDrops
   ) {
      public boolean availableFor(DungeonRarity rarity) {
         return rarity.ordinal() >= this.minRarity && rarity.ordinal() <= this.maxRarity;
      }

      public BlockState structuralState(int roll) {
         Block chosen = switch (DungeonPaletteWeights.pick(roll, this.baseWeight, this.primaryWeight, this.secondaryWeight, this.accentWeight)) {
            case 0 -> this.base;
            case 1 -> this.primary;
            case 2 -> this.secondary;
            default -> this.accent;
         };
         return chosen.defaultBlockState();
      }

      public Mob createBoss(ServerLevel level) {
         return this.create(level, this.boss, this.visual.boss());
      }

      public Mob createMinion(ServerLevel level) {
         return this.create(level, this.minion, this.visual.minion());
      }

      private Mob create(ServerLevel level, EntityType<?> chosen, EntityType<? extends Mob> fallback) {
         return chosen.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND) instanceof Mob mob ? mob : (Mob)fallback.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
      }

      public String chest(DungeonRarity rarity) {
         return this.chestLoot == null ? rarity.lootTable : this.chestLoot.toString();
      }

      public String barrel(DungeonRarity rarity) {
         return this.barrelLoot == null ? "minecraft:chests/abandoned_mineshaft" : this.barrelLoot.toString();
      }
   }
}
