package eternia.progress;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Original authored glyphs; rows match FourthLaws and columns are ability, then five skills. */
final class FourthLawIcons {
    private static final Identifier ATLAS=Identifier.fromNamespaceAndPath("eternia","textures/gui/fourth_law_atlas.png");
    private static final String[] ROWS={"path_reveal_transcendent","path_hide_mythic","path_hide_transcendent","path_resonate_mythic","path_resonate_transcendent","path_weaken_mythic","path_weaken_transcendent","path_guide_transcendent","path_release_mythic","path_release_transcendent","path_seal_mythic","path_seal_transcendent","path_sense_mythic","path_sense_transcendent","path_echo_transcendent","path_heat_mythic","path_cool_mythic","path_shape_mythic","path_shape_transcendent","path_shrink_mythic"};
    static boolean draw(GuiGraphicsExtractor g,String id,int x,int y,int size){
        for(int r=0;r<ROWS.length;r++){
            String base=ROWS[r];int col=id.equals(base)?0:id.startsWith(base+"_")&&id.length()==base.length()+2?id.charAt(id.length()-1)-'0':-1;
            if(col>=0&&col<=5){AbilityIcons.plate(g,ATLAS,x,y,size,col,r,6,20);return true;}
        }return false;
    }
}
