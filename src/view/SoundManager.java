package view;

import java.io.File;
import java.net.URL;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

// Memuat file audio WAV dari assets/sounds secara aman dan mengontrol volume lewat MASTER_GAIN.
public class SoundManager {
    private Clip bgmClip;
    private Clip shootClip;
    private Clip fireOutClip;
    private Clip destroyerHitClip;
    private Clip gameOverClip;

    private boolean muted = false;
    private int volumePercent = 75;

    // Memuat seluruh klip musik menu dan efek suara permainan saat aplikasi dimulai.
    public SoundManager() {
        bgmClip = loadClip("assets/sounds/bgm_menu.wav");
        shootClip = loadClip("assets/sounds/sfx_shoot.wav");
        fireOutClip = loadClip("assets/sounds/sfx_fire_out.wav");
        destroyerHitClip = loadClip("assets/sounds/sfx_destroyer_hit.wav");
        gameOverClip = loadClip("assets/sounds/sfx_gameover.wav");
        applyVolumeToAll();
    }

    // Membaca file audio dari folder kerja atau resource classpath; mengembalikan null jika file belum ada.
    private Clip loadClip(String path) {
        try {
            AudioInputStream ais = null;
            File localFile = new File(path);
            if (localFile.exists() && localFile.isFile()) {
                ais = AudioSystem.getAudioInputStream(localFile);
            } else {
                URL url = getClass().getResource("/" + path);
                if (url != null) {
                    ais = AudioSystem.getAudioInputStream(url);
                }
            }
            if (ais != null) {
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                return clip;
            }
        } catch (Exception e) {
            System.err.println("Audio opsional tidak dimuat (" + path + "): " + e.getMessage());
        }
        return null;
    }

    // Memutar musik latar menu utama secara berulang terus-menerus.
    public void playMenuBgm() {
        if (bgmClip == null) {
            return;
        }
        try {
            applyGain(bgmClip);
            if (!bgmClip.isRunning()) {
                bgmClip.setFramePosition(0);
                bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } catch (Exception ignored) {
        }
    }

    // Menghentikan pemutaran musik latar menu.
    public void stopMenuBgm() {
        if (bgmClip != null && bgmClip.isRunning()) {
            bgmClip.stop();
        }
    }

    // Memutar efek suara tembakan air dari Eco Warrior.
    public void playShoot() {
        playEffect(shootClip);
    }

    // Memutar efek suara ketika titik api berhasil dipadamkan.
    public void playFireOut() {
        playEffect(fireOutClip);
    }

    // Memutar efek suara ketika unit Destroyer berhasil dilumpuhkan.
    public void playDestroyerHit() {
        playEffect(destroyerHitClip);
    }

    // Memutar efek suara penutup ketika terjadi Game Over.
    public void playGameOver() {
        playEffect(gameOverClip);
    }

    // Mengulang klip suara dari posisi awal agar efek terdengar responsif saat diklik cepat.
    private void playEffect(Clip clip) {
        if (clip == null || muted || volumePercent <= 0) {
            return;
        }
        try {
            applyGain(clip);
            if (clip.isRunning()) {
                clip.stop();
            }
            clip.setFramePosition(0);
            clip.start();
        } catch (Exception ignored) {
        }
    }

    // Mengaktifkan atau mematikan mode bisu (mute) dan langsung menerapkannya ke seluruh klip.
    public void setMuted(boolean muted) {
        this.muted = muted;
        applyVolumeToAll();
    }

    // Mengecek apakah audio sedang dalam status bisu (mute).
    public boolean isMuted() {
        return muted;
    }

    // Mengatur persentase volume suara (0 sampai 100) dari slider UI.
    public void setVolumePercent(int percent) {
        this.volumePercent = Math.max(0, Math.min(100, percent));
        applyVolumeToAll();
    }

    // Mengambil nilai persentase volume suara saat ini.
    public int getVolumePercent() {
        return volumePercent;
    }

    // Memeriksa apakah minimal satu file audio berhasil dimuat dari folder assets/sounds.
    public boolean hasAnyAudioLoaded() {
        return bgmClip != null || shootClip != null || fireOutClip != null
            || destroyerHitClip != null || gameOverClip != null;
    }

    // Menerapkan pengaturan volume dan status mute ke seluruh klip yang tersedia.
    private void applyVolumeToAll() {
        applyGain(bgmClip);
        applyGain(shootClip);
        applyGain(fireOutClip);
        applyGain(destroyerHitClip);
        applyGain(gameOverClip);
    }

    // Mengonversi persentase linear (0-100) ke skala desibel (dB) pada kontrol MASTER_GAIN Java Sound.
    private void applyGain(Clip clip) {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        if (muted || volumePercent <= 0) {
            gain.setValue(gain.getMinimum());
            return;
        }
        float linear = volumePercent / 100.0f;
        float dB = (float) (20.0 * Math.log10(Math.max(0.0001, linear)));
        float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
        gain.setValue(clamped);
    }

    // Menutup seluruh resource audio sebelum aplikasi berhenti.
    public void dispose() {
        closeClip(bgmClip);
        closeClip(shootClip);
        closeClip(fireOutClip);
        closeClip(destroyerHitClip);
        closeClip(gameOverClip);
    }

    // Menghentikan dan melepaskan satu objek Clip secara aman.
    private void closeClip(Clip clip) {
        if (clip != null) {
            try {
                clip.stop();
                clip.close();
            } catch (Exception ignored) {
            }
        }
    }
}
