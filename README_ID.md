<div align="center">

<img src="assets/logo.svg" alt="NusaFishing Logo" width="160" />

# NusaFishing

**Plugin memancing RPG modern untuk Paper / Purpur yang terinspirasi dari mekanik Fisch — dengan progresi pancingan, kapasitas berat (Max Kg), umpan aktif, minigame tarikan, lokasi spesial, ekonomi dinamis, turnamen otomatis, dan konfigurasi modular.**

![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Paper](https://img.shields.io/badge/Platform-Paper%20%2F%20Purpur%201.21.4%2B%20%7C%2026.2%2B-1E88E5?style=for-the-badge&logo=minecraft&logoColor=white)
![Version](https://img.shields.io/badge/Version-1.5%2BSNAPSHOT-00C853?style=for-the-badge)
![License](https://img.shields.io/badge/License-GNU%20GPL%20v2-blue?style=for-the-badge)

[English](README.md) • **Bahasa Indonesia** • [简体中文](README_CN.md)

[Fitur](#fitur-utama) • [Mekanik Gameplay](#mekanik-gameplay) • [Struktur Konfigurasi](#struktur-konfigurasi-modular) • [Tekstur Custom](#custom-texture-providers) • [Perintah & Izin](#perintah--izin) • [Placeholders](#placeholderapi) • [Build & Pengembangan](#build--pengembangan)

</div>

---

## Ringkasan

**NusaFishing** mengubah aktivitas memancing vanilla Minecraft menjadi sistem RPG yang seimbang, kompetitif, dan tahan terhadap eksploitasi. Dirancang khusus untuk runtime **Java 25**, seluruh konfigurasi kini dipecah menjadi file modular agar mudah dikelola admin server tanpa file raksasa yang penuh komentar berulang.

---

## Fitur Utama

- **Runtime Java 25 Penuh**: Dikompilasi langsung ke bytecode Java 25 (`release 25`) tanpa kompleksitas Multi-Release JAR.
- **Konfigurasi Modular & Migrasi Otomatis**: Dipecah menjadi `config.yml`, `rods.yml`, `baits.yml`, `fishes.yml`, `locations.yml`, `events.yml`, dan `rewards.yml` dengan migrasi otomatis satu kali dari `fishing.yml` / `config.yml` lama.
- **Progresi Rod & Kapasitas Berat (Max Kg)**: Setiap pancingan memiliki `durability`, `stamina_modifier`, `lure_level`, `max_weight_capacity`, dan **Special Ability** pasif yang benar-benar aktif di gameplay.
- **Sistem Umpan (Bait) Terverifikasi**: Umpan di offhand/inventory memberikan bonus *lure speed*, *tier boost*, kualitas, berat, dan ikan target, serta terverifikasi konsumsinya saat gigitan terjadi.
- **Strike Minigame & Skill Scaling**: Minigame klik kiri dengan *progress bar* judul real-time, reduksi jumlah klik berdasarkan level skill memancing, serta proteksi anti-bypass saat buka inventory, ganti slot, tukar tangan, atau menjatuhkan rod.
- **AFK Auto-Fishing Seimbang (`/nf afk`)**: Otomatis menarik dan melempar ulang pancing (mendukung mainhand maupun offhand) dengan `luck-nerf` dan `speed-nerf` yang dapat diatur, cek jarak bergerak, stamina, durabilitas, dan anti-swap rod.
- **Lokasi Spesial (`locations.yml`)**: Zona memancing khusus berbasis world & koordinat yang meningkatkan peluang ikan `special_fish` dan tier `RARE`–`MYTHIC`.
- **Event Mistik & Kolektor Ikan Event**: Event terjadwal berbasis bioma dengan kolektor khusus (`/nf collector`), sistem *combo streak* terbatasi, dan hadiah bonus seimbang.
- **Turnamen Otomatis**: Turnamen terjadwal (`MOST_FISH`, `HEAVIEST_FISH`, `HIGHEST_QUALITY`, `TOTAL_WEIGHT`, `SPECIFIC_SPECIES`) dengan antrean klaim hadiah untuk pemain offline maupun saat transaksi ekonomi gagal.
- **Ekonomi Dinamis (Vault)**: Harga jual ikan menyesuaikan berat, kualitas, tier, dan saturasi pasar (*supply & demand*) yang pulih berkala setiap 15 menit.
- **Integrasi Luas**: Mendukung **Vault**, **PlaceholderAPI**, **AuraSkills**, serta penyedia tekstur **Nexo**, **Oraxen**, **ItemsAdder**, dan **Vanilla** (`CustomModelDataComponent` 1.21.4+ / 26.2+).

---

## Persyaratan Platform

| Komponen | Minimum | Rekomendasi |
|---|---|---|
| **Server Minecraft** | Paper / Purpur 1.21.4 | Paper / Purpur 1.21.4+ atau 26.2+ |
| **Java Runtime** | Java 25 | OpenJDK / Temurin 25 |
| **Ekonomi** | Opsional | [Vault](https://www.spigotmc.org/resources/vault.34315/) + plugin ekonomi |
| **Tekstur Custom** | Vanilla Resource Pack | Nexo / Oraxen / ItemsAdder |
| **Skill & Placeholder** | Opsional | AuraSkills, PlaceholderAPI |

---

## Instalasi

1. Unduh file JAR terbaru (`nusafishing-<version>.jar`) dari halaman [Releases](https://github.com/saryu14-hyc/nusafishing/releases).
2. Letakkan file JAR ke dalam folder `plugins/` server Paper/Purpur (pastikan server berjalan di **Java 25**).
3. Pasang dependensi opsional yang diinginkan (`Vault`, `PlaceholderAPI`, `AuraSkills`, `Nexo`, `Oraxen`, atau `ItemsAdder`).
4. Nyalakan server. Plugin akan membuat file konfigurasi modular di `plugins/nusafishing/` (atau memigrasikan `fishing.yml` lama secara otomatis).

---

## Mekanik Gameplay

### 1. Progresi Pancingan & Special Ability (`rods.yml`)
Ikan dengan `min_weight` melebihi `max_weight_capacity` pancingan tidak dapat tersangkut, dan bobot hasil tangkapan dibatasi maksimal sesuai kapasitas pancingan.

| Tier Rod | Kapasitas Default | Lure | Special Ability Aktif |
|---|---|---|---|
| `BASIC` | 25 kg | 1 | — |
| `INTERMEDIATE` | 100 kg | 2 | — |
| `ADVANCED` | 500 kg | 3 | 10% peluang `+1` kenaikan tier ikan |
| `EXPERT` | 2.500 kg | 4 | 20% peluang **Double Catch** (`2x` ikan) |
| `MASTER` | 10.000 kg | 5 | 5% peluang langsung roll pool `LEGENDARY` |
| `MYTHIC` | 50.000 kg | 6 | 10% peluang langsung roll pool `MYTHIC` |

### 2. Umpan (`baits.yml`)
- Umpan di **offhand** diprioritaskan sebelum slot inventory lainnya.
- Mempercepat waktu tunggu gigitan (`Lure` tambahan 0–5), menaikkan kualitas, berat, dan tier ikan, serta memberi bonus peluang untuk `valid_fish`.
- Efek umpan hanya aktif jika muatan umpan berhasil dikonsumsi saat ikan menggigit.

### 3. Minigame, Stamina & Skill
- Melempar pancing dan menarik ikan berat mengonsumsi stamina (`stamina_modifier` rod mengurangi konsumsi stamina).
- Level skill memancing meningkatkan kualitas ikan (`getQualityModifier`) dan meringankan jumlah klik minigame (`getFishingSuccessChance`), serta menambah peluang ikan event.
- Membuka inventory, menjatuhkan rod, menukar tangan, atau mengganti slot dari rod saat minigame berlangsung akan membatalkan tangkapan.

### 4. Lokasi Spesial (`locations.yml`)
- Berada di dalam radius lokasi spesial (dengan validasi `world`) meningkatkan bobot peluang `special_fish` (3× `fish_multiplier`) serta mendongkrak peluang ikan `RARE`–`MYTHIC` berdasarkan `rare_fish_chance`.

### 5. Ekonomi Dinamis & Kolektor Ikan Mistik
- `/nf shop` menyediakan pembelian rod & umpan serta penjualan ikan (tombol **Jual Semua Ikan** di slot `51`, navigasi halaman di slot `48`–`50`, saldo di slot `53`).
- `/nf collector` membeli ikan event dengan harga `1.5x` beserta *combo streak* (maksimal `10` streak; bonus uang dihitung dari nilai transaksi saat itu, bukan saldo Vault).

---

## Struktur Konfigurasi Modular

Seluruh file konfigurasi berada di `plugins/nusafishing/`:

| File | Isi & Fungsi |
|---|---|
| `config.yml` | Pengaturan inti (`auraskills`, `afk_fishing`, `tier_colors`, `economy`, `player` stamina, `tournaments`). |
| `rods.yml` | Definisi seluruh pancingan custom (`fishing_rods`). |
| `baits.yml` | Definisi seluruh umpan custom (`fishing_baits`). |
| `fishes.yml` | Daftar spesies ikan custom beserta berat, kualitas, harga dasar, dan tier (`fishes`). |
| `locations.yml` | Daftar zona memancing spesial (`special_locations`). |
| `events.yml` | Jadwal/bioma event (`events`) dan daftar ikan event (`event_fish`). |
| `rewards.yml` | Hadiah pembuatan lokasi memancing spesial untuk admin & broadcast server. |

> **Catatan Upgrade:** Jika server sebelumnya memakai `fishing.yml` atau menyimpan `events`/`event_fish` di `config.yml`, `ConfigManager` akan memigrasikan bagian tersebut satu kali ke file terpisah baru tanpa menimpa perubahan admin.

---

## Custom Texture Providers

Setiap ikan atau pancingan di `fishes.yml`, `rods.yml`, dan `events.yml` mendukung konfigurasi tekstur berikut:

| Provider | Nilai `texture_provider` | Format `texture_id` |
|---|---|---|
| **Vanilla** | `vanilla` | Nama `Material` (opsional) + `custom_model_data` |
| **Nexo** | `nexo` | `item_id` (mis. `carbon_rod`) |
| **Oraxen** | `oraxen` | `item_id` (mis. `mythic_rod`) |
| **ItemsAdder** | `itemsadder` | `namespace:item_id` (mis. `nusafishing:poseidon_rod`) |

```yaml
nexo_carbon_rod:
  name: "Pancingan Carbon Nexo"
  description: "Pancingan serat karbon berbobot ringan."
  texture_provider: nexo
  texture_id: "carbon_rod"
  material: FISHING_ROD      # Fallback jika provider tidak aktif
  custom_model_data: 1010    # Fallback CustomModelData
  durability: 400
  stamina_modifier: 0.45
  tier: ADVANCED
  special_ability: true
  ability_description: "10% kesempatan mendapat ikan tier lebih tinggi"
  price: 35000
  lure_level: 3
  max_weight_capacity: 750.0
```

---

## Perintah & Izin

Alias utama: `/nusafishing`, `/nf`, `/fishing`

| Perintah | Deskripsi | Izin | Default |
|---|---|---|---|
| `/nf help` | Menampilkan daftar perintah | — | Semua |
| `/nf shop` | Membuka GUI toko pancingan, umpan, & jual ikan | `nusafishing.shop` | `true` |
| `/nf sell [all]` | Menjual ikan di tangan atau seluruh inventory | `nusafishing.sell` | `true` |
| `/nf repair` | Memperbaiki pancingan custom di tangan | `nusafishing.repair` | `true` |
| `/nf afk` | Mengaktifkan/menonaktifkan mode AFK auto-fishing | `nusafishing.afk` | `true` |
| `/nf collector` | Membuka GUI Kolektor Ikan Mistik | `nusafishing.collector` | `true` |
| `/nf stats [player]` | Melihat statistik memancing diri sendiri / pemain lain | `nusafishing.stats` / `nusafishing.stats.others` | `true` / `op` |
| `/nf tournament <join\|info\|leaderboard\|schedule>` | Interaksi turnamen memancing | — | Semua |
| `/nf tournament <start\|end>` | Memulai/menghentikan turnamen | `nusafishing.admin.tournament` | `op` |
| `/nf rod <id> [jumlah]` | Memberikan pancingan custom | `nusafishing.rod` | `op` |
| `/nf bait <id> [jumlah]` | Memberikan umpan custom | `nusafishing.bait` | `op` |
| `/nf location <list\|tp\|create\|delete>` | Mengelola lokasi memancing spesial | `nusafishing.admin` | `op` |
| `/nf event <start\|stop\|info>` | Mengelola event memancing mistik | `nusafishing.admin` | `op` |
| `/nf reload` | Memuat ulang seluruh konfigurasi & sistem terkait | `nusafishing.admin.reload` | `op` |

---

## PlaceholderAPI

Prefix expansion: `nusafishing`

| Placeholder | Output |
|---|---|
| `%nusafishing_fish_caught%` | Total ikan tertangkap |
| `%nusafishing_legendary_caught%` | Total ikan tier `LEGENDARY` |
| `%nusafishing_mythic_caught%` | Total ikan tier `MYTHIC` |
| `%nusafishing_event_fish_caught%` | Total ikan event tertangkap |
| `%nusafishing_fishing_level%` | Level skill memancing |
| `%nusafishing_fishing_exp%` | EXP skill memancing saat ini |
| `%nusafishing_stamina%` | Stamina saat ini (format `0.0`) |
| `%nusafishing_max_stamina%` | Stamina maksimum (format `0.0`) |
| `%nusafishing_largest_fish_weight%` | Berat ikan terbesar pemain (kg) |
| `%nusafishing_largest_fish_name%` | Nama ikan terbesar pemain |
| `%nusafishing_top_fisher_<rank>%` | Nama pemain peringkat `<rank>` tangkapan terbanyak |
| `%nusafishing_top_fisher_count_<rank>%` | Jumlah tangkapan peringkat `<rank>` |
| `%nusafishing_top_largest_fish_<rank>%` | Nama pemegang rekor ikan terberat peringkat `<rank>` |
| `%nusafishing_top_largest_fish_weight_<rank>%` | Berat rekor ikan terberat peringkat `<rank>` (kg) |

---

## Build & Pengembangan

### Prasyarat
- **JDK 25** (OpenJDK 25 / Eclipse Temurin 25)
- Gradle Wrapper (`./gradlew`)

### Menjalankan Build & Unit Test
```bash
./gradlew test build
```

Artifact hasil kompilasi akan tersedia di:
```text
build/libs/nusafishing-<version>.jar
```

---

## Lisensi

Proyek ini dilisensikan di bawah **GNU General Public License v2.0** — lihat berkas [LICENSE](LICENSE) untuk detail lengkap.
