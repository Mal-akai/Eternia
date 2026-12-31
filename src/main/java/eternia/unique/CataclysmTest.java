package eternia.unique;

import static eternia.unique.UniqueTest.*;

import eternia.dev.Mock;
import eternia.progress.Packages;
import eternia.progress.PowerRarity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Launch test on a server: the six Transcendents that act on the world. CI requires "abilities and the world OK". */
public final class CataclysmTest {
    private CataclysmTest() {}
    /** The skills that must hurt a foe standing three blocks ahead. */
    private static final List<String> HARM = List.of(Cataclysms.VOLCANO + 1345, Cataclysms.QUAKE + 12345, Cataclysms.WINTER + 1345, Cataclysms.STORM + 145, Cataclysms.STAR + 35, Cataclysms.SPRING + 4);
    private static boolean harms(String id, int n) { return HARM.stream().anyMatch(x -> x.startsWith(id) && x.substring(id.length()).indexOf('0' + n) >= 0); }
    private static LivingEntity foe(double side, double ahead) { var f = mob(EntityTypes.HUSK, side, ahead); f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900); f.setHealth(900); return f; }
    private static void pass(int ticks) { for (int i = 0; i < ticks; i += 5) { later(5); Laws.tick(); } }

    public static String test(ServerLevel level) {
        var wrong = new ArrayList<String>();
        var at = level.getRespawnData().pos();
        var p = Mock.join(level, "shaper", at.getX() + .5, level.getMaxY() - 40, at.getZ() + .5);
        try {
            wrong.addAll(alone(p, CataclysmTest::skills));
            var sky = level.getWeatherData();
            if (sky.getClearWeatherTime() > 0 && !sky.isRaining()) wrong.add("the test left a clear sky that ends in a storm");
            wrong.addAll(eternia.world.CataclysmTest.land(p));
        } catch (Throwable t) { wrong.add("stopped: " + t + " at " + List.of(t.getStackTrace()).stream().limit(5).toList()); }
        finally { Mock.leave(p); }
        return "abilities and the world " + (wrong.isEmpty() ? "OK: " + Cataclysms.IDS.size() + " abilities" : "FAILED " + wrong);
    }

    private static void skills() {
        var sky = l.getWeatherData(); int clear = sky.getClearWeatherTime(), rain = sky.getRainTime(), thunder = sky.getThunderTime(); boolean wet = sky.isRaining(), loud = sky.isThundering();
        for (String id : Cataclysms.IDS) {
            check(id + " is a Transcendent with five skills of its own", () -> {
                var pack = Packages.ALL.get(id);
                return pack.rarity().rarity() == PowerRarity.TRANSCENDENT && pack.skills().size() == 5 && pack.skills().stream().allMatch(s -> Uniques.is(s.cast()) && PowerRarity.skill(s.id()) != null);
            });
            for (int n = 1; n <= 5; n++) {
                final int skill = n;
                // The great work of the fifth skill rests here, so this is also the case in which only the blow lands.
                check(id + "_" + n, () -> {
                    be(id, 1000); eternia.artisans.PlayerPoints.journal(p).putLong("greatWorkAt", System.currentTimeMillis());
                    var a = foe(0, 3); var b = foe(1, 4); p.setHealth(4);
                    if (skill == 2 && id.equals(Cataclysms.SPRING)) return refused(id, skill);   // nothing grows on bare stone
                    if (!cast(id, skill)) return false;
                    pass(200);
                    if (id.equals(Cataclysms.SPRING) && (skill == 1 || skill == 4 || skill == 5) && p.getHealth() <= 4) return false;
                    return !harms(id, skill) || a.getHealth() + b.getHealth() < 1799;
                });
            }
        }
        // The timers too: when a clear sky that was asked for runs out, Minecraft starts a thunderstorm at once, and later tests need calm air.
        sky.setClearWeatherTime(clear); sky.setRainTime(rain); sky.setThunderTime(thunder); sky.setRaining(wet); sky.setThundering(loud);
        check("a borrowed star strikes hard, goes when dropped, and leaves the old weapon in the bag", () -> {
            be(Cataclysms.STAR, 1000); p.getInventory().clearContent(); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            if (!cast(Cataclysms.STAR, 1)) return false;
            var s = p.getMainHandItem();
            boolean fine = Conjured.is(s) && Conjured.keeps(p, s) && p.getInventory().contains(new ItemStack(Items.STICK));
            double damage = s.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_DAMAGE, 1, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            boolean gone = !l.addFreshEntity(new ItemEntity(l, home.x, home.y, home.z, s.copy()));
            cast(Cataclysms.STAR, 1); int held = Conjured.sweep(p, true);   // a second one replaces the first
            var old = Conjured.sword(p, 40, -1); p.getInventory().add(old); int late = Conjured.sweep(p, false);
            return fine && about(damage, Cataclysms.edge(100)) && gone && held == 1 && late == 1;
        });
        check("strike while it's hot lends five smith ranks", () -> { be(Cataclysms.STAR, 1000); eternia.progress.Crafts.forged(p); int was = eternia.progress.Crafts.smith(p); return cast(Cataclysms.STAR, 2) && eternia.progress.Crafts.smith(p) == was + 5; });
    }
}
