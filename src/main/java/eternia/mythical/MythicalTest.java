package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Assets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test, high above spawn: the art, arrival, fight and defeat of every mythical beast. */
public final class MythicalTest {
    private MythicalTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static boolean exists(String path) { return MythicalTest.class.getClassLoader().getResource("assets/eternia/" + path) != null; }

    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(230);
        // On a used world the creatures of a chunk load in the background, and until then nothing in it can be hit.
        w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 1);
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) w.setBlock(at.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        try { String gold = run(w, at); clear(w, at); String storm = ohmen(w, at); clear(w, at); String stag=cindervow(w,at); clear(w,at); String prism = nacreveil(w, at); clear(w, at); return gold + "; " + storm + "; " + stag + "; " + prism + "; " + encore(w, at) + "; " + again(w, at); }
        catch (Exception e) { return "mythical beasts FAILED: " + e; }
        finally {
            clear(w, at);
            for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) w.setBlock(at.offset(x, -1, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    private static String cindervow(ServerLevel w, BlockPos at) {
        var clips = Assets.animations("eternia", "mythical/cindervow");
        for (Cindervow.Move m : Cindervow.Move.values()) check(m.clip == null || clips.containsKey(m.clip), "no stag clip " + m.clip);
        for (String c : new String[]{"idle","walk","death"}) check(clips.containsKey(c), "no stag clip " + c);
        for (String suffix : new String[]{".png","_glow_0.png","_glow_1.png","_glow_2.png","_glow_3.png"})
            check(exists("textures/entity/mythical/cindervow" + suffix), "missing stag texture " + suffix);
        for (var zone : new Anatomy.Zone[]{Anatomy.Zone.HEAD,Anatomy.Zone.NECK,Anatomy.Zone.CRYSTAL,Anatomy.Zone.TAIL})
            check(Anatomy.centre("eternia","mythical/cindervow",zone) != null,"missing stag anatomy " + zone);
        var biomes = w.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        check(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.FOREST).is(Arrival.CINDERVOW.home()) &&
            !biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).is(Arrival.CINDERVOW.home()),"wrong forest home");
        Cindervow b = (Cindervow) Arrival.arrive(Arrival.CINDERVOW,w,Vec3.atBottomCenterOf(at));
        check(b != null && !Arrival.free(w,Arrival.CINDERVOW) && b.trueHealth()==MythicalBeast.HEALTH &&
            b.getAttributeValue(Attributes.ATTACK_DAMAGE)==MythicalBeast.ATTACK,"stag tier or ledger");
        try {
            check(Arrival.arrive(Arrival.CINDERVOW,w,Vec3.atBottomCenterOf(at.offset(10,0,0)))==null,"second stag arrived");
            var mark=dummy(w,at.offset(0,0,8)); var evade=dummy(w,at.offset(0,0,-10));
            b.begin(Cindervow.Move.NONE); b.setEnergy(0);
            mark.setOnGround(true); b.remember(w,mark);
            b.remember(w,mark); check(b.energy()==0,"idle footsteps fed the stag");
            mark.snapTo(at.getX()+.5,at.getY(),at.getZ()+11.5,0,0); mark.setOnGround(true); b.remember(w,mark);
            check(b.memories()==1 && b.energy()==8,"ground movement did not feed Memory");
            // Rootwake hits an old position, not the current one. A bystander away from the trail is safe.
            mark.snapTo(at.getX()+.5,at.getY(),at.getZ()+8.5,0,0);
            b.arm(w,false); b.awaken(w,false);
            check(mark.getHealth()<mark.getMaxHealth() && evade.getHealth()==evade.getMaxHealth(),"Rootwake missed the recorded trail or struck elsewhere");
            mark.damageCooldownTime=0; mark.setHealth(1024); mark.setOnGround(true);
            b.remember(w,mark);
            mark.snapTo(at.getX()+.5,at.getY(),at.getZ()+14.5,0,0); mark.setOnGround(true); b.remember(w,mark);
            mark.snapTo(at.getX()+.5,at.getY(),at.getZ()+8.5,0,0); b.setEnergy(100);
            b.arm(w,true); b.awaken(w,true);
            check(b.energy()==0 && b.memories()==0 && b.now()==Cindervow.Move.WINDED &&
                mark.getHealth()<mark.getMaxHealth() && evade.getHealth()==evade.getMaxHealth(),"Witness failed to expend Memory or hit the trail");
            float hp=b.getHealth(); b.breakOpen(w); check(b.now()==Cindervow.Move.SHATTERED && hp-b.getHealth()>=b.getMaxHealth()*.049,"crown did not break");
            b.setHealth(1); b.damageCooldownTime=0; b.hurtPart(w,Anatomy.Zone.HEAD,w.damageSources().mobAttack(mark),100000);
            check(b.isDeadOrDying(),"stag would not die");
            for(int i=0;i<140&&!b.isRemoved();i++) b.tickDeath();
            check(b.isRemoved() && !Arrival.free(w,Arrival.CINDERVOW) && Ledger.of(w).rest("cindervow",w.getGameTime())>Mythical.REST-100,"stag did not rest");
            int hearts=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(18),e->e.getItem().is(Mythical.CINDERHEART.get())).size();
            check(hearts==1,"stag dropped "+hearts+" hearts");
            return "Cindervow: forest home, bounded footprints, two attacks, duplicate guard, crown, single heart and rest OK";
        } finally { b.discard(); }
    }


    private static String nacreveil(ServerLevel w,BlockPos at) {
        var clips=Assets.animations("eternia","mythical/nacreveil");
        for(var move:Nacreveil.Move.values())check(move.clip==null||clips.containsKey(move.clip),"missing prism clip "+move.clip);
        for(var zone:new Anatomy.Zone[]{Anatomy.Zone.HEAD,Anatomy.Zone.NECK,Anatomy.Zone.LEGS,Anatomy.Zone.CRYSTAL})
            check(Anatomy.centre("eternia","mythical/nacreveil",zone)!=null,"missing prism anatomy "+zone);
        for(String i:new String[]{"prism_shard","prismheart"})check(exists("items/"+i+".json")&&exists("textures/item/mythical/"+i+".png"),"missing item art "+i);
        var biomes=w.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        check(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.SNOWY_PLAINS).is(Arrival.NACREVEIL.home())&&!biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.DESERT).is(Arrival.NACREVEIL.home()),"wrong prism home");
        Nacreveil b=(Nacreveil)Arrival.arrive(Arrival.NACREVEIL,w,Vec3.atBottomCenterOf(at));
        check(b!=null&&b.trueHealth()==MythicalBeast.HEALTH&&b.getAttributeValue(Attributes.ATTACK_DAMAGE)==MythicalBeast.ATTACK,"prism tier");
        try {
            check(Arrival.arrive(Arrival.NACREVEIL,w,b.position().add(10,0,0))==null,"duplicate arrival");
            var mark=dummy(w,at.offset(0,0,8)); var evade=dummy(w,at.offset(0,0,-12));
            b.tickCount=1;b.setYRot(0);b.setTarget(mark);
            mark.snapTo(b.getX(),b.getY(),b.getZ()+5,0,0);
            b.begin(Nacreveil.Move.BITE);b.moveTicks=16;b.think(w);
            check(mark.getHealth()<mark.getMaxHealth(),"bite did not hit");
            mark.setHealth(1024);mark.damageCooldownTime=0;mark.setOnGround(true);
            b.begin(Nacreveil.Move.PINCER);b.moveTicks=22;b.think(w);
            check(mark.getHealth()<mark.getMaxHealth(),"pincer did not hit");
            mark.setHealth(1024);mark.damageCooldownTime=0;
            mark.snapTo(b.getX(),b.getY(),b.getZ()+8,0,0);
            b.begin(Nacreveil.Move.NONE);b.setEnergy(0);
            b.hurtPart(w,Anatomy.Zone.HEAD,w.damageSources().mobAttack(mark),60);
            b.damageCooldownTime=0;b.hurtPart(w,Anatomy.Zone.HEAD,w.damageSources().mobAttack(mark),60);
            check(b.facetCount()==1&&b.energy()==12.5f,"repeat angle fed facets or failed to engrave");
            Vec3 lane=b.position().add(new Vec3(0,0,1).yRot((float)Math.toRadians(23)).scale(12));
            mark.snapTo(lane.x,lane.y,lane.z,0,0);
            b.arm(w,false,mark.position());check(b.rayCount()==2,"one facet did not split");
            b.release(w,false);check(mark.getHealth()<mark.getMaxHealth()&&evade.getHealth()==evade.getMaxHealth()&&b.facetCount()==0,"refracted lane missed or hit safe area");
            mark.damageCooldownTime=0;mark.setHealth(1024);
            for(int i=0;i<8;i++)b.engrave(b.position().add(new Vec3(0,0,1).yRot((float)(i*Math.PI/4)).scale(8)));
            check(b.facetCount()==8&&b.energy()==100,"eight directions did not fill prism");
            var output=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,w.registryAccess());
            b.addAdditionalSaveData(output);
            var copy=Mythical.NACREVEIL.get().create(w,EntitySpawnReason.COMMAND);
            copy.readAdditionalSaveData(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,w.registryAccess(),output.buildResult()));
            check(copy.facetCount()==0&&copy.rayCount()==0&&copy.energy()==0,"reload retained transient attacks");
            b.arm(w,true,mark.position());check(b.rayCount()==16,"full prism did not split 8 angles");
            b.release(w,true);
            check(b.facetCount()==0&&b.rayCount()==0&&b.energy()==0&&b.now()==Nacreveil.Move.WINDED&&mark.getHealth()<mark.getMaxHealth(),"Kaleidoscope failed");
            float hp=b.getHealth();b.breakOpen(w);check(b.now()==Nacreveil.Move.CRACKED&&hp-b.getHealth()>=b.getMaxHealth()*.049,"prism did not fracture");
            b.setHealth(1);b.damageCooldownTime=0;b.hurtPart(w,Anatomy.Zone.HEAD,w.damageSources().mobAttack(mark),100000);
            check(b.isDeadOrDying(),"Nacreveil would not die");
            for(int i=0;i<140&&!b.isRemoved();i++)b.tickDeath();
            check(b.isRemoved()&&Ledger.of(w).rest("nacreveil",w.getGameTime())>Mythical.REST-100,"prism rest failed");
            int hearts=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(18),e->e.getItem().is(Mythical.PRISMHEART.get())).size();
            check(hearts==1,"incorrect heart payout "+hearts);
            var p=eternia.dev.Mock.join(w,"prism",at.getX()+.5,at.getY()+1,at.getZ()+.5);
            try {
                var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
                var shard=new net.minecraft.world.item.ItemStack(Mythical.PRISM_SHARD.get(),2);p.setItemInHand(hand,shard);
                check(Mythical.PRISM_SHARD.get().use(w,p,hand).consumesAction()&&shard.getCount()==1&&p.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)&&p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION),"shard use");
                var heart=new net.minecraft.world.item.ItemStack(Mythical.PRISMHEART.get());p.setItemInHand(hand,heart);
                check(Mythical.PRISMHEART.get().use(w,p,hand).consumesAction()&&heart.getCount()==1&&p.hasEffect(net.minecraft.world.effect.MobEffects.RESISTANCE)&&p.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION),"heart use");
                check(!Mythical.PRISMHEART.get().use(w,p,hand).consumesAction(),"heart cooldown");
            } finally {eternia.dev.Mock.leave(p);}
            return "Nacreveil: cold home, eight facets, split beams, safe lane, reload transient state, one heart, both item uses OK";
        } finally {b.discard();}
    }

    /** Every clip a move names, the glow sheets, something to hit in each zone, and art for its items. */
    private static void art(String beast, Enum<?>[] moves, java.util.function.Function<Enum<?>, String> clip, java.util.List<String> more, java.util.List<Anatomy.Zone> zones, String... items) {
        var clips = Assets.animations("eternia", "mythical/" + beast);
        for (Enum<?> m : moves) check(clip.apply(m) == null || clips.containsKey(clip.apply(m)), beast + " has no clip " + clip.apply(m));
        for (String c : more) check(clips.containsKey(c), beast + " has no clip " + c);
        for (String t : new String[]{".png", "_glow_0.png", "_glow_1.png", "_glow_2.png", "_glow_3.png"}) check(exists("textures/entity/mythical/" + beast + t), "no texture " + beast + t);
        for (var z : zones) check(Anatomy.centre("eternia", "mythical/" + beast, z) != null, beast + " cannot be hit in the " + z);
        for (String i : items) check(exists("items/" + i + ".json") && exists("textures/item/mythical/" + i + ".png"), "no item art for " + i);
    }
    private static boolean lives(ServerLevel w, Arrival.Kind who, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> where) { return w.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getOrThrow(where).is(who.home()); }

    private static String encore(ServerLevel w, BlockPos at) {
        art("encore", Encore.Move.values(), m -> ((Encore.Move) m).clip, java.util.List.of("idle", "walk", "dash", "fly", "hover", "death", "whole", "egg"),
            java.util.List.of(Anatomy.Zone.HEAD, Anatomy.Zone.NECK, Anatomy.Zone.TAIL, Anatomy.Zone.CRYSTAL, Anatomy.Zone.WING_L, Anatomy.Zone.WING_R, Anatomy.Zone.LEGS), "stage_plume", "last_word");
        check(lives(w, Arrival.ENCORE, net.minecraft.world.level.biome.Biomes.SAVANNA) && !lives(w, Arrival.ENCORE, net.minecraft.world.level.biome.Biomes.FOREST), "Encore has the wrong home");
        Encore b = (Encore) Arrival.arrive(Arrival.ENCORE, w, Vec3.atBottomCenterOf(at));
        check(b != null && b.trueHealth() == MythicalBeast.HEALTH && b.getAttributeValue(Attributes.ATTACK_DAMAGE) == MythicalBeast.ATTACK, "Encore's tier");
        try {
            LivingEntity foe = dummy(w, at.offset(0, 0, 8)); var blade = w.damageSources().mobAttack(foe); var spell = w.damageSources().indirectMagic(foe, foe);
            check(!b.hurtPart(w, Anatomy.Zone.HEAD, blade, 500), "Encore could be hurt while arriving");
            // However hard the blow, it ends one act and no more.
            b.begin(Encore.Move.NONE); b.hurtPart(w, Anatomy.Zone.HEAD, blade, 1_000_000);
            check(b.isAlive() && b.act() == 2 && b.now() == Encore.Move.FALL && Math.abs(b.getHealth() - b.getMaxHealth() * .75f) < .1, "the first death ended as " + b.now() + " in act " + b.act() + " with " + b.getHealth());
            for (int i = 0; i < 40 && b.now() != Encore.Move.ASH; i++) b.tick();
            check(b.now() == Encore.Move.ASH, "no egg after the fall: " + b.now());
            // Put out in time: helpless, and nothing learned.
            float before = b.getHealth(); int blows = 0;
            while (b.now() == Encore.Move.ASH && blows++ < 60) { b.hurtPart(w, Anatomy.Zone.CRYSTAL, blade, 1); check(b.now() != Encore.Move.ASH || !b.hurtPart(w, Anatomy.Zone.CRYSTAL, blade, 1), "two blows at once on the coals"); b.tickCount += 7; }
            check(b.now() == Encore.Move.SNUFFED && blows >= Encore.COALS && blows <= 30 && b.learned() == Encore.Harm.NONE, blows + " blows on the coals left it " + b.now() + ", used to " + b.learned());
            check(before - b.getHealth() > b.getMaxHealth() * .049, "being snuffed was free");
            double open = lost(w, b, blade);
            // Left alone: reborn, and used to what killed it.
            b.begin(Encore.Move.NONE); b.damageCooldownTime = 0; b.hurtPart(w, Anatomy.Zone.HEAD, spell, 1_000_000);
            check(b.act() == 3 && b.now() == Encore.Move.FALL, "the second death ended as " + b.now());
            for (int i = 0; i < 260 && b.now() != Encore.Move.REBIRTH; i++) { b.setTarget(null); b.tick(); }
            check(b.now() == Encore.Move.REBIRTH && b.learned() == Encore.Harm.MAGIC, "reborn as " + b.now() + ", used to " + b.learned());
            for (int i = 0; i < 60 && b.now() != Encore.Move.NONE; i++) b.tick();
            check(b.isNoGravity(), "a reborn phoenix does not fly");
            b.setNoGravity(false); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); b.begin(Encore.Move.SHOWSTOPPER); b.begin(Encore.Move.NONE);
            double magic = lost(w, b, spell), steel = lost(w, b, blade);
            check(magic > 0 && Math.abs(magic / steel - (1 - Encore.USED_TO)) < .06 && open > steel * 2.4, "magic took " + magic + ", blades " + steel + ", and " + open + " while snuffed");

            var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, w.registryAccess()); b.addAdditionalSaveData(out);
            var copy = Mythical.ENCORE.get().create(w, EntitySpawnReason.COMMAND);
            copy.readAdditionalSaveData(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, w.registryAccess(), out.buildResult()));
            check(copy.act() == 3 && copy.learned() == Encore.Harm.MAGIC, "a reload changed the act");

            // Showstopper: safe in a spotlight, not outside.
            foe.setHealth(1024); foe.damageCooldownTime = 0; LivingEntity safe = dummy(w, at.offset(9, 0, 0)); boolean moved = false;
            b.begin(Encore.Move.SHOWSTOPPER); b.setEnergy(100);
            for (int i = 0; i < 120 && b.now() == Encore.Move.SHOWSTOPPER; i++) {
                b.tick();
                if (!moved && b.lights().size() >= 3) { moved = true; Vec3 l = b.lights().getFirst(); safe.snapTo(l.x, l.y, l.z, 0, 0); Vec3 dark = null; for (int a = 0; a < 24 && dark == null; a++) { Vec3 c = b.position().add(new Vec3(0, 0, 15).yRot(a * .26f)); if (!b.lit(c)) dark = c; } foe.snapTo(dark.x, dark.y, dark.z, 0, 0); }
            }
            float burned = foe.getMaxHealth() - foe.getHealth(), spared = safe.getMaxHealth() - safe.getHealth();
            check(moved && b.now() == Encore.Move.BOW && b.energy() < 5 && burned > 2 * MythicalBeast.ATTACK && spared == 0, "the Showstopper took " + burned + " outside the light and " + spared + " in it, then " + b.now());

            for (int i = 0; i < 2 && b.act() < 4; i++) { b.begin(Encore.Move.NONE); b.damageCooldownTime = 0; b.hurtPart(w, Anatomy.Zone.HEAD, blade, 1_000_000); }
            check(b.act() == 4 && b.isAlive(), "the last act began as " + b.act());
            b.snuff(w); b.begin(Encore.Move.NONE); b.damageCooldownTime = 0; b.hurtPart(w, Anatomy.Zone.HEAD, blade, 1_000_000); check(b.isDeadOrDying(), "Encore would not die");
            for (int i = 0; i < 140 && !b.isRemoved(); i++) b.tickDeath();
            check(b.isRemoved() && Ledger.of(w).rest("encore", w.getGameTime()) > Mythical.REST - 100, "a defeated Encore does not rest");
            int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(40), i -> i.getItem().is(Mythical.LAST_WORD.get())).size(); check(hearts == 1, "it dropped " + hearts + " Last Words");

            var p = eternia.dev.Mock.join(w, "understudy", at.getX() + .5, at.getY() + 1, at.getZ() + .5);
            try {
                var hand = net.minecraft.world.InteractionHand.MAIN_HAND; var heart = new net.minecraft.world.item.ItemStack(Mythical.LAST_WORD.get()); p.setItemInHand(hand, heart);
                check(heart.getItem().use(w, p, hand).consumesAction() && heart.getCount() == 1 && !heart.getItem().use(w, p, hand).consumesAction(), "The Last Word's wait");
                p.setHealth(1); var end = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(p, w.damageSources().generic()); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(end);
                check(end.isCanceled() && Math.abs(p.getHealth() - p.getMaxHealth() / 2) < .1, "The Last Word left " + p.getHealth() + " of " + p.getMaxHealth());
                var plume = new net.minecraft.world.item.ItemStack(Mythical.STAGE_PLUME.get(), 2); p.setItemInHand(hand, plume);
                check(plume.getItem().use(w, p, hand).consumesAction() && plume.getCount() == 1 && p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "Stage Plume");
            } finally { eternia.dev.Mock.leave(p); }
            return "Encore died " + 4 + " times, coals out in " + blows + " blows, learned magic, Showstopper " + (int) burned;
        } finally { b.discard(); }
    }
    /** What a blow of 100 to the head takes, in true health. */
    private static double lost(ServerLevel w, MythicalBeast b, net.minecraft.world.damagesource.DamageSource how) {
        b.damageCooldownTime = 0; float before = b.getHealth(); b.hurtPart(w, Anatomy.Zone.HEAD, how, 100); return (before - b.getHealth()) / b.getMaxHealth() * b.trueHealth();
    }

    /** Empties the platform and forgets every beast. */
    private static String again(ServerLevel w, BlockPos at) { clear(w, at); String salamander = moltilda(w, at); clear(w, at); return salamander + "; " + pindrop(w, at); }
    private static String moltilda(ServerLevel w, BlockPos at) {
        art("moltilda", Moltilda.Move.values(), m -> ((Moltilda.Move) m).clip, java.util.List.of("idle", "walk", "dash", "death"),
            java.util.List.of(Anatomy.Zone.HEAD, Anatomy.Zone.NECK, Anatomy.Zone.TAIL, Anatomy.Zone.CRYSTAL, Anatomy.Zone.LEGS), "hot_take", "floor_plan");
        check(exists("textures/entity/mythical/moltilda_set.png"), "no stone skin");
        check(lives(w, Arrival.MOLTILDA, net.minecraft.world.level.biome.Biomes.DESERT) && !lives(w, Arrival.MOLTILDA, net.minecraft.world.level.biome.Biomes.PLAINS), "Moltilda has the wrong home");
        Moltilda b = (Moltilda) Arrival.arrive(Arrival.MOLTILDA, w, Vec3.atBottomCenterOf(at));
        check(b != null && b.trueHealth() == MythicalBeast.HEALTH && b.getAttributeValue(Attributes.ATTACK_DAMAGE) == MythicalBeast.ATTACK, "Moltilda's tier");
        try {
            LivingEntity foe = dummy(w, at.offset(0, 0, 12)); var blade = w.damageSources().mobAttack(foe);
            var fire = w.damageSources().indirectMagic(foe, foe); eternia.power.Hit.of(fire).element(eternia.power.Element.FIRE); var ice = w.damageSources().indirectMagic(foe, foe); eternia.power.Hit.of(ice).element(eternia.power.Element.ICE);
            check(!b.hurtPart(w, Anatomy.Zone.HEAD, blade, 500), "Moltilda could be hurt while arriving");
            b.begin(Moltilda.Move.NONE); double steel = lost(w, b, blade); float heat = b.energy(); double burnt = lost(w, b, fire);
            check(steel > 0 && Math.abs(burnt / steel - Moltilda.FIREPROOF) < .05 && b.energy() > heat, "fire took " + burnt + " against " + steel + ", Heat " + heat + " to " + b.energy());
            // Under the ground: through a wall, and out on the far side under her foe, with every block where it was.
            for (int x = -6; x <= 6; x++) for (int y = 0; y < 5; y++) w.setBlock(at.offset(x, y, 6), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            b.snapTo(at.getX() + .5, at.getY(), at.getZ() - 2.5, 0, 0); b.setTarget(foe); b.angry = 1200; b.begin(Moltilda.Move.SINK); boolean dived = false; double deep = 0; float unhurt = foe.getHealth();
            for (int i = 0; i < 260 && !(dived && b.now() != Moltilda.Move.SWIM && b.now() != Moltilda.Move.BREACH); i++) {
                b.setTarget(foe); b.tick(); if (b.now() == Moltilda.Move.SWIM && !dived) { dived = true; b.setEnergy(50); deep = lost(w, b, blade); check(b.getBbHeight() < 1.5, "she swims " + b.getBbHeight() + " tall"); }
            }
            check(dived && b.getZ() > at.getZ() + 7 && foe.getHealth() < unhurt, "she swam to " + b.position().subtract(Vec3.atBottomCenterOf(at)) + " and her foe kept " + foe.getHealth() + " of " + unhurt);
            check(Math.abs(deep / steel - Moltilda.DEEP) < .05 && !b.noPhysics && !b.isNoGravity() && b.getBbHeight() > 2.5, "under the ground a blow took " + deep + " against " + steel);
            for (int x = -6; x <= 6; x++) for (int y = 0; y < 5; y++) { check(w.getBlockState(at.offset(x, y, 6)).is(Blocks.SMOOTH_STONE), "she broke the wall"); w.setBlock(at.offset(x, y, 6), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); }
            // The floor is lava, except on top of something.
            b.begin(Moltilda.Move.NONE); b.setEnergy(100); b.begin(Moltilda.Move.LAVA); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
            LivingEntity safe = dummy(w, at.offset(9, 1, 0)); w.setBlock(at.offset(9, 0, 0), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS); foe.snapTo(at.getX() + .5, at.getY(), at.getZ() + 12.5, 0, 0); foe.setHealth(1024); foe.damageCooldownTime = 0;
            check(Moltilda.high(w, safe) && !Moltilda.high(w, foe), "who stands on something");
            for (int i = 0; i < Moltilda.POURED + 2; i++) { b.tick(); foe.damageCooldownTime = safe.damageCooldownTime = 0; }
            float burned = 1024 - foe.getHealth(), spared = safe.getMaxHealth() - safe.getHealth(); w.setBlock(at.offset(9, 0, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            check(burned > MythicalBeast.ATTACK && spared == 0 && b.energy() <= 31, "the lava took " + burned + " on the floor and " + spared + " on a block, Heat " + b.energy());
            b.setEnergy(100); b.begin(Moltilda.Move.LAVA); b.setEnergy(52); b.chill(w, 5); check(b.now() == Moltilda.Move.NONE, "cold did not stop the lava: " + b.now());
            // Snowballs until she sets.
            float before = b.getHealth(); int balls = 0; b.setEnergy(40); var ball = new net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball(w, foe, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SNOWBALL));
            while (b.now() != Moltilda.Move.SET && balls++ < 60) { b.hurtPart(w, Anatomy.Zone.HEAD, w.damageSources().thrown(ball, foe), 0); b.tickCount += 4; }
            check(b.now() == Moltilda.Move.SET && balls >= 8 && balls < 40 && before - b.getHealth() > b.getMaxHealth() * .049, balls + " snowballs left her " + b.now());
            double open = lost(w, b, blade); check(open > steel * 2.4, "set solid, a blow took " + open + " against " + steel);
            for (int i = 0; i < 200 && b.now() == Moltilda.Move.SET; i++) { b.setTarget(null); b.tick(); }
            b.begin(Moltilda.Move.NONE); b.setEnergy(5); b.chill(w, 50); check(b.now() == Moltilda.Move.NONE && b.energy() == 0, "she set twice in a row"); double cold = lost(w, b, ice); check(cold > steel * .9, "ice took " + cold);
            var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, w.registryAccess()); b.setHealth(b.getMaxHealth() * .7f); b.setTarget(null); b.tick(); check(b.molted() == 1 && b.now() == Moltilda.Move.MOLT, "no molt at a quarter: " + b.now()); b.addAdditionalSaveData(out);
            var copy = Mythical.MOLTILDA.get().create(w, EntitySpawnReason.COMMAND); copy.readAdditionalSaveData(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, w.registryAccess(), out.buildResult())); check(copy.molted() == 1, "a reload forgot the molt");
            b.begin(Moltilda.Move.NONE); b.damageCooldownTime = 0; b.hurtPart(w, Anatomy.Zone.HEAD, blade, 1_000_000); check(b.isDeadOrDying(), "Moltilda would not die");
            for (int i = 0; i < 140 && !b.isRemoved(); i++) b.tickDeath();
            check(b.isRemoved() && Ledger.of(w).rest("moltilda", w.getGameTime()) > Mythical.REST - 100, "a defeated Moltilda does not rest");
            int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(40), i -> i.getItem().is(Mythical.FLOOR_PLAN.get())).size(); check(hearts == 1, "she dropped " + hearts + " Floor Plans");
            var p = eternia.dev.Mock.join(w, "architect", at.getX() + .5, at.getY(), at.getZ() + 8.5); float drawn;
            try {
                var hand = net.minecraft.world.InteractionHand.MAIN_HAND; var heart = new net.minecraft.world.item.ItemStack(Mythical.FLOOR_PLAN.get()); p.setItemInHand(hand, heart); foe.discard(); foe = dummy(w, at.offset(0, 0, 12));   // the old one may have died of her once, and the dead cannot burn
                check(heart.getItem().use(w, p, hand).consumesAction() && heart.getCount() == 1 && !heart.getItem().use(w, p, hand).consumesAction(), "the Floor Plan's wait");
                FloorPlan.pulse(p, w, 10); drawn = 1024 - foe.getHealth(); check(drawn > 0 && p.getHealth() == p.getMaxHealth(), "the Floor Plan took " + drawn);
            } finally { eternia.dev.Mock.leave(p); }
            return "Moltilda swam through a wall, set after " + balls + " snowballs, lava " + Math.round(burned) + ", Floor Plan " + Math.round(drawn);
        } finally { if (!b.isRemoved()) b.discard(); }
    }

    private static String pindrop(ServerLevel w, BlockPos at) {
        art("pindrop", Pindrop.Move.values(), m -> ((Pindrop.Move) m).clip, java.util.List.of("idle", "walk", "dash", "death"),
            java.util.List.of(Anatomy.Zone.HEAD, Anatomy.Zone.NECK, Anatomy.Zone.TAIL, Anatomy.Zone.CRYSTAL, Anatomy.Zone.LEGS), "inside_voice", "quiet_please");
        check(exists("textures/entity/mythical/rib_cage.png") && Assets.animations("eternia", "mythical/rib_cage").containsKey("snap"), "no rib cage");
        check(lives(w, Arrival.PINDROP, net.minecraft.world.level.biome.Biomes.SWAMP) && lives(w, Arrival.PINDROP, net.minecraft.world.level.biome.Biomes.PALE_GARDEN) && !lives(w, Arrival.PINDROP, net.minecraft.world.level.biome.Biomes.PLAINS), "Pindrop has the wrong home");
        Pindrop b = (Pindrop) Arrival.arrive(Arrival.PINDROP, w, Vec3.atBottomCenterOf(at));
        check(b != null && b.trueHealth() == MythicalBeast.HEALTH && b.getAttributeValue(Attributes.ATTACK_DAMAGE) == MythicalBeast.ATTACK, "Pindrop's tier");
        var p = eternia.dev.Mock.join(w, "librarian", at.getX() + .5, at.getY(), at.getZ() + 12.5); p.setPermanentlyInvulnerable(true);   // in the middle of everything below
        try {
            LivingEntity foe = dummy(w, at.offset(0, 0, 12)); var blade = w.damageSources().mobAttack(foe); var step = net.minecraft.world.level.gameevent.GameEvent.STEP;
            check(!b.hurtPart(w, Anatomy.Zone.HEAD, blade, 500), "Pindrop could be hurt while arriving");
            b.begin(Pindrop.Move.NONE); double steel = lost(w, b, blade), chest = 0; b.damageCooldownTime = 0; float was = b.getHealth(); b.hurtPart(w, Anatomy.Zone.CRYSTAL, blade, 100); chest = (was - b.getHealth()) / b.getMaxHealth() * b.trueHealth();
            check(steel > 0 && chest > steel * 1.03, "the drum took " + chest + " against " + steel);
            // Sneaking and wool are silent, running is not, and a snowball is heard where it lands.
            p.setShiftKeyDown(true); w.gameEvent(p, step, p.position()); check(b.thinks(p) == null, "it heard someone sneak");
            p.setShiftKeyDown(false); w.gameEvent(step, p.position(), net.minecraft.world.level.gameevent.GameEvent.Context.of(p, Blocks.WOOL.white().defaultBlockState())); check(b.thinks(p) == null, "it heard steps on wool");
            Quiet.whisper(p); w.gameEvent(p, step, p.position()); check(b.thinks(p) == null, "it heard an Inside Voice");
            w.gameEvent(p, net.minecraft.world.level.gameevent.GameEvent.BLOCK_PLACE, p.position()); check(p.position().equals(b.thinks(p)), "it did not hear a block being placed");
            // Struck where it was heard, not where it is.
            Vec3 old = foe.position(); b.setEnergy(0); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + 5.5, 0, 0); LivingEntity there = dummy(w, at.offset(0, 0, 12)); foe.snapTo(at.getX() + 13.5, at.getY(), at.getZ() + 5.5, 0, 0);
            b.setLastHurtByMob(foe); b.setTarget(foe); b.hear(w, foe, old, 1); b.begin(Pindrop.Move.KNUCKLE); foe.setHealth(1024);
            for (int i = 0; i < 20; i++) { b.hear(w, foe, old, 1); turn(b); }
            check(foe.getHealth() == 1024 && there.getHealth() < 1024, "the fist left " + foe.getHealth() + " and " + there.getHealth() + " where the noise was"); there.discard();
            // The cage and the pounce, also at the noise.
            foe.snapTo(old.x, old.y, old.z, 0, 0); b.snapTo(at.getX() + .5, at.getY(), at.getZ() - 8.5, 0, 0); foe.damageCooldownTime = 0; b.hear(w, foe, old, 1); b.begin(Pindrop.Move.CAGE);
            for (int i = 0; i < 40 && foe.getHealth() == 1024; i++) turn(b);
            check(foe.getHealth() < 1024 && !w.getEntitiesOfClass(RibCage.class, new AABB(at).inflate(40)).isEmpty(), "no ribs came up"); foe.setHealth(1024); foe.damageCooldownTime = 0;
            b.begin(Pindrop.Move.NONE); b.setEnergy(0); b.snapTo(at.getX() + .5, at.getY(), at.getZ() - 8.5, 0, 0); foe.snapTo(old.x, old.y, old.z, 0, 0); b.hear(w, foe, old, 1); boolean flew = false;
            java.util.function.BooleanSupplier air = () -> b.now() == Pindrop.Move.POUNCE && b.getY() > at.getY() + 4;
            for (int i = 0; i < 400 && !(flew && b.now() != Pindrop.Move.POUNCE); i++) { if (b.now() == Pindrop.Move.NONE) { b.snapTo(at.getX() + .5, at.getY(), at.getZ() - 12.5, 0, 0); foe.snapTo(old.x, old.y, old.z, 0, 0); } if (b.now() != Pindrop.Move.POUNCE) { foe.setHealth(1024); foe.damageCooldownTime = 0; b.setEnergy(0); } b.setTarget(foe); b.setLastHurtByMob(foe); b.hear(w, foe, old, 1); turn(b); flew |= air.getAsBoolean(); }
            check(flew && foe.getHealth() < 1024 && b.position().distanceTo(old) < 3 && !b.noPhysics && !b.isNoGravity(), "it pounced to " + b.position().subtract(old) + ", its foe kept " + foe.getHealth());
            // The Hush: quiet is safe, noise is answered.
            LivingEntity mouse = dummy(w, at.offset(9, 0, 0)); b.begin(Pindrop.Move.NONE); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); foe.snapTo(old.x, old.y, old.z, 0, 0); foe.setHealth(1024); foe.damageCooldownTime = 0; b.begin(Pindrop.Move.HUSH);
            for (int i = 0; i < 20; i++) { b.setTarget(foe); b.setLastHurtByMob(foe); b.hear(w, foe, foe.position(), 2); turn(b); } check(foe.getHealth() == 1024 && b.din() == 0, "no grace at the start of the Hush");
            for (int i = 0; i < 60; i++) { turn(b); if (i == 20) b.hear(w, foe, foe.position(), 2); }
            float shrieked = 1024 - foe.getHealth(); check(b.now() == Pindrop.Move.HUSH && shrieked >= MythicalBeast.ATTACK * .9 && mouse.getHealth() == 1024, "in the Hush the loud one lost " + shrieked + ", the quiet one kept " + mouse.getHealth() + ", " + b.now()); mouse.discard();
            for (int i = 0; i < 120 && b.now() == Pindrop.Move.HUSH; i++) turn(b); check(b.now() != Pindrop.Move.DEAF && b.energy() <= 25, "a quiet Hush ended as " + b.now());
            // Two real bells, rung over and over, do not wear it down alone; three do.
            var change = net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE; int[] bells = {0};
            for (int n = 1; n <= 3; n += 2) {
                b.begin(Pindrop.Move.HUSH); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); for (int i = 0; i < 31; i++) turn(b); was = b.getHealth();
                for (int i = 0; i < n; i++) w.setBlock(at.offset(-9, 0, i * 3), Blocks.BELL.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int r = 0; r < 8 && b.now() == Pindrop.Move.HUSH; r++) { for (int i = 0; i < n; i++) { w.gameEvent(p, change, at.offset(-9, 0, i * 3)); bells[0]++; } for (int i = 0; i < 12 && b.now() == Pindrop.Move.HUSH; i++) turn(b); }
                check(b.now() == (n == 1 ? Pindrop.Move.HUSH : Pindrop.Move.DEAF), n + " bells left it " + b.now() + " with a din of " + b.din());
                if (n == 1) bells[0] = 0; else check(was - b.getHealth() > b.getMaxHealth() * .049, "being deafened was free");
            }
            for (int i = 0; i < 3; i++) w.setBlock(at.offset(-9, 0, i * 3), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            double open = lost(w, b, blade); check(open > steel * 2.4, "deafened, a blow took " + open + " against " + steel);
            for (int i = 0; i < 200 && b.now() == Pindrop.Move.DEAF; i++) turn(b); b.begin(Pindrop.Move.NONE); b.setTarget(foe); b.setEnergy(0); for (int i = 0; i < 12; i++) { b.tickCount += 20; b.hear(w, foe, foe.position(), 12); } check(b.energy() == 0, "its ears do not ring: " + b.energy());
            b.setHealth(b.getMaxHealth() * .7f); turn(b); check(b.outbursts() == 1 && b.now() == Pindrop.Move.WAIL, "no outburst at a quarter: " + b.now());
            var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, w.registryAccess()); b.addAdditionalSaveData(out);
            var copy = Mythical.PINDROP.get().create(w, EntitySpawnReason.COMMAND); copy.readAdditionalSaveData(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, w.registryAccess(), out.buildResult())); check(copy.outbursts() == 1, "a reload forgot the outburst");
            b.begin(Pindrop.Move.NONE); b.damageCooldownTime = 0; b.hurtPart(w, Anatomy.Zone.HEAD, blade, 1_000_000); check(b.isDeadOrDying(), "Pindrop would not die");
            for (int i = 0; i < 140 && !b.isRemoved(); i++) b.tickDeath();
            check(b.isRemoved() && Ledger.of(w).rest("pindrop", w.getGameTime()) > Mythical.REST - 100, "a defeated Pindrop does not rest");
            int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(40), i -> i.getItem().is(Mythical.QUIET_PLEASE.get())).size(); check(hearts == 1, "it dropped " + hearts + " hearts");
            // Its two items.
            p.setPermanentlyInvulnerable(false); p.setHealth(p.getMaxHealth());   // nothing hunts what it cannot hurt
            var hand = net.minecraft.world.InteractionHand.MAIN_HAND; var raider = EntityTypes.VINDICATOR.create(w, EntitySpawnReason.COMMAND); raider.snapTo(p.getX() + 3, p.getY(), p.getZ(), 0, 0); w.addFreshEntity(raider);
            var whistle = new net.minecraft.world.item.ItemStack(Mythical.INSIDE_VOICE.get(), 2); p.setItemInHand(hand, whistle); check(whistle.getItem().use(w, p, hand).consumesAction() && whistle.getCount() == 1, "Inside Voice");
            raider.setTarget(p); check(raider.getTarget() == null, "a vindicator noticed an Inside Voice"); raider.setLastHurtByMob(p); raider.setTarget(p); check(raider.getTarget() == p, "a vindicator forgave being hit");
            var heart = new net.minecraft.world.item.ItemStack(Mythical.QUIET_PLEASE.get()); p.setItemInHand(hand, heart); check(heart.getItem().use(w, p, hand).consumesAction() && heart.getCount() == 1 && !heart.getItem().use(w, p, hand).consumesAction(), "the wait of Quiet, Please");
            float hp = raider.getHealth(); foe.damageCooldownTime = 0; foe.hurtServer(w, w.damageSources().mobAttack(raider), 3); check(raider.getHealth() < hp, "Quiet, Please let a vindicator fight");
            return "Pindrop heard no sneaking, struck the noise, shriek " + Math.round(shrieked) + ", deaf after " + bells[0] + " rings of three bells, both items OK";
        } finally { eternia.dev.Mock.leave(p); if (!b.isRemoved()) b.discard(); }
    }

    /** A tick by hand: the world counts them, not the creature. */
    private static void turn(MythicalBeast b) { b.tickCount++; b.tick(); }

    private static void clear(ServerLevel w, BlockPos at) {
        for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(90, 60, 90), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard();
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) for (int y = 0; y < 6; y++) w.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (Arrival.Kind who : Arrival.ALL) Ledger.of(w).wake(who.beast());
    }

    private static String ohmen(ServerLevel w, BlockPos at) {
        var clips = Assets.animations("eternia", "mythical/ohmen");
        for (Ohmen.Move m : Ohmen.Move.values()) check(m.clip == null || clips.containsKey(m.clip), "no clip " + m.clip);
        for (String c : new String[]{"idle", "walk", "rush", "death"}) check(clips.containsKey(c), "no clip " + c);
        for (String t : new String[]{".png", "_glow_0.png", "_glow_1.png", "_glow_2.png", "_glow_3.png"}) check(exists("textures/entity/mythical/ohmen" + t), "no texture ohmen" + t);
        for (var z : new Anatomy.Zone[]{Anatomy.Zone.HEAD, Anatomy.Zone.NECK, Anatomy.Zone.TAIL, Anatomy.Zone.CRYSTAL}) check(Anatomy.centre("eternia", "mythical/ohmen", z) != null, "Ohmen cannot be hit in the " + z);
        for (String i : new String[]{"loose_wire", "main_breaker"}) check(exists("items/" + i + ".json") && exists("textures/item/mythical/" + i + ".png"), "no item art for " + i);

        // It comes to plains and not to deserts.
        var biomes = w.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        check(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).is(Arrival.OHMEN.home()) && !biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.DESERT).is(Arrival.OHMEN.home()), "Ohmen has the wrong home");
        check(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.JAGGED_PEAKS).is(Arrival.AURELITH.home()), "Aurelith has the wrong home");
        Ohmen o = (Ohmen) Arrival.arrive(Arrival.OHMEN, w, Vec3.atBottomCenterOf(at)); check(o != null && Ledger.of(w).where("ohmen") != null && Ledger.of(w).where("aurelith") == null, "the ledger mixed up its beasts");
        try { return fight(w, at, o); }
        finally { o.discard(); }   // it may have run into a chunk where clear() cannot see it
    }
    private static String fight(ServerLevel w, BlockPos at, Ohmen o) {
        // A charge makes Current and tramples what stands on its line.
        LivingEntity mark = dummy(w, at.offset(0, 0, 4)); var blow = w.damageSources().mobAttack(mark);
        o.begin(Ohmen.Move.NONE); o.snapTo(at.getX() + .5, at.getY(), at.getZ() - 25.5, 0, 0); o.setTarget(mark); o.setEnergy(0); o.setYBodyRot(0); o.setYHeadRot(0);
        o.begin(Ohmen.Move.PAW);
        for (int i = 0; i < 60 && o.now() != Ohmen.Move.SKID; i++) { o.setTarget(mark); o.setOnGround(true); o.tick(); }
        float gained = o.energy(), hurt = mark.getMaxHealth() - mark.getHealth();
        check(o.getZ() > at.getZ() && gained > 8, "a charge covered " + (o.getZ() - at.getZ() + 25) + " blocks for " + gained + " Current");
        check(hurt > MythicalBeast.ATTACK, "the charge took only " + hurt);

        // The same charge past a lightning rod: Grounded.
        mark.setHealth(1024); mark.snapTo(at.getX() + .5, at.getY(), at.getZ() + 20.5, 0, 0);
        w.setBlockAndUpdate(at.offset(3, 0, 0), Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
        o.snapTo(at.getX() + .5, at.getY(), at.getZ() - 25.5, 0, 0); o.setYBodyRot(0); o.setYHeadRot(0); o.setEnergy(60); o.begin(Ohmen.Move.PAW);
        float before = o.getHealth();
        for (int i = 0; i < 70 && o.now() != Ohmen.Move.GROUNDED; i++) { o.setTarget(mark); o.setOnGround(true); o.tick(); }
        check(o.now() == Ohmen.Move.GROUNDED && o.energy() == 0, "a rod beside the charge did nothing: " + o.now() + " at " + o.position() + " with " + o.energy());
        check(before - o.getHealth() > o.getMaxHealth() * .049, "being grounded was free");
        o.damageCooldownTime = 0; before = o.getHealth(); o.hurtPart(w, Anatomy.Zone.TAIL, blow, 1000);
        double lost = (before - o.getHealth()) / o.getMaxHealth() * o.trueHealth(); check(lost > 2000 && lost < 5400, "a blow while grounded took " + lost);
        w.setBlockAndUpdate(at.offset(3, 0, 0), Blocks.AIR.defaultBlockState());

        // Blackout: untouchable as a bolt, hits hard, and leaves it with nothing.
        o.begin(Ohmen.Move.BLACKOUT); o.setEnergy(100); mark.setHealth(1024); boolean bolt = false;
        for (int i = 0; i < 260 && o.now() != Ohmen.Move.DAZED; i++) {
            o.setTarget(mark); o.tick();
            if (o.now() == Ohmen.Move.BOLT && !bolt) { bolt = true; o.damageCooldownTime = 0; check(!o.hurtPart(w, Anatomy.Zone.HEAD, blow, 500), "it could be hurt as a bolt"); }
        }
        check(bolt && o.now() == Ohmen.Move.DAZED && o.energy() == 0, "Blackout ended as " + o.now() + " with " + o.energy());
        float dark = mark.getMaxHealth() - mark.getHealth(); check(dark > MythicalBeast.ATTACK, "Blackout took only " + dark);

        o.setHealth(1); o.damageCooldownTime = 0; o.hurtPart(w, Anatomy.Zone.HEAD, blow, 100000); check(o.isDeadOrDying(), "Ohmen would not die");
        for (int i = 0; i < 160 && !o.isRemoved(); i++) o.tickDeath();
        check(o.isRemoved() && Ledger.of(w).rest("ohmen", w.getGameTime()) > Mythical.REST - 100, "a defeated Ohmen does not rest");
        int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(40), i -> i.getItem().is(Mythical.MAIN_BREAKER.get())).size(); check(hearts == 1, "it dropped " + hearts + " Main Breakers");
        return "Ohmen made " + (int) gained + " Current in one charge, was grounded by a rod, Blackout " + (int) dark;
    }

    private static String run(ServerLevel w, BlockPos at) {
        // Art: every clip a move names, every glow, and something to hit in every zone.
        var clips = Assets.animations("eternia", "mythical/aurelith");
        for (Aurelith.Move m : Aurelith.Move.values()) check(m.clip == null || clips.containsKey(m.clip), "no clip " + m.clip);
        for (String c : new String[]{"idle", "walk", "charge", "fly", "hover", "death"}) check(clips.containsKey(c), "no clip " + c);
        for (String b : new String[]{"aurelith", "gold_deposit"}) for (String t : new String[]{".png", "_glow_0.png", "_glow_1.png", "_glow_2.png", "_glow_3.png"}) check(exists("textures/entity/mythical/" + b + t), "no texture " + b + t);
        for (var z : Anatomy.Zone.values()) check(z == Anatomy.Zone.NONE || Anatomy.centre("eternia", "mythical/aurelith", z) != null, "cannot be hit in the " + z);
        for (String i : new String[]{"down_payment", "spare_change", "trust_fund"}) check(exists("items/" + i + ".json") && exists("textures/item/mythical/" + i + ".png"), "no item art for " + i);

        // Coming by itself: only to natural open ground, and never two at once.
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) w.setBlock(at.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        check(Arrival.fits(w, at), "open grass was refused");
        w.setBlockAndUpdate(at.offset(6, 0, 6), Blocks.OAK_PLANKS.defaultBlockState()); check(!Arrival.fits(w, at), "it would land on a house"); w.setBlockAndUpdate(at.offset(6, 0, 6), Blocks.AIR.defaultBlockState());
        for (int y = 0; y < 5; y++) w.setBlockAndUpdate(at.offset(0, y, 6), Blocks.STONE.defaultBlockState()); check(!Arrival.fits(w, at), "it would land on a cliff");
        for (int y = 0; y < 5; y++) w.setBlockAndUpdate(at.offset(0, y, 6), Blocks.AIR.defaultBlockState());
        Ledger.of(w).wake("aurelith"); check(Arrival.free(w, Arrival.AURELITH), "nothing is awake, yet it may not come");
        Aurelith a = (Aurelith) Arrival.arrive(Arrival.AURELITH, w, Vec3.atBottomCenterOf(at));
        check(a != null && !Arrival.free(w, Arrival.AURELITH), "a second Aurelith could come");
        // One that nobody has seen for days is given up.
        Ledger.of(w).awake("aurelith", a.getUUID(), at, w.getGameTime() - Arrival.LOST - 1); check(Arrival.free(w, Arrival.AURELITH) && !Ledger.of(w).holds("aurelith", a.getUUID()), "a lost Aurelith blocks the next one");
        Ledger.of(w).awake("aurelith", a.getUUID(), at, w.getGameTime());
        for (int i = 0; i < a.getParts().length; i++) check(a.getParts()[i].getId() == a.getId() + i + 1, "hit box ids are out of step");

        // Arriving: untouchable. Then two bystanders, one behind a wall.
        LivingEntity open = dummy(w, at.offset(0, 0, 18)), hidden = dummy(w, at.offset(18, 0, 0));
        for (int y = 0; y < 5; y++) for (int z = -5; z <= 5; z++) w.setBlock(at.offset(15, y, z), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
        var blow = w.damageSources().mobAttack(open);
        check(!a.hurtPart(w, Anatomy.Zone.HEAD, blow, 500) && a.getHealth() == a.getMaxHealth(), "it could be hurt while arriving");
        a.begin(Aurelith.Move.NONE);
        a.hurtPart(w, Anatomy.Zone.HEAD, blow, 1000);
        double lost = (a.getMaxHealth() - a.getHealth()) / a.getMaxHealth() * a.trueHealth();
        check(lost > 1200 && lost < 1800, "a 1,000 damage head shot took " + lost);

        // The account: Deposits pay in when withdrawn.
        Deposit d = Mythical.DEPOSIT.get().create(w, EntitySpawnReason.MOB_SUMMONED); d.snapTo(at.getX() + 6, at.getY(), at.getZ() - 9, 0, 0); w.addFreshEntity(d);
        a.setEnergy(50); a.withdraw(w);
        check(Math.abs(a.energy() - 58) < .01 && d.isRemoved(), "a withdrawal left " + a.energy());
        d = Mythical.DEPOSIT.get().create(w, EntitySpawnReason.MOB_SUMMONED); d.snapTo(at.getX() + 6, at.getY(), at.getZ() - 9, 0, 0); w.addFreshEntity(d);
        for (int i = 0; i < Deposit.BLOWS; i++) { check(!d.isRemoved(), "a Deposit broke too early"); d.hurtServer(w, blow, 1); }
        check(d.isRemoved(), "a Deposit survived " + Deposit.BLOWS + " blows");

        // Overdraft: hurts whoever stands in the open far more than whoever took cover, and empties it.
        a.setEnergy(100); a.begin(Aurelith.Move.OVERDRAFT); a.snapTo(at.getX() + .5, at.getY() + 1, at.getZ() + .5, 0, 0);
        for (int i = 0; i <= Aurelith.FUSE && a.energy() > 0; i++) a.customServerAiStep(w);
        float bare = open.getMaxHealth() - open.getHealth(), covered = hidden.getMaxHealth() - hidden.getHealth();
        check(a.energy() == 0, "Overdraft did not spend the energy");
        check(bare > 2 * MythicalBeast.ATTACK && covered < bare * .4, "Overdraft took " + bare + " in the open and " + covered + " behind cover");

        // Bankrupt: enough blows to the crystal stop it, cost it a twentieth of its life and triple what it takes.
        a.begin(Aurelith.Move.NONE); a.setEnergy(90);
        float before = a.getHealth(); int blows = 0;
        while (a.now() != Aurelith.Move.BANKRUPT && blows++ < 100) { a.damageCooldownTime = 0; a.hurtPart(w, Anatomy.Zone.CRYSTAL, blow, 60); }
        check(blows >= 12 && blows <= 24 && a.energy() == 0, "bankrupt after " + blows + " blows with " + a.energy() + " energy");
        check(before - a.getHealth() > a.getMaxHealth() * .049, "going bankrupt was free");
        a.damageCooldownTime = 0; before = a.getHealth(); a.hurtPart(w, Anatomy.Zone.HEAD, blow, 1000);
        lost = (before - a.getHealth()) / a.getMaxHealth() * a.trueHealth();
        check(lost > 3600 && lost < 5400, "a head shot while bankrupt took " + lost);

        // Saved and defeated: it rests, and only then can it come again.
        a.setHealth(1); a.damageCooldownTime = 0; a.hurtPart(w, Anatomy.Zone.HEAD, blow, 100000);
        check(a.isDeadOrDying(), "it would not die");
        for (int i = 0; i < 140 && !a.isRemoved(); i++) a.tickDeath();
        check(a.isRemoved() && Ledger.of(w).where("aurelith") == null && Ledger.of(w).rest("aurelith", w.getGameTime()) > Mythical.REST - 100, "a defeated Aurelith does not rest");
        check(!Arrival.free(w, Arrival.AURELITH), "a resting Aurelith could come");
        int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(12), i -> i.getItem().is(Mythical.TRUST_FUND.get())).size();
        check(hearts == 1, "it dropped " + hearts + " Trust Funds");
        return "mythical beasts OK: Overdraft " + (int) bare + " in the open and " + (int) covered + " behind cover, bankrupt after " + blows + " blows";
    }

    /** For other launch tests: a beast that only stands there, side on, so that a blow at its middle lands on the torso. */
    public static MythicalBeast still(ServerLevel w, Vec3 at, String beast) {
        MythicalBeast b = (beast.equals("ohmen") ? Mythical.OHMEN : Mythical.AURELITH).get().create(w, EntitySpawnReason.COMMAND);
        b.setNoAi(true); b.setNoGravity(true); b.snapTo(at.x, at.y, at.z, 90, 0); b.setYBodyRot(90); b.setYHeadRot(90); w.addFreshEntity(b);
        return b;
    }
    public static void calm(MythicalBeast b) { b.begin(0); if (b instanceof Aurelith a) a.cracks = 0; }
    /** Health this player loses to a plain blow, an ordinary energy blow, and the one that announces itself (Overdraft or a Blackout landing). */
    public static double[] harm(MythicalBeast b, net.minecraft.world.entity.player.Player p) {
        var spare = new net.minecraft.world.entity.ai.attributes.AttributeModifier(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "test_spare"), 1000, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
        var max = p.getAttribute(Attributes.MAX_HEALTH); max.addTransientModifier(spare);
        double[] lost = new double[3]; ServerLevel w = (ServerLevel) p.level();
        for (int i = 0; i < 3; i++) {
            p.setHealth(p.getMaxHealth()); p.setAbsorptionAmount(0); p.damageCooldownTime = 0;
            if (i == 0) p.hurtServer(w, w.damageSources().mobAttack(b), (float) b.getAttributeValue(Attributes.ATTACK_DAMAGE));
            else b.burn(w, p, i == 1 ? 1 : b instanceof Aurelith ? 4 : 3);
            lost[i] = p.getMaxHealth() - p.getHealth();
        }
        max.removeModifier(spare); p.clearFire(); p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        return lost;
    }

    private static LivingEntity dummy(ServerLevel w, BlockPos at) {
        var m = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024); m.setHealth(1024); m.setNoAi(true); m.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); w.addFreshEntity(m); return m;
    }
}
