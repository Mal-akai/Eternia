package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import java.util.LinkedHashMap;

/** Tests run on an actual launched server, using a temporary pad and a detached moisture ledger. */
public final class NatureTest {
    private NatureTest(){}
    private static void check(boolean v,String message){if(!v)throw new IllegalStateException("Nature: "+message);}
    public static String test(ServerLevel l){
        System.out.println("Eternia smoke: "+SpiritGarden.test());
        check(Flora.Kind.FROSTBELL.thrives(-.5f,.5f)&&!Flora.Kind.FROSTBELL.thrives(1f,.5f),"cold habitat");
        check(Flora.Kind.EMBERBLOOM.thrives(1.4f,.2f)&&!Flora.Kind.EMBERBLOOM.thrives(1.4f,.9f),"dry habitat");
        check(Flora.Kind.RAINREED.thrives(.65f,.8f)&&!Flora.Kind.RAINREED.thrives(.65f,.15f),"wet habitat");
        float wet=SoilMoisture.approach(.3f,.9f,6),dry=SoilMoisture.approach(.8f,.08f,6);
        check(wet>.3f&&wet<.9f&&dry<.8f&&dry>.08f,"gradual soil memory");
        check(SoilMoisture.approach(.3f,.9f,10000)==wet,"bounded catch-up");
        check(SoilMoisture.key(new BlockPos(-1,55,-1))==SoilMoisture.key(new BlockPos(-32,200,-32)),"negative cell coordinates");
        var ledger=new LinkedHashMap<Long,SoilMoisture.Cell>();
        ledger.put(-23L,new SoilMoisture.Cell(wet,101L));ledger.put(19L,new SoilMoisture.Cell(dry,702L));
        var restored=new LinkedHashMap<Long,SoilMoisture.Cell>();SoilMoisture.load(SoilMoisture.save(ledger),restored);
        check(ledger.equals(restored),"soil saved state");
        for(String id:java.util.List.of("sunpetal_remedy","frostbell_tonic","rainreed_draught"))check(l.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath("eternia","flora/"+id))).isPresent(),"remedy recipe "+id);
        BlockPos pos=new BlockPos(8,l.getMaxY()-12,8);l.getChunk(0,0);
        var ground=l.getBlockState(pos.below());var old=l.getBlockState(pos);var side=l.getBlockState(pos.east());
        var herbalist=eternia.dev.Mock.join(l,"herbalist",pos.getX()+.5,pos.getY(),pos.getZ()-2.5);
        try{
            l.setBlockAndUpdate(pos.below(),Blocks.GRASS_BLOCK.defaultBlockState());
            l.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState());
            SpiritGarden.testBlock(l,pos);
            check(l.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK),"temporary soil pad: "+l.getBlockState(pos.below())+" at "+pos.below());
            for(var k:Flora.Kind.values()){
                var mature=Flora.state(k,2);var seed=Flora.state(k,0);
                check(seed.canSurvive(l,pos)&&mature.canSurvive(l,pos),"soil support "+k.id);
                check(net.minecraft.world.level.block.Block.getDrops(seed,l,pos,null,null,net.minecraft.world.item.ItemStack.EMPTY).isEmpty(),"immature blocks drop nothing "+k.id);
                check(!net.minecraft.world.level.block.Block.getDrops(mature,l,pos,null,null,net.minecraft.world.item.ItemStack.EMPTY).isEmpty(),"mature blocks drop herb "+k.id);
                check(eternia.forage.Foraging.plantFor(mature)!=null&&eternia.forage.Foraging.plantFor(seed)==null,"mature-only foraging "+k.id);
                check(l.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath("eternia","flora/"+k.id+"_dye"))).isPresent(),"recipe "+k.id);
                l.setBlockAndUpdate(pos,mature);check(l.getBlockState(pos).equals(mature),"placement "+k.id);
                eternia.forage.Foraging.testNative(herbalist,pos);
            }
            // Consume each product through the actual Item finish-use path.
            var journal=eternia.artisans.PlayerPoints.journal(herbalist);
            journal.putBoolean("sealed",false);journal.putBoolean("monarch",true);
            journal.putInt("tao",1000);journal.putInt("taoBonus",0);journal.putInt("taoLeft",100);
            journal.putInt("manaBalance",0);journal.putInt("stamina",0);
            for(var prep:Flora.Preparation.values()){
                check(l.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath("eternia","flora/"+prep.id))).isPresent(),"preparation recipe "+prep.id);
                var stack=Flora.prepared(prep);
                if(prep==Flora.Preparation.BITTERLEAF_SALVE)herbalist.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,100,0));
                if(prep==Flora.Preparation.SILVERFERN_SALVE)herbalist.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER,100,0));
                var container=prep.drink?net.minecraft.world.item.Items.GLASS_BOTTLE:prep==Flora.Preparation.MISTCAP_STEW?net.minecraft.world.item.Items.BOWL:null;
                int prior=container==null?0:herbalist.getInventory().countItem(container);
                // The stack-level finish path applies USE_REMAINDER; calling the raw Item hook bypasses it.
                var result=stack.finishUsingItem(l,herbalist);
                int returned=container==null?0:herbalist.getInventory().countItem(container)-prior+(result.is(container)?result.getCount():0);
                check(container==null?result.isEmpty():returned==1&&!result.is(Flora.prepared(prep).getItem()),"consumed "+prep.id+": result "+result+", returned containers "+returned);

                var effect=prep.effect();
                if(effect!=null){check(herbalist.hasEffect(effect.getEffect()),"effect "+prep.id);herbalist.removeEffect(effect.getEffect());}
                if(prep==Flora.Preparation.BITTERLEAF_SALVE)check(!herbalist.hasEffect(net.minecraft.world.effect.MobEffects.POISON),"cleansed poison");
                if(prep==Flora.Preparation.SILVERFERN_SALVE)check(!herbalist.hasEffect(net.minecraft.world.effect.MobEffects.WITHER),"cleansed wither");
                if(prep==Flora.Preparation.SILTBULB_ROAST)check(eternia.artisans.PlayerPoints.stamina(herbalist)>0,"stamina restored");
                if(prep==Flora.Preparation.AZUREBLOOM_ESSENCE)check(eternia.artisans.PlayerPoints.mana(herbalist)>0,"mana restored");
                if(prep==Flora.Preparation.SOULCLOVER_ELIXIR)check(journal.getIntOr("taoLeft",0)==105&&eternia.artisans.PlayerPoints.taoBase(herbalist)==1000,"Tao restored, never grown");
            }
            l.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(pos.east(),Blocks.OAK_PLANKS.defaultBlockState());
            check(!Flora.fits(l,pos,Flora.Kind.SUNPETAL),"structure protection");
            check(NatureControl.danger(NatureControl.Action.VOLCANO)&&!NatureControl.danger(NatureControl.Action.SHAKE),"confirmation");
            check(NatureControl.danger(NatureControl.Action.GEN_RAISE)&&NatureControl.danger(NatureControl.Action.GEN_BIOME_FOREST),"Genesis confirmation");
            check(GenesisBrush.inside(0,16,16)&&!GenesisBrush.inside(16,16,16)&&GenesisBrush.rise(10,0,0,16)==10&&GenesisBrush.rise(10,16,0,16)==0,"Genesis radius and falloff");
            l.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState());
            var job=new GenesisBrush.Job(java.util.UUID.randomUUID(),pos,GenesisBrush.Brush.MARSH,16,3);
            check(GenesisBrush.column(l,job,0,0)&&l.getBlockState(pos.below()).is(Blocks.MUD),"Genesis marsh brush");
            check(!job.changes.isEmpty()&&job.changes.getFirst().before().is(Blocks.GRASS_BLOCK),"Genesis records original state");
            var quart=pos.atY(Math.floorDiv(pos.getY(),4)*4);
            String biome=GenesisBrush.biomeAt(l,quart);
            String other=biome.equals("minecraft:desert")?"minecraft:plains":"minecraft:desert";
            try{check(GenesisBrush.paint(l,quart,other),"Genesis biome palette write");}
            finally{if(!biome.isEmpty())check(GenesisBrush.paint(l,quart,biome),"Genesis biome palette restore");}
        }finally{
            eternia.dev.Mock.leave(herbalist);
            l.setBlockAndUpdate(pos,old);l.setBlockAndUpdate(pos.east(),side);l.setBlockAndUpdate(pos.below(),ground);
        }
        return "nature OK: 16 plants harvested, 13 preparations consumed, no repeat payout, soil persistence, climate habitats, structure guard and Genesis brush/biome";
    }
}
