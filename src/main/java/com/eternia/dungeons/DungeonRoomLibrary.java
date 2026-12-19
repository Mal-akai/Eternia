package com.eternia.dungeons;

import com.eternia.dungeons.layout.DungeonPlan;
import com.eternia.dungeons.layout.LabyrinthLayout;
import com.eternia.dungeons.layout.RoomGeometry;
import com.eternia.dungeons.rooms.RoomTemplateRules;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NumericTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonRoomLibrary {
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   private static final String SUBDIR = "eternia-dungeons";
   private static final int TILE = 21;
   private static final int MAX_META_BYTES = 8192;
   private static final Set<String> SAFE_BLOCKS = Set.of(
      "stone_bricks",
      "cracked_stone_bricks",
      "mossy_stone_bricks",
      "chiseled_stone_bricks",
      "cobblestone",
      "mossy_cobblestone",
      "polished_deepslate",
      "deepslate_bricks",
      "cracked_deepslate_bricks",
      "chiseled_deepslate",
      "cobbled_deepslate",
      "polished_blackstone_bricks",
      "cracked_polished_blackstone_bricks",
      "blackstone",
      "polished_blackstone",
      "bone_block",
      "calcite",
      "tuff",
      "polished_tuff",
      "chiseled_tuff",
      "tuff_bricks",
      "chiseled_tuff_bricks",
      "smooth_basalt",
      "moss_block",
      "moss_carpet",
      "rooted_dirt",
      "mud_bricks",
      "packed_mud",
      "quartz_block",
      "chiseled_quartz_block",
      "smooth_quartz",
      "amethyst_block",
      "sea_lantern",
      "shroomlight",
      "glowstone",
      "ochre_froglight",
      "verdant_froglight",
      "pearlescent_froglight",
      "oxidized_cut_copper",
      "weathered_cut_copper",
      "cut_copper",
      "copper_block",
      "chiseled_copper",
      "purple_stained_glass",
      "tinted_glass",
      "iron_bars",
      "cobweb",
      "chain",
      "lantern",
      "soul_lantern",
      "end_rod",
      "candle",
      "mossy_stone_brick_wall",
      "stone_brick_wall",
      "deepslate_brick_wall",
      "polished_blackstone_brick_wall",
      "stone_brick_slab",
      "stone_brick_stairs",
      "mossy_stone_brick_stairs",
      "polished_blackstone_brick_stairs",
      "brown_mushroom",
      "red_mushroom",
      "azalea",
      "flowering_azalea"
   );
   private static Path loadedDir = null;
   private static List<DungeonRoomLibrary.Template> templates = List.of();

   private static Path folder(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve("eternia-dungeons").resolve("rooms");
   }

   private static int number(ListTag values, int at) throws IOException {
      if (at < values.size() && values.get(at) instanceof NumericTag n) {
         return n.intValue();
      } else {
         throw new IOException("Expected 3 numeric coordinates");
      }
   }

   private static int[] coords(CompoundTag tag, String field) throws IOException {
      ListTag list = tag.getListOrEmpty(field);
      if (list.size() != 3) {
         throw new IOException("Bad " + field + " coordinate triplet");
      } else {
         return new int[]{number(list, 0), number(list, 1), number(list, 2)};
      }
   }

   private static <T extends Comparable<T>> BlockState property(BlockState state, Property<T> prop, String value) throws IOException {
      Optional<T> parsed = prop.getValue(value);
      if (parsed.isEmpty()) {
         throw new IOException("Unknown block property " + prop.getName() + "=" + value);
      } else {
         return (BlockState)state.setValue(prop, parsed.get());
      }
   }

   private static BlockState paletteState(CompoundTag data) throws IOException {
      Identifier id;
      try {
         id = Identifier.parse(data.getStringOr("Name",""));
      } catch (RuntimeException var8) {
         throw new IOException("Invalid palette block id", var8);
      }

      if (!id.equals(Identifier.withDefaultNamespace("air")) && !id.equals(Identifier.withDefaultNamespace("structure_void"))) {
         if (id.getNamespace().equals("minecraft") && SAFE_BLOCKS.contains(id.getPath())) {
            Block block = (Block)BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(() -> new IOException("Unknown decorative block " + id));
            BlockState state = block.defaultBlockState();
            if (!state.getFluidState().isEmpty()) {
               throw new IOException("Fluid block rejected: " + id);
            } else {
               if (eternia.port.NbtCompat.contains(data,"Properties",10)) {
                  CompoundTag props = data.getCompoundOrEmpty("Properties");

                  for (String name : props.keySet()) {
                     Property<?> p = block.getStateDefinition().getProperty(name);
                     if (p == null) {
                        throw new IOException("Unknown property " + name + " on " + id);
                     }

                     state = property(state, p, props.getStringOr(name,""));
                  }
               }

               if (!state.getFluidState().isEmpty()) {
                  throw new IOException("Waterlogged or fluid-containing state rejected: " + id);
               } else {
                  return state;
               }
            }
         } else {
            throw new IOException("Unsafe/non-allowlisted decorative block " + id);
         }
      } else {
         return Blocks.AIR.defaultBlockState();
      }
   }

   private static DungeonRoomLibrary.Template parse(Path json, Path dir) throws IOException {
      try {
         if (Files.size(json) > 8192L) {
            throw new IOException("JSON exceeds 8 KB");
         } else {
            JsonObject meta = JsonParser.parseString(Files.readString(json, StandardCharsets.UTF_8)).getAsJsonObject();
            if (meta.get("version").getAsInt() != 1) {
               throw new IOException("Unsupported room version");
            } else {
               String id = meta.get("id").getAsString();
               if (!id.matches("[a-z][a-z0-9_]{0,39}")) {
                  throw new IOException("Invalid room id");
               } else {
                  String filename = meta.get("structure").getAsString();
                  if (!RoomTemplateRules.safeFile(filename)) {
                     throw new IOException("Unsafe NBT filename");
                  } else {
                     RoomTemplateRules.Kind kind = RoomTemplateRules.Kind.valueOf(meta.get("kind").getAsString().toUpperCase(Locale.ROOT));
                     RoomTemplateRules.Axis axis = RoomTemplateRules.Axis.valueOf(
                        meta.has("axis") ? meta.get("axis").getAsString().toUpperCase(Locale.ROOT) : "EW"
                     );
                     String theme = meta.get("theme").getAsString().toUpperCase(Locale.ROOT);
                     if (!theme.equals("ANY")) {
                        DungeonTheme.valueOf(theme);
                     }

                     int weight = meta.get("weight").getAsInt();
                     if (weight >= 1 && weight <= 100) {
                        Path nbt = dir.resolve(filename);
                        if (!Files.isSymbolicLink(nbt) && Files.isRegularFile(nbt)) {
                           if (Files.size(nbt) > 262144L) {
                              throw new IOException("NBT file exceeds 256 KiB");
                           } else {
                              CompoundTag structure = NbtIo.readCompressed(nbt, NbtAccounter.create(2097152L));
                              int[] size = coords(structure, "size");
                              if (!RoomTemplateRules.validDimensions(size[0], size[1], size[2], kind, axis)) {
                                 throw new IOException("Room dimensions invalid for " + kind + " " + axis + ": " + size[0] + "x" + size[1] + "x" + size[2]);
                              } else if (eternia.port.NbtCompat.contains(structure,"entities",9) && !structure.getListOrEmpty("entities").isEmpty()) {
                                 throw new IOException("Entities are forbidden in room NBT");
                              } else {
                                 ListTag pal = structure.getListOrEmpty("palette");
                                 if (!pal.isEmpty() && pal.size() <= 64) {
                                    List<BlockState> states = new ArrayList<>();

                                    for (int i = 0; i < pal.size(); i++) {
                                       states.add(paletteState(pal.getCompoundOrEmpty(i)));
                                    }

                                    ListTag blocks = structure.getListOrEmpty("blocks");
                                    if (!blocks.isEmpty() && blocks.size() <= 1500) {
                                       List<DungeonRoomLibrary.Placed> placed = new ArrayList<>();
                                       Set<Integer> seen = new HashSet<>();

                                       for (int i = 0; i < blocks.size(); i++) {
                                          CompoundTag entry = blocks.getCompoundOrEmpty(i);
                                          if (entry.contains("nbt")) {
                                             throw new IOException("Embedded block-entity data is forbidden");
                                          }

                                          int[] p = coords(entry, "pos");
                                          if (!RoomTemplateRules.within(p[0], p[1], p[2], kind, axis)) {
                                             throw new IOException("Block position outside template");
                                          }

                                          int stateIdx = entry.getIntOr("state",0);
                                          if (stateIdx < 0 || stateIdx >= states.size()) {
                                             throw new IOException("Invalid block palette index");
                                          }

                                          BlockState state = states.get(stateIdx);
                                          if (!state.isAir()) {
                                             if (RoomTemplateRules.reserved(p[0], p[1], p[2], kind, axis)) {
                                                throw new IOException("Template blocks the guaranteed navigation corridor at " + p[0] + "," + p[1] + "," + p[2]);
                                             }

                                             int key = (p[1] * 34 + p[2]) * 34 + p[0];
                                             if (!seen.add(key)) {
                                                throw new IOException("Duplicate non-air block position");
                                             }

                                             placed.add(new DungeonRoomLibrary.Placed(p[0], p[1], p[2], state));
                                             if (placed.size() > 500) {
                                                throw new IOException("Too many non-air decorations; max 500");
                                             }
                                          }
                                       }

                                       if (kind != RoomTemplateRules.Kind.BOSS && kind != RoomTemplateRules.Kind.GALLERY && placed.size() > 120) {
                                          throw new IOException("Ordinary room overlays may place at most 120 blocks per chamber");
                                       } else if (kind == RoomTemplateRules.Kind.BOSS && placed.size() > 250) {
                                          throw new IOException("Boss arena overlays may place at most 250 blocks");
                                       } else if (placed.isEmpty()) {
                                          throw new IOException("Template has no allowed decorative blocks");
                                       } else {
                                          return new DungeonRoomLibrary.Template(
                                             id, kind, axis, theme, weight, List.copyOf(placed), Files.size(json) + Files.size(nbt)
                                          );
                                       }
                                    } else {
                                       throw new IOException("Template must have 1..1500 NBT entries");
                                    }
                                 } else {
                                    throw new IOException("Palette must contain 1..64 blocks");
                                 }
                              }
                           }
                        } else {
                           throw new IOException("Missing/unsafe NBT: " + filename);
                        }
                     } else {
                        throw new IOException("Weight must be 1..100");
                     }
                  }
               }
            }
         }
      } catch (RuntimeException var23) {
         throw new IOException("Bad room metadata in " + json.getFileName() + ": " + var23.getMessage(), var23);
      }
   }

   public static synchronized void ensureLoaded(MinecraftServer server) throws IOException {
      if (!folder(server).equals(loadedDir)) {
         reload(server);
      }
   }

   public static synchronized int reload(MinecraftServer server) throws IOException {
      Path dir = folder(server);
      Files.createDirectories(dir);
      List<DungeonRoomLibrary.Template> candidates = new ArrayList<>();
      long compressedTotal = 0L;
      int placedTotal = 0;

      try (Stream<Path> stream = Files.list(dir)) {
         List<Path> files = stream.filter(f -> f.getFileName().toString().endsWith(".json")).sorted().toList();
         if (files.size() > 128) {
            throw new IOException("Too many room templates; max 128");
         }

         Set<String> ids = new HashSet<>();

         for (Path file : files) {
            if (!Files.isSymbolicLink(file) && Files.isRegularFile(file)) {
               DungeonRoomLibrary.Template t = parse(file, dir);
               compressedTotal += t.fileBytes();
               placedTotal += t.blocks().size();
               if (compressedTotal <= 12582912L && placedTotal <= 12000) {
                  if (!ids.add(t.id())) {
                     throw new IOException("Duplicate room ID " + t.id());
                  }

                  candidates.add(t);
                  continue;
               }

               throw new IOException("Room library exceeds aggregate memory/placement budget");
            }

            throw new IOException("Unsafe room metadata path");
         }
      }

      templates = List.copyOf(candidates);
      loadedDir = dir;
      LOG.info("Loaded {} safe dungeon room templates from {}", templates.size(), dir);
      return templates.size();
   }

   public static synchronized int count() {
      return templates.size();
   }

   public static synchronized void onStopped() {
      loadedDir = null;
      templates = List.of();
   }

   private static DungeonRoomLibrary.Template pick(Random r, RoomTemplateRules.Kind kind, DungeonTheme visual, RoomTemplateRules.Axis axis) {
      List<DungeonRoomLibrary.Template> choices = new ArrayList<>();
      int total = 0;

      for (DungeonRoomLibrary.Template t : templates) {
         if (t.kind() == kind && (kind != RoomTemplateRules.Kind.GALLERY || t.axis() == axis) && (t.theme().equals("ANY") || t.theme().equals(visual.name()))) {
            choices.add(t);
            total += t.weight();
         }
      }

      if (total == 0) {
         return null;
      } else {
         int roll = r.nextInt(total);

         for (DungeonRoomLibrary.Template tx : choices) {
            roll -= tx.weight();
            if (roll < 0) {
               return tx;
            }
         }

         return null;
      }
   }

   private static boolean apply(ServerLevel level, DungeonRoomLibrary.Template t, int bx, int by, int bz) {
      for (DungeonRoomLibrary.Placed b : t.blocks()) {
         BlockPos at = new BlockPos(bx + b.x(), by + b.y(), bz + b.z());
         BlockState old = level.getBlockState(at);
         if (b.y() == 0 ? !old.is(Blocks.BEDROCK) && !old.is(Blocks.EMERALD_BLOCK) && !old.is(Blocks.GOLD_BLOCK) && !old.is(Blocks.LAPIS_BLOCK) : old.isAir()) {
            level.setBlock(at, b.state(), 18);
         }
      }

      return true;
   }

   public static void decorate(ServerLevel level, DungeonPlan plan, DungeonTheme visual, int originX, int originZ, int topY, int floorPitch, int rarityRank) {
      if (!templates.isEmpty()) {
         Set<String> occupied = new HashSet<>();
         int total = 0;

         for (int f = 0; f < plan.floorCount(); f++) {
            LabyrinthLayout layout = plan.floor(f);
            int galleryCount = 0;

            for (LabyrinthLayout.Cell c : layout.all()) {
               if (galleryCount >= 1) {
                  break;
               }

               for (LabyrinthLayout.Direction direction : new LabyrinthLayout.Direction[]{LabyrinthLayout.Direction.EAST, LabyrinthLayout.Direction.SOUTH}) {
                  if (c.doors().contains(direction)) {
                     LabyrinthLayout.Cell neighbor = layout.cell(c.x() + direction.dx, c.z() + direction.dz);
                     if (RoomGeometry.join(layout, c, direction, plan.seed(), f, rarityRank)) {
                        RoomTemplateRules.Axis axis = direction == LabyrinthLayout.Direction.EAST ? RoomTemplateRules.Axis.EW : RoomTemplateRules.Axis.NS;
                        long salt = plan.seed() ^ (long)f << 42 ^ (long)c.x() << 21 ^ c.z() ^ 202377959L;
                        Random random = new Random(salt);
                        if (random.nextInt(3) == 0) {
                           DungeonRoomLibrary.Template gallery = pick(random, RoomTemplateRules.Kind.GALLERY, visual, axis);
                           if (gallery != null) {
                              int bx = originX + c.x() * 21 + 4;
                              int bz = originZ + c.z() * 21 + 4;
                              apply(level, gallery, bx, topY - f * floorPitch + 2, bz);
                              occupied.add(f + ":" + c.x() + ":" + c.z());
                              occupied.add(f + ":" + neighbor.x() + ":" + neighbor.z());
                              galleryCount++;
                              total++;
                              break;
                           }
                        }
                     }
                  }
               }
            }

            int ordinary = 0;

            for (LabyrinthLayout.Cell c : layout.all()) {
               boolean boss = f == plan.floorCount() - 1 && c == plan.boss();
               if (boss
                  || ordinary < 4
                     && !occupied.contains(f + ":" + c.x() + ":" + c.z())
                     && (f != 0 || c != layout.spawn())
                     && (f != plan.sanctuaryFloor() || c != plan.sanctuary())
                     && (f >= plan.floorCount() - 1 || c != layout.goal())) {
                  long salt = plan.seed() ^ (long)f << 48 ^ (long)c.x() << 24 ^ c.z() ^ 562955353907L;
                  Random random = new Random(salt);
                  if (boss || random.nextInt(2) == 0) {
                     RoomTemplateRules.Kind kind = boss
                        ? RoomTemplateRules.Kind.BOSS
                        : (
                           c.degree() == 1 && random.nextInt(5) == 0
                              ? RoomTemplateRules.Kind.TREASURE
                              : (
                                 c.shape().equals("straight")
                                    ? RoomTemplateRules.Kind.HALL
                                    : (random.nextInt(4) == 0 ? RoomTemplateRules.Kind.HAZARD : RoomTemplateRules.Kind.CHAMBER)
                              )
                        );
                     DungeonRoomLibrary.Template chosen = pick(random, kind, visual, RoomTemplateRules.Axis.EW);
                     if (chosen == null && !boss) {
                        chosen = pick(random, RoomTemplateRules.Kind.CHAMBER, visual, RoomTemplateRules.Axis.EW);
                     }

                     if (chosen != null) {
                        int bx = originX + c.x() * 21 + 4;
                        int by = topY - f * floorPitch + 2;
                        int bz = originZ + c.z() * 21 + 4;
                        apply(level, chosen, bx, by, bz);
                        if (kind == RoomTemplateRules.Kind.TREASURE && chosen.kind() == RoomTemplateRules.Kind.TREASURE) {
                           BlockPos cache = new BlockPos(bx + 2, by + 1, bz + 2);
                           if (level.getBlockState(cache).isAir()) {
                              level.setBlock(cache, Blocks.CHEST.defaultBlockState(), 3);
                              if (level.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity box) {
                                 String table = switch (Math.min(4, plan.floorCount())) {
                                    case 2 -> "minecraft:chests/simple_dungeon";
                                    case 3 -> "minecraft:chests/ancient_city";
                                    default -> "minecraft:chests/end_city_treasure";
                                 };
                                 box.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(table)));
                                 box.setLootTableSeed(plan.seed() ^ cache.asLong());
                                 box.setChanged();
                              }
                           }
                        }

                        total++;
                        if (!boss) {
                           ordinary++;
                        }
                     }
                  }
               }
            }
         }

         LOG.info("Applied {} room and joined-gallery templates ({} validated definitions)", total, templates.size());
      }
   }

   private DungeonRoomLibrary() {
   }

   private record Placed(int x, int y, int z, BlockState state) {
   }

   private record Template(
      String id, RoomTemplateRules.Kind kind, RoomTemplateRules.Axis axis, String theme, int weight, List<DungeonRoomLibrary.Placed> blocks, long fileBytes
   ) {
   }
}
