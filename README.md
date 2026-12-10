# Eco Warrior: Forest Guardian

Aplikasi permainan desktop 2D berbasis Java Swing pada mata kuliah Desain dan Pemrograman Berorientasi Objek (DPBO), Program Studi Ilmu Komputer FPMIPA UPI.

Pemain memimpin satuan Eco Warrior yang didanai pemerintah untuk melindungi kawasan hutan lindung dari unit Destroyer yang membakar pepohonan. Permainan dibangun menggunakan arsitektur Model-View-Presenter (MVP), game loop berbasis `Runnable` (~60 FPS), peta Tiled berformat JSON (`.tmj`), serta penyimpanan skor persisten pada basis data MySQL.

---

## Arsitektur MVP

Kode sumber dipisahkan ke dalam tiga paket utama di bawah direktori `src/` agar dependensi antarlapisan tetap terisolasi:

1. `model`: Mengelola koneksi basis data (`DB`, `TabelAchievement`), entitas domain OOP (`GameEntity` dan seluruh turunannya), serta pembacaan peta Tiled (`TiledMapLoader`, `TiledMapData`). Paket ini tidak mengimpor kelas Swing, AWT, `presenter`, maupun `view`.
2. `presenter`: Menjalankan logika bisnis menu (`ProsesAchievement`) dan mesin permainan (`ProsesGame` yang mengimplementasikan `Runnable`). Komunikasi dengan antarmuka pengguna hanya dilakukan melalui kontrak `KontrakPresenter`, `KontrakView`, dan objek transfer `GameSnapshot`.
3. `view`: Menangani antarmuka desktop (`TampilMenu` sebagai `JFrame`, `ArenaPanel` sebagai `JPanel` kanvas permainan), pemutaran audio (`SoundManager`), dan konstanta palet (`ThemePalette`). Paket ini tidak mengakses SQL atau kelas `DB` secara langsung.
4. `Main.java`: Titik masuk aplikasi yang menjalankan `TampilMenu` pada Event Dispatch Thread (EDT).

### Diagram Alur MVP

```mermaid
flowchart LR
    MAIN[Main.java] -->|EDT invokeLater| MENU[view.TampilMenu]
    MENU -->|MenuPresenter| PA[presenter.ProsesAchievement]
    PA -->|CRUD tachievement| TA[model.TabelAchievement]
    TA -->|extends| DB[model.DB]
    DB -->|JDBC| MYSQL[(MySQL dbecowarrior)]
    PA -->|MenuView callbacks| MENU

    MENU -->|Klik Play| ARENA[view.ArenaPanel]
    ARENA -->|GamePresenter input WASD, Klik, Summon, Shop, Space| PG[presenter.ProsesGame]
    PG -->|Load peta .tmj| TML[model.TiledMapLoader]
    PG -->|Update & cek kolisi| ENT[model.GameEntity Hierarchy]
    PG -->|GameSnapshot read-only| ARENA
    PG -->|Simpan akumulasi skor| TA
```

---

## Diagram Kelas

