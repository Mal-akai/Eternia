package eternia.artisans;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Real recipe lookup, assembly, gem quality, alternative flora and enchanted output on a started server. */
public final class ConnectionsTest {
    private ConnectionsTest(){}
    public static String test(ServerLevel w){
        var bad=new ArrayList<String>();int made=0,alternatives=0,inkUses=0;
        var at=w.getRespawnData().pos();
        var p=eternia.dev.Mock.join(w,"connections",at.getX()+.5,at.getY()+2,at.getZ()+.5);
        try {
            var d=Meditation.journal(p);d.putBoolean("monarch",true);d.putString(eternia.race.Birth.AS,"human");d.putInt("allocation",0);d.putInt("workers",200);
            var manager=w.getServer().getRecipeManager();
            for(var holder:manager.getRecipes()){
                var id=holder.id().identifier();
                if(!id.getNamespace().equals("eternia")||!id.getPath().startsWith("connections/")||!(holder.value() instanceof CraftingRecipe recipe))continue;
                var ingredients=recipe.placementInfo().ingredients();var grid=new ArrayList<ItemStack>();
                var variants=new ArrayList<List<ItemStack>>();
                for(var ingredient:ingredients){
                    var options=new ArrayList<ItemStack>();
                    ingredient.items().forEach(item->{
                        if(item.value()==Artisans.GEM.get()){
                            for(int i=0;i<7;i++){var g=Workshop.sample(i,false);if(ingredient.test(g))options.add(g);}
                        } else {
                            var s=new ItemStack(item);if(ingredient.test(s))options.add(s);
                        }
                    });
                    if(options.isEmpty())throw new IllegalStateException("no matching ingredient "+id);
                    variants.add(options);
                }
                for(int i:recipe.placementInfo().slotsToIngredientIndex())grid.add(i<0?ItemStack.EMPTY:variants.get(i).getFirst().copy());
                while(grid.size()<9)grid.add(ItemStack.EMPTY);
                var result=craft(w,holder.id(),grid);
                if(result.isEmpty()){bad.add("craft "+id);continue;}
                made++;
                for(int slot=0;slot<recipe.placementInfo().slotsToIngredientIndex().size();slot++){
                    int index=recipe.placementInfo().slotsToIngredientIndex().get(slot);if(index<0)continue;
                    var options=variants.get(index);
                    for(int v=1;v<options.size();v++){
                        var other=new ArrayList<>(grid);other.set(slot,options.get(v).copy());
                        if(!ItemStack.isSameItemSameComponents(result,craft(w,holder.id(),other)))bad.add("alternative "+id);
                        else alternatives++;
                    }
                    if(grid.get(slot).is(Artisans.GEM.get())){
                        var wrong=new ArrayList<>(grid);wrong.set(slot,new ItemStack(Artisans.GEM.get()));
                        if(!craft(w,holder.id(),wrong).isEmpty())bad.add("uncut/blank gem accepted "+id);
                    }
                }
                if(id.getPath().startsWith("connections/ink_")){
                    var tier=Ink.tier(result);int expected=id.getPath().contains("epic")?3:id.getPath().contains("rare")?2:id.getPath().contains("uncommon")?1:0;
                    if(tier!=expected||result.getCount()!=(tier==0?1:2))bad.add("wrong ink "+id);
                    PlayerPoints.fill(p);
                    var enchanted=Enchanting.write(p,new ItemStack(Items.DIAMOND_SWORD),result.copy(),"minecraft:sharpness",Glyph.pack(Glyph.guide(0)));
                    if(enchanted==null||EnchantmentHelper.getEnchantmentsForCrafting(enchanted).getLevel(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS))!=tier+1)bad.add("ink did not enchant "+id);
                    else inkUses++;
                }else{
                    String expected=id.getPath().substring("connections/".length());
                    String skill=result.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getStringOr("skill","");
                    if(!skill.equals(expected)||!BuiltInRegistries.ITEM.getKey(result.getItem()).toString().equals("eternia:skill_book"))bad.add("scroll ID "+id);
                }
            }
        } catch(Exception e){bad.add(e.toString());eternia.dev.Smoke.LOG.error("material connections",e);}
        finally{eternia.dev.Mock.leave(p);}
        if(made!=15||inkUses!=5||alternatives<15)bad.add("counts "+made+"/"+inkUses+"/"+alternatives);
        return bad.isEmpty()?"material connections OK: "+made+" recipes, "+alternatives+" alternative materials, "+inkUses+" crafted inks used to enchant":"material connections FAILED "+bad;
    }
    private static ItemStack craft(ServerLevel w,ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> id,List<ItemStack> grid){
        var input=CraftingInput.of(3,3,grid);
        var found=w.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,w);
        return found.isPresent()&&found.get().id().equals(id)?found.get().value().assemble(input):ItemStack.EMPTY;
    }
}
