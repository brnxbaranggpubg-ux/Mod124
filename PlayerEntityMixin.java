package com.baranlogger.mixin;

import com.baranlogger.utils.PlayerTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Baran Logger - PlayerEntity Mixin
 * Oyuncu pozisyon güncellemelerini hook'lar.
 * Her pozisyon değişiminde PlayerTracker'ı günceller.
 */
@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {

    /**
     * Oyuncu her hareket ettiğinde tracker'ı güncelle.
     * setPosition çağrıldığında tetiklenir.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity)(Object) this;
        MinecraftClient mc = MinecraftClient.getInstance();

        // Sadece başka oyuncuları takip et (kendini değil)
        if (player == mc.player) return;
        if (mc.world == null) return;
        if (player.isRemoved()) return;

        // Pozisyonu güncelle
        PlayerTracker.getInstance().updatePlayer(
            player.getUuid(),
            player.getName().getString(),
            player.getPos()
        );
    }
}