```mermaid
classDiagram
    class Main {
        +main(String[] args)
    }

    class DB {
        #Connection conn
        #Statement stmt
        #ResultSet rs
        +createQuery(String)
        +createUpdate(String)
        +closeResult()
        +closeConnection()
    }

    class TabelAchievement {
        +getAllAchievements() List~Achievement~
        +findByUsername(String) Achievement
        +registerOrGetOnPlay(String) Achievement
        +addSessionResult(String, int, int, int)
    }

    class Achievement {
        -String username
        -int destroyer
        -int fire
        -int achievement
        +getRankName() String
        +getStartingCoinSubsidy() int
        +getCooldownMultiplier() double
        +getProjectileSpeedMultiplier() double
        +getMaxActiveEcoWarriors() int
        +hasSplashUpgrade() boolean
    }

    class GameEntity {
        <<abstract>>
        #double x
        #double y
        #int width
        #int height
        #double speed
        #boolean active
        +update(double dt)*
        +getDistanceTo(double, double) double
    }

    class EcoWarrior {
        <<abstract>>
        #int waterAmmo
        #int maxWaterAmmo
        #boolean refilling
        +canShoot() boolean
        +stepRefill(double, double) boolean
        +shootAt(...)* WaterProjectile
    }

    class EcoCommander {
        +updateCommanderMovement(...)
    }
    class HydroDrone
    class AquaRanger

    class Destroyer {
        <<abstract>>
        #int hp
        #int maxHp
        #int scoreValue
        +takeDamage(int)
        +shouldSpawnFire() boolean
    }

    class PyroRunner
    class HeavyDozer
    class Bunker
    class CloudSeeder
    class FireSpot
    class TreeZone
    class WaterProjectile
    class SplashEffect
    class FloatingText
    class TiledMapLoader
    class TiledMapData

    class KontrakPresenter {
        <<interface>>
    }
    class KontrakView {
        <<interface>>
    }
    class ProsesAchievement
    class ProsesGame {
        +run()
    }
    class GameSnapshot
    class TampilMenu
    class ArenaPanel
    class SoundManager

    Main --> TampilMenu
    DB <|-- TabelAchievement
    TabelAchievement --> Achievement
    GameEntity <|-- EcoWarrior
    GameEntity <|-- Destroyer
    GameEntity <|-- Bunker
    GameEntity <|-- CloudSeeder
    GameEntity <|-- FireSpot
    GameEntity <|-- TreeZone
    GameEntity <|-- WaterProjectile
    EcoWarrior <|-- EcoCommander
    EcoWarrior <|-- HydroDrone
    EcoWarrior <|-- AquaRanger
    Destroyer <|-- PyroRunner
    Destroyer <|-- HeavyDozer

    KontrakPresenter <|.. ProsesAchievement
    KontrakPresenter <|.. ProsesGame
    KontrakView <|.. TampilMenu
    KontrakView <|.. ArenaPanel
    TampilMenu --> ProsesAchievement
    TampilMenu --> ArenaPanel
    TampilMenu --> SoundManager
    ArenaPanel --> ProsesGame
    ArenaPanel --> SoundManager
    ProsesGame --> GameSnapshot
    ProsesGame --> TiledMapLoader
    TiledMapLoader --> TiledMapData
```

---

## Mekanik Permainan

1. **Menu Utama dan Basis Data `tachievement`**

   * Saat aplikasi dijalankan, seluruh baris tabel `tachievement` (`username`, `destroyer`, `fire`, `achievement`) langsung ditampilkan dalam tabel gulir.
   * `username` baru hanya disimpan ke basis data ketika tombol **Play** diklik. Jika `username` sudah terdaftar, skor sesi akan diakumulasikan ke data lama.
   * Total `achievement` historis menentukan pangkat (`Recruit`, `Forest Scout`, `Aqua Ranger`, `Eco Commander`) serta subsidi Coin awal pemerintah (`+0`, `+50`, `+100`, `+150` Coin), kecepatan tembak, dan kapasitas pasukan.
2. **Komandan (`WASD`) dan Pasukan Bunker**

   * Pemain mengendalikan satu unit `EcoCommander` secara bebas menggunakan `W`, `A`, `S`, `D` atau tombol panah.
   * `Bunker Eco Warrior` di kanan bawah menurunkan pasukan awal (`HydroDrone` dan `AquaRanger`) agar pertahanan berjalan sebagai regu, bukan karakter tunggal.
   * Klik kanan pada arena menetapkan titik fokus (*Rally Point*) bagi pasukan otomatis.
   * Klik kiri pada titik api atau `Destroyer` memerintahkan unit `EcoWarrior` terdekat yang masih memiliki air di tangkinya untuk menembakkan `WaterProjectile`.
3. **Sungai dan Tangki Air**

   * Peta `arena_map.tmj` menyediakan 3 zona sungai (`RiverZone`) dan 18 titik pohon dinamis (`TreeZone` dengan 4 kondisi visual: sehat, layu, terbakar, hangus).
   * Setiap `EcoWarrior` memiliki kapasitas tangki air (`waterAmmo`). Ketika tangki kosong, pasukan otomatis bergerak menuju sungai terdekat untuk mengisi ulang air, sedangkan `EcoCommander` diisi ulang saat digerakkan ke area sungai.
4. **Ekonomi Coin dan Meriam Garam TMC**

   * Memadamkan api (`+15 Coin`), melumpuhkan `PyroRunner` (`+35 Coin`), melumpuhkan `HeavyDozer` (`+65 Coin`), dan menyelesaikan Wave memberi tambahan Coin operasional.
   * Selama Wave berlangsung, pemain dapat memanggil unit kapan saja lewat dock bawah atau tombol angka: `[1] HydroDrone` (60 Coin), `[2] AquaRanger` (90 Coin), dan `[3] CloudSeeder` Meriam Garam TMC (120 Coin, maksimal 4 unit pada slot strategis).
   * Setiap `CloudSeeder` menembakkan partikel garam NaCl ke langit untuk mengisi bar Hujan Buatan (`0%` sampai `100%`). Saat mencapai `100%`, pemain menekan `E` (atau klik kartu `[E] HUJAN TMC`) untuk menurunkan hujan di seluruh arena.
   * Setelah seluruh Destroyer pada satu Wave lumpuh, terbuka Toko Upgrade Pemerintah untuk meningkatkan level Tekanan Air, Tangki Air, Pompa Sungai, atau memulihkan Kesehatan Hutan sebelum memulai Wave berikutnya.
