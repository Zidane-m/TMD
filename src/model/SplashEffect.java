package model;

// Menyimpan progres animasi gelombang lingkaran sementara sebelum otomatis hilang dari arena.
public class SplashEffect {
    private final double x;
    private final double y;
    private final double maxRadius;
    private final double duration;
    private final boolean targetRing;
    private double elapsed;

    // Membuat efek baru pada koordinat target dengan radius maksimum dan durasi tertentu.
    public SplashEffect(double x, double y, double maxRadius, double duration, boolean targetRing) {
        this.x = x;
        this.y = y;
        this.maxRadius = maxRadius;
        this.duration = duration;
        this.targetRing = targetRing;
        this.elapsed = 0.0;
    }

    // Menambah waktu berjalan animasi tiap frame.
    public void update(double dt) {
        this.elapsed += dt;
    }

    // Memeriksa apakah durasi animasi efek sudah selesai dan siap dihapus.
    public boolean isFinished() {
        return elapsed >= duration;
    }

    // Mengembalikan progres animasi ternormalisasi (0.0 sampai 1.0) untuk radius dan transparansi.
    public double getProgress() {
        return Math.min(1.0, elapsed / duration);
    }

    // Mengambil titik pusat X efek.
    public double getX() {
        return x;
    }

    // Mengambil titik pusat Y efek.
    public double getY() {
        return y;
    }

    // Mengambil radius maksimal lingkaran efek.
    public double getMaxRadius() {
        return maxRadius;
    }

    // Menandakan apakah efek ini berupa cincin bidikan klik mouse (true) atau percikan air (false).
    public boolean isTargetRing() {
        return targetRing;
    }
}
