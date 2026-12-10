package model;

// Mewarisi GameEntity dan menjadi induk bagi PyroRunner serta HeavyDozer.
public abstract class Destroyer extends GameEntity {
    protected int hp;
    protected int maxHp;
    protected double fireSpawnTimer;
    protected double fireSpawnInterval;
    protected int scoreValue;
    protected double targetX;
    protected double targetY;
    protected double facingAngle;

    // Mengatur ketahanan HP, jeda menyalakan api, dan poin skor saat Destroyer dilumpuhkan.
    public Destroyer(double x, double y, int width, int height, double speed, int maxHp, double fireSpawnInterval, int scoreValue) {
        super(x, y, width, height, speed);
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.fireSpawnInterval = fireSpawnInterval;
        this.fireSpawnTimer = fireSpawnInterval * 0.45;
        this.scoreValue = scoreValue;
        this.targetX = x;
        this.targetY = y;
        this.facingAngle = -Math.PI / 4.0;
    }

    // Menggerakkan Destroyer menuju pohon target sekaligus menambah timer pembuat api.
    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        fireSpawnTimer += dt;

        double dx = targetX - x;
        double dy = targetY - y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist > 4.0) {
            double step = Math.min(dist, speed * dt);
            x += (dx / dist) * step;
            y += (dy / dist) * step;
            facingAngle = Math.atan2(dy, dx);
        }
    }

    // Memeriksa apakah Destroyer sudah mencapai lokasi target untuk memilih pohon berikutnya.
    public boolean needsNewTarget() {
        return getDistanceTo(targetX, targetY) <= 8.0;
    }

    // Menentukan koordinat tujuan pergerakan Destroyer selanjutnya di area hutan.
    public void setMoveTarget(double tx, double ty) {
        this.targetX = tx;
        this.targetY = ty;
    }

    // Mengecek apakah sudah waktunya Destroyer memunculkan titik api baru di posisinya.
    public boolean shouldSpawnFire() {
        return active && fireSpawnTimer >= fireSpawnInterval;
    }

    // Mengulang timer pemunculan api setelah titik api baru dibuat.
    public void resetFireSpawnTimer() {
        this.fireSpawnTimer = 0.0;
    }

    // Mengurangi HP Destroyer saat terkena tembakan air; menonaktifkan unit jika HP habis.
    public void takeDamage(int dmg) {
        this.hp -= dmg;
        if (this.hp <= 0) {
            this.hp = 0;
            this.active = false;
        }
    }

    // Mengembalikan nama tipe unit Destroyer untuk kebutuhan render di View.
    public abstract String getUnitType();

    // Mengambil sisa HP unit saat ini.
    public int getHp() {
        return hp;
    }

    // Mengambil HP maksimal unit untuk menggambar persentase bar HP.
    public int getMaxHp() {
        return maxHp;
    }

    // Mengambil poin achievement yang didapat pemain saat melumpuhkan unit ini.
    public int getScoreValue() {
        return scoreValue;
    }

    // Mengambil sudut arah gerak unit dalam radian.
    public double getFacingAngle() {
        return facingAngle;
    }
}
