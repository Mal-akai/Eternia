package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

final class OneModel {
    private OneModel() {}
    private static final Identifier PIXEL = SpellFxRenderer.tex("pixel");

    static void draw(SubmitNodeCollector out, PoseStack pose, float height, float alpha, float t) {
        float breath = 1 + .006f * (float)Math.sin(t*.05);
        float pulse = 1 + .12f * (float)Math.sin(t*.14);
        for (int mirror = 0; mirror < 2; mirror++) {
            int opacity = (int)(255 * alpha * (mirror == 0 ? 1 : .38f)) << 24;
            float vertical = height * (mirror == 0 ? 1 : -1);
            out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(PIXEL), (p,b) -> {
                for (var quad : OneShape.MESH) {
                    emit(b,p,quad.a(),height,vertical,breath,opacity);
                    emit(b,p,quad.b(),height,vertical,breath,opacity);
                    emit(b,p,quad.c(),height,vertical,breath,opacity);
                    emit(b,p,quad.d(),height,vertical,breath,opacity);
                }
                var core = OneShape.star(0,0,0xffffff);
                for (int i = 0; i < 8; i++) {
                    double angle = Math.PI*i/4;
                    emit(b,p,core,height,vertical,breath,opacity);
                    emit(b,p,OneShape.star(angle+Math.PI/8,5,0xffdb66),height,vertical,breath,opacity);
                    emit(b,p,OneShape.star(angle,(i%2==0 ? 21 : 10)*pulse,0xff8523),height,vertical,breath,opacity);
                    emit(b,p,OneShape.star(angle-Math.PI/8,5,0xffdb66),height,vertical,breath,opacity);
                }
            });
        }
    }

    private static void emit(VertexConsumer b, PoseStack.Pose p, OneShape.Vertex v,
                             float height, float vertical, float breath, int opacity) {
        float y = v.y() + Math.max(0,v.y()-.52f)*(breath-1);
        b.addVertex(p,v.x()*height,y*vertical,v.z()*height).setColor(opacity | v.color())
            .setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(p,0,1,0);
    }
}
