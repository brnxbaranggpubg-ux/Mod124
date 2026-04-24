# ⚡ Baran Logger v1.0.0
### Mio'nun Güvencesi 💛

> Minecraft 1.21.1 · Fabric · Meteor Client Addon

---

## 📦 Modüller

### 🎯 Baran Tracker (`baran-tracker`)
Sunucudaki tüm aktif oyuncuları paket seviyesinde anlık takip eder.

| Özellik | Açıklama |
|---------|----------|
| **Live Tracking** | X, Y, Z koordinatlarını paketlerden anlık alır |
| **Breadcrumbs** | Oyuncu hareket ettiğinde arkasında iz çizgileri oluşturur |
| **Blacklist** | Hedef göründüğünde ekran kırmızı parlar + "⚠ TARGET SPOTTED" uyarısı |
| **Whitelist** | Güvenli oyuncular yeşil renkte gösterilir, saldırılmaz |
| **Sneak Detect** | Sinsi yaklaşan oyuncuları tespit eder ve uyarır |
| **Radar** | Mini radar ile çevre 360° izlenir |

**Ayarlar:**
- `track-all` - Tüm oyuncuları takip et
- `show-coords` - Koordinatları göster
- `show-distance` - Mesafeyi göster
- `breadcrumbs` - Hareket izleri
- `breadcrumb-length` - İz uzunluğu (10-200)
- `packet-tracking` - Paket seviyesi takip
- `blacklisted-players` - Kara liste (virgülle ayırın)
- `whitelisted-players` - Beyaz liste
- `alert-on-blacklist` - Kara liste uyarısı
- `screen-flash` - Ekran kırmızı yanıp sönsün
- `radar-enabled` - Radar aktif
- `radar-range` - Radar menzili (16-256 blok)
- `sneak-detect` - Sinsi oyuncu tespiti
- `sneak-alert-range` - Uyarı mesafesi

---

### ❄ Blink (`blink`)
Paket dondurma sistemi. Hayaletin eski yerde kalırken sen gizlice hareket edersin.

| Özellik | Açıklama |
|---------|----------|
| **Paket Dondurma** | Tüm hareket paketleri dondurulur, sunucuya gönderilmez |
| **Hayalet Görüntüsü** | Blink başladığındaki konumun mavi kutucuk olarak gösterilir |
| **Anında Gönderme** | Kapatılınca tüm paketler 0ms gecikmeyle gönderilir |
| **Anarchy Modu** | 2b2t paket limiti aşılmaz, gereksiz paketler sıkıştırılır |
| **Auto-Disable** | Ayarlanan süre sonra otomatik kapanır |

**Ayarlar:**
- `auto-disable` - Otomatik kapatma
- `auto-disable-time` - Kapatma süresi (saniye)
- `max-packets` - Max paket tamponu (50-2000)
- `teleport-on-release` - Serbest bırakınca ışınlan
- `show-ghost` - Hayalet konumu göster
- `ghost-color` - Hayalet rengi
- `show-packet-count` - Paket sayısını HUD'da göster
- `anarchy-mode` - 2b2t optimizasyonu
- `packet-flush-delay` - Paket gönderme gecikmesi (ms)
- `compress-packets` - Gereksiz hareket paketlerini sıkıştır

---

### 🛡 Anti-Staff (`anti-staff`)
Admin/Staff tespiti, otomatik çıkış ve Panic Mode.

| Özellik | Açıklama |
|---------|----------|
| **Staff Tespiti** | İsim/prefix bazlı admin tespiti |
| **Vanish Tespiti** | Görünmez adminleri paket analizinden yakala |
| **Creative Tespiti** | Creative modundaki oyuncuları işaretle |
| **Panic Mode** | Tüm hile modüllerini anında kapat, sohbeti temizle |
| **AutoLog** | Ayarlanan süre sonra sunucudan otomatik çık |
| **Alert Only** | Sadece uyarı ver, eylem yapma |

**Action Modları:**
- `PANIC` - Modülleri kapat, sohbeti temizle
- `AUTOLOG` - Otomatik sunucudan çık
- `ALERT_ONLY` - Sadece uyar

