set -u
JAR=build/moddev/artifacts/minecraft-patched-26.3.0.119.jar
NEO=$(find ~/.gradle -name 'neoforge-26.3.0.119-universal.jar' | head -1)
P(){ echo "##### $1"; javap -p -cp "$JAR:$NEO" "$1" 2>&1 | grep -E "public|protected|private" | grep -v 'lambda\$' | sed 's/^ *//' | grep -E "${2:-.}" | cut -c1-230; }
P net.minecraft.client.KeyboardHandler "keyPress|charTyped|void "
P net.minecraft.client.MouseHandler "onButton|onMove|onPress|void "
P net.minecraft.client.input.KeyEvent
P net.minecraft.client.input.MouseButtonEvent
P net.minecraft.client.input.MouseButtonInfo
P net.minecraft.client.input.CharacterEvent
P net.minecraft.client.KeyMapping "click|set|static"
P com.mojang.blaze3d.platform.Window "getWindow|handle|long "
