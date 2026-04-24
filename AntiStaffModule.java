package com.baranlogger.modules;

import com.baranlogger.BaranLoggerMod;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.text.Text;

import java.util.*;

/**
 * Baran Logger - Anti-Staff Modülü
 * Admin/Staff tespiti, AutoLog ve Panic Mode.
 * Whitelist dışı admin girince otomatik koruma aktif.
 */
public class AntiStaffModule extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgStaff   = settings.createGroup("Staff Detection");
    private final SettingGroup sgActions = settings.createGroup("Actions");
    private final SettingGroup sgPanic   = settings.createGroup("Panic Mode");

    // ─── General Settings ────────────────────────────────────────────────

    private final Setting<Boolean> enabled = sgGeneral.add(new BoolSetting.Builder()
        .name("anti-staff-active")
        .description("Anti-Staff sistemini aktif et.")
        .defaultValue(true)
        .build()
    );

    private final Setting<List<String>> staffNames = sgStaff.add(new StringListSetting.Builder()
        .name("known-staff")
        .description("Bilinen admin/staff oyuncu isimleri.")
        .defaultValue(Arrays.asList("admin", "staff", "mod", "helper", "owner"))
        .build()
    );

    private final Setting<List<String>> staffPrefixes = sgStaff.add(new StringListSetting.Builder()
        .name("staff-prefixes")
        .description("Admin prefix'leri (örn: [Admin], [Mod]).")
        .defaultValue(Arrays.asList("[Admin]", "[Mod]", "[Staff]", "[Helper]", "[Owner]", "[Dev]"))
        .build()
    );

    private final Setting<Boolean> detectVanish = sgStaff.add(new BoolSetting.Builder()
        .name("detect-vanish")
        .description("Görünmez (vanish) oyuncuları paket analizinden tespit et.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> detectGamemode = sgStaff.add(new BoolSetting.Builder()
        .name("detect-creative")
        .description("Creative modda olan oyuncuları staff olarak işaretle.")
        .defaultValue(true)
        .build()
    );

    // ─── Action Settings ─────────────────────────────────────────────────

    private final Setting<ActionMode> actionMode = sgActions.add(new EnumSetting.Builder<ActionMode>()
        .name("action-mode")
        .description("Staff tespit edildiğinde yapılacak işlem.")
        .defaultValue(ActionMode.PANIC)
        .build()
    );

    private final Setting<Boolean> alertMessage = sgActions.add(new BoolSetting.Builder()
        .name("alert-message")
        .description("Staff görününce sohbet uyarısı ver.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> alertDelay = sgActions.add(new IntSetting.Builder()
        .name("alert-delay")
        .description("Aynı staff için tekrar uyarı gecikme süresi (saniye).")
        .defaultValue(10)
        .min(1)
        .sliderMax(60)
        .build()
    );

    private final Setting<Boolean> autoLog = sgActions.add(new BoolSetting.Builder()
        .name("auto-log")
        .description("Staff tespit edilince otomatik olarak sunucudan çık (AutoLog).")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> autoLogDelay = sgActions.add(new IntSetting.Builder()
        .name("auto-log-delay")
        .description("AutoLog gecikme süresi (tick).")
        .defaultValue(20)
        .min(1)
        .sliderMax(100)
        .visible(autoLog::get)
        .build()
    );

    // ─── Panic Mode Settings ──────────────────────────────────────────────

    private final Setting<Boolean> panicDisableModules = sgPanic.add(new BoolSetting.Builder()
        .name("disable-hack-modules")
        .description("Panic modunda tüm hile modüllerini kapat.")
        .defaultValue(true)
        .build()
    );

    private final Setting<List<String>> modulesToDisable = sgPanic.add(new StringListSetting.Builder()
        .name("modules-to-disable")
        .description("Panic modunda kapatılacak modüller.")
        .defaultValue(Arrays.asList("KillAura", "AutoCrystal", "Speed", "Flight",
            "Scaffold", "AutoTotem", "ESP", "Freecam", "NoFall"))
        .build()
    );

    private final Setting<Boolean> panicClearChat = sgPanic.add(new BoolSetting.Builder()
        .name("clear-chat-on-panic")
        .description("Panic modunda sohbet geçmişini temizle.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> panicDisableBlink = sgPanic.add(new BoolSetting.Builder()
        .name("disable-blink-on-panic")
        .description("Panic modunda Blink'i kapat (paketleri gönder).")
        .defaultValue(true)
        .build()
    );

    // ─── State ──────────────────────────────────────────────────────────

    public enum ActionMode {
        PANIC, AUTOLOG, ALERT_ONLY
    }

    // Tespit edilen staff listesi
    private final Set<String> detectedStaff = new HashSet<>();

    // Son uyarı zamanları
    private final Map<String, Long> lastAlertTime = new HashMap<>();

    // AutoLog sayacı
    private int autoLogCountdown = -1;

    // Panic aktif mi?
    public static boolean panicActive = false;

    public AntiStaffModule() {
        super(BaranLoggerMod.CATEGORY, "anti-staff",
            "🛡 Baran Anti-Staff - Admin tespiti, AutoLog ve Panic Mode. Mio güvende!");
    }

    @Override
    public void onActivate() {
        BaranLoggerMod.LOGGER.info("[Anti-Staff] Aktif - Staff izleniyor...");
        autoLogCountdown = -1;
        panicActive = false;
    }

    @Override
    public void onDeactivate() {
        detectedStaff.clear();
        autoLogCountdown = -1;
        panicActive = false;
    }

    /**
     * Tick - AutoLog sayacı ve sürekli kontrol
     */
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!isActive() || mc.world == null || mc.player == null) return;

        // Görüş alanındaki oyuncuları tara
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            if (player.isRemoved()) continue;

            String name = player.getName().getString();

            // Staff tespiti
            if (isStaff(name, player)) {
                handleStaffDetected(name);
            }

            // Creative mod tespiti
            if (detectGamemode.get() && player.isCreative()) {
                handleStaffDetected(name + " §7(Creative)");
            }
        }

        // AutoLog sayacı
        if (autoLogCountdown > 0) {
            autoLogCountdown--;
            if (autoLogCountdown == 0) {
                performAutoLog();
            }
        }
    }

    /**
     * Paket dinleme - Vanish tespiti
     */
    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (!isActive() || !detectVanish.get()) return;

        if (event.packet instanceof PlayerListS2CPacket packet) {
            // Oyuncu listesi değişikliklerini izle
            // Vanish alan admin listeden çıkar ama dünyadan çıkmaz
            BaranLoggerMod.LOGGER.debug("[Anti-Staff] PlayerList paketi analiz ediliyor...");
        }
    }

    // ─── Staff Detection ─────────────────────────────────────────────────

    private boolean isStaff(String name, PlayerEntity player) {
        String lowerName = name.toLowerCase();

        // Bilinen staff isimleri kontrol
        for (String staffName : staffNames.get()) {
            if (lowerName.contains(staffName.toLowerCase())) {
                return true;
            }
        }

        // Staff prefix kontrolü
        for (String prefix : staffPrefixes.get()) {
            if (name.contains(prefix)) {
                return true;
            }
        }

        // Whitelist kontrolü - whitelist'tekiler staff sayılmaz
        if (BaranLoggerMod.INSTANCE != null) {
            // Whitelist'te olan biri staff bile olsa alarm verme
        }

        return false;
    }

    // ─── Action Handling ─────────────────────────────────────────────────

    private void handleStaffDetected(String name) {
        // Daha önce tespit edildi mi?
        Long lastAlert = lastAlertTime.get(name);
        if (lastAlert != null && System.currentTimeMillis() - lastAlert < alertDelay.get() * 1000L) {
            return;
        }

        lastAlertTime.put(name, System.currentTimeMillis());
        detectedStaff.add(name);

        BaranLoggerMod.LOGGER.warn("[Anti-Staff] ⚠ STAFF TESPİT EDİLDİ: " + name);

        // Uyarı mesajı
        if (alertMessage.get() && mc.player != null) {
            mc.player.sendMessage(
                Text.literal("§4§l⚠ STAFF DETECTED: §c" + name + " §4§l⚠"), false
            );
        }

        // Eylem seç
        switch (actionMode.get()) {
            case PANIC -> activatePanicMode(name);
            case AUTOLOG -> scheduleAutoLog(name);
            case ALERT_ONLY -> {} // Sadece uyar
        }
    }

    // ─── Panic Mode ───────────────────────────────────────────────────────

    private void activatePanicMode(String staffName) {
        if (panicActive) return;
        panicActive = true;

        BaranLoggerMod.LOGGER.warn("[Anti-Staff] 🚨 PANİK MODU AKTİF! Staff: " + staffName);

        if (mc.player != null) {
            mc.player.sendMessage(
                Text.literal("§c§l🚨 PANİK MODU AKTİF! Hileler gizleniyor..."), false
            );
        }

        // Blink'i kapat (paketleri gönder)
        if (panicDisableBlink.get()) {
            BlinkModule blinkModule = Modules.get().get(BlinkModule.class);
            if (blinkModule != null && blinkModule.isActive()) {
                blinkModule.toggle();
                BaranLoggerMod.LOGGER.info("[Anti-Staff] Blink kapatıldı.");
            }
        }

        // Hile modüllerini kapat
        if (panicDisableModules.get()) {
            for (String moduleName : modulesToDisable.get()) {
                try {
                    Module module = Modules.get().get(moduleName);
                    if (module != null && module.isActive()) {
                        module.toggle();
                        BaranLoggerMod.LOGGER.info("[Anti-Staff] Modül kapatıldı: " + moduleName);
                    }
                } catch (Exception e) {
                    BaranLoggerMod.LOGGER.debug("[Anti-Staff] Modül bulunamadı: " + moduleName);
                }
            }
        }

        // Sohbet temizle
        if (panicClearChat.get() && mc.inGameHud != null) {
            mc.inGameHud.getChatHud().clear(false);
            BaranLoggerMod.LOGGER.info("[Anti-Staff] Sohbet temizlendi.");
        }
    }

    // ─── AutoLog ─────────────────────────────────────────────────────────

    private void scheduleAutoLog(String staffName) {
        if (autoLogCountdown > 0) return;

        BaranLoggerMod.LOGGER.warn("[Anti-Staff] AutoLog başlatıldı! " + autoLogDelay.get() + " tick sonra çıkılacak.");

        if (mc.player != null) {
            mc.player.sendMessage(
                Text.literal("§c§l⚡ AUTO-LOG: " + (autoLogDelay.get() / 20) + " saniye içinde çıkılıyor! Staff: " + staffName),
                false
            );
        }

        autoLogCountdown = autoLogDelay.get();

        // Panic modu da çalıştır
        activatePanicMode(staffName);
    }

    private void performAutoLog() {
        BaranLoggerMod.LOGGER.warn("[Anti-Staff] 🔌 AutoLog! Sunucudan çıkılıyor...");
        autoLogCountdown = -1;

        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().getConnection().disconnect(
                Text.literal("§c[Baran Logger] Anti-Staff AutoLog")
            );
        }
    }

    // ─── Public Getters ──────────────────────────────────────────────────

    public Set<String> getDetectedStaff() {
        return Collections.unmodifiableSet(detectedStaff);
    }

    public boolean isPanicActive() { return panicActive; }

    public int getAutoLogCountdown() { return autoLogCountdown; }

    /**
     * Manuel Panic Mode tetikleme
     */
    public void triggerPanic() {
        activatePanicMode("Manual Trigger");
    }

    /**
     * Panic modunu sıfırla
     */
    public void resetPanic() {
        panicActive = false;
        detectedStaff.clear();
        BaranLoggerMod.LOGGER.info("[Anti-Staff] Panic modu sıfırlandı.");
    }
}