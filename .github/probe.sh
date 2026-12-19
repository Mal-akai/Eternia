set -u
SRC=$(find build ~/.gradle -name '*minecraft*sources*.jar' -o -name '*neoforge*sources*.jar' 2>/dev/null | head -5)
echo "SOURCES: $SRC"
mkdir -p /tmp/src && for j in $SRC; do unzip -q -o "$j" -d /tmp/src; done
show() { f=$(find /tmp/src -path "*$1" | head -1); echo "=================== $1 ($f)"; [ -n "$f" ] && sed -n "${2:-1},${3:-400}p" "$f"; }
show net/minecraft/client/renderer/entity/EntityRenderer.java 1 200
show net/minecraft/client/renderer/entity/LivingEntityRenderer.java 1 140
show net/minecraft/client/renderer/SubmitNodeCollector.java
show net/minecraft/client/renderer/entity/state/EntityRenderState.java
show net/minecraft/client/renderer/entity/state/LivingEntityRenderState.java
show net/minecraft/client/renderer/entity/EntityRendererProvider.java
show net/minecraft/client/renderer/entity/ChickenRenderer.java
show net/minecraft/client/renderer/entity/EnderDragonRenderer.java 1 250
show net/neoforged/neoforge/client/event/EntityRenderersEvent.java 1 120
for c in RenderTypes RenderType; do f=$(find /tmp/src -path "*net/minecraft/client/renderer/*/$c.java" -o -path "*net/minecraft/client/renderer/$c.java" | head -1); echo "=================== $c ($f)"; [ -n "$f" ] && grep -n "public static .*entity\(Cutout\|Translucent\|Solid\|Emissive\)\|public static .*eyes\|^public\|class " "$f" | head -30; done
f=$(find /tmp/src -path "*com/mojang/blaze3d/vertex/VertexConsumer.java" | head -1); echo "=== VertexConsumer"; grep -n "default\|VertexConsumer \w*(" $f | head -40
f=$(find /tmp/src -path "*com/mojang/blaze3d/vertex/PoseStack.java" | head -1); echo "=== PoseStack"; grep -n "public" $f | head -40
f=$(find /tmp/src -path "*net/minecraft/world/entity/EntityType.java" | head -1); echo "=== EntityType.Builder"; grep -n "public static <T extends Entity> EntityType.Builder\|public EntityType.Builder<T> \w*(\|public EntityType<T> build" $f | head -20
f=$(find /tmp/src -path "*net/minecraft/world/entity/PathfinderMob.java" | head -1); echo "=== PathfinderMob"; sed -n 1,40p $f
