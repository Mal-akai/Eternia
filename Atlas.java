package eternia.artisans;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.geom.*;
import javax.imageio.ImageIO;
import java.io.File;

public class Atlas {
    static final Color bg=new Color(0x0b1620),ice=new Color(0x88e4d6),gold=new Color(0xffc577),white=new Color(0xf5f2e8),blue=new Color(0x75bbff),muted=new Color(0x9eb4c6);
    static final BufferedImage img=new BufferedImage(1500,1090,BufferedImage.TYPE_INT_RGB);
    static final Graphics2D g=img.createGraphics();
    static void text(String s,int x,int y,int size,Color c,boolean center){
        g.setFont(new Font("SansSerif",Font.PLAIN,size));g.setColor(c);
        g.drawString(s,x-(center?g.getFontMetrics().stringWidth(s)/2:0),y);
    }
    public static void main(String[] args)throws Exception{
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(bg);g.fillRect(0,0,1500,1090);
        text("E T E R N I A     /     R U N E   W R I T I N G                                        V 0 . 4",55,54,18,gold,false);
        g.setFont(new Font("Serif",Font.PLAIN,52));g.setColor(white);g.drawString("The eighteen marks",52,123);
        text("Start at the gold ring. Follow the arrow in one stroke to the blue square.",55,170,22,muted,false);
        text("/eternia practice",1210,120,22,ice,false);
        String[] names={"Edge","Excavation","Ward","Draw","Endurance","Prosperity","Preservation","Feather","Flame","Plunder","Hoarfrost","Ember","Deep Breath","Stone Skin","Tailwind","Far Sight","Rime","Resonance"};
        for(int i=0;i<18;i++){
            int id=i<10?i:i==10?17:i-1;
            int x=165+i%6*234,y=317+i/6*282;
            var pts=Glyph.guide(id);
            var tint=i<11?ice:new Color(Formula.values()[i-11].color);
            g.setColor(new Color(0x122433));g.fillRoundRect(x-108,y-109,216,265,14,14);
            g.setStroke(new BasicStroke(1.4f));g.setColor(new Color(0x315064));g.drawOval(x-84,y-84,168,168);
            g.drawLine(x-81,y,x+81,y);g.drawLine(x,y-81,x,y+81);
            var save=g.getTransform();g.translate(x,y);g.scale(1.48,1.48);
            g.setStroke(new BasicStroke(2.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(tint);
            for(int j=1;j<pts.size();j++){
                var a=pts.get(j-1);var b=pts.get(j);
                g.draw(new Line2D.Double(a.x(),a.y(),b.x(),b.y()));
            }
            var a=pts.getFirst();var b=pts.getLast();
            g.setColor(blue);g.fill(new Rectangle2D.Double(b.x()-2.6,b.y()-2.6,5.2,5.2));
            g.setColor(gold);g.draw(new Ellipse2D.Double(a.x()-4.8,a.y()-4.8,9.6,9.6));
            var t=a.along(pts.get(1),.55);g.translate(t.x(),t.y());g.rotate(Math.atan2(t.y()-a.y(),t.x()-a.x()));
            g.fillPolygon(new int[]{4,-3,-3},new int[]{0,-3,3},3);g.setTransform(save);
            text(names[i],x,y+115,23,white,true);
            text(i<11?(i==8?"Fire blade":i==10?"Ice blade":"Equipment"):Formula.values()[i-11].element+" spell",x,y+141,16,tint,true);
        }
        g.dispose();ImageIO.write(img,"png",new File("Eternia_V0.4_Runes.png"));
    }
}
