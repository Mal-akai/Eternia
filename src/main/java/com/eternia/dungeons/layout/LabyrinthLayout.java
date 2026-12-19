package com.eternia.dungeons.layout;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public final class LabyrinthLayout {
   private final int size;
   private final long seed;
   private final LabyrinthLayout.Cell[][] cells;
   private final LabyrinthLayout.Cell spawn;
   private final LabyrinthLayout.Cell goal;
   private final LabyrinthLayout.Cell safe;
   private final List<LabyrinthLayout.Cell> mainRoute;
   private final boolean arena;

   private LabyrinthLayout(
      int size,
      long seed,
      LabyrinthLayout.Cell[][] cells,
      LabyrinthLayout.Cell spawn,
      LabyrinthLayout.Cell goal,
      LabyrinthLayout.Cell safe,
      List<LabyrinthLayout.Cell> mainRoute
   ) {
      this.size = size;
      this.seed = seed;
      this.cells = cells;
      this.spawn = spawn;
      this.goal = goal;
      this.safe = safe;
      this.mainRoute = List.copyOf(mainRoute);
      this.arena = spawn == goal && spawn == safe && mainRoute.size() == 1;
   }

   public static LabyrinthLayout singleArena(long seed) {
      int size = 3;
      LabyrinthLayout.Cell[][] cells = new LabyrinthLayout.Cell[3][3];

      for (int x = 0; x < 3; x++) {
         for (int z = 0; z < 3; z++) {
            cells[x][z] = new LabyrinthLayout.Cell(x, z, EnumSet.noneOf(LabyrinthLayout.Direction.class), 0);
         }
      }

      LabyrinthLayout.Cell center = cells[1][1];
      LabyrinthLayout result = new LabyrinthLayout(3, seed, cells, center, center, center, List.of(center));
      result.validate();
      return result;
   }

   public boolean isArena() {
      return this.arena;
   }

   public int size() {
      return this.size;
   }

   public long seed() {
      return this.seed;
   }

   public LabyrinthLayout.Cell cell(int x, int z) {
      return this.cells[x][z];
   }

   public LabyrinthLayout.Cell spawn() {
      return this.spawn;
   }

   public LabyrinthLayout.Cell goal() {
      return this.goal;
   }

   public LabyrinthLayout.Cell safe() {
      return this.safe;
   }

   public List<LabyrinthLayout.Cell> mainRoute() {
      return this.mainRoute;
   }

   public List<LabyrinthLayout.Cell> all() {
      List<LabyrinthLayout.Cell> out = new ArrayList<>();

      for (int z = 0; z < this.size; z++) {
         for (int x = 0; x < this.size; x++) {
            out.add(this.cells[x][z]);
         }
      }

      return List.copyOf(out);
   }

   public static LabyrinthLayout generate(int size, long seed) {
      return generate(size, seed, 0, 0);
   }

   public static LabyrinthLayout generate(int size, long seed, int startX, int startZ) {
      if (startX < 0 || startZ < 0 || startX >= size || startZ >= size) {
         throw new IllegalArgumentException("Invalid floor entry cell");
      } else if (size >= 2 && size <= 4) {
         for (int attempt = 0; attempt < 256; attempt++) {
            long mixedSeed = seed ^ -7046029254386353131L * (attempt + 1);
            LabyrinthLayout trial = generateCandidate(size, mixedSeed, seed, startX, startZ);
            if (trial != null && (size < 3 || trial.hasOptionalFork())) {
               trial.validate();
               return trial;
            }
         }

         throw new IllegalStateException("Could not satisfy branching requirements after 256 deterministic attempts");
      } else {
         throw new IllegalArgumentException("size must be 2..4");
      }
   }

   private static LabyrinthLayout generateCandidate(int size, long randomSeed, long displayedSeed, int startX, int startZ) {
      Random rng = new Random(randomSeed);
      EnumSet<LabyrinthLayout.Direction>[][] doors = new EnumSet[size][size];
      boolean[][] visited = new boolean[size][size];

      for (int x = 0; x < size; x++) {
         for (int z = 0; z < size; z++) {
            doors[x][z] = EnumSet.noneOf(LabyrinthLayout.Direction.class);
         }
      }

      record Frontier(int x, int z, LabyrinthLayout.Direction direction) {
      }

      List<Frontier> frontier = new ArrayList<>();
      visited[startX][startZ] = true;

      for (LabyrinthLayout.Direction d : LabyrinthLayout.Direction.values()) {
         int nx = startX + d.dx;
         int nz = startZ + d.dz;
         if (nx >= 0 && nz >= 0 && nx < size && nz < size) {
            frontier.add(new Frontier(startX, startZ, d));
         }
      }

      int visitedCount = 1;

      while (!frontier.isEmpty()) {
         Frontier f = frontier.remove(rng.nextInt(frontier.size()));
         int nx = f.x() + f.direction().dx;
         int nz = f.z() + f.direction().dz;
         if (!visited[nx][nz]) {
            doors[f.x()][f.z()].add(f.direction());
            doors[nx][nz].add(f.direction().opposite());
            visited[nx][nz] = true;
            visitedCount++;

            for (LabyrinthLayout.Direction dx : LabyrinthLayout.Direction.values()) {
               int tx = nx + dx.dx;
               int tz = nz + dx.dz;
               if (tx >= 0 && tz >= 0 && tx < size && tz < size && !visited[tx][tz]) {
                  frontier.add(new Frontier(nx, nz, dx));
               }
            }
         }
      }

      if (visitedCount != size * size) {
         throw new IllegalStateException("Incomplete spanning tree");
      } else {
         LabyrinthLayout.Cell[][] cells = new LabyrinthLayout.Cell[size][size];

         for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
               cells[x][z] = new LabyrinthLayout.Cell(x, z, EnumSet.copyOf(doors[x][z]), rng.nextInt(3));
            }
         }

         int[][] distance = new int[size][size];
         int[][] px = new int[size][size];
         int[][] pz = new int[size][size];

         for (int[] row : distance) {
            Arrays.fill(row, -1);
         }

         ArrayDeque<int[]> queue = new ArrayDeque<>();
         queue.add(new int[]{startX, startZ});
         distance[startX][startZ] = 0;

         while (!queue.isEmpty()) {
            int[] a = queue.removeFirst();

            for (LabyrinthLayout.Direction dxx : doors[a[0]][a[1]]) {
               int nx = a[0] + dxx.dx;
               int nz = a[1] + dxx.dz;
               if (distance[nx][nz] < 0) {
                  distance[nx][nz] = distance[a[0]][a[1]] + 1;
                  px[nx][nz] = a[0];
                  pz[nx][nz] = a[1];
                  queue.add(new int[]{nx, nz});
               }
            }
         }

         LabyrinthLayout.Cell goal = null;

         for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
               LabyrinthLayout.Cell c = cells[x][z];
               if (c.degree() == 1 && (goal == null || distance[x][z] > distance[goal.x()][goal.z()])) {
                  goal = c;
               }
            }
         }

         if (goal == null) {
            return null;
         } else {
            List<LabyrinthLayout.Cell> route = new ArrayList<>();
            int x = goal.x();
            int zx = goal.z();

            while (true) {
               route.add(cells[x][zx]);
               if (x == startX && zx == startZ) {
                  Collections.reverse(route);
                  if (route.size() < 3) {
                     return null;
                  }

                  LabyrinthLayout.Cell safe = route.get(route.size() / 2);
                  return new LabyrinthLayout(size, displayedSeed, cells, cells[startX][startZ], goal, safe, route);
               }

               int old = x;
               x = px[x][zx];
               zx = pz[old][zx];
            }
         }
      }
   }

   public boolean hasOptionalFork() {
      return !this.forkPositions().isEmpty();
   }

   public List<Integer> forkPositions() {
      List<Integer> out = new ArrayList<>();

      for (int i = 1; i < this.mainRoute.size() - 1; i++) {
         LabyrinthLayout.Cell c = this.mainRoute.get(i);
         if (c.degree() >= 3) {
            for (LabyrinthLayout.Direction d : c.doors()) {
               LabyrinthLayout.Cell neighbor = this.cell(c.x() + d.dx, c.z() + d.dz);
               if (!this.mainRoute.contains(neighbor)) {
                  out.add(i + 1);
                  break;
               }
            }
         }
      }

      return List.copyOf(out);
   }

   public void validate() {
      if (this.arena) {
         if (this.size == 3 && this.spawn.x() == 1 && this.spawn.z() == 1 && this.goal == this.spawn && this.safe == this.spawn && this.mainRoute.size() == 1) {
            for (LabyrinthLayout.Cell c : this.all()) {
               if (!c.doors().isEmpty()) {
                  throw new IllegalStateException("Arena contains a virtual corridor");
               }
            }
         } else {
            throw new IllegalStateException("Invalid one-room arena invariant");
         }
      } else {
         boolean[][] discovered = new boolean[this.size][this.size];
         ArrayDeque<LabyrinthLayout.Cell> queue = new ArrayDeque<>();
         queue.add(this.spawn);
         discovered[this.spawn.x()][this.spawn.z()] = true;
         int count = 0;

         while (!queue.isEmpty()) {
            LabyrinthLayout.Cell a = queue.removeFirst();
            count++;
            if (a.doors().isEmpty()) {
               throw new IllegalStateException("Disconnected tile");
            }

            for (LabyrinthLayout.Direction d : a.doors()) {
               int nx = a.x() + d.dx;
               int nz = a.z() + d.dz;
               if (nx < 0 || nz < 0 || nx >= this.size || nz >= this.size) {
                  throw new IllegalStateException("Exit outside layout");
               }

               if (!this.cells[nx][nz].doors().contains(d.opposite())) {
                  throw new IllegalStateException("Asymmetric doors");
               }

               if (!discovered[nx][nz]) {
                  discovered[nx][nz] = true;
                  queue.add(this.cells[nx][nz]);
               }
            }
         }

         if (count != this.size * this.size) {
            throw new IllegalStateException("Unreachable tiles: " + (this.size * this.size - count));
         } else if (Objects.equals(this.spawn, this.goal)) {
            throw new IllegalStateException("No distant goal");
         } else if (Objects.equals(this.safe, this.spawn) || Objects.equals(this.safe, this.goal)) {
            throw new IllegalStateException("Safe room overlaps an endpoint");
         } else if (!this.mainRoute.contains(this.safe) || this.mainRoute.size() < 3) {
            throw new IllegalStateException("Safe room not on main route");
         } else if (this.size >= 3 && !this.hasOptionalFork()) {
            throw new IllegalStateException("Dungeon must have a randomized optional dead-end branch");
         }
      }
   }

   public String ascii() {
      StringBuilder out = new StringBuilder("seed=")
         .append(this.seed)
         .append(" grid=")
         .append(this.size)
         .append("x")
         .append(this.size)
         .append(" start=S goal=B\n");

      for (int z = 0; z < this.size; z++) {
         for (int x = 0; x < this.size; x++) {
            LabyrinthLayout.Cell c = this.cell(x, z);
            char var10001;
            if (c == this.spawn) {
               var10001 = 'S';
            } else if (c == this.goal) {
               var10001 = 'B';
            } else if (c == this.safe) {
               var10001 = 'H';
            } else {
               String var5 = c.shape();
               switch (var5) {
                  case "dead_end":
                     var10001 = 'D';
                     break;
                  case "straight":
                     var10001 = 'I';
                     break;
                  case "corner":
                     var10001 = 'L';
                     break;
                  case "three_way":
                     var10001 = 'T';
                     break;
                  default:
                     var10001 = '+';
               }
            }

            out.append(var10001);
            if (x < this.size - 1) {
               out.append(c.doors().contains(LabyrinthLayout.Direction.EAST) ? "──" : "  ");
            }
         }

         out.append('\n');
         if (z < this.size - 1) {
            for (int x = 0; x < this.size; x++) {
               out.append((char)(this.cell(x, z).doors().contains(LabyrinthLayout.Direction.SOUTH) ? '│' : ' '));
               if (x < this.size - 1) {
                  out.append("  ");
               }
            }

            out.append('\n');
         }
      }

      return out.toString();
   }

   public record Cell(int x, int z, EnumSet<LabyrinthLayout.Direction> doors, int variation) {
      public int degree() {
         return this.doors.size();
      }

      public String shape() {
         if (this.degree() == 1) {
            return "dead_end";
         } else if (this.degree() == 3) {
            return "three_way";
         } else if (this.degree() == 4) {
            return "four_way";
         } else {
            return (!this.doors.contains(LabyrinthLayout.Direction.NORTH) || !this.doors.contains(LabyrinthLayout.Direction.SOUTH))
                  && (!this.doors.contains(LabyrinthLayout.Direction.WEST) || !this.doors.contains(LabyrinthLayout.Direction.EAST))
               ? "corner"
               : "straight";
         }
      }
   }

   public static enum Direction {
      NORTH(0, -1),
      EAST(1, 0),
      SOUTH(0, 1),
      WEST(-1, 0);

      public final int dx;
      public final int dz;

      private Direction(int dx, int dz) {
         this.dx = dx;
         this.dz = dz;
      }

      public LabyrinthLayout.Direction opposite() {
         return values()[(this.ordinal() + 2) % 4];
      }
   }
}
