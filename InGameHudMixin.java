package com.baranlogger.mixin;

import com.baranlogger.modules.AntiStaffModule;
import com.baranlogger.modules.BaranTrackerModule;
import com.baranlogger.modules.BlinkModule;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Baran Logger - InGameHud Mixin
 * Ekran üzerine overlay çizer:
 * - Kırmızı flash (Blacklist target spotted)
 * - Blink aktif overlay
 * - Panic mode uyarısı
 * - Sneak detect uyarısı
 */
@Mixin(InGameHud.class)
public class InGameHudMixin {

    private static long flashAnimTimer = 0;
    private static boolean flashVisible = true;

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderHud(DrawContext context, float tickDelta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();

        // ─── Blacklist Kırmızı Flash ─────────────────────────────────────
        BaranTrackerModule trackerModule = Modules.get().get(BaranTrackerModule.class);
        if (trackerModule != null && trackerModule.isActive()
            && trackerModule.isFlashEnabled()
            && BaranTrackerModule.flashActive) {

            long now = System.currentTimeMillis();
            if (now - flashAnimTimer > 250) {
                flashVisible = !flashVisible;
                flashAnimTimer = now;
            }

            if (flashVisible) {
                // Kırmızı vignette (ekran kenarları)
                // Üst kenar
                context.fill(0, 0, screenW, 30, 0xAAFF0000);
                // Alt kenar
                context.fill(0, screenH - 30, screenW, screenH, 0xAAFF0000);
                // Sol kenar
                context.fill(0, 0, 30, screenH, 0xAAFF0000);
                // Sağ kenar
                context.fill(screenW - 30, 0, screenW, screenH, 0xAAFF0000);
            }

            // "TARGET SPOTTED" yazısı
            String alertText = "⚠ TARGET SPOTTED: " + BaranTrackerModule.flashTarget + " ⚠";
            int textW = mc.textRenderer.getWidth(alertText);
            int textX = (screenW - textW) / 2;
            int textY = screenH / 4;

            // Arka plan
            context.fill(textX - 6, textY - 4, textX + textW + 6, textY + 14, 0xCC000000);

            // Parlayan kırmızı yazı
            if (flashVisible) {
                context.drawTextWithShadow(mc.textRenderer, alertText, textX, textY, 0xFFFF4444);
            } else {
                context.drawTextWithShadow(mc.textRenderer, alertText, textX, textY, 0xFFFF9999);
            }
        }

        // ─── Blink Aktif Overlay ─────────────────────────────────────────
        BlinkModule blinkModule = Modules.get().get(BlinkModule.class);
        if (blinkModule != null && blinkModule.isActive()) {
            // Mavi vignette (hafif)
            context.fill(0, 0, screenW, 4, 0x884488FF);
            context.fill(0, screenH - 4, screenW, screenH, 0x884488FF);
            context.fill(0, 0, 4, screenH, 0x884488FF);
            context.fill(screenW - 4, 0, screenW, screenH, 0x884488FF);

            // Blink durum yazısı (sol üst)
            String blinkText = "❄ BLINK [" + BlinkModule.packetCount + " PKT]";
            context.fill(4, 4, mc.textRenderer.getWidth(blinkText) + 10, 16, 0x88000000);
            context.drawTextWithShadow(mc.textRenderer, blinkText, 6, 6, 0xFF88CCFF);

            // Hayalet konum göstergesi
            if (BlinkModule.ghostPosition != null && mc.player != null) {
                Vec3d ghost = BlinkModule.ghostPosition;
                String ghostText = String.format("👻 Ghost: %.0f, %.0f, %.0f",
                    ghost.x, ghost.y, ghost.z);
                context.fill(4, 18, mc.textRenderer.getWidth(ghostText) + 10, 30, 0x88000000);
                context.drawTextWithShadow(mc.textRenderer, ghostText, 6, 20, 0xFFAADDFF);
            }
        }

        // ─── Panic Mode Overlay ──────────────────────────────────────────
        if (AntiStaffModule.panicActive) {
            // Mor vignette
            context.fill(0, 0, screenW, 6, 0x99AA00AA);
            context.fill(0, screenH - 6, screenW, screenH, 0x99AA00AA);
            context.fill(0, 0, 6, screenH, 0x99AA00AA);
            context.fill(screenW - 6, 0, screenW, screenH, 0x99AA00AA);

            String panicText = "🚨 PANİK MODU - Hileler Gizleniyor";
            int ptW = mc.textRenderer.getWidth(panicText);
            int ptX = (screenW - ptW) / 2;
            context.fill(ptX - 6, screenH / 2 - 10, ptX + ptW + 6, screenH / 2 + 6, 0xCC000000);
            context.drawTextWithShadow(mc.textRenderer, panicText,
                ptX, screenH / 2 - 8, 0xFFFF66FF);
        }

        // ─── Sneak Detect Uyarısı ────────────────────────────────────────
        if (BaranTrackerModule.sneakAlertActive) {
            String sneakText = "🔍 SNEAK: " + BaranTrackerModule.sneakAlertPlayer + " yaklaşıyor!";
            int stW = mc.textRenderer.getWidth(sneakText);
            int stX = (screenW - stW) / 2;
            int stY = screenH - 60;
            context.fill(stX - 6, stY - 4, stX + stW + 6, stY + 14, 0xCC000000);
            context.drawTextWithShadow(mc.textRenderer, sneakText, stX, stY, 0xFFFFDD00);
        }
    }
}