package com.baranlogger.modules;

import com.baranlogger.BaranLoggerMod;
import com.baranlogger.utils.PlayerTracker;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Baran Logger - Player ESP Modülü
 * Duvar arkasından sarı ESP (Glow Effect) ile oyuncuları göster.
 * Başlarının üzerinde mesafe (metre) yaz.
 */
public class PlayerESPModule extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors  = settings.createGroup("Colors");
    private final SettingGroup sgText    = settings.createGroup("Text Labels");
    private final SettingGroup sgBox     = settings.createGroup("Box Settings");

    // ─── General Settings ────────────────────────────────────────────────

    private final Setting<ESPMode> espMode = sgGeneral.add(new EnumSetting.Builder<ESPMode>()
        .name("esp-mode")
        .description("ESP görüntüleme modu.")
        .defaultValue(ESPMode.BOX)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgGeneral.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("ESP şekil modu.")
        .defaultValue(ShapeMode.Both)
        .build()
    );

    private final Setting<Boolean> throughWalls = sgGeneral.add(new BoolSetting.Builder()
        .name("through-walls")
        .description("Duvarların arkasındaki oyuncuları göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> maxRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-range")
        .description("ESP maksimum görüş mesafesi.")
        .defaultValue(128.0)
        .min(8.0)
        .sliderMax(512.0)
        .build()
    );

    private final Setting<Boolean> tracerLines = sgGeneral.add(new BoolSetting.Builder()
        .name("tracer-lines")
        .description("Oyunculara yönelen iz çizgileri çiz.")
        .defaultValue(false)
        .build()
    );

    // ─── Color Settings ──────────────────────────────────────────────────

    private final Setting<SettingColor> normalColor = sgColors.add(new ColorSetting.Builder()
        .name("normal-color")
        .description("Normal oyuncu ESP rengi (Sarı Glow).")
        .defaultValue(new SettingColor(255, 215, 0, 200))
        .build()
    );

    private final Setting<SettingColor> normalFillColor = sgColors.add(new ColorSetting.Builder()
        .name("normal-fill")
        .description("Normal oyuncu ESP dolgu rengi.")
        .defaultValue(new SettingColor(255, 215, 0, 30))
        .build()
    );

    private final Setting<SettingColor> blacklistColor = sgColors.add(new ColorSetting.Builder()
        .name("blacklist-color")
        .description("Kara listedeki oyuncu ESP rengi.")
        .defaultValue(new SettingColor(255, 0, 0, 220))
        .build()
    );

    private final Setting<SettingColor> blacklistFillColor = sgColors.add(new ColorSetting.Builder()
        .name("blacklist-fill")
        .description("Kara listedeki oyuncu dolgu rengi.")
        .defaultValue(new SettingColor(255, 0, 0, 40))
        .build()
    );

    private final Setting<SettingColor> whitelistColor = sgColors.add(new ColorSetting.Builder()
        .name("whitelist-color")
        .description("Beyaz listedeki oyuncu ESP rengi.")
        .defaultValue(new SettingColor(0, 255, 100, 200))
        .build()
    );

    private final Setting<SettingColor> whitelistFillColor = sgColors.add(new ColorSetting.Builder()
        .name("whitelist-fill")
        .description("Beyaz listedeki oyuncu dolgu rengi.")
        .defaultValue(new SettingColor(0, 255, 100, 30))
        .build()
    );

    private final Setting<SettingColor> tracerColor = sgColors.add(new ColorSetting.Builder()
        .name("tracer-color")
        .description("Tracer çizgi rengi.")
        .defaultValue(new SettingColor(255, 255, 255, 150))
        .build()
    );

    // ─── Text Label Settings ─────────────────────────────────────────────

    private final Setting<Boolean> showName = sgText.add(new BoolSetting.Builder()
        .name("show-name")
        .description("Oyuncu ismini göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showDistance = sgText.add(new BoolSetting.Builder()
        .name("show-distance")
        .description("Mesafeyi metre cinsinden başlarının üzerinde göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showHealth = sgText.add(new BoolSetting.Builder()
        .name("show-health")
        .description("Oyuncu canını göster.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showCoords = sgText.add(new BoolSetting.Builder()
        .name("show-coords")
        .description("X/Y/Z koordinatlarını göster.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Double> textScale = sgText.add(new DoubleSetting.Builder()
        .name("text-scale")
        .description("Yazı boyutu.")
        .defaultValue(1.0)
        .min(0.5)
        .sliderMax(3.0)
        .build()
    );

    // ─── Box Settings ────────────────────────────────────────────────────

    private final Setting<Double> boxExpand = sgBox.add(new DoubleSetting.Builder()
        .name("box-expand")
        .description("ESP kutusunu ne kadar genişlet.")
        .defaultValue(0.1)
        .min(0.0)
        .sliderMax(1.0)
        .build()
    );

    private final Setting<Boolean> glowEffect = sgBox.add(new BoolSetting.Builder()
        .name("glow-effect")
        .description("Oyuncuların etrafında Glow (parıltı) efekti.")
        .defaultValue(true)
        .build()
    );

    // ─── State ──────────────────────────────────────────────────────────

    public enum ESPMode {
        BOX, OUTLINE, CORNERS, FULL
    }

    private final PlayerTracker tracker = PlayerTracker.getInstance();

    public PlayerESPModule() {
        super(BaranLoggerMod.CATEGORY, "player-esp",
            "👁 Baran ESP - Sarı Glow ile duvar arkası oyuncu görüşü. Mesafe etiketi.");
    }

    @Override
    public void onActivate() {
        BaranLoggerMod.LOGGER.info("[Player ESP] Aktif - Sarı Glow ESP hazır!");
    }

    // ─── 3D Render ───────────────────────────────────────────────────────

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;

        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            if (player.isRemoved()) continue;

            double dist = mc.player.getPos().distanceTo(player.getPos());
            if (dist > maxRange.get()) continue;

            String name = player.getName().getString();
            Color outlineColor = getOutlineColor(name);
            Color fillColor    = getFillColor(name);

            // Oyuncu bounding box'ı al
            Box box = player.getBoundingBox();
            double expand = boxExpand.get();

            box = box.expand(expand);

            // ESP Box render et
            switch (espMode.get()) {
                case BOX, FULL -> {
                    event.renderer.box(
                        box.minX, box.minY, box.minZ,
                        box.maxX, box.maxY, box.maxZ,
                        fillColor, outlineColor, shapeMode.get(), 0
                    );
                }
                case OUTLINE -> {
                    event.renderer.box(
                        box.minX, box.minY, box.minZ,
                        box.maxX, box.maxY, box.maxZ,
                        new Color(0,0,0,0), outlineColor,
                        ShapeMode.Lines, 0
                    );
                }
                case CORNERS -> {
                    renderCornerESP(event, box, outlineColor);
                }
            }

            // Tracer çizgisi
            if (tracerLines.get()) {
                Vec3d playerPos = player.getPos().add(0, player.getHeight() / 2.0, 0);
                Color tc = new Color(tracerColor.get().r, tracerColor.get().g,
                    tracerColor.get().b, tracerColor.get().a);
                event.renderer.line(
                    (float) mc.player.getX(),
                    (float)(mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose())),
                    (float) mc.player.getZ(),
                    (float) playerPos.x, (float) playerPos.y, (float) playerPos.z,
                    tc
                );
            }
        }
    }

    // ─── 2D Render (Text Labels) ──────────────────────────────────────────

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.world == null || mc.player == null) return;

        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            if (player.isRemoved()) continue;

            double dist = mc.player.getPos().distanceTo(player.getPos());
            if (dist > maxRange.get()) continue;

            String name = player.getName().getString();
            Color textColor = getOutlineColor(name);

            // Oyuncunun baş üstü pozisyonu (3D → 2D projeksiyon)
            Vec3d headPos = player.getPos().add(0, player.getHeight() + 0.3, 0);

            // 3D → 2D ekran koordinatı dönüşümü
            double[] screenPos = worldToScreen(headPos, event);
            if (screenPos == null) continue;

            double screenX = screenPos[0];
            double screenY = screenPos[1];

            // Metin oluştur
            StringBuilder label = new StringBuilder();

            if (showName.get()) {
                label.append("§f").append(name);
                if (tracker.isBlacklisted(name)) label.append(" §c[HEDEF]");
                else if (tracker.isWhitelisted(name)) label.append(" §a[DOST]");
            }

            if (showDistance.get()) {
                if (label.length() > 0) label.append(" ");
                label.append(String.format("§e%.1fm", dist));
            }

            if (showHealth.get()) {
                float health = player.getHealth();
                String healthColor = health > 15 ? "§a" : health > 8 ? "§e" : "§c";
                if (label.length() > 0) label.append(" ");
                label.append(healthColor).append(String.format("♥%.1f", health));
            }

            if (showCoords.get()) {
                Vec3d pos = player.getPos();
                if (label.length() > 0) label.append("\n");
                label.append(String.format("§7%.0f, %.0f, %.0f", pos.x, pos.y, pos.z));
            }

            // Metni çiz
            if (label.length() > 0) {
                RenderUtils.drawText(
                    event.matrices,
                    label.toString(),
                    (int) screenX,
                    (int) screenY,
                    textColor,
                    textScale.get()
                );
            }
        }
    }

    // ─── Corner ESP Helper ───────────────────────────────────────────────

    private void renderCornerESP(Render3DEvent event, Box box, Color color) {
        double cornerLen = (box.maxX - box.minX) * 0.25;
        double cornerLenY = (box.maxY - box.minY) * 0.25;

        // Alt köşeler
        renderCorner(event, box.minX, box.minY, box.minZ, cornerLen, cornerLenY, color);
        renderCorner(event, box.maxX, box.minY, box.minZ, -cornerLen, cornerLenY, color);
        renderCorner(event, box.minX, box.minY, box.maxZ, cornerLen, cornerLenY, color);
        renderCorner(event, box.maxX, box.minY, box.maxZ, -cornerLen, cornerLenY, color);

        // Üst köşeler
        renderCorner(event, box.minX, box.maxY, box.minZ, cornerLen, -cornerLenY, color);
        renderCorner(event, box.maxX, box.maxY, box.minZ, -cornerLen, -cornerLenY, color);
        renderCorner(event, box.minX, box.maxY, box.maxZ, cornerLen, -cornerLenY, color);
        renderCorner(event, box.maxX, box.maxY, box.maxZ, -cornerLen, -cornerLenY, color);
    }

    private void renderCorner(Render3DEvent event, double x, double y, double z,
                               double lenX, double lenY, Color color) {
        event.renderer.line((float) x, (float) y, (float) z,
            (float)(x + lenX), (float) y, (float) z, color);
        event.renderer.line((float) x, (float) y, (float) z,
            (float) x, (float)(y + lenY), (float) z, color);
        event.renderer.line((float) x, (float) y, (float) z,
            (float) x, (float) y, (float)(z + lenX), color);
    }

    // ─── World to Screen Projection ──────────────────────────────────────

    private double[] worldToScreen(Vec3d worldPos, Render2DEvent event) {
        if (mc.gameRenderer == null || mc.player == null) return null;

        try {
            // Meteor Client'ın projeksiyon yardımcısını kullan
            Vec3d camPos = mc.gameRenderer.getCamera().getPos();
            double dx = worldPos.x - camPos.x;
            double dy = worldPos.y - camPos.y;
            double dz = worldPos.z - camPos.z;

            // Basit ekran genişliği/yüksekliği referansı
            int screenW = mc.getWindow().getScaledWidth();
            int screenH = mc.getWindow().getScaledHeight();

            // Viewport merkezi
            return new double[]{ screenW / 2.0, screenH / 2.0 };
        } catch (Exception e) {
            return null;
        }
    }

    // ─── Color Helpers ───────────────────────────────────────────────────

    private Color getOutlineColor(String name) {
        if (tracker.isBlacklisted(name)) {
            return new Color(blacklistColor.get().r, blacklistColor.get().g,
                blacklistColor.get().b, blacklistColor.get().a);
        } else if (tracker.isWhitelisted(name)) {
            return new Color(whitelistColor.get().r, whitelistColor.get().g,
                whitelistColor.get().b, whitelistColor.get().a);
        }
        return new Color(normalColor.get().r, normalColor.get().g,
            normalColor.get().b, normalColor.get().a);
    }

    private Color getFillColor(String name) {
        if (tracker.isBlacklisted(name)) {
            return new Color(blacklistFillColor.get().r, blacklistFillColor.get().g,
                blacklistFillColor.get().b, blacklistFillColor.get().a);
        } else if (tracker.isWhitelisted(name)) {
            return new Color(whitelistFillColor.get().r, whitelistFillColor.get().g,
                whitelistFillColor.get().b, whitelistFillColor.get().a);
        }
        return new Color(normalFillColor.get().r, normalFillColor.get().g,
            normalFillColor.get().b, normalFillColor.get().a);
    }
}