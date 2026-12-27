package eternia.vfx;

import java.util.ArrayList;
import java.util.List;
import static java.lang.Math.*;

/** The One, modelled in thousandths of the figure's height, facing -Z. */
final class OneShape {
    record Vertex(float x, float y, float z, int color) {}
    record Quad(Vertex a, Vertex b, Vertex c, Vertex d) {}
    private enum Part { BODY, HEAD, ARM, LEG }
    private static final int VOID = 0x091324, DEEP = 0x132e44, SHADE = 0x246176,
        JADE = 0x51bda9, MINT = 0xa2f3dc, PEARL = 0xf4fff8, GOLD = 0xffdc91;

    // Cross sections: height, lateral offset, depth offset, half-width, half-depth.
    private static final int[][] BODY = {
        {433,0,10,1,1},{452,0,9,65,42},{490,0,7,87,56},{523,0,6,78,51},
        {573,0,5,68,46},{615,0,4,72,49},{665,0,1,93,54},{720,0,0,111,61},
        {766,0,2,125,59},{794,0,4,126,49},{807,0,5,107,42},{825,0,5,64,33},
        {843,0,5,35,29},{865,0,5,28,26},{922,0,2,25,23},{932,0,2,1,1}
    };
    private static final int[][] HEAD = {
        {867,0,-19,1,1},{877,0,-14,18,21},{892,0,-7,31,36},{920,0,0,41,48},
        {948,0,1,44,49},{967,0,2,41,45},{984,0,2,31,36},{994,0,2,18,22},{998,0,2,1,1}
    };
    private static final int[][] ARM = {
        {487,5,83,1,1},{500,14,83,25,13},{523,65,83,32,16},{553,120,74,38,24},
        {583,151,58,25,23},{600,151,48,24,25},{646,149,26,30,32},
        {704,142,8,32,38},{742,139,2,40,44},{769,133,3,41,45},
        {790,126,4,34,37},{805,115,5,22,26},{809,106,5,1,1}
    };
    private static final int[][] LEG = {
        {-3,58,-19,28,56},{12,58,-17,28,54},{30,57,0,21,30},{55,57,9,19,22},
        {104,56,14,24,28},{176,55,17,35,38},{212,53,9,31,34},{251,52,1,30,33},
        {268,51,-2,32,36},{293,50,0,33,36},{365,47,3,45,48},{429,45,5,48,54},
        {480,41,9,44,50},{504,39,8,33,35},{517,39,8,1,1}
    };

    static final List<Quad> MESH = build();

    private static List<Quad> build() {
        var mesh = new ArrayList<Quad>();
        surface(mesh, Part.BODY, BODY, 48, 4, 1);
        surface(mesh, Part.HEAD, HEAD, 64, 4, 1);
        for (int side : new int[]{-1,1}) {
            surface(mesh, Part.ARM, ARM, 24, 3, side);
            surface(mesh, Part.LEG, LEG, 24, 3, side);
        }
        // Tiny lights follow the actual surfaces, including the backs of the legs.
        var rng = new java.util.Random(726);
        int faces = mesh.size();
        for (int i = 0; i < faces; i++) {
            Vertex v = mesh.get(i).a;
            if (v.y > .53 || rng.nextDouble() > .11) continue;
            float r = .0004f + rng.nextFloat()*.0012f;
            float z = v.z + (v.z < 0 ? -.0008f : .0008f);
            int glow = i % 5 == 0 ? GOLD : MINT;
            mesh.add(new Quad(new Vertex(v.x-r,v.y,z,glow), new Vertex(v.x,v.y+r,z,PEARL),
                new Vertex(v.x+r,v.y,z,glow), new Vertex(v.x,v.y-r,z,PEARL)));
        }
        return List.copyOf(mesh);
    }

    private static void surface(List<Quad> mesh, Part part, int[][] profile, int slices, int steps, int side) {
        Vertex[] last = null;
        for (int i = 0; i <= (profile.length - 1) * steps; i++) {
            int k = min(i / steps, profile.length - 2);
            double t = (double)i / steps - k;
            int[] a = profile[k], b = profile[k+1];
            var ring = new Vertex[slices];
            for (int j = 0; j < slices; j++) {
                double angle = j * 2 * PI / slices;
                double u = sin(angle), front = cos(angle);
                double y = lerp(a[0],b[0],t);
                double x = side * lerp(a[1],b[1],t) + u * lerp(a[3],b[3],t);
                double z = lerp(a[2],b[2],t) - front * lerp(a[4],b[4],t);
                ring[j] = vertex(part, x,y,z,u,front,side);
            }
            if (last != null) for (int j = 0; j < slices; j++) {
                int n = (j+1) % slices;
                mesh.add(new Quad(last[j],ring[j],ring[n],last[n]));
            }
            last = ring;
        }
    }

