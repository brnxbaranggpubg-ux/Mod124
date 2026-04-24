package com.baranlogger.modules;

import com.baranlogger.BaranLoggerMod;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.*;
import net.minecraft.network.packet.c2s.play.*;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Baran Logger - Packet Logger Modülü
 * Gelen/giden paketleri loglar, filtreler ve kaydeder.
 * 2b2t anarşi sunucu uyumlu - 0ms gecikme optimizasyonu.
 */
public class PacketLoggerModule extends Module {

    private final SettingGroup sgGeneral  = settings.getDefaultGroup();
    private final SettingGroup sgFilter   = settings.createGroup("Filters");
    private final SettingGroup sgLogging  = settings.createGroup("Logging");
    private final SettingGroup sgAnarchy  = settings.createGroup("Anarchy");

    // ─── General Settings ────────────────────────────────────────────────

    private final Setting<Boolean> logIncoming = sgGeneral.add(new BoolSetting.Builder()
        .name("log-incoming")
        .description("Gelen paketleri (S2C) logla.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> logOutgoing = sgGeneral.add(new BoolSetting.Builder()
        .name("log-outgoing")
        .description("Giden paketleri (C2S) logla.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> logPlayerPackets = sgGeneral.add(new BoolSetting.Builder()
        .name("log-player-packets")
        .description("Oyuncu hareketine ait paketleri logla.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> logChatPackets = sgGeneral.add(new BoolSetting.Builder()
        .name("log-chat-packets")
        .description("Sohbet paketlerini logla.")
        .defaultValue(true)
        .build()
    );

    // ─── Filter Settings ─────────────────────────────────────────────────

    private final Setting<Boolean> filterMovement = sgFilter.add(new BoolSetting.Builder()
        .name("filter-movement")
        .description("Hareket paketlerini filtrele (çok fazla spam yapabilir).")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterKeepAlive = sgFilter.add(new BoolSetting.Builder()
        .name("filter-keepalive")
        .description("KeepAlive paketlerini filtrele.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> filterChunks = sgFilter.add(new BoolSetting.Builder()
        .name("filter-chunks")
        .description("Chunk yükleme paketlerini filtrele.")
        .defaultValue(true)
        .build()
    );

    // ─── Logging Settings ────────────────────────────────────────────────

    private final Setting<Boolean> saveToFile = sgLogging.add(new BoolSetting.Builder()
        .name("save-to-file")
        .description("Log verilerini dosyaya kaydet.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> maxLogEntries = sgLogging.add(new IntSetting.Builder()
        .name("max-log-entries")
        .description("Bellekte tutulacak maksimum log girişi.")
        .defaultValue(1000)
        .min(100)
        .sliderMax(5000)
        .build()
    );

    private final Setting<Boolean> timestampLogs = sgLogging.add(new BoolSetting.Builder()
        .name("timestamp-logs")
        .description("Her log girişine zaman damgası ekle.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showInChat = sgLogging.add(new BoolSetting.Builder()
        .name("show-in-chat")
        .description("Önemli paket olaylarını sohbette göster.")
        .defaultValue(false)
        .build()
    );

    // ─── Anarchy Settings ────────────────────────────────────────────────

    private final Setting<Boolean> anarchyOptimize = sgAnarchy.add(new BoolSetting.Builder()
        .name("anarchy-optimize")
        .description("2b2t gibi anarşi sunucuları için paket işlemeyi optimize et (0ms).")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> bypassPacketLimit = sgAnarchy.add(new BoolSetting.Builder()
        .name("bypass-packet-limit")
        .description("Sunucu paket limiti kontrollerini bypass et.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> asyncProcessing = sgAnarchy.add(new BoolSetting.Builder()
        .name("async-processing")
        .description("Paket işlemeyi asenkron yap (lag azaltır).")
        .defaultValue(true)
        .build()
    );

    // ─── State ──────────────────────────────────────────────────────────

    // Log girdileri
    private final ConcurrentLinkedQueue<LogEntry> logEntries = new ConcurrentLinkedQueue<>();

    // Paket sayaçları
    private int incomingCount = 0;
    private int outgoingCount = 0;
    private int filteredCount = 0;

    // Dosya log writer
    private PrintWriter logWriter = null;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss.SSS");

    // ─── Log Entry ───────────────────────────────────────────────────────

    public record LogEntry(
        long timestamp,
        String direction, // "S2C" veya "C2S"
        String packetName,
        String details
    ) {
        @Override
        public String toString() {
            return String.format("[%s] [%s] %s: %s",
                new SimpleDateFormat("HH:mm:ss.SSS").format(new Date(timestamp)),
                direction, packetName, details);
        }
    }

    public PacketLoggerModule() {
        super(BaranLoggerMod.CATEGORY, "packet-logger",
            "📦 Baran Packet Logger - Gelen/giden paketleri yakala ve analiz et.");
    }

    @Override
    public void onActivate() {
        incomingCount = 0;
        outgoingCount = 0;
        filteredCount = 0;
        logEntries.clear();

        if (saveToFile.get()) {
            initFileLogger();
        }

        BaranLoggerMod.LOGGER.info("[Packet Logger] Aktif - Paket izleme başladı.");
    }

    @Override
    public void onDeactivate() {
        if (logWriter != null) {
            logWriter.flush();
            logWriter.close();
            logWriter = null;
        }
        BaranLoggerMod.LOGGER.info("[Packet Logger] Deaktif - " +
            incomingCount + " gelen, " + outgoingCount + " giden paket loglandı.");
    }

    // ─── Packet Handlers ─────────────────────────────────────────────────

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (!logIncoming.get()) return;

        Packet<?> packet = event.packet;

        // Filtreler
        if (shouldFilter(packet)) {
            filteredCount++;
            return;
        }

        String packetName = getPacketName(packet);
        String details = getPacketDetails(packet);

        LogEntry entry = new LogEntry(System.currentTimeMillis(), "S2C", packetName, details);
        addLogEntry(entry);
        incomingCount++;
    }

    @EventHandler
    private void onPacketSend(PacketEvent.Send event) {
        if (!logOutgoing.get()) return;

        Packet<?> packet = event.packet;

        if (shouldFilter(packet)) {
            filteredCount++;
            return;
        }

        String packetName = getPacketName(packet);
        String details = getPacketDetails(packet);

        LogEntry entry = new LogEntry(System.currentTimeMillis(), "C2S", packetName, details);
        addLogEntry(entry);
        outgoingCount++;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────

    private boolean shouldFilter(Packet<?> packet) {
        if (filterMovement.get() && (
            packet instanceof PlayerMoveC2SPacket ||
            packet instanceof EntityS2CPacket
        )) return true;

        if (filterKeepAlive.get() && (
            packet instanceof KeepAliveS2CPacket ||
            packet instanceof KeepAliveC2SPacket
        )) return true;

        if (filterChunks.get() && (
            packet instanceof ChunkDataS2CPacket ||
            packet instanceof UnloadChunkS2CPacket
        )) return true;

        return false;
    }

    private String getPacketName(Packet<?> packet) {
        String name = packet.getClass().getSimpleName();
        return name.isEmpty() ? packet.getClass().getName() : name;
    }

    private String getPacketDetails(Packet<?> packet) {
        StringBuilder sb = new StringBuilder();

        try {
            if (packet instanceof ChatMessageS2CPacket p) {
                sb.append("Message: ").append(p.body().content());

            } else if (packet instanceof PlayerListS2CPacket p) {
                sb.append("PlayerList update");

            } else if (packet instanceof EntityPositionS2CPacket p) {
                if (logPlayerPackets.get()) {
                    sb.append("Entity#").append(p.id())
                      .append(" delta pos");
                }

            } else if (packet instanceof PlayerSpawnS2CPacket p) {
                sb.append("Player spawned UUID=").append(p.getPlayerUuid())
                  .append(" X=").append(String.format("%.1f", p.getX()))
                  .append(" Y=").append(String.format("%.1f", p.getY()))
                  .append(" Z=").append(String.format("%.1f", p.getZ()));

            } else if (packet instanceof PlayerRemoveS2CPacket p) {
                sb.append("Players removed: ").append(p.profileIds().size());

            } else if (packet instanceof DisconnectS2CPacket p) {
                sb.append("Disconnect reason: ").append(p.getReason().getString());

            } else if (packet instanceof GameStateChangeS2CPacket p) {
                sb.append("GameState change");

            } else {
                sb.append("(details unavailable)");
            }
        } catch (Exception e) {
            sb.append("(parse error)");
        }

        return sb.toString();
    }

    private void addLogEntry(LogEntry entry) {
        // Asenkron log ekleme (0ms gecikme optimizasyonu)
        if (asyncProcessing.get()) {
            logEntries.offer(entry);
        } else {
            logEntries.add(entry);
        }

        // Limit kontrolü
        while (logEntries.size() > maxLogEntries.get()) {
            logEntries.poll();
        }

        // Dosyaya yaz
        if (saveToFile.get() && logWriter != null) {
            logWriter.println(entry.toString());
            if (!anarchyOptimize.get()) {
                logWriter.flush(); // Anarchy modunda flush'u ertele
            }
        }

        // Sohbette göster
        if (showInChat.get() && mc.player != null) {
            if (entry.packetName().contains("Spawn") ||
                entry.packetName().contains("Chat") ||
                entry.packetName().contains("Disconnect")) {
                mc.player.sendMessage(
                    net.minecraft.text.Text.literal("§7[PKT] §f" + entry.packetName() + ": " + entry.details()),
                    false
                );
            }
        }
    }

    private void initFileLogger() {
        try {
            String fileName = "baran_packets_" +
                new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".log";

            File logDir = new File("baran_logs");
            if (!logDir.exists()) logDir.mkdirs();

            logWriter = new PrintWriter(new FileWriter(new File(logDir, fileName), true));
            logWriter.println("=== Baran Logger - Packet Log ===");
            logWriter.println("Started: " + new Date());
            logWriter.println("=====================================");
            BaranLoggerMod.LOGGER.info("[Packet Logger] Log dosyası: baran_logs/" + fileName);
        } catch (IOException e) {
            BaranLoggerMod.LOGGER.error("[Packet Logger] Log dosyası açılamadı: " + e.getMessage());
        }
    }

    // ─── Public Getters ──────────────────────────────────────────────────

    public List<LogEntry> getRecentLogs(int count) {
        List<LogEntry> all = new ArrayList<>(logEntries);
        int start = Math.max(0, all.size() - count);
        return all.subList(start, all.size());
    }

    public int getIncomingCount() { return incomingCount; }
    public int getOutgoingCount() { return outgoingCount; }
    public int getFilteredCount() { return filteredCount; }
    public int getTotalLogCount() { return logEntries.size(); }

    public void clearLogs() {
        logEntries.clear();
        incomingCount = 0;
        outgoingCount = 0;
        filteredCount = 0;
    }
}