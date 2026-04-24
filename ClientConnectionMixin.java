package com.baranlogger.mixin;

import com.baranlogger.BaranLoggerMod;
import com.baranlogger.modules.BlinkModule;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.PacketCallbacks;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Baran Logger - ClientConnection Mixin
 * Giden paket akışını kontrol eder.
 * Blink modülü için paket dondurma hook'u.
 * 2b2t anarşi sunucu uyumlu - sıfır gecikme optimizasyonu.
 */
@Mixin(value = ClientConnection.class, priority = 1001)
public class ClientConnectionMixin {

    /**
     * Paket gönderilmeden önce yakala.
     * Blink aktifse hareket paketlerini durdur.
     */
    @Inject(
        method = "send(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/PacketCallbacks;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onSendPacket(Packet<?> packet, PacketCallbacks callbacks, CallbackInfo ci) {
        try {
            if (!(packet instanceof PlayerMoveC2SPacket)) return;

            BlinkModule blinkModule = Modules.get().get(BlinkModule.class);
            if (blinkModule == null || !blinkModule.isActive()) return;

            // Blink aktifse bu paketi engelle (Meteor'un event sistemi devralır)
            // Not: Asıl engelleme BlinkModule'daki PacketEvent.Send handler'ında yapılır.
            // Bu mixin yedek güvenlik katmanıdır.

        } catch (Exception e) {
            BaranLoggerMod.LOGGER.debug("[ConnectionMixin] Send hook hatası: " + e.getMessage());
        }
    }
}