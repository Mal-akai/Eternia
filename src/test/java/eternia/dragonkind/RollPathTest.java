package eternia.dragonkind;

/** Runs without the game: ./gradlew flightTest */
public final class RollPathTest {
    public static void main(String[] args) {
        // Held: goes all the way round, more than once, always the same way, with no jump where the angle wraps.
        var p = new RollPath();
        double total = 0;
        for (int i = 0; i < 80; i++) {
            p.tick(1);
            double step = p.angle(1) - p.angle(0);
            assert step > 0 && step <= RollPath.TOP + 1e-9 : "step " + step;
            assert Math.abs(p.angle()) <= 180.0001 : p.angle();
            total += step;
        }
        assert total > 720 : total;
        // Released anywhere: comes back upright and stops there.
        for (int hold = 1; hold < 40; hold++) for (int side = -1; side <= 1; side += 2) {
            var q = new RollPath();
            for (int i = 0; i < hold; i++) q.tick(side);
            int ticks = 0;
            while (!q.level() && ticks < 200) { q.tick(0); ticks++; }
            assert ticks < 80 : "held " + hold + " never levelled (" + q.angle() + ")";
        }
        // Following another player takes the short way over the top.
        var f = new RollPath();
        for (int i = 0; i < 40; i++) f.follow(170);
        f.follow(-170);
        assert Math.abs(f.angle(1) - f.angle(0)) < 20 : f.angle();
        // Right turns right, left turns left, upright costs nothing, upside down sinks.
        assert RollPath.carve(90, 1) > 2 && RollPath.carve(-90, 1) < -2 && Math.abs(RollPath.carve(180, 1)) < 1e-9 && RollPath.carve(90, .1) == 0;
        assert RollPath.sink(0) == 0 && RollPath.sink(60) == 0 && RollPath.sink(180) > .04;
        System.out.println("Roll path OK");
    }
}
