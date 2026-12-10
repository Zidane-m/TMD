package model;

// Menyimpan teks skor atau status singkat yang melayang ke atas lalu memudar di arena.
public class FloatingText {
    private final double x;
    private double y;
    private final String text;
    private final boolean highlight;
    private double elapsed;
    private final double duration;

    // Menyiapkan posisi awal, isi teks, penanda warna aksen, dan lama tampilnya.
    public FloatingText(double x, double y, String text, boolean highlight, double duration) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.highlight = highlight;
        this.elapsed = 0.0;
        this.duration = duration;
    }

    // Menggerakkan teks perlahan ke atas dan menambah waktu hidupnya setiap frame.
    public void update(double dt) {
        this.elapsed += dt;
        this.y -= dt * 28.0;
    }

    // Memeriksa apakah durasi tampil teks sudah selesai sehingga siap dihapus.
    public boolean isFinished() {
        return elapsed >= duration;
    }

    // Mengambil rasio progres animasi (0.0 sampai 1.0) untuk mengatur transparansi.
    public double getProgress() {
        return Math.min(1.0, elapsed / Math.max(0.01, duration));
    }

    // Mengambil koordinat horizontal teks.
    public double getX() {
        return x;
    }

    // Mengambil koordinat vertikal teks saat ini.
    public double getY() {
        return y;
    }

    // Mengambil isi tulisan yang ditampilkan di layar.
    public String getText() {
        return text;
    }

    // Menentukan apakah teks memakai warna aksen emas (combo/bonus) atau putih biasa.
    public boolean isHighlight() {
        return highlight;
    }
}
