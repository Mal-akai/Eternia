package com.eternia.dungeons;

import java.lang.reflect.Method;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonTensuraBridge {
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   private static volatile boolean checked;
   private static volatile Method storageFrom;
   private static volatile Method getEP;
   private static volatile Method setEP;
   private static volatile Method markDirty;
   private static volatile boolean warned;

   private DungeonTensuraBridge() {
   }

   private static synchronized void initialize() {
      if (!checked) {
         checked = true;
         if (ModList.get().isLoaded("tensura")) {
            try {
               Class<?> storage = Class.forName("io.github.manasmods.tensura.storage.TensuraStorages");
               Class<?> existence = Class.forName("io.github.manasmods.tensura.storage.ep.IExistence");
               storageFrom = storage.getMethod("getExistenceFrom", LivingEntity.class);
               getEP = existence.getMethod("getEP");
               setEP = existence.getMethod("setEP", double.class);
               markDirty = existence.getMethod("markDirty");
               LOG.info("Enabled native Tensura EP integration for dungeon mobs");
            } catch (LinkageError | ReflectiveOperationException var2) {
               storageFrom = null;
               LOG.error("Tensura detected but EP integration API is missing; dungeon mobs will not get EP", var2);
            }
         }
      }
   }

   public static boolean available() {
      if (!checked) {
         initialize();
      }

      return storageFrom != null;
   }

   public static void applyNativeEP(LivingEntity entity, double value) {
      if (Double.isFinite(value) && !(value <= 0.0)) {
         if (!checked) {
            initialize();
         }

         if (storageFrom != null) {
            try {
               Object existence = storageFrom.invoke(null, entity);
               if (existence != null) {
                  double present = getEP.invoke(existence) instanceof Number n ? n.doubleValue() : 0.0;
                  if (!Double.isFinite(present) || present < value) {
                     setEP.invoke(existence, value);
                     markDirty.invoke(existence);
                  }
               }
            } catch (LinkageError | ReflectiveOperationException var8) {
               if (!warned) {
                  warned = true;
                  LOG.error("Failed assigning native Tensura EP. Further errors suppressed.", var8);
               }
            }
         }
      }
   }
}
