package eternia.boss;

import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The bosses of water, beaches and ice. Each one is made here as a {@link BossSpec}; its fight is a class of its own. */
@EventBusSubscriber(modid = "eternia")
final class SeaBosses {
    private SeaBosses() {}
    static DeferredHolder<EntityType<?>, EntityType<JellyPad>> JELLY_PAD;
    static DeferredItem<BossItem> SCARF; static DeferredItem<BossItem.Weapon> ICE_BREAKER; static DeferredItem<Item> SKATES;

    /** Called before the registries close. */
    static void all() {
        JELLY_PAD = Bosses.ENTITIES.registerEntityType("jellypad", JellyPad::new, MobCategory.MISC, b -> b.sized(1.9f, .5f).fireImmune().noSave().clientTrackingRange(8));
        gulpepper(); voltaire(); southpaw(); brrtha(); finn();
    }

    private static void gulpepper() {
        var b = BossSpec.of("gulpepper", "Gulpepper", "The Bottomless").body(Gulpepper::new, 2.6f, 2.2f).color(0xffc040).swims()
            .arrives(Place.water(h -> h.is(Tags.Biomes.IS_RIVER), 2), "Something swallowed a boat", "A mouth with a fish around it lies in the river to the **{way}**.")
            .codex("A catfish that is mostly mouth, with an old fishing rod stuck in its back. It is not evil, only hungry.",
                "When it breathes in, **throw it something nasty**: rotten flesh, a pufferfish, a spider eye, gunpowder, or best of all **lit TNT**. It gets sick and lies there. If it swallows you, **hit it three times from the inside**.",
                "**Rivers**, in the water.", "**Spit Take**: breathe in like Gulpepper, **swallow every shot fired at you**, and blow it all back.", "rivers");
        b.special("spit_take", "Still a little damp. Do not ask.", List.of("Right click: breathe in for 1.5 seconds, pulling foes in and swallowing shots", "Then it all comes out: 9 damage, and 4 more for each shot (up to 4)", "Ready again after 20 seconds"), 400, SeaGear::spitTake);
        b.material("gulpepper_whisker", Rarity.UNCOMMON, "It still twitches when a fish swims by.");
        b.material("second_stomach", Rarity.UNCOMMON, "For dessert.");
        b.material("lucky_lure", Rarity.RARE, "Forty anglers want it back.");
        b.item("whisker_rod", SeaGear.WhiskerRod::new, () -> new Item.Properties().durability(320).enchantable(8).rarity(Rarity.UNCOMMON));
        b.item("hearty_gumbo", p -> new BossItem(p, null, "Nobody has ever asked what is in it twice.", List.of("Regeneration II for 8 seconds", "Resistance for 20 seconds"), 0, false, null),
            () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).usingConvertsTo(net.minecraft.world.item.Items.BOWL).food(new FoodProperties.Builder().nutrition(10).saturationModifier(1).alwaysEdible().build(),
                Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(List.of(new MobEffectInstance(MobEffects.REGENERATION, 160, 1), new MobEffectInstance(MobEffects.RESISTANCE, 400, 0)))).build()));
    }
    private static void voltaire() {
        var b = BossSpec.of("voltaire", "Voltaire", "The Shocking Truth").body(Voltaire::new, 3.2f, 4.6f).color(0x3cc8ff).swims()
            .arrives(Place.water(h -> h.is(Tags.Biomes.IS_OCEAN), 4), "The sea is humming", "Blue light drifts under the waves to the **{way}**.")
            .codex("A storm fell into the sea one day and liked it there. Now it drifts, hums, and lets go of its lightning when it gets bored.",
                "Before it lets go it sheds **pads of jelly**. Jump on one: **whoever touches neither water nor ground is safe**, and so is anyone in a **boat**. If it catches nobody, it **shorts itself out** and can be hit.",
                "**Oceans**, at the surface. Bring a boat.", "**Live Wire**: lightning that **jumps to four foes**.", "oceans");
        b.special("live_wire", "Do not lick.", List.of("Right click at a foe within 14 blocks: 11 damage", "It jumps to up to 3 more, 20% weaker each time", "Ready again after 8 seconds"), 160, SeaGear::liveWire);
        b.material("storm_jelly", Rarity.UNCOMMON, "It wobbles in time with the thunder.");
        b.material("stinging_thread", Rarity.UNCOMMON, "Hold it by the other end. No, the other one.");
        b.material("pocket_storm", Rarity.RARE, "It rains a little whenever you lie.");
        b.charge("jelly_pad", "A very small, very bouncy island.", List.of("Right click: sets a pad down on ground or water for 30 seconds", "Throws up whoever lands on it, unless they sneak", "No harm from falling onto it"), 10, SeaGear::jellyPad);
        b.charge("bottled_bolt", "Shake well. Actually, don't.", List.of("Right click: lightning where you look, up to 24 blocks away", "13 damage to foes within 2.6 blocks, half a second later"), 40, SeaGear::bottledBolt);
    }
    private static void southpaw() {
        var b = BossSpec.of("southpaw", "Southpaw", "Undefeated Since Breakfast").body(Southpaw::new, 2.4f, 3.4f).color(0xff4a5a)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_BEACH)), "A bell rings on the beach", "Somebody in boxing gloves is waiting for a challenger to the **{way}**.")
            .codex("A mantis shrimp who found a pair of boxing gloves and never looked back. Fights fair, hits like a cannon.",
                "**Watch the glove that swells**: that one comes next. Every punch you **guard, parry or dodge** wears down the yellow **Balance** bar. Empty it, or answer the **big swing** in time, and it sees stars. While it only stands there, its gloves stop **50%** of blows from the front.",
                "**Beaches**.", "**The Left Hook**: every **third** patient strike on the same foe **bangs a second time**.", "beaches");
        b.weapon("left_hook", SeaGear.HOOK, 1.8, 1400, Rarity.EPIC, BossSpec.mends("chitin"), "The right one is still undefeated.", List.of("Every third patient strike on the same foe bangs again for 60% more", "A rushed strike starts the count over"), SeaGear::leftHook);
        b.material("rainbow_chitin", Rarity.UNCOMMON, "It has colours only shrimps can see. You will have to trust them.");
        b.material("champions_tape", Rarity.UNCOMMON, "Holds together hands, egos and most furniture.");
        b.material("champions_belt", Rarity.RARE, "Undefeated until you.");
        b.weapon("chitin_knuckles", 7.5, 3, 700, Rarity.RARE, BossSpec.mends("chitin"), "Float like a shrimp, sting like a bigger shrimp.", List.of("Very fast", "Every patient strike gives back 2% of your Stamina"), SeaGear::knuckles);
        b.charge("smelling_salts", "On your feet! Nine... nine and a half...", List.of("Right click: gives back 35% of your Stamina", "Ends slowness, weakness, dizziness, blindness and darkness"), 300, SeaGear::smellingSalts);
    }
    private static void brrtha() {
        var b = BossSpec.of("brrtha", "Brrtha", "The Cold Shoulder").body(Brrtha::new, 3, 3.4f).color(0x58d0ff)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_SNOWY) && !h.is(Tags.Biomes.IS_ICY) && !h.is(Biomes.SNOWY_BEACH) && !h.is(Biomes.SNOWY_PLAINS)), "The snow is stamping its feet", "Something huge and shaggy snorts in the cold to the **{way}**.")
            .codex("An old ox with a red scarf and a coat of ice. She likes visitors best from a distance.",
                "Her **four plates of ice** stop **65%** of every blow. **Heavy strikes** crack one each, and so does a **wall, a rock or a tree** she runs into. Without plates she is stunned. Later she stands still to **freeze them back on**: a **heavy strike** stops that.",
                "**Snowy forests, slopes and groves**.", "**Cold Shoulder**: three plates of ice, and each stops **60%** of one blow.", "snowy forests and slopes");
        b.special("cold_shoulder", "For people who talk to you before breakfast.", List.of("Right click: three plates of ice for 60 seconds", "Each takes 60% off one blow and slows whoever struck it", "Ready again after 75 seconds"), 1500, SeaGear::coldShoulder);
        b.material("frost_wool", Rarity.UNCOMMON, "Warm on one side. Guess which side is out.");
        b.material("glacier_shard", Rarity.UNCOMMON, "It has not melted in ten thousand years and is not starting now.");
        b.material("frozen_horn", Rarity.RARE, "Blow into it and somewhere a window ices over.");
        SCARF = b.item("brrthas_scarf", p -> new BossItem(p, null, "Knitted by nobody knows whom. With hooves, maybe.", List.of("Carry it: the cold can't tire, freeze or hurt you"), 0, false, null), () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
        b.special("snow_globe", "There is a tiny Brrtha inside. She is waving.", List.of("Right click: a blizzard where you look, for 10 seconds", "Slows foes within 6 blocks and does 2 damage a second", "Ready again after 45 seconds"), 900, SeaGear::snowGlobe);
    }
    private static void finn() {
        var b = BossSpec.of("finn", "Finn", "Not a Dolphin").body(Finn::new, 2.4f, 1.7f).color(0xff6a5a)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_ICY) || h.is(Biomes.SNOWY_BEACH) || h.is(Biomes.SNOWY_PLAINS) || h.is(Biomes.FROZEN_RIVER)), "A fin cuts through the snow", "It is circling something to the **{way}**. There is no water there.")
            .codex("A shark that took a wrong turn a long time ago and simply kept swimming. **Solid ground is water to it.**",
                "While only its **fin** shows, **65%** of every blow is lost. Keep moving when it dives: a **circle** shows where it comes up. **Step out of it** and the shark lies there like any other fish. **Hit it then**.",
                "**Ice plains, ice spikes and frozen shores**.", "**Thin Ice**: slip **under the ground** where nothing can touch you, and burst out under a foe.", "ice plains and frozen shores");
        b.special("thin_ice", "You are on it.", List.of("Right click: 1.2 seconds under the ground, fast, and nothing touches you", "Then you burst out: 15 damage to foes within 3 blocks, and up they go", "Ready again after 25 seconds"), 500, SeaGear::thinIce);
        b.material("icebound_tooth", Rarity.UNCOMMON, "It grows back. His, not yours.");
        b.material("shark_hide", Rarity.UNCOMMON, "Smooth one way, rude the other.");
        b.material("finn_fin", Rarity.RARE, "Hold it over your head in the snow and watch people run.");
        ICE_BREAKER = b.weapon("ice_breaker", 20, 1.2, 1100, Rarity.RARE, BossSpec.mends("icebound"), "So, do you come here often?", List.of("A patient strike slows your foe for 3 seconds", "30% more damage to slowed foes"), SeaGear::iceBreaker);
        SKATES = b.item("ice_skates", Skates::new, () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.BOOTS).durability(480).repairable(BossSpec.mends("shark")).rarity(Rarity.RARE));
    }
    private static final class Skates extends Item {
        Skates(Properties p) { super(p); }
        @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag flag) {
            BossItem.tell(out, "Stopping is a second lesson.", List.of("Water freezes under your feet, unless you sneak", "Speed III on ice"));
        }
    }

    @SubscribeEvent static void attributes(EntityAttributeCreationEvent e) { e.put(JELLY_PAD.get(), LivingEntity.createLivingAttributes().add(Attributes.FOLLOW_RANGE, 1).add(Attributes.MAX_HEALTH, 20).add(Attributes.KNOCKBACK_RESISTANCE, 1).build()); }

    @EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
    static final class Looks {
        private Looks() {}
        @SubscribeEvent static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(JELLY_PAD.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .8f)); }
    }
}
