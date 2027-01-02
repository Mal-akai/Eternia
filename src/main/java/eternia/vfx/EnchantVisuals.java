package eternia.vfx;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eternia.power.Vfx;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Enchantments you can see. Every enchantment has an element and a motion, listed in
 * {@code eternia/registry/enchantment_visuals.json}, and is drawn with the same {@link SpellFx} shapes and
 * {@link Vfx.Theme} colours as abilities. This class plays the moments an enchantment does its work: a hit, a softened
 * blow, a landing, a lucky drop. {@link EnchantHeld} draws the constant look of a held item.
 * Visual only: nothing here changes damage, drops or any other rule.
 */
public final class EnchantVisuals {
    private EnchantVisuals() {}

    /** How a held item shows an enchantment. */
    public enum Held { NONE, FLAMES, SPARKS, MOTES, DRIPS, STREAKS, GLINT, TWINKLE, PULL, SMOKE, RIME, BRAID, FACETS, PLATES, PINIONS, RUNES }

    /** One enchantment's look. {@code hit} is a SpellFx kind or -1; {@code against} limits the hit effect to a creature tag. */
    public record Look(Vfx.Theme theme, Held held, int weight, int hit, TagKey<EntityType<?>> against, boolean trail, boolean ward) {}
    /** A look at the level an item carries it. */
    public record Active(String id, Look look, int level) {
        /** Fire and lightning run hotter with level, on the universal heat scale: orange fire and blue lightning at ordinary levels. */
        public int color() { return Vfx.shade(look.theme(), Math.min(1, .25 + .05 * level)); }
    }

    private static final Map<String, Integer> SHAPES = Map.of("FLAME", SpellFx.FLAME, "SHATTER", SpellFx.SHATTER, "PILLAR", SpellFx.PILLAR,
        "RESONATE", SpellFx.RESONATE, "STRIKE", SpellFx.STRIKE, "FROST", SpellFx.FROST, "VORTEX", SpellFx.VORTEX, "MEND", SpellFx.MEND);
    private static final Map<String, Look> LOOKS = new ConcurrentHashMap<>();
    private static final java.util.Set<String> LISTED;
    static { load(); LISTED = java.util.Set.copyOf(LOOKS.keySet()); }

    private static void load() {
        try (var in = EnchantVisuals.class.getResourceAsStream("/eternia/registry/enchantment_visuals.json")) {
            var all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("enchantments");
            for (var e : all.entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                LOOKS.put(e.getKey(), new Look(Vfx.Theme.valueOf(o.get("theme").getAsString()),
                    o.has("held") ? Held.valueOf(o.get("held").getAsString()) : Held.NONE, o.get("weight").getAsInt(),
                    o.has("hit") ? SHAPES.get(o.get("hit").getAsString()) : -1,
                    o.has("against") ? TagKey.create(Registries.ENTITY_TYPE, Identifier.parse(o.get("against").getAsString())) : null,
                    o.has("trail"), o.has("ward")));
            }
        } catch (Exception e) { throw new IllegalStateException("enchantment_visuals.json", e); }
    }

    /** Enchantments from other mods get the element their name suggests; a name that suggests none shows nothing. */
    private static Look guess(String id) {
        var theme = Vfx.theme(id.substring(id.indexOf(':') + 1), "");
        Held held = switch (theme) {
            case FIRE -> Held.FLAMES; case LIGHTNING -> Held.SPARKS; case WATER, POISON, ACID, ICE -> Held.DRIPS;
            case WIND, SOUND -> Held.STREAKS; case GRAVITY, SPACE, PSYCHIC -> Held.PULL; case DARK -> Held.SMOKE;
            case LIGHT, HEALING -> Held.MOTES; case EARTH -> Held.GLINT; default -> Held.NONE;
        };
        return new Look(theme, held, 30, -1, null, false, false);
    }

    /** True when the enchantment has its own entry rather than a look guessed from its name. */
    public static boolean listed(String id) { return LISTED.contains(id); }
    public static Look look(String id) { return LOOKS.computeIfAbsent(id, EnchantVisuals::guess); }