5. **Akhir Sesi**

   * Menekan tombol `Space` menghentikan thread game loop secara aman, menyimpan akumulasi skor ke `tachievement`, dan kembali ke Menu Utama.
   * Jika `Forest Health` mencapai `0%`, permainan berakhir (**Game Over**), skor sesi tetap disimpan ke basis data, dan ringkasan hasil ditampilkan.

---

## Struktur Direktori

```text
Tugas_Masa_Depan/
├── dbecowarrior.sql
├── CREDITS.txt
├── README.md
└── src/
    ├── Main.java
    ├── lib/
    │   └── mysql-connector-j-26.7.0.jar
    ├── assets/
    │   ├── images/        (sprite sheet animasi 4 arah, bunker, pohon 4 tahap, efek api & air)
    │   ├── maps/          (arena_map.tmj dan tileset 32x32 px)
    │   └── sounds/        (bgm_menu.wav dan 4 file SFX .wav)
    ├── model/
    ├── presenter/
    └── view/
```

---

## Prasyarat dan Cara Menjalankan

### Prasyarat

* Java Development Kit (JDK) terpasang dan tersedia di `PATH` (diuji pada JDK 26).
* Server MySQL lokal aktif (misalnya melalui Laragon atau XAMPP) pada `localhost:3306` dengan user `root` tanpa password (sesuai konfigurasi di `src/model/DB.java`).

### Setup Basis Data

Impor berkas `dbecowarrior.sql` ke MySQL:

```sql
SOURCE dbecowarrior.sql;
```

Tabel `tachievement` dibuat tanpa `PRIMARY KEY` dan berisi tepat 4 kolom (`username`, `destroyer`, `fire`, `achievement`).

### Kompilasi Manual dan Eksekusi (CLI)

Jalankan dari dalam direktori `src/`:

```powershell
javac -cp ".;lib\mysql-connector-j-26.7.0.jar" model\*.java presenter\*.java view\*.java Main.java
java -cp ".;lib\mysql-connector-j-26.7.0.jar" Main
```

---

## Ringkasan Kontrol

| Masukan                                     | Fungsi                                                                          |
| :------------------------------------------ | :------------------------------------------------------------------------------ |
| `W`, `A`, `S`, `D` / Panah          | Menggerakkan `EcoCommander` (masuk zona sungai untuk isi ulang air)           |
| Klik Kiri Mouse                             | Membidik api atau `Destroyer` oleh `EcoWarrior` terdekat yang siap tembak   |
| Klik Kanan Mouse                            | Menetapkan titik kumpul (*Rally Point*) pasukan otomatis                      |
| `1`, `2`, `3` (saat Wave)             | Summon `HydroDrone`, `AquaRanger`, atau `CloudSeeder` menggunakan Coin    |
| `1`, `2`, `3`, `4` (saat Toko Wave) | Membeli upgrade Tekanan Air, Tangki Air, Pompa Sungai, atau Rehab Hutan         |
| `Enter` (saat Toko Wave)                  | Memulai Wave berikutnya                                                         |
| `E`                                       | Mengaktifkan Hujan Buatan TMC ketika bar garam mencapai `100%`                |
| `Space`                                   | Menghentikan permainan, menyimpan skor ke `tachievement`, dan kembali ke Menu |

---

## Kredit Aset

* **Tileset Peta (`.tmj`):** Sprout Lands Asset Pack oleh Cup Nooble (di-upscale 2x menjadi `32x32` px).
* **Karakter 4 Arah:** Digenerate oleh penulis menggunakan PixelLab (`eco_commander`, `eco_ranger`, `destroyer_runner`).
* **Unit Mesin, Bunker, dan Pohon 4 Tahap:** Dibuat oleh penulis menggunakan skrip Python Pillow (`eco_drone`, `cloud_seeder`, `destroyer_dozer`, `bunker_eco`, `bunker_destroyer`, `tree_states`).
* **Animasi Api:** `pack_effect_fire_column` oleh sanctumpixel.
* **Animasi Air dan Percikan:** `Water Effect 2` oleh Pimen.
* **Audio:** BGM Menu oleh Mixkit (`Silent Descent`) serta 4 berkas SFX format WAV 16-bit PCM.
