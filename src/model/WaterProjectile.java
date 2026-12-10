package model;

// Menghitung vektor arah gerak lurus proyektil air sampai menghantam target atau tiba di tujuan.
public class WaterProjectile extends GameEntity {
    private final double targetX;
    private final double targetY;
    private final int damage;
    private final double splashRadius;
    private double vx;
    private double vy;

    // Menginisialisasi posisi asal peluru, koordinat tujuan, damage, dan radius percikan air.
    public WaterProjectile(double x, double y, double targetX, double targetY, double speed, int damage, double splashRadius) {
        super(x, y, 18, 18, speed);
        this.targetX = targetX;
        this.targetY = targetY;
        this.damage = damage;
        this.splashRadius = splashRadius;

        double dx = targetX - x;
        double dy = targetY - y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist > 0.001) {
            this.vx = (dx / dist) * speed;
            this.vy = (dy / dist) * speed;
        } else {
            this.vx = 0.0;
            this.vy = 0.0;
        }
    }

    // Menggerakkan proyektil setiap frame hingga tiba di titik klik tujuan.
    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        double stepDist = speed * dt;
        if (getDistanceTo(targetX, targetY) <= stepDist + 6.0) {
            this.x = targetX;
            this.y = targetY;
            this.active = false;
            return;
        }
        this.x += vx * dt;
        this.y += vy * dt;
    }

    // Memeriksa apakah proyektil sudah sampai di tujuan sehingga perlu meledakkan efek percikan.
    public boolean hasReachedDestination() {
        return !active;
    }

    // Mengambil koordinat X titik target tembakan.
    public double getTargetX() {
        return targetX;
    }

    // Mengambil koordinat Y titik target tembakan.
    public double getTargetY() {
        return targetY;
    }

    // Mengambil nilai damage tembakan terhadap Destroyer.
    public int getDamage() {
        return damage;
    }

    // Mengambil radius efek percikan air saat mengenai area target.
    public double getSplashRadius() {
        return splashRadius;
    }

    // Mengambil komponen kecepatan horizontal peluru.
    public double getVx() {
        return vx;
    }

    // Mengambil komponen kecepatan vertikal peluru.
    public double getVy() {
        return vy;
    }
}
