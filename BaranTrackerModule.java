package com.baranlogger.modules;

import com.baranlogger.BaranLoggerMod;
import com.baranlogger.utils.PlayerTracker;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/**
 * Baran Logger - Ana Tracker Modülü
 * Oyuncu takibi, blacklist/whitelist, uyarı sistemi
 */
public class BaranTrackerModule extends Module {

    private final SettingGroup sgGeneral   = settings.getDefaultGroup();
    private final SettingGroup sgBlacklist = settings.createGroup("Blacklist");
    private final SettingGroup sgWhitelist = settings.createGroup("Whitelist");
    private final SettingGroup sgRadar     = settings.createGroup("Radar");
    private final SettingGroup sgVisuals   = settings.createGroup("Visuals");

    // ─── General Settings ───────────────────────────────────────────────

    private final Setting<Boolean> trackAll = sgGeneral.add(new BoolSetting.Builder()
        .name("track-all")
        .description("Görüş alanındaki tüm oyuncuları takip et.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showCoords = sgGeneral.add(new BoolSetting.Builder()
        .name("show-coords")
        .description("Oyuncuların koordinatlarını panelde göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showDistance = sgGeneral.add(new BoolSetting.Builder()
        .name("show-distance")
        .description("Oyuncuların mesafesini başlarının üzerinde göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> breadcrumbsEnabled = sgGeneral.add(new BoolSetting.Builder()
        .name("breadcrumbs")
        .description("Oyuncuların hareket izlerini (breadcrumbs) göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> breadcrumbLength = sgGeneral.add(new IntSetting.Builder()
        .name("breadcrumb-length")
        .description("Breadcrumb iz uzunluğu.")
        .defaultValue(100)
        .min(10)
        .sliderMax(200)
        .build()
    );

    private final Setting<Boolean> packetTracking = sgGeneral.add(new BoolSetting.Builder()
        .name("packet-tracking")
        .description("Paket verilerinden oyuncu konumlarını yakala.")
        .defaultValue(true)
        .build()
    );

    // ─── Blacklist Settings ─────────────────────────────────────────────

    private final Setting<List<String>> blacklistPlayers = sgBlacklist.add(new StringListSetting.Builder()
        .name("blacklisted-players")
        .description("Kara listedeki oyuncu isimleri. Görünce uyarı verilir.")
        .defaultValue(new ArrayList<>())
        .build()
    );

    private final Setting<Boolean> blacklistAlert = sgBlacklist.add(new BoolSetting.Builder()
        .name("alert-on-blacklist")
        .description("Kara listedeki oyuncu göründüğünde 'Target Spotted' uyarısı ver.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> blacklistFlash = sgBlacklist.add(new BoolSetting.Builder()
        .name("screen-flash")
        .description("Kara listedeki oyuncu göründüğünde ekran kırmızı parlamalı.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> blacklistColor = sgBlacklist.add(new ColorSetting.Builder()
        .name("blacklist-color")
        .description("Kara listedeki oyuncuların ESP rengi.")
        .defaultValue(new SettingColor(255, 0, 0, 200))
        .build()
    );

    // ─── Whitelist Settings ─────────────────────────────────────────────

    private final Setting<List<String>> whitelistPlayers = sgWhitelist.add(new StringListSetting.Builder()
        .name("whitelisted-players")
        .description("Beyaz listedeki oyuncu isimleri. Güvenli oyuncular.")
        .defaultValue(new ArrayList<>())
        .build()
    );

    private final Setting<SettingColor> whitelistColor = sgWhitelist.add(new ColorSetting.Builder()
        .name("whitelist-color")
        .description("Beyaz listedeki oyuncuların ESP rengi.")
        .defaultValue(new SettingColor(0, 255, 100, 200))
        .build()
    );

    // ─── Radar Settings ─────────────────────────────────────────────────

    private final Setting<Boolean> radarEnabled = sgRadar.add(new BoolSetting.Builder()
        .name("radar-enabled")
        .description("Mini radar sistemini aktif et.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> radarRange = sgRadar.add(new DoubleSetting.Builder()
        .name("radar-range")
        .description("Radar görüş mesafesi (blok).")
        .defaultValue(64.0)
        .min(16.0)
        .sliderMax(256.0)
        .build()
    );

    private final Setting<Boolean> sneakDetect = sgRadar.add(new BoolSetting.Builder()
        .name("sneak-detect")
        .description("Sinsi yaklaşan (sneak) oyuncuları radar ile tespit et.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> sneakAlertRange = sgRadar.add(new DoubleSetting.Builder()
        .name("sneak-alert-range")
        .description("Kaçar yaklaştığında uyarı verilecek mesafe (blok).")
        .defaultValue(20.0)
        .min(5.0)
        .sliderMax(64.0)
        .build()
    );

    // ─── Visuals Settings ────────────────────────────────────────────────

    private final Setting<SettingColor> normalColor = sgVisuals.add(new ColorSetting.Builder()
        .name("normal-color")
        .description("Normal oyuncuların ESP rengi (sarı).")
        .defaultValue(new SettingColor(255, 215, 0, 200))
        .build()
    );

    private final Setting<SettingColor> breadcrumbColor = sgVisuals.add(new ColorSetting.Builder()
        .name("breadcrumb-color")
        .description("Breadcrumb iz rengi.")
        .defaultValue(new SettingColor(255, 165, 0, 150))
        .build()
    );

    // ─── State ──────────────────────────────────────────────────────────

    private final PlayerTracker tracker = PlayerTracker.getInstance();

    // Blacklist alert flash state
    public static boolean flashActive = false;
    public static long flashStartTime = 0;
    public static String flashTarget = "";
    private static final long FLASH_DURATION = 2000L;

    // Sneak alert state
    public static boolean sneakAlertActive = false;
    public static String sneakAlertPlayer = "";

    public BaranTrackerModule() {
        super(BaranLoggerMod.CATEGORY, "baran-tracker",
            "🎯 Baran Logger - Oyuncu Tracker, Blacklist/Whitelist, Radar sistemi.");
    }

    @Override
    public void onActivate() {
        BaranLoggerMod.LOGGER.info("[Baran Tracker] Aktif edildi - Mio'nun Güvencesi!");
        syncLists();
    }

    @Override
    public void onDeactivate() {
        tracker.reset();
        flashActive = false;
        sneakAlertActive = false;
    }

    /**
     * Her tick güncelleme
     */
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;

        syncLists();

        // Görüş alanındaki oyuncuları takip et
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            if (player.isRemoved()) continue;

            UUID uuid = player.getUuid();
            String name = player.getName().getString();
            Vec3d pos = player.getPos();

            tracker.updatePlayer(uuid, name, pos);

            // Blacklist kontrolü
            if (tracker.isBlacklisted(name)) {
                triggerBlacklistAlert(name);
            }

            // Sneak tespit
            if (sneakDetect.get() && player.isSneaking()) {
                double dist = mc.player.getPos().distanceTo(pos);
                if (dist <= sneakAlertRange.get()) {
                    triggerSneakAlert(name);
                }
            }
        }

        // Flash süresi bitti mi?
        if (flashActive && System.currentTimeMillis() - flashStartTime > FLASH_DURATION) {
            flashActive = false;
        }

        // Sneak alert süresi
        if (sneakAlertActive && System.currentTimeMillis() - flashStartTime > FLASH_DURATION) {
            sneakAlertActive = false;
        }
    }

    /**
     * Paket dinleme - sunucu tarafındaki oyuncu verilerini yakala
     */
    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (!packetTracking.get()) return;

        // Oyuncu listesi paketi
        if (event.packet instanceof PlayerListS2CPacket packet) {
            // Oyuncu giriş/çıkış bilgilerini logla
            BaranLoggerMod.LOGGER.debug("[Baran Tracker] PlayerList paketi alındı.");
        }

        // Oyuncu ayrılma paketi
        if (event.packet instanceof PlayerRemoveS2CPacket packet) {
            for (UUID uuid : packet.profileIds()) {
                tracker.removePlayer(uuid);
                BaranLoggerMod.LOGGER.info("[Baran Tracker] Oyuncu ayrıldı: " + uuid);
            }
        }
    }

    /**
     * 3D render - breadcrumbs çizgilerini çiz
     */
    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!isActive()) return;
        if (!breadcrumbsEnabled.get()) return;
        if (mc.world == null) return;

        for (Map.Entry<UUID, Vec3d> entry : tracker.getAllPlayers().entrySet()) {
            UUID uuid = entry.getKey();
            String name = tracker.getPlayerName(uuid);

            List<Vec3d> crumbs = tracker.getBreadcrumbs(uuid);
            if (crumbs.size() < 2) continue;

            Color lineColor = getCrumbColor(name);

            // Breadcrumb çizgilerini render et
            for (int i = 0; i < crumbs.size() - 1; i++) {
                Vec3d from = crumbs.get(i);
                Vec3d to = crumbs.get(i + 1);

                // Alfa değerini mesafeye göre ayarla (eski izler daha soluk)
                float alpha = (float) i / crumbs.size();
                Color fadedColor = new Color(lineColor.r, lineColor.g, lineColor.b,
                    (int)(lineColor.a * alpha));

                event.renderer.line(
                    (float) from.x, (float) from.y + 0.1f, (float) from.z,
                    (float) to.x,   (float) to.y + 0.1f,   (float) to.z,
                    fadedColor
                );
            }
        }
    }

    // ─── Helpers ────────────────────────────────────────────────────────

    private void triggerBlacklistAlert(String name) {
        if (!blacklistAlert.get()) return;
        if (flashTarget.equals(name) && flashActive) return; // Tekrar uyarma

        flashActive = true;
        flashStartTime = System.currentTimeMillis();
        flashTarget = name;

        if (mc.player != null) {
            mc.player.sendMessage(
                net.minecraft.text.Text.literal(
                    "§c§l⚠ TARGET SPOTTED: §f" + name + " §c§l⚠"
                ), false
            );
        }
        BaranLoggerMod.LOGGER.warn("[Baran Tracker] ⚠ TARGET SPOTTED: " + name);
    }

    private void triggerSneakAlert(String name) {
        if (sneakAlertActive && sneakAlertPlayer.equals(name)) return;

        sneakAlertActive = true;
        sneakAlertPlayer = name;

        if (mc.player != null) {
            mc.player.sendMessage(
                net.minecraft.text.Text.literal(
                    "§e§l🔍 SNEAK DETECTED: §f" + name + " §e§l yaklaşıyor!"
                ), false
            );
        }
        BaranLoggerMod.LOGGER.warn("[Baran Tracker] Sneak tespit: " + name);
    }

    private void syncLists() {
        // Blacklist senkronize et
        for (String name : blacklistPlayers.get()) {
            tracker.addToBlacklist(name);
        }
        // Whitelist senkronize et
        for (String name : whitelistPlayers.get()) {
            tracker.addToWhitelist(name);
        }
    }

    private Color getCrumbColor(String name) {
        if (tracker.isBlacklisted(name)) {
            return new Color(blacklistColor.get().r, blacklistColor.get().g,
                blacklistColor.get().b, blacklistColor.get().a);
        } else if (tracker.isWhitelisted(name)) {
            return new Color(whitelistColor.get().r, whitelistColor.get().g,
                whitelistColor.get().b, whitelistColor.get().a);
        }
        return new Color(breadcrumbColor.get().r, breadcrumbColor.get().g,
            breadcrumbColor.get().b, breadcrumbColor.get().a);
    }

    // ─── Public Getters ─────────────────────────────────────────────────

    public PlayerTracker getTracker() { return tracker; }
    public boolean isRadarEnabled() { return radarEnabled.get(); }
    public double getRadarRange() { return radarRange.get(); }
    public Color getNormalColor() {
        return new Color(normalColor.get().r, normalColor.get().g,
            normalColor.get().b, normalColor.get().a);
    }
    public Color getBlacklistColor() {
        return new Color(blacklistColor.get().r, blacklistColor.get().g,
            blacklistColor.get().b, blacklistColor.get().a);
    }
    public Color getWhitelistColor() {
        return new Color(whitelistColor.get().r, whitelistColor.get().g,
            whitelistColor.get().b, whitelistColor.get().a);
    }
    public boolean isShowDistance() { return showDistance.get(); }
    public boolean isShowCoords() { return showCoords.get(); }
    public boolean isFlashEnabled() { return blacklistFlash.get(); }
}