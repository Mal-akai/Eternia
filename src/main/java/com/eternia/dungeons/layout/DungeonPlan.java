package com.eternia.dungeons.layout;

import java.util.ArrayList;
import java.util.List;

public final class DungeonPlan {
   private final long seed;
   private final List<LabyrinthLayout> floors;
   private final int sanctuaryFloor;

   private DungeonPlan(long seed, List<LabyrinthLayout> floors) {
      this.seed = seed;
      this.floors = List.copyOf(floors);
      this.sanctuaryFloor = (floors.size() - 1) / 2;
      this.validate();
   }

   public static DungeonPlan generate(int grid, long seed, int floorCount) {
      if (floorCount >= 2 && floorCount <= 10) {
         List<LabyrinthLayout> all = new ArrayList<>();
         int x = 0;
         int z = 0;

         for (int f = 0; f < floorCount; f++) {
            long floorSeed = seed ^ -7046029254386353131L * (f + 1);
            LabyrinthLayout floor = LabyrinthLayout.generate(grid, floorSeed, x, z);
            all.add(floor);
            x = floor.goal().x();
            z = floor.goal().z();
         }

         return new DungeonPlan(seed, all);
      } else {
         throw new IllegalArgumentException("floors 2..10");
      }
   }

   public static DungeonPlan singleArena(long seed) {
      return new DungeonPlan(seed, List.of(LabyrinthLayout.singleArena(seed)));
   }

   public boolean isArena() {
      return this.floorCount() == 1 && this.floors.get(0).isArena();
   }

   public long seed() {
      return this.seed;
   }

   public int floorCount() {
      return this.floors.size();
   }

   public int gridSize() {
      return this.floors.get(0).size();
   }

   public int roomCount() {
      return this.isArena() ? 1 : this.floorCount() * this.gridSize() * this.gridSize();
   }

   public LabyrinthLayout floor(int index) {
      return this.floors.get(index);
   }

   public int sanctuaryFloor() {
      return this.sanctuaryFloor;
   }

   public LabyrinthLayout.Cell sanctuary() {
      return this.floor(this.sanctuaryFloor).safe();
   }

   public LabyrinthLayout.Cell boss() {
      return this.floor(this.floorCount() - 1).goal();
   }

   public void validate() {
      for (int f = 0; f < this.floorCount(); f++) {
         LabyrinthLayout layer = this.floor(f);
         layer.validate();
         if (f > 0) {
            LabyrinthLayout above = this.floor(f - 1);
            if (layer.spawn().x() != above.goal().x() || layer.spawn().z() != above.goal().z()) {
               throw new IllegalStateException("Stair shaft does not align");
            }
         }
      }

      if (this.boss() == null || this.sanctuary() == null) {
         throw new IllegalStateException("Required room missing");
      }
   }
}
