package eternia.dragonkind;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Launch test: how much a worn wing set takes off real falls and crashes, with and without the air brake. */
public final class WingDamageTest {
    private WingDamageTest() {}

    public static String test(ServerPlayer p) {
        var wrong = new ArrayList<String>();
        var worn = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET).stream()
            .collect(java.util.stream.Collectors.toMap(s -> s, s -> p.getItemBySlot(s).copy()));
        var mode = p.gameMode.getGameModeForPlayer();
        float health = p.getHealth();
        try {
            p.setGameMode(GameType.SURVIVAL);
            p.connection.markClientLoaded();
            p.hasChangedDimension();
            p.setInvulnerableTime(0);
            for (var slot : worn.keySet()) p.setItemSlot(slot, ItemStack.EMPTY);
            for (boolean crash : new boolean[] {false, true}) {
                var source = crash ? p.damageSources().flyIntoWall() : p.damageSources().fall();
                String what = crash ? "crash" : "fall";
                WingFlap.brakeFor(p, 0);
                wear(p, null);
                float bare = lost(p, source);
                if (bare <= 0) { wrong.add("a bare " + what + " did nothing"); continue; }
                expect(wrong, what + " with wings", hit(p, "earth", false, source) / bare, .5f);
                expect(wrong, what + " while braking", hit(p, "earth", true, source) / bare, .25f);
                expect(wrong, what + " with air wings", hit(p, "tempest", false, source) / bare, 0);
            }
        } catch (Throwable t) {
            wrong.add("the test stopped: " + t);
        } finally {
            WingFlap.brakeFor(p, 0);
            worn.forEach(p::setItemSlot);
            p.setGameMode(mode);
            p.setHealth(health);
        }
        return "wing landings: " + (wrong.isEmpty() ? "passed" : "FAILED " + wrong);
    }

    private static void wear(ServerPlayer p, String set) {
        p.setItemSlot(EquipmentSlot.CHEST, set == null ? ItemStack.EMPTY
            : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Kit.key(set + "_wings"))));
    }

    private static float hit(ServerPlayer p, String set, boolean braking, DamageSource source) {
        wear(p, set);
        WingFlap.brakeFor(p, braking ? 4 : 0);
        return lost(p, source);
    }

    private static float lost(ServerPlayer p, DamageSource source) {
        p.setHealth(p.getMaxHealth());
        p.setAbsorptionAmount(0);
        p.damageCooldownTime = 0;
        p.hurtServer(p.level(), source, 8);
        return p.getMaxHealth() - p.getHealth();
    }

    private static void expect(List<String> wrong, String what, float got, float want) {
        if (Math.abs(got - want) > .02f) wrong.add(what + " took " + got + " of the damage, not " + want);
    }
}
