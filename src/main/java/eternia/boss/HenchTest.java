package eternia.boss;

import eternia.model.Assets;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test on a floor in the air: every henchman has its files, strikes, does its trick, pays for a miss where it has to, and leaves what its boss is made of. */
final class HenchTest {
    private HenchTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static void run(LivingEntity e, int n) { for (int i = 0; i < n; i++) { e.tickCount++; e.tick(); } }

    static String test(ServerLevel w, BlockPos at) {
        var out = new StringBuilder(); Vec3 mid = Vec3.atBottomCenterOf(at); var boss = BossSpec.ALL.get("weathercock");
        for (var kind : Henchman.Kind.values()) {
            clear(w, at); String id = "hench_" + kind.id; var clips = Assets.animations("eternia", "boss/" + id);
            for (String c : List.of("idle", "walk", "strike", "down", "death")) check(clips.containsKey(c), id + " has no clip " + c);
            for (String c : kind == Henchman.Kind.PIT_BOSS ? List.of("roll1", "roll2", "roll3", "roll4", "roll5", "roll6") : List.of("trick")) check(clips.containsKey(c) && Math.abs(clips.get(c).length * 20 - kind.trick) < 1.1, id + "'s clip " + c + " is not as long as its trick");
            for (String f : List.of(".png", "_glow.png")) check(HenchTest.class.getResource("/assets/eternia/textures/entity/boss/" + id + f) != null, id + " has no paint " + f);
            var h = Henchman.arrive(w, mid, kind, boss); check(h != null && h.getMaxHealth() == (float) Henchman.health(Ladder.even() ? 1 : boss.level()), id + " did not come, or is not as strong as its job asks");
            check(h.getDisplayName().getString().contains(boss.name), id + " does not say whom it works for");
            LivingEntity foe = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND); foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); foe.setHealth(1000); ((Mob) foe).setNoAi(true); foe.snapTo(mid.x, mid.y, mid.z + 2.4, 0, 0); w.addFreshEntity(foe);
            h.snapTo(mid.x, mid.y, mid.z, 0, 0); h.setTarget(foe); h.begin(Henchman.STRIKE, 22); for (int i = 0; i < 24; i++) { h.setTarget(foe); run(h, 1); } float blow = 1000 - foe.getHealth(); check(blow > 1, id + " can't strike");
            foe.setHealth(1000); float worst = 0; var seen = new TreeSet<Integer>();
            // Ten tricks: a foe that just stands there is hit by most, and one that is gone by none.
            for (int n = 0; n < 10; n++) { h.snapTo(mid.x, mid.y, mid.z, 0, 0); foe.snapTo(mid.x, mid.y, mid.z + 3, 0, 0); foe.setDeltaMovement(Vec3.ZERO); float had = foe.getHealth(); h.roll(1 + n % 6); h.begin(Henchman.TRICK, kind.trick); for (int i = 0; i < kind.trick + 30; i++) { h.setTarget(foe); if (foe.damageCooldownTime > 0) foe.damageCooldownTime--; h.rest(); run(h, 1); seen.add(h.now()); } worst = Math.max(worst, had - foe.getHealth()); h.begin(Henchman.NONE, 0); foe.setHealth(1000); }
            if (kind != Henchman.Kind.UNDERSTUDY) check(worst > 1 && worst < blow * 6, id + "'s trick took " + worst + ", a blow " + blow);
            if (kind == Henchman.Kind.PIT_BOSS) check(seen.contains(Henchman.DOWN), "a one does not trip the Pit Boss");
            foe.discard(); h.setHealth(h.getMaxHealth());
            if (kind == Henchman.Kind.BOUNCER) {
                h.snapTo(mid.x, mid.y, mid.z, 0, 0); h.begin(Henchman.NONE, 0); var p = eternia.dev.Mock.join(w, "guest", mid.x, mid.y, mid.z + 2);
                try { h.hurtServer(w, w.damageSources().playerAttack(p), 10); float front = h.getMaxHealth() - h.getHealth(); h.setHealth(h.getMaxHealth()); h.damageCooldownTime = 0; p.snapTo(mid.x, mid.y, mid.z - 2, 0, 0); h.hurtServer(w, w.damageSources().playerAttack(p), 10); float back = h.getMaxHealth() - h.getHealth(); check(back > front * 3, "from behind a Bouncer takes " + back + ", from the front " + front); }
                finally { eternia.dev.Mock.leave(p); }
            }
            if (kind == Henchman.Kind.UNDERSTUDY) { h.again(); h.setHealth(h.getMaxHealth() * .4f); h.begin(Henchman.NONE, 0); run(h, 2); check(h.now() == Henchman.TRICK, "the Understudy does not play dead"); run(h, 64); check(h.getHealth() > h.getMaxHealth() * .7f, "the Understudy does not get up again"); }
            var p = eternia.dev.Mock.join(w, "hunter", mid.x + 6, mid.y, mid.z);
            try { h.setHealth(1); h.damageCooldownTime = 0; h.begin(Henchman.DOWN, 20); h.hurtServer(w, w.damageSources().playerAttack(p), 500); check(h.isDeadOrDying(), id + " does not fall"); } finally { eternia.dev.Mock.leave(p); }
            int parts = 0; for (var i : w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(20))) if (Spoils.boss(i.getItem()) == boss) parts += i.getItem().getCount(); check(parts >= 1 && parts <= 2, id + " left " + parts + " materials");
            run(h, 40); check(h.isRemoved(), id + " stays after its end"); out.append(' ').append(kind.id).append(' ').append(Math.round(blow)).append('/').append(Math.round(worst));
        }
        clear(w, at); return "henchmen OK:" + out;
    }
    private static void clear(ServerLevel w, BlockPos at) { for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(40, 20, 40), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard(); }
}
