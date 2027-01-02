package eternia;

import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

@Mod("eternia")
public final class Eternia {
    public Eternia(IEventBus bus, net.neoforged.fml.ModContainer mod) {
        eternia.vfx.VisualSettings.register(bus, mod);
        new eternia.artisans.Artisans(bus);
        new com.eternia.glory.GloryMod(bus);
        new com.eternia.dungeons.EterniaDungeons(bus);
        eternia.life.Souls.register(bus);
        eternia.power.Limits.raise();
        eternia.power.Power.register(bus);
        new eternia.creature.Creatures(bus);
        new eternia.dragonkind.Dragonkind(bus);
        eternia.progress.Progress.register(bus);
        eternia.forging.Forging.register(bus);
        eternia.science.Science.register(bus);
        eternia.forage.Foraging.register(bus);
        eternia.world.Seasons.register(bus);
        eternia.world.Flora.register(bus);
        eternia.vesper.Vesper.register(bus);
        eternia.economy.Money.register(bus);
        eternia.building.Building.register(bus);
        eternia.world.SpiritGarden.register(bus);
        eternia.city.Capital.register();
        if (Boolean.getBoolean("eternia.veyrLayoutCheck")) eternia.city.VeyrLayoutCheck.install();
        eternia.folk.People.register(bus);
        eternia.look.Self.register(bus);
        eternia.family.Family.register(bus);
        eternia.city.Citizens.register();
        eternia.city.town.Town.ALL.add(new eternia.city.ordel.Ordel());
        eternia.city.town.Town.ALL.add(new eternia.city.thessa.Thessa());
        eternia.city.town.Town.ALL.add(new eternia.city.keldran.Keldran());
        eternia.city.town.Town.ALL.add(new eternia.city.harth.Harth());
        eternia.city.town.Town.ALL.add(new eternia.city.serevan.Serevan());
        eternia.city.town.Town.register();
        eternia.settle.Settle.register(bus);
        eternia.land.Lands.register(bus);
        eternia.statue.Statues.register(bus);
        eternia.world.NatureControl.register(bus);
        eternia.world.Disasters.register(bus);
        eternia.world.SkillWeather.register(bus);
        eternia.world.Exposure.register();
        eternia.world.Wildlife.register();
        eternia.combat.Legendary.register();
        eternia.combat.Swordplay.register(bus);
        eternia.world.Wind.register();
        eternia.vfx.EnchantVisuals.register();
        eternia.sites.Sites.register(bus);
        eternia.rewards.Rewards.register(bus);
        eternia.guide.Guide.register(bus);
        eternia.codex.Discovery.register(bus);
        eternia.hunt.Hunts.register(bus);
        eternia.story.Story.register(bus);
        eternia.margin.Margin.register();
        eternia.maker.Quests.register(bus);
        eternia.fun.Fun.register(bus);
        eternia.text.MessageNet.register(bus);
        eternia.death.Death.register(bus);
        eternia.soulbind.Soulbound.register();
        eternia.mythical.Mythical.register(bus);
        eternia.boss.Bosses.register(bus);
        eternia.race.DragonLook.register(bus);
        eternia.race.Births.register(bus);
        eternia.race.DragonForm.register(bus);
        eternia.race.RaceLook.register(bus);
        eternia.race.DemonLook.register(bus);
        eternia.race.Physiology.register();
        eternia.artisans.Daps.install();
        eternia.admin.Panel.register(bus);
        eternia.playtest.Playtest.register(bus);   // temporary: the playtest menu
        eternia.dev.Smoke.install();
        if (Boolean.getBoolean("eternia.swordshots")) eternia.dev.SwordShots.install();
        if (Boolean.getBoolean("eternia.deathshots")) eternia.dev.DeathShots.install();
        if (Boolean.getBoolean("eternia.soulshots")) eternia.dev.SoulShots.install();
        if (Boolean.getBoolean("eternia.funshots")) eternia.dev.FunShots.install();
        if (Boolean.getBoolean("eternia.peopleshots")) eternia.dev.PeopleShots.install();
        if (Boolean.getBoolean("eternia.ravenshots")) eternia.dev.RavenShots.install();
        eternia.dev.LegendaryProfiles.install();
        NeoForge.EVENT_BUS.addListener(eternia.artisans.Pathways::register);
        NeoForge.EVENT_BUS.addListener(eternia.item.ItemEssence::commands);
    }
}
