package eternia.progress;
import eternia.port.PortGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Eight original evolved Lordship glyphs. Independent atlas, no change to previous tile numbering. */
final class LordshipIcons {
    private static final Identifier ATLAS=Identifier.fromNamespaceAndPath("eternia","textures/gui/lordship_atlas.png");
    static boolean draw(GuiGraphicsExtractor g,String id,int x,int y,int size) {
        int tile=switch(id){
            case "power_house_rules_form1_1" -> 0;
            case "power_house_rules_form1_2" -> 1;
            case "power_not_today_form1_1" -> 2;
            case "power_not_today_form1_2" -> 3;
            case "power_local_forecast_form1_1" -> 4;
            case "power_local_forecast_form1_2" -> 5;
            case "power_what_are_the_odds_form1_1" -> 6;
            case "power_what_are_the_odds_form1_2" -> 7;
            default -> -1;
        };
        if(tile<0)return false;
        PortGui.blit(g,ATLAS,x,y,size,size,16*tile,0,16,16,128,16);
        return true;
    }
}
