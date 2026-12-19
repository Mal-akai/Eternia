set -u
JAR=build/moddev/artifacts/minecraft-patched-26.3.0.119.jar
NEO=$(find ~/.gradle -name 'neoforge-26.3.0.119-universal.jar' | head -1)
for c in net.minecraft.world.entity.Entity net.minecraft.world.entity.LivingEntity net.minecraft.world.entity.Mob net.minecraft.world.entity.player.Player \
  net.minecraft.server.level.ServerPlayer net.minecraft.world.level.Level net.minecraft.server.level.ServerLevel net.minecraft.resources.ResourceKey \
  net.minecraft.world.level.gamerules.GameRules net.minecraft.world.level.GameRules net.minecraft.world.item.Item 'net.minecraft.world.item.Item$Properties' \
  net.minecraft.world.effect.MobEffects net.minecraft.world.InteractionResult net.minecraft.world.entity.EntitySpawnReason net.minecraft.nbt.CompoundTag \
  net.minecraft.world.item.ItemStack net.minecraft.world.item.equipment.ArmorMaterial net.minecraft.world.item.equipment.ArmorMaterials net.minecraft.world.item.equipment.ArmorType \
  net.minecraft.world.item.ToolMaterial net.minecraft.world.entity.ai.attributes.Attributes net.minecraft.world.level.levelgen.Heightmap net.minecraft.world.entity.EntityType \
  net.minecraft.client.gui.GuiGraphicsExtractor net.minecraft.world.item.component.TooltipDisplay 'net.minecraft.world.item.Item$TooltipContext' net.minecraft.world.entity.monster.Monster; do
  echo "##### $c"; javap -p -cp "$JAR:$NEO" "$c" 2>&1 | grep -E "public|protected" | grep -v "lambda\$" | sed 's/^ *//' | cut -c1-200
done
for c in net.neoforged.neoforge.event.entity.living.LivingDamageEvent 'net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Pre' 'net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Post' \
  net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent net.neoforged.neoforge.event.tick.EntityTickEvent 'net.neoforged.neoforge.event.tick.PlayerTickEvent$Post' \
  net.neoforged.fml.common.EventBusSubscriber 'net.neoforged.neoforge.client.event.RenderLivingEvent$Post' net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent; do
  echo "##### $c"; javap -p -cp "$JAR:$NEO" "$c" 2>&1 | grep -E "public|protected" | sed 's/^ *//' | cut -c1-200
done
