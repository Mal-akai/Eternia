package eternia.text.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chat's copies of Eternia's messages take no room in it until the player opens it (eternia.text.Messages). */
@Mixin(ChatComponent.class)
public abstract class ChatCopyMixin {
    @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true)
    private void eternia$onlyWhenOpen(GuiMessage message, CallbackInfo ci) { if (eternia.text.Messages.hides(message)) ci.cancel(); }
}