**Ayarlar:**
- `known-staff` - Bilinen staff isimleri listesi
- `staff-prefixes` - Staff prefix'leri ([Admin], [Mod] vs.)
- `detect-vanish` - Vanish tespiti
- `detect-creative` - Creative mod tespiti
- `action-mode` - PANIC / AUTOLOG / ALERT_ONLY
- `alert-message` - Sohbet uyarısı
- `alert-delay` - Tekrar uyarı gecikmesi
- `auto-log` - AutoLog aktif
- `auto-log-delay` - AutoLog gecikmesi (tick)
- `disable-hack-modules` - Panic'te modülleri kapat
- `modules-to-disable` - Kapatılacak modüller listesi
- `clear-chat-on-panic` - Panic'te sohbeti temizle
- `disable-blink-on-panic` - Panic'te Blink'i kapat

---

### 📦 Packet Logger (`packet-logger`)
Tüm ağ paketlerini yakalar, filtreler ve kaydeder.

| Özellik | Açıklama |
|---------|----------|
| **S2C Logging** | Sunucudan gelen tüm paketleri logla |
| **C2S Logging** | Sunucuya giden tüm paketleri logla |
| **Dosya Kaydı** | `baran_logs/` klasörüne zaman damgalı kayıt |
| **Filtreler** | Hareket/KeepAlive/Chunk paketlerini filtrele |
| **Async İşlem** | 0ms gecikme için asenkron paket işleme |

---

### 👁 Player ESP (`player-esp`)
Duvar arkasından sarı glow ile oyuncu görüşü.

| Özellik | Açıklama |
|---------|----------|
| **Sarı ESP** | Normal oyuncular altın sarısı ile gösterilir |
| **Kırmızı ESP** | Blacklist oyuncular kırmızı ile gösterilir |
| **Yeşil ESP** | Whitelist oyuncular yeşil ile gösterilir |
| **Mesafe Etiketi** | Başlarının üzerinde metre cinsinden mesafe |
| **İsim/Can** | Oyuncu ismi ve can değeri |
| **Koordinat** | X/Y/Z koordinatları (opsiyonel) |
| **Tracer** | Oyunculara yönelen çizgiler |
| **Köşe ESP** | Minimal köşe gösterimi modu |

---

## 🖥 HUD Paneli (`baran-panel`)
Minimalist şeffaf panel. Meteor HUD editörüne eklenir.

**Gösterilen Bilgiler:**
- ⚡ Başlık + versiyon
- ⚠ Blacklist / Target Spotted uyarısı (yanıp söner)
- 🚨 Panic Mode durumu
- 🔍 Sneak detect uyarısı
- ❄ Blink durumu + dondurulmuş paket sayısı
- 📦 Paket istatistikleri (IN/OUT)
- 👥 Aktif oyuncu listesi (mesafe + renk kodu)
- 📡 Mini radar (360° çevre tarama)

---

## 🔴 Ekran Overlay'leri (Otomatik)
- **Kırmızı yanıp sönen kenar** → Blacklist oyuncu göründüğünde
- **Mavi kenar** → Blink aktifken
- **Mor kenar** → Panic Mode aktifken
- **Sarı alt yazı** → Sneak detect uyarısı

---

## 🛠 Kurulum

### Gereksinimler
- Minecraft 1.21.1
- Fabric Loader 0.15.11+
- Fabric API 0.102.0+
- [Meteor Client 0.5.8-SNAPSHOT](https://meteorclient.com/)

### Derleme
```bash
# Projeyi klonla
git clone https://github.com/baran/baran-logger

# Derle
./gradlew build

# Çıktı: build/libs/baran-logger-1.0.0.jar
```

### JAR Yerleştirme
```
.minecraft/
└── mods/
    ├── meteor-client-0.5.8.jar
    ├── fabric-api-0.102.0.jar
    └── baran-logger-1.0.0.jar   ← buraya koy
```

---

## ⌨ Kısayollar (Meteor Client)

| Eylem | Yöntem |
|-------|--------|
| Blink Aç/Kapat | Modül tuşuna ata |
| Panic Mode | Anti-Staff modülünden |
| Blacklist'e Ekle | Modül ayarlarından |
| Radar Menzili | Tracker ayarlarından |

---

## ⚠ Yasal Uyarı
Bu mod yalnızca eğitim amaçlıdır. Oyun kurallarına ve sunucu şartlarına uymanız kullanıcının sorumluluğundadır.

---

*Baran Logger v1.0.0 — Mio'nun Güvencesi 💛*