    /** Every enchantment on the item, most striking first. */
    public static List<Active> of(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isEnchanted()) return List.of();
        var list = new ArrayList<Active>();
        for (var e : stack.getTagEnchantments().entrySet())
            e.getKey().unwrapKey().ifPresent(k -> { String id = k.identifier().toString(); list.add(new Active(id, look(id), e.getIntValue())); });
        list.sort(Comparator.comparingInt((Active a) -> -a.look().weight()).thenComparing(Active::id));
        return list;
    }

    // Kept separate from of(): a client-side marker must never cause a combat proc.
    private static Active seal(String formula) {
        String id = switch (formula) {
            case "EMBER" -> "eternia:flame";
            case "FROST" -> "eternia:hoarfrost";
            default -> null;
        };
        return id == null ? null : new Active(id, look(id), 1);
    }

    public static List<Active> held(ItemStack stack) {
        Active brand = null;
        var custom = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (custom != null) {
            var tag = custom.copyTag();
            if (tag.contains("bladeSeal")) brand = seal(tag.getStringOr("eterniaBladeArt", ""));
        }
        var visible = new ArrayList<Active>(2);
        if (brand != null) visible.add(brand);
        for (var a : of(stack)) {
            if (a.look().held() == Held.NONE || brand != null && a.look().held() == brand.look().held()) continue;
            visible.add(a);
            if (visible.size() == 2) break;
        }
        return visible;
    }

    /** Called only after a successful server-side charge debit. */
    public static void sealHit(LivingEntity victim, String formula) {
        Active a = seal(formula);
        if (a != null && victim.level() instanceof ServerLevel level) struck(level, victim, a, Vec3.ZERO);
    }

    private static Active find(ItemStack stack, String name) {
        for (var a : of(stack)) if (a.id().equals("minecraft:" + name)) return a;
        return null;
    }
    private static Active worn(LivingEntity e, EquipmentSlot slot, String name) { return find(e.getItemBySlot(slot), name); }

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EnchantVisuals::damaged);
        bus.addListener(EnchantVisuals::swept);
        bus.addListener(EnchantVisuals::landed);
        bus.addListener(EnchantVisuals::looted);
        bus.addListener(EnchantVisuals::mined);
        bus.addListener(EnchantVisuals::fished);
        bus.addListener(EnchantVisuals::repaired);
        bus.addListener(EnchantVisuals::ticked);
    }

    /** At most one effect of a kind on an entity per {@code gap} ticks, so crowds and fast weapons stay readable. */
    private static final Map<Entity, Map<String, Long>> LAST = new WeakHashMap<>();
    private static boolean ready(Entity e, String key, int gap) {
        long now = e.level().getGameTime();
        var mine = LAST.computeIfAbsent(e, x -> new HashMap<>());
        Long last = mine.get(key);
        if (last != null && now >= last && now - last < gap) return false;
        mine.put(key, now);
        return true;
    }

    private static void fx(ServerLevel level, Vec3 at, int kind, Active a, double size, int life, Vec3 dir, double length) {
        SpellFx.spawn(level, at, kind, a.color(), (float) size, life, dir, (float) length, a.look().theme().ordinal());
    }

    private static void dust(ServerLevel level, Active a, Vec3 at, int count, double spread, double height) {
        level.sendParticles(new DustParticleOptions(a.color(), .8f), at.x, at.y, at.z, count, spread, height, spread, 0);
    }

    // --- striking and being struck ---

    private static void damaged(LivingDamageEvent.Post e) {
        LivingEntity victim = e.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        DamageSource source = e.getSource();
        ward(level, victim, source);
        if (e.getInflictedDamage() <= 0) return;
        if (source.is(DamageTypes.THORNS)) { if (source.getEntity() instanceof LivingEntity wearer) thorns(level, wearer); return; }
        // Only a blow from the weapon itself: not burning, spells or anything else its owner causes.
        Entity direct = source.getDirectEntity();
        ItemStack weapon = direct instanceof AbstractArrow arrow ? arrow.getWeaponItem()
            : direct instanceof LivingEntity attacker && direct == source.getEntity()
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                    || source.is(DamageTypes.SPEAR) || source.is(DamageTypes.MACE_SMASH)) ? attacker.getWeaponItem() : null;
        if (weapon == null || !ready(victim, "hit", 4)) return;
        Vec3 dir = direct.position().vectorTo(victim.position()).multiply(1, 0, 1);
        int shown = 0;
        for (var a : of(weapon)) if (shown < 2 && struck(level, victim, a, dir)) shown++;
        var density = source.is(DamageTypes.MACE_SMASH) ? find(weapon, "density") : null;
        if (density != null) fx(level, victim.position(), SpellFx.VORTEX, density, 1.6 + .3 * density.level(), 16, null, 0);
    }

    private static boolean struck(ServerLevel level, LivingEntity victim, Active a, Vec3 dir) {
        int kind = a.look().hit();
        if (kind < 0 || a.look().against() != null && !victim.getType().builtInRegistryHolder().is(a.look().against())) return false;
        double w = Math.clamp(victim.getBbWidth(), .4, 2.5);
        Vec3 centre = victim.getBoundingBox().getCenter();
        switch (kind) {
            case SpellFx.FLAME, SpellFx.FROST, SpellFx.VORTEX, SpellFx.MEND -> fx(level, victim.position(), kind, a, w, 14, null, 0);
            case SpellFx.PILLAR -> fx(level, victim.position(), kind, a, w * .5, 12, null, victim.getBbHeight() + 2.5);
            case SpellFx.RESONATE -> fx(level, centre, kind, a, w * .5, 14, dir, 2 + a.level());
            default -> fx(level, centre, kind, a, w * (kind == SpellFx.STRIKE ? .9 : 1.1), 9, dir, 0);
        }
        return true;
    }

    /** Protection flares only when that protection really applies to the blow. */
    private static void ward(ServerLevel level, LivingEntity victim, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Active best = null;
        for (var slot : ARMOUR) for (var a : of(victim.getItemBySlot(slot))) {
            if (!a.look().ward()) continue;
            boolean applies = switch (a.id()) {
                case "minecraft:fire_protection" -> source.is(DamageTypeTags.IS_FIRE);
                case "minecraft:blast_protection" -> source.is(DamageTypeTags.IS_EXPLOSION);
                case "minecraft:projectile_protection" -> source.is(DamageTypeTags.IS_PROJECTILE);
                default -> true;
            };
            if (applies && (best == null || a.look().weight() > best.look().weight())) best = a;
        }
        if (best != null && ready(victim, "ward", 20))
            fx(level, victim.position(), SpellFx.WARD, best, Math.max(1, victim.getBbHeight() * .55), 10, null, 0);
    }
    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static void thorns(ServerLevel level, LivingEntity wearer) {
        for (var slot : ARMOUR) {
            var a = find(wearer.getItemBySlot(slot), "thorns");
            if (a != null && ready(wearer, "thorns", 10)) { fx(level, wearer.position(), SpellFx.FROST, a, 1.1, 12, null, 0); return; }
        }
    }

    private static void swept(SweepAttackEvent e) {
        if (!e.isSweeping() || !(e.getEntity().level() instanceof ServerLevel level)) return;
        var a = find(e.getEntity().getWeaponItem(), "sweeping_edge");
        if (a != null && ready(e.getEntity(), "sweep", 6))
            fx(level, e.getEntity().position().add(0, .3, 0), SpellFx.SLASH_FAN, a, 2.2 + .4 * a.level(), 10, e.getEntity().getLookAngle().multiply(1, 0, 1), 0);
    }

    /** Called when a spear's Lunge carries its user forward (see LungeMixin). */
    public static void lunged(ServerLevel level, LivingEntity user) {
        var a = find(user.getWeaponItem(), "lunge");
        if (a == null || !ready(user, "lunge", 6)) return;
        Vec3 back = user.getLookAngle().scale(-1);
        fx(level, user.position().add(0, user.getBbHeight() * .5, 0), SpellFx.RUSH, a, .5, 12, back, 2 + a.level());
    }

    // --- everything else an enchantment does ---

    private static void landed(LivingFallEvent e) {
        if (!(e.getEntity().level() instanceof ServerLevel level) || e.getDistance() <= 3) return;
        var a = worn(e.getEntity(), EquipmentSlot.FEET, "feather_falling");
        if (a != null) fx(level, e.getEntity().position(), SpellFx.WAVE, a, Math.min(4, 1 + e.getDistance() * .2), 14, null, 0);
    }

    private static void looted(LivingDropsEvent e) {
        if (e.getDrops().isEmpty() || !(e.getEntity().level() instanceof ServerLevel level) || !(e.getSource().getEntity() instanceof LivingEntity killer)) return;
        var a = find(killer.getWeaponItem(), "looting");
        if (a != null) sparkle(level, a, e.getEntity().getBoundingBox().getCenter());
    }

    private static void mined(BlockDropsEvent e) {
        if (e.getDrops().isEmpty() || !e.getTool().isEnchanted()) return;
        Vec3 at = Vec3.atCenterOf(e.getPos());
        var fortune = find(e.getTool(), "fortune");
        if (fortune != null) { if (e.getState().is(Tags.Blocks.ORES)) sparkle(e.getLevel(), fortune, at); return; }
        var silk = find(e.getTool(), "silk_touch");
        if (silk == null) return;
        // Silk Touch shows only when it changed what fell out.
        ItemStack plain = new ItemStack(e.getTool().getItem());
        var usual = Block.getDrops(e.getState(), e.getLevel(), e.getPos(), e.getBlockEntity(), e.getBreaker(), plain);
        boolean same = usual.stream().anyMatch(s -> e.getDrops().stream().anyMatch(d -> d.getItem().is(s.getItem())));
        if (!same) sparkle(e.getLevel(), silk, at);
    }

    private static void fished(ItemFishedEvent e) {
        if (!(e.getEntity().level() instanceof ServerLevel level)) return;
        for (var stack : new ItemStack[]{e.getEntity().getMainHandItem(), e.getEntity().getOffhandItem()}) {
            var a = find(stack, "luck_of_the_sea");
            if (a != null) { sparkle(level, a, e.getHookEntity().position().add(0, .4, 0)); return; }
        }
    }

    private static void sparkle(ServerLevel level, Active a, Vec3 at) {
        SpellFx.spawn(level, at, SpellFx.RAIN_SPARKLE, a.color(), .45f, 14, null, 0, eternia.power.Vfx.Theme.LIGHT);
        dust(level, a, at, 4 + 2 * a.level(), .3, .3);
    }

    private static void repaired(PlayerXpEvent.PickupXp e) {
        if (!(e.getEntity().level() instanceof ServerLevel level)) return;
        for (var slot : EquipmentSlot.values()) {
            var stack = e.getEntity().getItemBySlot(slot);
            var a = stack.isDamaged() ? find(stack, "mending") : null;
            if (a != null) { if (ready(e.getEntity(), "mending", 20)) fx(level, e.getEntity().position(), SpellFx.MEND, a, .7, 20, null, 0); return; }
        }
    }

    private static void ticked(EntityTickEvent.Post e) {
        Entity entity = e.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (entity instanceof AbstractArrow arrow) { if (moved(arrow) > .1) trail(level, arrow, arrow.getWeaponItem(), 2); }
        else if (entity instanceof FishingHook hook) {
            var owner = hook.getPlayerOwner();
            if (owner != null && hook.tickCount % 10 == 0) {
                trail(level, hook, owner.getMainHandItem(), 1);
                trail(level, hook, owner.getOffhandItem(), 1);
            }
        } else if (entity instanceof ServerPlayer p && p.tickCount % 4 == 0 && !p.isSpectator() && !p.isInvisible()) steps(level, p);
    }

    private static double moved(Entity e) { return new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo).length(); }

    private static void trail(ServerLevel level, Entity shot, ItemStack weapon, int count) {
        for (var a : of(weapon)) {
            if (!a.look().trail()) continue;
            Vec3 at = shot.position().add(0, .1, 0);
            dust(level, a, at, count, .05, .05);
            if (a.look().theme() == Vfx.Theme.FIRE) level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, count, .05, .05, .05, .01);
            else if (a.look().theme() == Vfx.Theme.LIGHTNING) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, count, .1, .1, .1, .02);
            return;
        }
    }

    /** Boots, leggings and helmets that work as you move, each only while it is working. */
    private static void steps(ServerLevel level, ServerPlayer p) {
        boolean moving = p.getKnownMovement().horizontalDistanceSqr() > 1e-4;
        Vec3 feet = p.position().add(0, .1, 0);
        ItemStack boots = p.getItemBySlot(EquipmentSlot.FEET);
        Active a;
        if (moving && p.isInWater() && (a = find(boots, "depth_strider")) != null) dust(level, a, feet, 3, .2, .1);
        if (moving && p.onGround() && level.getBlockState(p.getOnPos()).is(Blocks.FROSTED_ICE) && (a = find(boots, "frost_walker")) != null) {
            dust(level, a, feet, 2, .4, 0);
            level.sendParticles(ParticleTypes.SNOWFLAKE, feet.x, feet.y, feet.z, 3, .4, .05, .4, .02);
        }
        if (moving && p.onGround() && level.getBlockState(p.getOnPos()).is(net.minecraft.tags.BlockTags.SOUL_SPEED_BLOCKS) && (a = find(boots, "soul_speed")) != null) dust(level, a, feet, 2, .25, 0);
        if (moving && p.isCrouching() && (a = worn(p, EquipmentSlot.LEGS, "swift_sneak")) != null) dust(level, a, feet, 2, .25, .05);
        if (p.isUnderWater() && p.tickCount % 20 == 0) {
            a = worn(p, EquipmentSlot.HEAD, "respiration");
            if (a == null) a = worn(p, EquipmentSlot.HEAD, "aqua_affinity");
            if (a != null) { dust(level, a, p.getEyePosition(), 3, .3, .2); level.sendParticles(ParticleTypes.BUBBLE, p.getX(), p.getEyeY(), p.getZ(), 4, .3, .2, .3, .05); }
        }
        if (p.isAutoSpinAttack() && (a = find(p.getWeaponItem(), "riptide")) != null) dust(level, a, p.getBoundingBox().getCenter(), 10, .5, .5);
    }
}
