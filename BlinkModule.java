package com.baranlogger.modules;

import com.baranlogger.BaranLoggerMod;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Baran Logger - Blink Modülü
 * Paket dondurma: Karakter hayaleti eski yerinde kalır, sen gizlice hareket edersin.
 * 2b2t ve anarşi sunucu uyumlu optimizasyon ile.
 */
public class BlinkModule extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgVisuals = settings.createGroup("Visuals");
    private final SettingGroup sgAnarchy = settings.createGroup("Anarchy");

    // ─── General Settings ────────────────────────────────────────────────

    private final Setting<Boolean> autoDisable = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-disable")
        .description("Belirli süre sonra otomatik Blink'i kapat ve paketleri gönder.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> autoDisableTime = sgGeneral.add(new IntSetting.Builder()
        .name("auto-disable-time")
        .description("Otomatik kapanma süresi (saniye).")
        .defaultValue(5)
        .min(1)
        .sliderMax(30)
        .visible(autoDisable::get)
        .build()
    );

    private final Setting<Integer> maxPackets = sgGeneral.add(new IntSetting.Builder()
        .name("max-packets")
        .description("Depolanabilecek maksimum paket sayısı. (Anarşi sunucu limiti)")
        .defaultValue(500)
        .min(50)
        .sliderMax(2000)
        .build()
    );

    private final Setting<Boolean> teleportMode = sgGeneral.add(new BoolSetting.Builder()
        .name("teleport-on-release")
        .description("Blink kapatıldığında ani ışınlanma efekti (paketleri sıfır gecikme ile gönder).")
        .defaultValue(true)
        .build()
    );

    // ─── Visuals Settings ────────────────────────────────────────────────

    private final Setting<Boolean> showGhost = sgVisuals.add(new BoolSetting.Builder()
        .name("show-ghost")
        .description("Hayalet (eski konum) konumunu göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> ghostColor = sgVisuals.add(new ColorSetting.Builder()
        .name("ghost-color")
        .description("Hayalet rengi.")
        .defaultValue(new SettingColor(100, 100, 255, 120))
        .build()
    );

    private final Setting<Boolean> showPacketCount = sgVisuals.add(new BoolSetting.Builder()
        .name("show-packet-count")
        .description("Depolanan paket sayısını HUD'da göster.")
        .defaultValue(true)
        .build()
    );

    // ─── Anarchy Settings ────────────────────────────────────────────────

    private final Setting<Boolean> anarchyMode = sgAnarchy.add(new BoolSetting.Builder()
        .name("anarchy-mode")
        .description("2b2t gibi anarşi sunucularında paket limitini aşmamak için optimizasyon.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> packetDelay = sgAnarchy.add(new IntSetting.Builder()
        .name("packet-flush-delay")
        .description("Paket gönderme arası gecikme (ms). 0 = anında gönder.")
        .defaultValue(0)
        .min(0)
        .sliderMax(50)
        .visible(anarchyMode::get)
        .build()
    );

    private final Setting<Boolean> compressPackets = sgAnarchy.add(new BoolSetting.Builder()
        .name("compress-packets")
        .description("Gereksiz hareket paketlerini sıkıştır (optimize et).")
        .defaultValue(true)
        .visible(anarchyMode::get)
        .build()
    );

    // ─── State ──────────────────────────────────────────────────────────

    // Dondurulmuş paketler kuyruğu
    private final Queue<PlayerMoveC2SPacket> frozenPackets = new ArrayDeque<>();

    // Hayalet konum (Blink başladığındaki konum)
    public static Vec3d ghostPosition = null;

    // Blink başlangıç zamanı
    private long blinkStartTime = 0;

    // Paket sayacı
    public static int packetCount = 0;

    // Son gönderilen konum (compress için)
    private Vec3d lastSentPos = null;

    public BlinkModule() {
        super(BaranLoggerMod.CATEGORY, "blink",
            "❄ Baran Blink - Paket dondurma. Hayalet eski yerinde, sen gizlice hareket et!");
    }

    @Override
    public void onActivate() {
        if (mc.player == null) return;

        // Hayalet konumu kaydet
        ghostPosition = mc.player.getPos();
        blinkStartTime = System.currentTimeMillis();
        packetCount = 0;
        frozenPackets.clear();

        mc.player.sendMessage(
            net.minecraft.text.Text.literal("§b§l❄ BLINK AKTİF §7- Hayalet konumun tutuldu!"), false
        );
        BaranLoggerMod.LOGGER.info("[Blink] Aktif - Hayalet: " + ghostPosition);
    }

    @Override
    public void onDeactivate() {
        // Tüm dondurulmuş paketleri gönder
        flushPackets();

        ghostPosition = null;
        packetCount = 0;
        frozenPackets.clear();

        if (mc.player != null) {
            mc.player.sendMessage(
                net.minecraft.text.Text.literal("§a§l✓ BLINK KAPANDI §7- Paketler gönderildi!"), false
            );
        }
        BaranLoggerMod.LOGGER.info("[Blink] Deaktif - Paketler gönderildi.");
    }

    /**
     * Paket gönderilmeden önce yakala ve dondur
     */
    @EventHandler
    private void onPacketSend(PacketEvent.Send event) {
        if (!isActive()) return;

        if (event.packet instanceof PlayerMoveC2SPacket movePacket) {
            // Paket limitini kontrol et
            if (frozenPackets.size() >= maxPackets.get()) {
                if (anarchyMode.get()) {
                    // Limit doldu, en eski paketi sil (anarşi optimizasyonu)
                    frozenPackets.poll();
                    BaranLoggerMod.LOGGER.debug("[Blink] Paket limiti doldu, eski paket silindi.");
                } else {
                    // Limit doldu, blink'i kapat
                    toggle();
                    return;
                }
            }

            // Paket sıkıştırma (anarşi optimizasyonu)
            if (compressPackets.get() && anarchyMode.get()) {
                Vec3d newPos = new Vec3d(movePacket.getX(0), movePacket.getY(0), movePacket.getZ(0));
                if (lastSentPos != null && lastSentPos.distanceTo(newPos) < 0.001) {
                    // Çok küçük hareket, paketi atla
                    event.cancel();
                    return;
                }
                lastSentPos = newPos;
            }

            frozenPackets.add(movePacket);
            packetCount = frozenPackets.size();
            event.cancel(); // Paketi durdur, sunucuya gönderme
        }
    }

    /**
     * Tick - Otomatik kapatma kontrolü
     */
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!isActive()) return;

        if (autoDisable.get()) {
            long elapsed = (System.currentTimeMillis() - blinkStartTime) / 1000L;
            if (elapsed >= autoDisableTime.get()) {
                toggle();
            }
        }
    }

    /**
     * 3D Render - Hayalet konumu göster
     */
    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!isActive()) return;
        if (!showGhost.get()) return;
        if (ghostPosition == null) return;
        if (mc.player == null) return;

        Color gc = new Color(ghostColor.get().r, ghostColor.get().g,
            ghostColor.get().b, ghostColor.get().a);

        // Hayalet oyuncu box'ı render et
        double x = ghostPosition.x;
        double y = ghostPosition.y;
        double z = ghostPosition.z;

        // Oyuncu boyutu: 0.6 x 1.8
        event.renderer.box(
            x - 0.3, y,       z - 0.3,
            x + 0.3, y + 1.8, z + 0.3,
            gc, gc, meteordevelopment.meteorclient.renderer.ShapeMode.Both, 0
        );
    }

    /**
     * Dondurulmuş paketleri sıfır gecikmeyle sunucuya gönder
     */
    private void flushPackets() {
        if (mc.getNetworkHandler() == null) {
            frozenPackets.clear();
            return;
        }

        if (teleportMode.get()) {
            // 0 ms gecikme ile tüm paketleri anlık gönder (2b2t uyumlu)
            while (!frozenPackets.isEmpty()) {
                PlayerMoveC2SPacket packet = frozenPackets.poll();
                if (packetDelay.get() > 0) {
                    try {
                        Thread.sleep(packetDelay.get());
                    } catch (InterruptedException ignored) {}
                }
                mc.getNetworkHandler().sendPacket(packet);
            }
        } else {
            // Sadece son konumu gönder
            frozenPackets.clear();
            if (mc.player != null) {
                mc.getNetworkHandler().sendPacket(
                    new PlayerMoveC2SPacket.Full(
                        mc.player.getX(),
                        mc.player.getY(),
                        mc.player.getZ(),
                        mc.player.getYaw(),
                        mc.player.getPitch(),
                        mc.player.isOnGround(),
                        mc.player.horizontalCollision
                    )
                );
            }
        }
    }

    public boolean isShowPacketCount() { return showPacketCount.get(); }
    public int getFrozenPacketCount() { return frozenPackets.size(); }
}