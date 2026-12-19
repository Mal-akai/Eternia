set -u
JAR=build/moddev/artifacts/minecraft-patched-26.3.0.119.jar
NEO=$(find ~/.gradle -name 'neoforge-26.3.0.119-universal.jar' | head -1)
echo "##### FIND"
for n in AbstractVillager PlayerRenderer AvatarRenderer PlayerModel ClientPacketDistributor ItemProperties WeatheringCopper ArmorType Equippable ToolMaterial MultiBufferSource RenderType RenderTypes SubmitNodeCollector; do
  echo "== $n"; (unzip -l "$JAR"; unzip -l "$NEO") | awk '{print $4}' | grep -E "/$n(\\\$[A-Za-z]+)?\.class$" | head -6
done
P(){ echo "##### $1"; javap -p -cp "$JAR:$NEO" "$1" 2>&1 | grep -E "public|protected" | grep -v 'lambda\$' | sed 's/^ *//' | grep -E "${2:-.}" | cut -c1-230; }
P net.minecraft.client.gui.GuiGraphicsExtractor
P net.minecraft.client.gui.screens.Screen "render|extract|keyPressed|hasControl|hasShift|isPauseScreen|init|onClose|mouseClicked"
P net.minecraft.client.Minecraft "screen|Screen|gameRenderer|player |level "
P net.minecraft.client.Camera "Entity|position|entity"
P net.minecraft.client.renderer.GameRenderer "Camera|camera"
P net.minecraft.world.item.equipment.ArmorMaterial
P net.minecraft.world.item.equipment.ArmorMaterials
P net.minecraft.world.item.equipment.ArmorType
P net.minecraft.world.item.equipment.Equippable
P 'net.minecraft.world.item.Item$Properties'
P net.minecraft.world.item.ToolMaterial
P net.minecraft.world.item.Item "appendHoverText|getDescriptionId|getDefaultAttributeModifiers|use\(|useOn|inventoryTick|isFoil|getName|Item\("
P 'net.minecraft.world.item.Item$TooltipContext'
P net.minecraft.world.InteractionResult
P net.minecraft.world.entity.Entity "isInWater|spawnAtLocation|startRiding|killedEntity|hurt|getArmorSlots|isOnFire|getControllingPassenger"
P net.minecraft.world.entity.LivingEntity "knockback|getArmorSlots|ArmorSlots|EquipmentSlot|hurtServer|Equipment"
P net.minecraft.world.entity.OwnableEntity
P net.minecraft.world.entity.TamableAnimal "Owner"
P net.minecraft.server.level.ServerBossEvent "ServerBossEvent\("
P net.minecraft.server.level.ServerLevel "Night|Day|Dark|sendParticles"
P net.minecraft.world.level.saveddata.SavedData
P net.minecraft.commands.CommandSourceStack "ermission"
P net.minecraft.world.item.ItemCooldowns
P net.minecraft.world.level.block.state.BlockBehaviour "onRemove|affectNeighbors|isSolidRender|onPlace"
P 'net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase' "isSolidRender|is\("
P net.minecraft.network.chat.ClickEvent
P net.minecraft.tags.BlockTags "LOGS"
P net.minecraft.world.level.material.PushReaction
P net.minecraft.client.renderer.entity.layers.RenderLayer
P net.neoforged.neoforge.client.event.RenderLevelStageEvent
P 'net.neoforged.neoforge.client.event.RenderLevelStageEvent$AfterParticles'
P net.neoforged.fml.common.EventBusSubscriber
P 'net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Post'
P net.neoforged.neoforge.network.PacketDistributor
P 'net.neoforged.neoforge.client.event.EntityRenderersEvent$AddLayers'
P net.neoforged.neoforge.client.event.RegisterColorHandlersEvent
P 'net.minecraft.world.entity.Entity$RemovalReason'
P net.minecraft.world.entity.player.Player "getArmor|Inventory|getCooldowns|Equipment"
P net.minecraft.core.registries.Registries "ARMOR|TRIM|EQUIPMENT"
P net.minecraft.world.item.component.TooltipDisplay
