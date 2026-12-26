package eternia.dragonkind;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class WingPresentation {
    static int color(String id){return switch(id){case "inferno"->0xe67549;case "glacial"->0x79cce8;case "earth"->0xad935f;case "tempest"->0x95cfc0;case "light"->0xdfbe65;case "withered"->0xa18acb;case "water"->0x4eb8cb;case "lightning"->0xe5ca43;case "thunder"->0x849cce;case "acid"->0xa0c75a;case "psychic"->0xcd80d5;case "poison"->0x7ca858;default->0xb6aca4;};}
    static MutableComponent tint(MutableComponent c,String id){return c.withStyle(s->s.withColor(color(id)));}
    static MutableComponent muted(MutableComponent c){return c.withStyle(s->s.withColor(0xa9a5a1));}
    static BossEvent.BossBarColor bar(String id){return switch(id){case "inferno"->BossEvent.BossBarColor.RED;case "glacial","water","thunder"->BossEvent.BossBarColor.BLUE;case "earth","acid","poison"->BossEvent.BossBarColor.GREEN;case "light","lightning"->BossEvent.BossBarColor.YELLOW;case "withered"->BossEvent.BossBarColor.PURPLE;case "psychic"->BossEvent.BossBarColor.PINK;default->BossEvent.BossBarColor.WHITE;};}
    static final class Part extends Item {
        private final String affinity;
        /** Hearts can be eaten, hungry or not: see eternia.race.DragonBlood. */
        static Part of(Item.Properties p,String affinity,String part){
            return new Part(part.equals("heart")?p.food(new net.minecraft.world.food.FoodProperties(6,9.6f,true)):p,affinity);
        }
        Part(Item.Properties p,String affinity){super(p);this.affinity=affinity;}
        @Override public Component getName(ItemStack stack){return tint(Component.translatable(getDescriptionId()),affinity);}
    }
}
