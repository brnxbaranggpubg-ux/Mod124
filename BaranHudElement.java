package com.baranlogger.hud;

import com.baranlogger.modules.AntiStaffModule;
import com.baranlogger.modules.BaranTrackerModule;
import com.baranlogger.modules.BlinkModule;
import com.baranlogger.modules.PacketLoggerModule;
import com.baranlogger.utils.PlayerTracker;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;

/**
 * Baran Logger - HUD Paneli
 * Minimalist, şeffaf panel. Envanter ekranında zırh slotlarının yanında.
 * Oyuncu listesi, radar, blink durumu, packet sayısı gösterir.
 */
public class BaranHudElement extends HudElement {

    public static final HudElementInfo<BaranHudElement> INFO =
        new HudElementInfo<>(
            meteordevelopment.meteorclient.systems.hud.Hud.GROUP,
            "baran-panel",
            "🎯 Baran Logger - Ana Panel. Tracker, Radar, Blink durumu.",
            BaranHudElement::new
        );

    // ─── Settings ────────────────────────────────────────────────────────

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors  = settings.createGroup("Colors");

    private final Setting<Boolean> showRadar = sgGeneral.add(new BoolSetting.Builder()
        .name("show-radar")
        .description("Mini radar göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showPlayerList = sgGeneral.add(new BoolSetting.Builder()
        .name("show-player-list")
        .description("Aktif oyuncu listesini göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showBlinkStatus = sgGeneral.add(new BoolSetting.Builder()
        .name("show-blink-status")
        .description("Blink durumunu göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showPacketStats = sgGeneral.add(new BoolSetting.Builder()
        .name("show-packet-stats")
        .description("Paket istatistiklerini göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showStaffAlert = sgGeneral.add(new BoolSetting.Builder()
        .name("show-staff-alert")
        .description("Staff uyarısını göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> panelOpacity = sgGeneral.add(new DoubleSetting.Builder()
        .name("opacity")
        .description("Panel şeffaflığı.")
        .defaultValue(0.75)
        .min(0.1)
        .sliderMax(1.0)
        .build()
    );

    private final Setting<Integer> maxPlayersShown = sgGeneral.add(new IntSetting.Builder()
        .name("max-players-shown")
        .description("Panelde gösterilecek maksimum oyuncu sayısı.")
        .defaultValue(8)
        .min(1)
        .sliderMax(20)
        .build()
    );

    private final Setting<Integer> radarSize = sgGeneral.add(new IntSetting.Builder()
        .name("radar-size")
        .description("Radar boyutu (piksel).")
        .defaultValue(80)
        .min(40)
        .sliderMax(160)
        .build()
    );

    // ─── Color Settings ──────────────────────────────────────────────────

    private final Setting<SettingColor> bgColor = sgColors.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Panel arka plan rengi.")
        .defaultValue(new SettingColor(10, 10, 10, 160))
        .build()
    );

    private final Setting<SettingColor> borderColor = sgColors.add(new ColorSetting.Builder()
        .name("border-color")
        .description("Panel kenar rengi.")
        .defaultValue(new SettingColor(255, 215, 0, 200))
        .build()
    );

    private final Setting<SettingColor> titleColor = sgColors.add(new ColorSetting.Builder()
        .name("title-color")
        .description("Başlık rengi.")
        .defaultValue(new SettingColor(255, 215, 0, 255))
        .build()
    );

    private final Setting<SettingColor> normalPlayerColor = sgColors.add(new ColorSetting.Builder()
        .name("normal-player-color")
        .description("Normal oyuncu rengi.")
        .defaultValue(new SettingColor(255, 255, 255, 220))
        .build()
    );

    private final Setting<SettingColor> blacklistPlayerColor = sgColors.add(new ColorSetting.Builder()
        .name("blacklist-player-color")
        .description("Kara listedeki oyuncu rengi.")
        .defaultValue(new SettingColor(255, 60, 60, 255))
        .build()
    );

    private final Setting<SettingColor> whitelistPlayerColor = sgColors.add(new ColorSetting.Builder()
        .name("whitelist-player-color")
        .description("Beyaz listedeki oyuncu rengi.")
        .defaultValue(new SettingColor(60, 255, 100, 255))
        .build()
    );

    private final Setting<SettingColor> blinkActiveColor = sgColors.add(new ColorSetting.Builder()
        .name("blink-active-color")
        .description("Blink aktif rengi.")
        .defaultValue(new SettingColor(100, 180, 255, 255))
        .build()
    );

    private final Setting<SettingColor> radarSelfColor = sgColors.add(new ColorSetting.Builder()
        .name("radar-self-color")
        .description("Radarda kendi konumunun rengi.")
        .defaultValue(new SettingColor(0, 200, 255, 255))
        .build()
    );

    private final Setting<SettingColor> radarEnemyColor = sgColors.add(new ColorSetting.Builder()
        .name("radar-enemy-color")
        .description("Radarda düşman rengi.")
        .defaultValue(new SettingColor(255, 60, 60, 255))
        .build()
    );

    private final Setting<SettingColor> radarFriendColor = sgColors.add(new ColorSetting.Builder()
        .name("radar-friend-color")
        .description("Radarda dost rengi.")
        .defaultValue(new SettingColor(60, 255, 100, 255))
        .build()
    );

    // ─── State ──────────────────────────────────────────────────────────

    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private final PlayerTracker tracker = PlayerTracker.getInstance();

    // Kırmızı flash animasyonu
    private long flashTimer = 0;
    private boolean flashToggle = false;

    public BaranHudElement() {
        super(INFO);
    }

    @Override
    public void render(HudRenderer renderer) {
        double x = this.x;
        double y = this.y;
        double panelWidth = 200;

        // ─── Başlık ─────────────────────────────────────────────────────

        int alpha = (int)(panelOpacity.get() * 255);
        Color bg = new Color(bgColor.get().r, bgColor.get().g, bgColor.get().b, alpha);
        Color border = new Color(borderColor.get().r, borderColor.get().g, borderColor.get().b, 200);
        Color title = new Color(titleColor.get().r, titleColor.get().g, titleColor.get().b, 255);

        // Panel arka planı
        renderer.quad(x, y, panelWidth, 16, bg);
        // Üst kenar
        renderer.quad(x, y, panelWidth, 1, border);
        // Sol kenar
        renderer.quad(x, y, 1, 200, border);
        // Sağ kenar
        renderer.quad(x + panelWidth - 1, y, 1, 200, border);

        // Başlık yazısı
        renderer.text("⚡ BARAN LOGGER", x + 6, y + 4, title, false);
        renderer.text("v1.0 | Mio'nun Güvencesi", x + 6, y + 14, new Color(180,180,180,200), false);

        double curY = y + 28;

        // ─── Staff / Blacklist Uyarısı ──────────────────────────────────

        if (showStaffAlert.get()) {
            // Blacklist flash
            if (BaranTrackerModule.flashActive) {
                long now = System.currentTimeMillis();
                if (now - flashTimer > 300) {
                    flashToggle = !flashToggle;
                    flashTimer = now;
                }
                if (flashToggle) {
                    Color flashBg = new Color(200, 0, 0, 180);
                    renderer.quad(x, curY, panelWidth, 18, flashBg);
                }
                renderer.text("⚠ TARGET: " + BaranTrackerModule.flashTarget,
                    x + 6, curY + 4, new Color(255, 80, 80, 255), false);
                curY += 20;
            }

            // Staff uyarısı
            if (AntiStaffModule.panicActive) {
                renderer.quad(x, curY, panelWidth, 18, new Color(150, 0, 150, 160));
                renderer.text("🚨 PANİK MODU AKTİF!", x + 6, curY + 4,
                    new Color(255, 100, 255, 255), false);
                curY += 20;
            }

            // Sneak alert
            if (BaranTrackerModule.sneakAlertActive) {
                renderer.text("🔍 SNEAK: " + BaranTrackerModule.sneakAlertPlayer,
                    x + 6, curY + 4, new Color(255, 200, 0, 255), false);
                curY += 14;
            }
        }

        // ─── Blink Durumu ───────────────────────────────────────────────

        if (showBlinkStatus.get()) {
            BlinkModule blinkModule = Modules.get().get(BlinkModule.class);
            if (blinkModule != null) {
                renderer.quad(x, curY, panelWidth, 1, new Color(60,60,60,120));
                curY += 3;

                if (blinkModule.isActive()) {
                    Color blinkColor = new Color(
                        blinkActiveColor.get().r, blinkActiveColor.get().g,
                        blinkActiveColor.get().b, blinkActiveColor.get().a
                    );
                    renderer.text("❄ BLINK: AKTİF  [" + BlinkModule.packetCount + " PKT]",
                        x + 6, curY, blinkColor, false);
                } else {
                    renderer.text("❄ BLINK: Kapalı", x + 6, curY,
                        new Color(120, 120, 120, 180), false);
                }
                curY += 14;
            }
        }

        // ─── Paket İstatistikleri ────────────────────────────────────────

        if (showPacketStats.get()) {
            PacketLoggerModule pktModule = Modules.get().get(PacketLoggerModule.class);
            if (pktModule != null && pktModule.isActive()) {
                renderer.quad(x, curY, panelWidth, 1, new Color(60,60,60,120));
                curY += 3;
                renderer.text("📦 PKT IN: " + pktModule.getIncomingCount() +
                    "  OUT: " + pktModule.getOutgoingCount(),
                    x + 6, curY, new Color(180, 220, 255, 220), false);
                curY += 14;
            }
        }

        // ─── Oyuncu Listesi ─────────────────────────────────────────────

        if (showPlayerList.get() && mc.world != null && mc.player != null) {
            renderer.quad(x, curY, panelWidth, 1, new Color(60,60,60,120));
            curY += 3;

            renderer.text("👥 OYUNCULAR [" + tracker.getTrackedPlayerCount() + "]",
                x + 6, curY, title, false);
            curY += 14;

            int shown = 0;
            for (Map.Entry<UUID, Vec3d> entry : tracker.getAllPlayers().entrySet()) {
                if (shown >= maxPlayersShown.get()) break;

                UUID uuid = entry.getKey();
                String name = tracker.getPlayerName(uuid);
                double dist = tracker.getDistanceTo(uuid);
                Vec3d pos = entry.getValue();

                Color playerColor;
                String prefix = "  ";
                if (tracker.isBlacklisted(name)) {
                    playerColor = new Color(blacklistPlayerColor.get().r,
                        blacklistPlayerColor.get().g, blacklistPlayerColor.get().b, 255);
                    prefix = "⚠ ";
                } else if (tracker.isWhitelisted(name)) {
                    playerColor = new Color(whitelistPlayerColor.get().r,
                        whitelistPlayerColor.get().g, whitelistPlayerColor.get().b, 255);
                    prefix = "✓ ";
                } else {
                    playerColor = new Color(normalPlayerColor.get().r,
                        normalPlayerColor.get().g, normalPlayerColor.get().b, 220);
                }

                String distStr = dist >= 0 ? String.format("%.0fm", dist) : "?m";
                String label = prefix + name + " §7" + distStr;

                renderer.text(label, x + 6, curY, playerColor, false);
                curY += 12;
                shown++;
            }
        }

        // ─── Radar ──────────────────────────────────────────────────────

        if (showRadar.get() && mc.world != null && mc.player != null) {
            renderer.quad(x, curY, panelWidth, 1, new Color(60,60,60,120));
            curY += 3;

            renderer.text("📡 RADAR", x + 6, curY, title, false);
            curY += 14;

            int rSize = radarSize.get();
            double rX = x + (panelWidth - rSize) / 2.0;
            double rY = curY;

            // Radar arka planı
            renderer.quad(rX, rY, rSize, rSize, new Color(5, 15, 5, 200));

            // Radar çerçevesi
            renderer.quad(rX, rY, rSize, 1, new Color(0, 180, 0, 180));
            renderer.quad(rX, rY + rSize - 1, rSize, 1, new Color(0, 180, 0, 180));
            renderer.quad(rX, rY, 1, rSize, new Color(0, 180, 0, 180));
            renderer.quad(rX + rSize - 1, rY, 1, rSize, new Color(0, 180, 0, 180));

            // Radar merkez çizgileri (artı işareti)
            renderer.quad(rX + rSize / 2.0 - 0.5, rY, 1, rSize, new Color(0, 100, 0, 100));
            renderer.quad(rX, rY + rSize / 2.0 - 0.5, rSize, 1, new Color(0, 100, 0, 100));

            // Kendin - merkez nokta
            Color selfColor = new Color(radarSelfColor.get().r, radarSelfColor.get().g,
                radarSelfColor.get().b, radarSelfColor.get().a);
            renderer.quad(rX + rSize / 2.0 - 2, rY + rSize / 2.0 - 2, 4, 4, selfColor);

            // Oyuncuları radar üzerinde göster
            BaranTrackerModule trackerModule = Modules.get().get(BaranTrackerModule.class);
            double radarRange = trackerModule != null ? trackerModule.getRadarRange() : 64.0;

            Vec3d selfPos = mc.player.getPos();
            float selfYaw = mc.player.getYaw();
            double radYaw = Math.toRadians(selfYaw);

            for (Map.Entry<UUID, Vec3d> entry : tracker.getAllPlayers().entrySet()) {
                UUID uuid = entry.getKey();
                Vec3d pos = entry.getValue();
                String name = tracker.getPlayerName(uuid);

                double dx = pos.x - selfPos.x;
                double dz = pos.z - selfPos.z;
                double dist = Math.sqrt(dx * dx + dz * dz);

                if (dist > radarRange) continue;

                // Rotasyona göre dönüştür
                double rotX = dx * Math.cos(radYaw) - dz * Math.sin(radYaw);
                double rotZ = dx * Math.sin(radYaw) + dz * Math.cos(radYaw);

                // Radar koordinatlarına ölçekle
                double scale = (rSize / 2.0) / radarRange;
                double dotX = rX + rSize / 2.0 + rotX * scale;
                double dotZ = rY + rSize / 2.0 + rotZ * scale;

                // Sınır kontrolü
                if (dotX < rX + 2 || dotX > rX + rSize - 4 ||
                    dotZ < rY + 2 || dotZ > rY + rSize - 4) continue;

                Color dotColor;
                if (tracker.isBlacklisted(name)) {
                    dotColor = new Color(radarEnemyColor.get().r, radarEnemyColor.get().g,
                        radarEnemyColor.get().b, radarEnemyColor.get().a);
                } else if (tracker.isWhitelisted(name)) {
                    dotColor = new Color(radarFriendColor.get().r, radarFriendColor.get().g,
                        radarFriendColor.get().b, radarFriendColor.get().a);
                } else {
                    dotColor = new Color(255, 215, 0, 220); // Sarı - normal
                }

                renderer.quad(dotX - 2, dotZ - 2, 4, 4, dotColor);
            }

            curY += rSize + 4;
        }

        // ─── Alt Kenar ──────────────────────────────────────────────────

        renderer.quad(x, curY, panelWidth, 1, border);

        // Panel toplam yüksekliğini güncelle
        this.setSize(panelWidth, curY - y + 2);
    }

    @Override
    public void renderPlaceholder(HudRenderer renderer) {
        // Editor modunda placeholder göster
        renderer.quad(x, y, 200, 120,
            new Color(10, 10, 10, 160));
        renderer.text("⚡ BARAN LOGGER PANEL", x + 6, y + 10,
            new Color(255, 215, 0, 255), false);
        renderer.text("Tracker | Radar | Blink | ESP", x + 6, y + 26,
            new Color(200, 200, 200, 200), false);
        renderer.text("Mio'nun Güvencesi 💛", x + 6, y + 42,
            new Color(255, 180, 0, 200), false);
        this.setSize(200, 60);
    }
}