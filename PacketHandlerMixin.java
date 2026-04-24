package com.baranlogger.mixin;

import com.baranlogger.BaranLoggerMod;
import com.baranlogger.utils.PlayerTracker;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.PacketCallbacks;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerSpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Baran Logger - Packet Handler Mixin
 * Paket seviyesinde oyuncu takibini sağlar.
 * EntityS2CPacket ile anlık konum güncellemesi yapar.
 */
@Mixin(ClientConnection.class)
public class PacketHandlerMixin {

    @Inject(
        method = "send(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/PacketCallbacks;)V",
        at = @At("HEAD"),
        cancellable = false
    )
    private void onPacketSend(Packet<?> packet, PacketCallbacks callbacks, CallbackInfo ci) {
        // Giden paket hook - ileride gerekirse genişletilebilir
    }

    @Inject(
        method = "handlePacket",
        at = @At("HEAD"),
        cancellable = false
    )
    private static void onPacketReceived(Packet<?> packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();

        try {
            // Oyuncu spawn paketi - yeni oyuncu tespit
            if (packet instanceof PlayerSpawnS2CPacket spawnPacket) {
                if (mc.world != null) {
                    Entity entity = mc.world.getEntityById(spawnPacket.getId());
                    if (entity instanceof PlayerEntity player) {
                        PlayerTracker.getInstance().updatePlayer(
                            player.getUuid(),
                            player.getName().getString(),
                            new Vec3d(spawnPacket.getX(), spawnPacket.getY(), spawnPacket.getZ())
                        );
                        BaranLoggerMod.LOGGER.debug("[PacketMixin] Oyuncu spawn: "
                            + player.getName().getString());
                    }
                }
            }

            // Oyuncu ayrılma paketi
            if (packet instanceof PlayerRemoveS2CPacket removePacket) {
                for (var uuid : removePacket.profileIds()) {
                    PlayerTracker.getInstance().removePlayer(uuid);
                }
            }

            // Entity hareket paketi - anlık konum takibi
            if (packet instanceof EntityS2CPacket movePacket) {
                if (mc.world != null) {
                    Entity entity = mc.world.getEntityById(movePacket.getId());
                    if (entity instanceof PlayerEntity player && player != mc.player) {
                        Vec3d currentPos = player.getPos();
                        // Delta pozisyon uygula
                        double newX = currentPos.x + movePacket.getDeltaX() / 4096.0;
                        double newY = currentPos.y + movePacket.getDeltaY() / 4096.0;
                        double newZ = currentPos.z + movePacket.getDeltaZ() / 4096.0;

                        PlayerTracker.getInstance().updatePlayer(
                            player.getUuid(),
                            player.getName().getString(),
                            new Vec3d(newX, newY, newZ)
                        );
                    }
                }
            }

        } catch (Exception e) {
            BaranLoggerMod.LOGGER.debug("[PacketMixin] Paket işleme hatası: " + e.getMessage());
        }
    }
}