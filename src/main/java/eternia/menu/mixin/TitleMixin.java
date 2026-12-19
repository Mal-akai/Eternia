package eternia.menu.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.TitleScreen")
public abstract class TitleMixin extends Screen {
   protected TitleMixin(Component var1) {
      super(var1);
   }

   @Inject(method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true)
   private void eternia$background(GuiGraphicsExtractor var1, int var2, int var3, float var4, CallbackInfo var5) {
      var1.fillGradient(0, 0, this.width, this.height, -14278370, -15724784);
      var5.cancel();
   }

   @Redirect(
      method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IF)V"),
      require = 0
   )
   private void eternia$logo(LogoRenderer var1, GuiGraphicsExtractor var2, int var3, float var4) {
      this.eternia$brand(var2, var3, 30);
   }

   @Redirect(
      method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IFI)V"),
      require = 0
   )
   private void eternia$logoOffset(LogoRenderer var1, GuiGraphicsExtractor var2, int var3, float var4, int var5) {
      this.eternia$brand(var2, var3, var5);
   }

   private void eternia$brand(GuiGraphicsExtractor var1, int var2, int var3) {
      int var4 = var2 / 2;
      int var5 = Math.max(3, Math.min(var3, this.height / 4 + 8 - 32));
      var1.centeredText(this.font, "E T E R N I A", var4, var5, -1715273);
      var1.fill(var4 - 42, var5 + 12, var4 + 42, var5 + 13, -7972023);
      var1.centeredText(this.font, "C H A O S", var4, var5 + 17, -4290188);
   }

   @Redirect(
      method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/SplashRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/client/gui/Font;F)V"
      ),
      require = 0
   )
   private void eternia$noSplash(SplashRenderer var1, GuiGraphicsExtractor var2, int var3, Font var4, float var5) {
   }
}
