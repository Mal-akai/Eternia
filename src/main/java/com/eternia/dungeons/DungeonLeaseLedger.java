package com.eternia.dungeons;

import com.eternia.dungeons.layout.DungeonSlotAllocator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class DungeonLeaseLedger {
   private static final String FILENAME = "eternia-dungeons-slot-ledger.txt";

   public static synchronized DungeonSlotAllocator.Slot reserve(MinecraftServer server) throws IOException {
      Path folder = server.getWorldPath(LevelResource.ROOT).resolve("data");
      Files.createDirectories(folder);
      Path path = folder.resolve("eternia-dungeons-slot-ledger.txt");
      int next = 0;
      if (Files.exists(path)) {
         String content = Files.readString(path, StandardCharsets.UTF_8).trim();

         try {
            next = Integer.parseInt(content);
         } catch (NumberFormatException var8) {
            throw new IOException("Slot ledger is corrupted; refusing to overwrite any old dungeon", var8);
         }
      }

      if (next >= 0 && next < 1024) {
         DungeonSlotAllocator.Slot slot = DungeonSlotAllocator.byIndex(next);
         Path temp = folder.resolve("eternia-dungeons-slot-ledger.txt.tmp");
         Files.writeString(
            temp,
            Integer.toString(next + 1) + "\n",
            StandardCharsets.UTF_8,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE
         );

         try {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException var7) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
         }

         return slot;
      } else {
         throw new IOException("Slot ledger capacity exhausted; maintenance needed");
      }
   }

   public static synchronized int remaining(MinecraftServer server) throws IOException {
      Path path = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("eternia-dungeons-slot-ledger.txt");
      if (!Files.exists(path)) {
         return 1024;
      } else {
         try {
            int reserved = Integer.parseInt(Files.readString(path, StandardCharsets.UTF_8).trim());
            if (reserved >= 0 && reserved <= 1024) {
               return 1024 - reserved;
            } else {
               throw new NumberFormatException("Invalid slot count");
            }
         } catch (NumberFormatException var3) {
            throw new IOException("Slot ledger malformed; refusing unsafe capacity estimate", var3);
         }
      }
   }

   private DungeonLeaseLedger() {
   }
}