    private static Vertex vertex(Part part, double x, double y, double z, double u, double front, int side) {
        double edge = abs(u), ax = abs(x);
        double light = .38 + .36 * abs(front);
        if (part == Part.BODY) {
            // Sculpt the sternum, planes of the chest, ribs and the taper into the abdomen.
            double chest = oval(ax,y-abs(ax-52)*.18,53,743,56,36);
            double abdomen = 0;
            for (int row = 0; row < 3; row++) abdomen += oval(ax,y+ax*.13,21,688-row*42,23,22);
            double collar = exp(-pow((y-782-ax*.18)/6,2));
            double groove = exp(-pow(x/5,2));
            if (front > 0) {
                z -= (17*chest + 7*abdomen + 4*collar - 4*groove)*front;
                light = .43 + .22*front + .65*chest + .43*abdomen + .3*collar - .18*groove;
                light -= .43*exp(-pow((y-705-max(0,ax-60)*.44)/7,2))*front;
                if (y > 800) light = .36 + .58*edge - .25*front + .23*oval(ax,y,19,845,9,40);
                light += .2*oval(ax,y,18,561,26,42);
                light += .24*exp(-pow((y-520-ax*1.24)/7,2))*front;
            } else light = .24 + .56*oval(ax,y,60,750,45,68) + .14*edge;
        } else if (part == Part.ARM) {
            double outside = u*side;
            light = .38 + .22*front + .21*outside + .39*oval(outside,y,.25,769,.72,34)
                + .27*oval(outside,y,.12,670,.53,43);
            light *= .62 + .38*max(0,min(1,(y-585)/52));
        } else if (part == Part.LEG) {
            double outer = u*side;
            light = .29 + .13*front + .16*outer + .45*oval(outer,y,.22,385,.53,106)
                + .34*oval(outer,y,-.12,260,.56,27) + .26*oval(outer,y,.15,154,.34,89);
        }
        // Cool shadow below the ribs, with thin prismatic edges like refracted light.
        int color = palette(light);
        if (part != Part.HEAD) {
            double dusk = max(0,min(1,(637-y-ax*.20)/165));
            int night = mix(0x091126,0x28416b,.36+.28*sin(.041*y+.09*x)+.25*cos(z*.11-y*.023));
            color = mix(color,night,dusk*(1-.07*edge));
            if (edge > .78) color = mix(color,0x83c9f6,.45*dusk);
        }
        if (part == Part.HEAD) {
            // An unbroken midnight mask. Incline it towards the player standing on the water.
            double mask = front - .48 - .54*pow((y-928)/57,2);
            color = mix(mix(MINT,PEARL,.6+front),mix(VOID,DEEP,(y-880)/115),.5+mask*7);
            color = mix(color,0xf88a30,.54*exp(-pow((x+13)/13,2)-pow((y-932)/12,2))*max(0,front));
            double dy = y-932;
            y = 932 + dy*cos(.48) + z*sin(.48);
            z = z*cos(.48) - dy*sin(.48);
        }
        // A warm edge on one side and a cold edge on the other isolate the silhouette from white sky.
        if (edge > .92) color = mix(color, x > 0 ? GOLD : 0xb3dfff, (edge-.92)*12);
        if (edge > .992) color = mix(color,DEEP,.76);
        return point(x,y,z,color);
    }

    private static int palette(double v) {
        if (v < .32) return mix(DEEP,SHADE,v/.32);
        if (v < .56) return mix(SHADE,JADE,(v-.32)/.24);
        if (v < .81) return mix(JADE,MINT,(v-.56)/.14);
        return mix(MINT,PEARL,(v-.81)/.08);
    }

    private static double oval(double x,double y,double cx,double cy,double w,double h) {
        double dx = (x-cx)/w, dy = (y-cy)/h;
        return max(0,1-dx*dx-dy*dy);
    }
    private static double lerp(double a,double b,double t) { return a+(b-a)*t; }
    private static int mix(int a,int b,double t) {
        t = max(0,min(1,t));
        int c = 0;
        for (int shift = 0; shift <= 16; shift += 8)
            c |= (int)lerp((a>>shift)&255,(b>>shift)&255,t) << shift;
        return c;
    }
    private static Vertex point(double x,double y,double z,int color) {
        return new Vertex((float)x*.001f,(float)y*.001f,(float)z*.001f,color);
    }

    /** A single radiant point on the mask. The outer rays pulse, the white core remains steady. */
    static Vertex star(double angle, double radius, int color) {
        double dy = radius*sin(angle);
        return point(-13 + radius*cos(angle),932 + dy*cos(.48) - 50*sin(.48),
            -50*cos(.48) - dy*sin(.48),color);
    }
}
