package eternia.hunt;

import eternia.boss.BossItem;
import eternia.boss.Bosses;
import eternia.power.Element;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Small things made from ordinary creatures, one for each material in the field: cheap, quick to use up, and always
 * weaker than what a boss leaves. Recipes, names and pictures come from tools/generate_hunts.py, materials and who
 * drops them from monster_parts.json. PROVISIONAL BALANCE and NAMES: every one is Claude's.
 */
public final class Fieldcraft {
    private Fieldcraft() {}

    /** What a right click does. False when it could not be done: then it costs nothing. */
    @FunctionalInterface interface Use { boolean with(ServerPlayer p, ServerLevel w); }
    static final Map<String, DeferredItem<Item>> ITEMS = new LinkedHashMap<>();

    /** Until which game tick each of these lasts for a player. Not saved: they are all over within minutes. */
    private static final Map<UUID, Map<String, Long>> ON = new HashMap<>();
    private static final Map<UUID, Integer> VENOM = new HashMap<>();
    private static final int PRICKLE = 600, MASK = 1200, GRAVE = 400, COATED = 3;
    private static final double QUIET = .5;
    private static boolean pricking;

    static final class Tool extends Item {
        final String joke; final List<String> lines; final int wait; final Use use;
        Tool(Properties p, String joke, List<String> lines, int wait, Use use) { super(p); this.joke = joke; this.lines = lines; this.wait = wait; this.use = use; }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            if (!use.with(p, p.level())) return InteractionResult.FAIL;
            p.getCooldowns().addCooldown(stack, wait);
            if (stack.isDamageableItem()) stack.hurtAndBreak(1, p, hand.asEquipmentSlot()); else stack.consume(1, p);
            return InteractionResult.SUCCESS_SERVER;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.literal(joke).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            for (String l : lines) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
        }
    }
    /** uses 0: a stack that gets used up, otherwise a tool that lasts for so many uses. */
    private static void make(String id, int uses, int wait, String joke, String line, Use use) { make(id, uses, wait, joke, List.of(line), use); }
    private static void make(String id, int uses, int wait, String joke, List<String> lines, Use use) {
        ITEMS.put(id, Hunts.ITEMS.registerItem(id, p -> new Tool(p, joke, lines, wait, use), () -> uses == 0 ? new Item.Properties().stacksTo(16) : new Item.Properties().durability(uses).rarity(Rarity.UNCOMMON)));
    }

    static void register() {
        make("prickle_paste", 0, 40, "Apply with somebody else's hand.", "For 30 seconds, whoever hits you by hand takes 2 damage.", (p, w) -> { on(p, "prickle", PRICKLE); puff(w, p, ParticleTypes.CRIT, 14); return sound(w, p, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1, .7f); });
        make("reed_snorkel", 40, 200, "It was a leg. It doesn't mind.", "Under water: a full breath of air.", (p, w) -> { if (p.getAirSupply() >= p.getMaxAirSupply()) return no(p, "You have all the air you can hold"); p.setAirSupply(p.getMaxAirSupply()); puff(w, p, ParticleTypes.BUBBLE, 24); return sound(w, p, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1, 1.4f); });
        make("moss_bandage", 0, 200, "Still growing. So will you.", "Heals 2 hearts over 10 seconds.", (p, w) -> { if (p.getHealth() >= p.getMaxHealth()) return no(p, "You are not hurt"); give(p, MobEffects.REGENERATION, 202, 0); puff(w, p, ParticleTypes.HAPPY_VILLAGER, 12); return sound(w, p, SoundEvents.MOSS_PLACE, 1, 1); });
        make("skipping_stone", 64, 200, "You are the stone.", "Hop forward over the ground.", (p, w) -> { if (!p.onGround()) return no(p, "Stand on the ground first"); var d = p.getLookAngle().multiply(1, 0, 1); if (d.lengthSqr() < .01) return false; push(p, d.normalize().scale(1).add(0, .32, 0)); puff(w, p, ParticleTypes.CLOUD, 8); return sound(w, p, SoundEvents.RABBIT_JUMP, 1, .9f); });
        make("amber_lozenge", 0, 60, "For sore throats and snake bites.", "Ends poison, and fills you up a little.", (p, w) -> { boolean ill = p.removeEffect(MobEffects.POISON); if (!ill && !p.getFoodData().needsFood()) return no(p, "You are not poisoned or hungry"); p.getFoodData().eat(2, .3f); puff(w, p, ParticleTypes.WAX_ON, 8); return sound(w, p, SoundEvents.HONEY_DRINK.value(), 1, 1.3f); });
        make("mud_mask", 0, 40, "Ten years younger. Nobody can tell.", "For 1 minute, monsters notice you from half as far.", (p, w) -> { on(p, "mask", MASK); puff(w, p, ParticleTypes.ASH, 20); return sound(w, p, SoundEvents.MUD_PLACE, 1, .9f); });
        make("thorn_caltrops", 0, 100, "Step right up.", List.of("Foes within 4 blocks take 2 damage", "and are slow for 5 seconds."), (p, w) -> {
            for (int i = 0; i < 24; i++) { double a = i * .2618, r = 1.5 + i % 3; w.sendParticles(ParticleTypes.CRIT, p.getX() + Math.cos(a) * r, p.getY() + .1, p.getZ() + Math.sin(a) * r, 2, .1, .02, .1, 0); }
            for (var e : foes(p, 4)) { BossItem.harm(p, e, 2, Element.EARTH); give(e, MobEffects.SLOWNESS, 100, 1, p); } return sound(w, p, SoundEvents.CHAIN_PLACE, 1, 1.5f); });
        make("venom_vial", 0, 100, "Shake well. Don't sniff.", "Your next 3 hits poison for 5 seconds.", (p, w) -> { VENOM.put(p.getUUID(), COATED); puff(w, p, ParticleTypes.ITEM_SLIME, 12); return sound(w, p, SoundEvents.BOTTLE_EMPTY, 1, .8f); });
        make("miners_molar", 0, 40, "Put it under your pillow: nothing happens.", "Dig faster for 90 seconds.", (p, w) -> { give(p, MobEffects.HASTE, 1800, 0); puff(w, p, ParticleTypes.CRIT, 10); return sound(w, p, SoundEvents.GRINDSTONE_USE, .7f, 1.5f); });
        make("ash_blanket", 0, 200, "Warm from the last one.", "Puts you out. Fire can't hurt you for 20 seconds.", (p, w) -> { p.clearFire(); give(p, MobEffects.FIRE_RESISTANCE, 400, 0); puff(w, p, ParticleTypes.ASH, 40); return sound(w, p, SoundEvents.FIRE_EXTINGUISH, 1, .8f); });
        make("grab_root", 0, 160, "It remembers how.", "Holds a foe you look at for 3 seconds, up to 12 blocks away. Not bosses.", (p, w) -> { var e = aim(p, 12); if (e == null) return false; give(e, MobEffects.SLOWNESS, 60, 6, p); e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0); puff(w, e, ParticleTypes.HAPPY_VILLAGER, 16); return sound(w, e, SoundEvents.ROOTS_BREAK, 1.5f, .6f); });
        make("numbing_needle", 0, 60, "You will feel a small pinch.", "A foe you look at hits weaker for 8 seconds, up to 12 blocks away.", (p, w) -> { var e = aim(p, 12); if (e == null) return false; give(e, MobEffects.WEAKNESS, 160, 0, p); line(w, p, e, ParticleTypes.CRIT); return sound(w, e, SoundEvents.ARROW_HIT, 1, 1.6f); });
        make("jar_of_glow", 0, 100, "Do not open. Oh, you opened it.", "Foes within 16 blocks glow for 15 seconds, also behind walls.", (p, w) -> { var all = foes(p, 16); for (var e : all) give(e, MobEffects.GLOWING, 300, 0, p); w.sendParticles(ParticleTypes.GLOW, p.getX(), p.getY() + 1, p.getZ(), 50, 3, 1.5, 3, .05); tell(p, all.isEmpty() ? "Nobody is near" : all.size() + (all.size() == 1 ? " foe is near" : " foes are near")); return sound(w, p, SoundEvents.GLASS_BREAK, 1, 1.4f); });
        make("spore_puff", 0, 300, "Everybody forgets why they came.", "Monsters within 6 blocks lose you for a moment. Not bosses.", (p, w) -> { for (var e : foes(p, 6)) if (e instanceof Mob m && small(e)) { m.setTarget(null); m.setLastHurtByMob(null); m.getNavigation().stop(); give(e, MobEffects.SLOWNESS, 60, 1, p); } w.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, p.getX(), p.getY() + 1, p.getZ(), 80, 2.5, 1, 2.5, 0); puff(w, p, ParticleTypes.POOF, 20); return sound(w, p, SoundEvents.PUFFER_FISH_BLOW_OUT, 1, .8f); });
        make("skipper_snack", 0, 60, "Tastes like being late.", "Run faster for 45 seconds.", (p, w) -> { give(p, MobEffects.SPEED, 900, 0); p.getFoodData().eat(1, .2f); puff(w, p, ParticleTypes.CLOUD, 8); return sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, 1.3f); });
        make("burr_magnet", 96, 100, "Also collects lint.", "Everything that lies within 8 blocks comes to you.", (p, w) -> { int n = 0; for (var i : w.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8), i -> !i.hasPickUpDelay() && i.isAlive() && (i.getTarget() == null || i.getTarget().equals(p.getUUID())))) { i.setDeltaMovement(p.position().add(0, .6, 0).subtract(i.position()).scale(.16).add(0, .12, 0)); i.needsSync = true; n++; } if (n == 0) return no(p, "Nothing lies around here"); return sound(w, p, SoundEvents.IRON_TRAPDOOR_CLOSE, .7f, 1.8f); });
        make("pocket_sun", 0, 200, "Best before sundown.", "Undead within 7 blocks burn for 4 seconds.", (p, w) -> { for (var e : foes(p, 7)) if (e.typeHolder().is(EntityTypeTags.UNDEAD)) e.igniteForSeconds(4); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.4, p.getZ(), 50, .3, .3, .3, .25); return sound(w, p, SoundEvents.BEACON_ACTIVATE, .8f, 1.8f); });
        make("supper_bell", 96, 200, "They know that sound.", "Farm animals within 24 blocks walk to you.", (p, w) -> { int n = 0; for (var a : w.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(24), a -> a.isAlive() && a.getTarget() == null && !a.isPassenger())) { a.getNavigation().moveTo(p, 1.25); n++; } sound(w, p, SoundEvents.BELL_BLOCK, 1, 1.5f); return n > 0 || no(p, "Nobody is hungry"); });
        make("grave_salt", 0, 100, "You smell like one of them.", "For 20 seconds, undead leave you alone until you hit them. Not bosses.", (p, w) -> { on(p, "grave", GRAVE); for (var m : w.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p && fooled(m, p))) m.setTarget(null); puff(w, p, ParticleTypes.SOUL, 14); return sound(w, p, SoundEvents.SOUL_SAND_BREAK, 1, .7f); });
        make("grabby_tongue", 48, 120, "Long, pink, and now yours.", "Pulls a foe you look at towards you, up to 12 blocks away. Not bosses.", (p, w) -> { var e = aim(p, 12); if (e == null) return false; var d = p.position().subtract(e.position()); push(e, d.scale(.13).add(0, .28, 0)); line(w, p, e, ParticleTypes.ITEM_SLIME); return sound(w, e, SoundEvents.FROG_TONGUE, 2, .8f); });
    }

    static void events(IEventBus game) {
        game.addListener((LivingDamageEvent.Post e) -> {
            var s = e.getSource();
            if (pricking || e.getHealthDamage() <= 0 || !(s.getDirectEntity() instanceof LivingEntity by) || by == e.getEntity()) return;
            if (e.getEntity() instanceof ServerPlayer p && on(p, "prickle") && BossItem.foe(p, by)) { pricking = true; try { by.hurtServer(p.level(), p.damageSources().thorns(p), 2); } finally { pricking = false; } }
            if (by instanceof ServerPlayer p && s.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) && VENOM.containsKey(p.getUUID())) { give(e.getEntity(), MobEffects.POISON, 100, 0, p); VENOM.merge(p.getUUID(), -1, (a, b) -> a + b > 0 ? a + b : null); }
        });
        game.addListener((LivingEvent.LivingVisibilityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && on(p, "mask")) e.modifyVisibility(QUIET); });
        game.addListener((LivingChangeTargetEvent e) -> { if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && e.getEntity() instanceof Mob m && on(p, "grave") && fooled(m, p)) e.setCanceled(true); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { ON.remove(e.getEntity().getUUID()); VENOM.remove(e.getEntity().getUUID()); });
    }

    // ---- tools ----------------------------------------------------------------------------------------------------
    private static boolean on(ServerPlayer p, String what) { var m = ON.get(p.getUUID()); return m != null && m.getOrDefault(what, 0L) > p.level().getServer().overworld().getGameTime(); }
    private static void on(ServerPlayer p, String what, int ticks) { ON.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(what, p.level().getServer().overworld().getGameTime() + ticks); }
    /** Undead that take this player for one of them. */
    private static boolean fooled(Mob m, ServerPlayer p) { return m.typeHolder().is(EntityTypeTags.UNDEAD) && small(m) && m.getLastHurtByMob() != p; }
    /** No boss of any kind: field tools have no hold on those. */
    private static boolean small(LivingEntity e) { return !Bosses.is(e) && !e.typeHolder().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) && !(e instanceof eternia.mythical.MythicalBeast); }
    /** Foes, without the animals and neighbours that mean no harm. */
    private static List<LivingEntity> foes(ServerPlayer p, double range) { return BossItem.foes(p, range).stream().filter(e -> e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof ServerPlayer || e == p.getLastHurtMob() || e instanceof Mob m && m.getTarget() == p).toList(); }
    private static LivingEntity aim(ServerPlayer p, double range) { var e = BossItem.aim(p, range); if (e == null) no(p, "Look at a foe"); else if (!small(e)) { no(p, "Too strong for this"); return null; } return e; }
    private static void give(LivingEntity e, Holder<MobEffect> what, int ticks, int level) { e.addEffect(new MobEffectInstance(what, ticks, level, false, false, true)); }
    private static void give(LivingEntity e, Holder<MobEffect> what, int ticks, int level, ServerPlayer by) { e.addEffect(new MobEffectInstance(what, ticks, level), by); }
    private static void push(LivingEntity e, Vec3 by) { e.setDeltaMovement(by); e.needsSync = true; if (e instanceof ServerPlayer p) p.connection.send(new ClientboundSetEntityMotionPacket(p)); }
    private static void puff(ServerLevel w, LivingEntity e, ParticleOptions what, int n) { w.sendParticles(what, e.getX(), e.getY(.55), e.getZ(), n, .35, .45, .35, .03); }
    private static void line(ServerLevel w, LivingEntity a, LivingEntity b, ParticleOptions what) { var from = a.getEyePosition().add(0, -.3, 0); var to = b.getBoundingBox().getCenter(); for (int i = 1; i <= 16; i++) { var at = from.lerp(to, i / 16.); w.sendParticles(what, at.x, at.y, at.z, 1, 0, 0, 0, 0); } }
    private static boolean sound(ServerLevel w, LivingEntity at, SoundEvent s, float volume, float pitch) { w.playSound(null, at.blockPosition(), s, SoundSource.PLAYERS, volume, pitch); return true; }
    private static void tell(ServerPlayer p, String line) { p.sendOverlayMessage(Component.literal(line)); }
    private static boolean no(ServerPlayer p, String why) { tell(p, why); return false; }

    // ---- launch test ----------------------------------------------------------------------------------------------
    /** Uses every one of them once, on a golem, a zombie and a pig in the air over the spawn. */
    static String test(ServerLevel w, List<String> bad) {
        var at = w.getRespawnData().pos().atY(236); var floor = net.minecraft.core.BlockPos.betweenClosed(at.offset(-6, -1, -6), at.offset(6, -1, 6));
        for (var b : floor) w.setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        var p = eternia.dev.Mock.join(w, "forager", at.getX() + .5, at.getY(), at.getZ() + .5); var made = new java.util.ArrayList<LivingEntity>(); int n = 0;
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); p.setOnGround(true);
            for (var it : ITEMS.entrySet()) {
                var zombie = add(w, net.minecraft.world.entity.EntityTypes.ZOMBIE, at, made); ((Mob) zombie).setTarget(p); var pig = add(w, net.minecraft.world.entity.EntityTypes.PIG, at.offset(1, 0, 0), made);
                p.removeAllEffects(); p.setAirSupply(10); p.setHealth(8); p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)); p.setRemainingFireTicks(100); p.setYRot(0); p.setXRot(0); p.setYHeadRot(0); p.setDeltaMovement(Vec3.ZERO); p.setOnGround(true);
                var drop = new ItemEntity(w, at.getX() + 3.5, at.getY(), at.getZ() + .5, new ItemStack(net.minecraft.world.item.Items.DIRT)); drop.setNoPickUpDelay(); drop.setDeltaMovement(Vec3.ZERO); w.addFreshEntity(drop);
                var stack = new ItemStack(it.getValue().get()); boolean lasts = stack.isDamageableItem(); p.setItemInHand(InteractionHand.MAIN_HAND, stack); float health = zombie.getHealth();
                if (!stack.use(w, p, InteractionHand.MAIN_HAND).consumesAction()) { bad.add(it.getKey() + " does nothing"); drop.discard(); continue; }
                if (lasts ? stack.getDamageValue() != 1 : !stack.isEmpty()) bad.add(it.getKey() + " is not used up");
                if (!p.getCooldowns().isOnCooldown(new ItemStack(it.getValue().get()))) bad.add(it.getKey() + " needs no rest");
                boolean ok = switch (it.getKey()) {
                    case "prickle_paste" -> { p.setInvulnerableTime(0); p.hurtServer(w, w.damageSources().mobAttack((Mob) zombie), 1); yield zombie.getHealth() < health; }
                    case "reed_snorkel" -> p.getAirSupply() == p.getMaxAirSupply();
                    case "moss_bandage" -> p.hasEffect(MobEffects.REGENERATION);
                    case "skipping_stone" -> p.getDeltaMovement().z > .5;
                    case "amber_lozenge" -> !p.hasEffect(MobEffects.POISON);
                    case "mud_mask" -> p.getVisibilityPercent(w, zombie) <= QUIET + .01;
                    case "thorn_caltrops" -> zombie.getHealth() < health && zombie.hasEffect(MobEffects.SLOWNESS) && pig.getHealth() == pig.getMaxHealth();
                    case "venom_vial" -> { var golem = add(w, net.minecraft.world.entity.EntityTypes.IRON_GOLEM, at, made); for (int i = 0; i < COATED; i++) { golem.removeAllEffects(); golem.damageCooldownTime = 0; golem.hurtServer(w, w.damageSources().playerAttack(p), 1); if (!golem.hasEffect(MobEffects.POISON)) bad.add("venom hit " + i + " does not poison"); } golem.removeAllEffects(); golem.damageCooldownTime = 0; golem.hurtServer(w, w.damageSources().playerAttack(p), 1); yield !golem.hasEffect(MobEffects.POISON); }
                    case "miners_molar" -> p.hasEffect(MobEffects.HASTE);
                    case "ash_blanket" -> !p.isOnFire() && p.hasEffect(MobEffects.FIRE_RESISTANCE);
                    case "grab_root" -> zombie.hasEffect(MobEffects.SLOWNESS);
                    case "numbing_needle" -> zombie.hasEffect(MobEffects.WEAKNESS);
                    case "jar_of_glow" -> zombie.hasEffect(MobEffects.GLOWING) && !pig.hasEffect(MobEffects.GLOWING);
                    case "spore_puff" -> ((Mob) zombie).getTarget() == null;
                    case "skipper_snack" -> p.hasEffect(MobEffects.SPEED);
                    case "burr_magnet" -> drop.getDeltaMovement().x < -.1;
                    case "pocket_sun" -> zombie.isOnFire() && !pig.isOnFire();
                    case "supper_bell" -> true;
                    case "grave_salt" -> { boolean lost = ((Mob) zombie).getTarget() == null; ((Mob) zombie).setTarget(p); lost &= ((Mob) zombie).getTarget() == null; zombie.setLastHurtByMob(p); ((Mob) zombie).setTarget(p); yield lost && ((Mob) zombie).getTarget() == p; }
                    case "grabby_tongue" -> zombie.getDeltaMovement().z < -.1;
                    default -> false;
                };
                if (ok) n++; else bad.add(it.getKey() + " has the wrong effect"); ON.remove(p.getUUID()); VENOM.remove(p.getUUID()); drop.discard(); for (var e : made) e.discard(); made.clear();
            }
        } finally { for (var e : made) e.discard(); ON.remove(p.getUUID()); eternia.dev.Mock.leave(p); for (var b : floor) w.setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()); }
        return n + " field tools used";
    }
    private static LivingEntity add(ServerLevel w, net.minecraft.world.entity.EntityType<? extends LivingEntity> type, net.minecraft.core.BlockPos at, List<LivingEntity> made) {
        var e = type.create(w, net.minecraft.world.entity.EntitySpawnReason.EVENT); e.snapTo(at.getX() + .5, at.getY(), at.getZ() + 3.5); w.addFreshEntity(e); made.add(e); return e;
    }
}
