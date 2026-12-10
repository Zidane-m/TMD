package model;

// Menyediakan posisi, dimensi, kecepatan, perhitungan jarak, dan pemeriksaan klik hitbox bersama.
public abstract class GameEntity {
    protected double x;
    protected double y;
    protected int width;
    protected int height;
    protected double speed;
    protected boolean active;

    // Menginisialisasi posisi awal, ukuran gambar, dan kecepatan gerak entitas dalam keadaan aktif.
    public GameEntity(double x, double y, int width, int height, double speed) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.active = true;
    }

    // Memperbarui perilaku atau posisi entitas tiap frame sesuai delta waktu (detik).
    public abstract void update(double dt);

    // Menghitung jarak Euclidean dari pusat entitas ke titik koordinat tujuan.
    public double getDistanceTo(double targetX, double targetY) {
        double dx = this.x - targetX;
        double dy = this.y - targetY;
        return Math.sqrt(dx * dx + dy * dy);
    }

    // Padding hitbox membuat target bergerak lebih nyaman diklik dengan mouse.
    public boolean containsPoint(double px, double py, double padding) {
        double halfW = (this.width / 2.0) + padding;
        double halfH = (this.height / 2.0) + padding;
        return Math.abs(px - this.x) <= halfW && Math.abs(py - this.y) <= halfH;
    }

    // Mengambil posisi horizontal X pusat entitas.
    public double getX() {
        return x;
    }

    // Mengatur posisi horizontal X pusat entitas.
    public void setX(double x) {
        this.x = x;
    }

    // Mengambil posisi vertikal Y pusat entitas.
    public double getY() {
        return y;
    }

    // Mengatur posisi vertikal Y pusat entitas.
    public void setY(double y) {
        this.y = y;
    }

    // Mengambil lebar visual entitas dalam piksel.
    public int getWidth() {
        return width;
    }

    // Mengambil tinggi visual entitas dalam piksel.
    public int getHeight() {
        return height;
    }

    // Mengambil kecepatan gerak entitas (piksel per detik).
    public double getSpeed() {
        return speed;
    }

    // Memeriksa apakah entitas masih aktif di arena atau sudah harus dihapus.
    public boolean isActive() {
        return active;
    }

    // Mengubah status keaktifan entitas di arena.
    public void setActive(boolean active) {
        this.active = active;
    }
}
