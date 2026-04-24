package com.baranlogger.mixin;

import com.baranlogger.modules.BaranTrackerModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Baran Logger - GameRenderer Mixin
 * Blacklist oyuncu görününce ekranı kırmızı yakıp söndürür (flash efekti).
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void onRender(float tickDelta, long startTime, boolean tick, CallbackInfo ci) {
        // Flash efektini GameRenderer seviyesinde tetiklemek için zemin hazırlığı
        // Asıl çizim InGameHudMixin'de yapılır
    }
}