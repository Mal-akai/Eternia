package eternia.family;

import eternia.family.Kin.Person;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;

/** The family tree: who is on it, and where each of them stands. Everybody gets a place of their own; generations are rows. */
public final class Tree {
    private Tree() {}
    static final int MOST = 90;
    public record Leaf(int id, String name, String who, long face, int mum, int dad, int spouse, boolean gone) {}
    /** Column (in cards, with halves) and row, 0 for the player's own generation. */
    public record Spot(float x, int row) {}

    /** Everybody related to this player, the nearest first. The first is the player. */
    static List<Leaf> leaves(ServerPlayer p) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.me(p); var seen = new LinkedHashMap<Integer, Person>(); var open = new ArrayDeque<Person>(); open.add(me); seen.put(me.id, me);
        while (!open.isEmpty() && seen.size() < MOST) {
            var c = open.poll(); var next = new ArrayList<Person>(k.children(c)); for (int id : new int[] {c.spouse, c.mum, c.dad}) if (k.get(id) instanceof Person x) next.add(x);
            for (var x : next) if (seen.size() < MOST && seen.putIfAbsent(x.id, x) == null) open.add(x);
        }
        return seen.values().stream().map(c -> new Leaf(c.id, c.name, c == me ? "You" : FamilyTalk.relation(k, me, c), FamilyNet.skin(s, c), c.mum, c.dad, c.spouse, c.gone)).toList();
    }

    private static final class Unit { final List<Leaf> pair = new ArrayList<>(); final List<Unit> kids = new ArrayList<>(); float wide; }
    /** Where everybody stands. The first leaf is the middle of it all. */
    public static Map<Integer, Spot> lay(List<Leaf> all) {
        var by = new LinkedHashMap<Integer, Leaf>(); for (var x : all) by.put(x.id, x); var out = new LinkedHashMap<Integer, Spot>(); if (all.isEmpty()) return out;
        var row = new HashMap<Integer, Integer>(); var open = new ArrayDeque<Leaf>(); open.add(all.getFirst()); row.put(all.getFirst().id, 0);
        while (!open.isEmpty()) {
            var c = open.poll(); int r = row.get(c.id);
            for (var x : all) { int at = x.id == c.mum || x.id == c.dad ? r - 1 : x.mum == c.id || x.dad == c.id ? r + 1 : x.spouse == c.id || c.spouse == x.id ? r : 99; if (at != 99 && row.putIfAbsent(x.id, at) == null) open.add(x); }
        }
        var left = new LinkedHashMap<>(by); float x = 0; var top = all.getFirst();
        for (int i = 0; i < MOST; i++) { var up = by.containsKey(top.mum) ? by.get(top.mum) : by.get(top.dad); if (up == null) break; top = up; }
        x = put(unit(top, left), x, row, out);
        while (!left.isEmpty()) {
            var root = left.values().iterator().next(); for (int i = 0; i < MOST; i++) { var up = left.containsKey(root.mum) ? left.get(root.mum) : left.get(root.dad); if (up == null) break; root = up; }
            x = put(unit(root, left), x, row, out);
        }
        return out;
    }
    private static Unit unit(Leaf of, Map<Integer, Leaf> left) {
        var u = new Unit(); left.remove(of.id); u.pair.add(of);
        for (var x : List.copyOf(left.values())) if (x.id == of.spouse || x.spouse == of.id || left.values().stream().anyMatch(c -> c.mum == of.id && c.dad == x.id || c.dad == of.id && c.mum == x.id)) { left.remove(x.id); u.pair.add(x); }
        for (var c : left.values().stream().sorted(java.util.Comparator.comparingInt(Leaf::id)).toList()) if (left.containsKey(c.id) && u.pair.stream().anyMatch(a -> c.mum == a.id || c.dad == a.id)) u.kids.add(unit(c, left));
        u.wide = Math.max(u.pair.size(), (float) u.kids.stream().mapToDouble(c -> c.wide).sum());
        return u;
    }
    private static float put(Unit u, float x, Map<Integer, Integer> row, Map<Integer, Spot> out) {
        float a = x + (u.wide - u.pair.size()) / 2; for (var c : u.pair) out.put(c.id, new Spot(a++, row.getOrDefault(c.id, 0)));
        float k = x + (u.wide - (float) u.kids.stream().mapToDouble(c -> c.wide).sum()) / 2; for (var c : u.kids) k = put(c, k, row, out);
        return x + u.wide;
    }
}
