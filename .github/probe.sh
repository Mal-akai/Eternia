set -u
JAR=build/moddev/artifacts/minecraft-patched-26.3.0.119.jar
NEO=$(find ~/.gradle -name 'neoforge-26.3.0.119-universal.jar' | head -1)
P(){ echo "##### $1"; javap -p -cp "$JAR:$NEO" "$1" 2>&1 | grep -E "public|protected" | grep -v 'lambda\$' | sed 's/^ *//' | grep -E "${2:-.}" | cut -c1-230; }
echo "##### FIND"; (unzip -l "$JAR"; unzip -l "$NEO") | awk '{print $4}' | grep -E "(WeatheringCopperCollection|Permission|ClickEvent|ItemTintSource|ConditionalItemModel)[^/]*\.class$" | head -40
P net.minecraft.world.level.block.WeatheringCopperCollection
P net.minecraft.world.level.block.Blocks "COPPER|OXIDIZED"
P net.minecraft.tags.BlockTags "ORE|BURN|COPPER"
P net.minecraft.world.level.Level "Night|Dark|isDay|Bright|Moon"
P net.minecraft.server.level.ServerLevel "Night|Dark|isDay|Bright|Moon"
P net.minecraft.client.Minecraft "public .*[^(]*;$"
P net.minecraft.client.gui.Gui "creen"
P net.minecraft.commands.Commands "ermission|LEVEL"
P net.minecraft.server.permissions.PermissionSet
P net.minecraft.server.permissions.Permissions
P net.minecraft.server.permissions.PermissionLevel
P net.minecraft.core.particles.ParticleTypes "DRAGON_BREATH|END_ROD|FLAME"
P 'net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase' "tags|Tags|getTags"
P net.minecraft.world.entity.EntityType "create\("
P 'net.minecraft.network.chat.ClickEvent$ChangePage'
P net.minecraft.world.entity.EquipmentSlot "isArmor|ARMOR|Type"
P net.neoforged.neoforge.client.network.ClientPacketDistributor
P net.minecraft.world.level.storage.ValueOutput
P net.minecraft.world.level.storage.ValueInput
P 'net.minecraft.world.item.component.ItemAttributeModifiers' "with|display|Display"
P net.minecraft.core.DefaultedRegistry "get|getValue"
P net.minecraft.world.level.block.Block "affectNeighborsAfterRemoval|onRemove|playerWillDestroy"
P net.minecraft.world.entity.LivingEntity "isNight"
