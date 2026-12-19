set -u
JAR=build/moddev/artifacts/minecraft-patched-26.3.0.119.jar
curl -sSL -o /tmp/vf.jar https://repo1.maven.org/maven2/org/vineflower/vineflower/1.11.1/vineflower-1.11.1.jar
mkdir -p /tmp/cls /tmp/out
want="net/minecraft/client/renderer/entity/EntityRenderer
net/minecraft/client/renderer/entity/LivingEntityRenderer
net/minecraft/client/renderer/entity/MobRenderer
net/minecraft/client/renderer/SubmitNodeCollector
net/minecraft/client/renderer/entity/state/EntityRenderState
net/minecraft/client/renderer/entity/state/LivingEntityRenderState
net/minecraft/client/renderer/entity/EntityRendererProvider
net/minecraft/client/renderer/entity/EnderDragonRenderer
net/minecraft/client/renderer/entity/SlimeRenderer"
for c in $want; do unzip -q -o $JAR "$c.class" "$c\$*.class" -d /tmp/cls 2>/dev/null; done
java -jar /tmp/vf.jar -dgs=1 /tmp/cls /tmp/out >/dev/null 2>&1
for c in $want; do f=/tmp/out/$c.java; echo "=================== $c"; [ -f "$f" ] && grep -v "^import\|^$" "$f" | head -260; done
for c in net/minecraft/client/renderer/rendertype/RenderTypes net/minecraft/client/renderer/RenderType com/mojang/blaze3d/vertex/VertexConsumer com/mojang/blaze3d/vertex/PoseStack net/minecraft/world/entity/EntityType\$Builder net/minecraft/client/renderer/LightTexture net/minecraft/client/renderer/texture/OverlayTexture net/minecraft/client/renderer/state/CameraRenderState; do
  echo "=================== javap $c"; javap -p -cp $JAR "${c//\//.}" 2>&1 | grep -E "public|static" | grep -iE "entity|Cutout|Translucent|eyes|class|vertex|addVertex|setColor|setUv|setOverlay|setLight|setNormal|pushPose|popPose|translate|mulPose|scale|last\(|of\(|build|sized|clientTracking|NO_OVERLAY|FULL_BRIGHT|pack" | head -40
done
unzip -l $JAR | grep -E "rendertype/RenderTypes|renderer/RenderType\.class|RenderTypes\.class" | head
