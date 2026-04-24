package com.baranlogger.utils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Baran Logger - PlayerTracker
 * Sunucudaki aktif oyuncuların koordinatlarını takip eder.
 * Breadcrumbs (iz bırakma) sistemi ile hareket geçmişini kaydeder.
 */
public class PlayerTracker {

    private static PlayerTracker instance;

    // Oyuncu UUID -> Son bilinen konum
    private final Map<UUID, Vec3d> playerPositions = new ConcurrentHashMap<>();

    // Oyuncu UUID -> Breadcrumb iz listesi
    private final Map<UUID, List<Vec3d>> breadcrumbs = new ConcurrentHashMap<>();

    // Oyuncu UUID -> Oyuncu adı
    private final Map<UUID, String> playerNames = new ConcurrentHashMap<>();

    // Oyuncu UUID -> Son güncelleme zamanı (ms)
    private final Map<UUID, Long> lastUpdateTime = new ConcurrentHashMap<>();

    // Oyuncu UUID -> Hareket hızı (blok/s)
    private final Map<UUID, Double> playerSpeeds = new ConcurrentHashMap<>();

    // Blacklist (UUID)
    private final Set<String> blacklist = new HashSet<>();

    // Whitelist (UUID)
    private final Set<String> whitelist = new HashSet<>();

    // Maksimum breadcrumb uzunluğu
    private static final int MAX_BREADCRUMBS = 200;

    // Minimum hareket mesafesi (breadcrumb oluşturmak için)
    private static final double MIN_MOVE_DIST = 0.5;

    private PlayerTracker() {}

    public static PlayerTracker getInstance() {
        if (instance == null) {
            instance = new PlayerTracker();
        }
        return instance;
    }

    /**
     * Oyuncu pozisyonunu günceller ve breadcrumb ekler
     */
    public void updatePlayer(UUID uuid, String name, Vec3d position) {
        playerNames.put(uuid, name);

        Vec3d oldPos = playerPositions.get(uuid);
        playerPositions.put(uuid, position);
        lastUpdateTime.put(uuid, System.currentTimeMillis());

        if (oldPos != null) {
            double dist = oldPos.distanceTo(position);

            // Hız hesapla
            long timeDelta = System.currentTimeMillis() - lastUpdateTime.getOrDefault(uuid, System.currentTimeMillis());
            if (timeDelta > 0) {
                double speed = (dist / timeDelta) * 1000.0;
                playerSpeeds.put(uuid, speed);
            }

            // Breadcrumb ekle
            if (dist >= MIN_MOVE_DIST) {
                List<Vec3d> crumbs = breadcrumbs.computeIfAbsent(uuid, k -> new ArrayList<>());
                crumbs.add(oldPos);
                if (crumbs.size() > MAX_BREADCRUMBS) {
                    crumbs.remove(0);
                }
            }
        }
    }

    /**
     * Oyuncuyu tracker'dan kaldırır
     */
    public void removePlayer(UUID uuid) {
        playerPositions.remove(uuid);
        playerNames.remove(uuid);
        lastUpdateTime.remove(uuid);
        playerSpeeds.remove(uuid);
        // Breadcrumbs'ı temizleme - geçmiş iz kalsın
    }

    /**
     * Tüm aktif oyuncuları döndürür
     */
    public Map<UUID, Vec3d> getAllPlayers() {
        return Collections.unmodifiableMap(playerPositions);
    }

    /**
     * Belirli oyuncunun breadcrumb izlerini döndürür
     */
    public List<Vec3d> getBreadcrumbs(UUID uuid) {
        return breadcrumbs.getOrDefault(uuid, Collections.emptyList());
    }

    /**
     * Oyuncu adını döndürür
     */
    public String getPlayerName(UUID uuid) {
        return playerNames.getOrDefault(uuid, "Unknown");
    }

    /**
     * Oyuncunun son konumunu döndürür
     */
    public Vec3d getPosition(UUID uuid) {
        return playerPositions.get(uuid);
    }

    /**
     * Oyuncunun hızını döndürür (blok/s)
     */
    public double getSpeed(UUID uuid) {
        return playerSpeeds.getOrDefault(uuid, 0.0);
    }

    /**
     * Oyuncunun yerel oyuncuya olan mesafesini döndürür
     */
    public double getDistanceTo(UUID uuid) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return -1;

        Vec3d pos = playerPositions.get(uuid);
        if (pos == null) return -1;

        return mc.player.getPos().distanceTo(pos);
    }

    /**
     * Oyuncunun ne kadar önce görüldüğünü döndürür (ms)
     */
    public long getLastSeenAgo(UUID uuid) {
        Long lastTime = lastUpdateTime.get(uuid);
        if (lastTime == null) return -1;
        return System.currentTimeMillis() - lastTime;
    }

    // ─── Blacklist / Whitelist ───────────────────────────────────────────

    public void addToBlacklist(String name) {
        blacklist.add(name.toLowerCase());
    }

    public void removeFromBlacklist(String name) {
        blacklist.remove(name.toLowerCase());
    }

    public boolean isBlacklisted(String name) {
        return blacklist.contains(name.toLowerCase());
    }

    public void addToWhitelist(String name) {
        whitelist.add(name.toLowerCase());
    }

    public void removeFromWhitelist(String name) {
        whitelist.remove(name.toLowerCase());
    }

    public boolean isWhitelisted(String name) {
        return whitelist.contains(name.toLowerCase());
    }

    public Set<String> getBlacklist() {
        return Collections.unmodifiableSet(blacklist);
    }

    public Set<String> getWhitelist() {
        return Collections.unmodifiableSet(whitelist);
    }

    /**
     * Tracker'ı sıfırlar
     */
    public void reset() {
        playerPositions.clear();
        breadcrumbs.clear();
        playerNames.clear();
        lastUpdateTime.clear();
        playerSpeeds.clear();
    }

    /**
     * Breadcrumb izlerini temizler (konumları korur)
     */
    public void clearBreadcrumbs() {
        breadcrumbs.clear();
    }

    /**
     * Aktif oyuncu sayısını döndürür
     */
    public int getTrackedPlayerCount() {
        return playerPositions.size();
    }

    /**
     * UUID'ye göre tüm breadcrumb geçmişini siler
     */
    public void clearBreadcrumbsFor(UUID uuid) {
        breadcrumbs.remove(uuid);
    }
}