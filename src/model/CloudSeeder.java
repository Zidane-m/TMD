package model;

// Alat Meriam Garam TMC (Cloud Seeder) yang menembakkan partikel garam NaCl ke langit untuk mengisi Bar Hujan Buatan.
public class CloudSeeder extends GameEntity {
    private final double fireInterval;
    private double fireTimer;
    private double animTimer;
    private boolean firingAnimation;
    private boolean firedPulse;

    public CloudSeeder(double x, double y) {
        super(x, y, 56, 56, 0.0);
        this.fireInterval = 1.6;
        this.fireTimer = 0.4;
        this.animTimer = 0.0;
        this.firingAnimation = false;
        this.firedPulse = false;
    }

    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        fireTimer += dt;
        if (fireTimer >= fireInterval) {
            fireTimer -= fireInterval;
            firingAnimation = true;
            animTimer = 0.0;
            firedPulse = true;
        }
        if (firingAnimation) {
            animTimer += dt;
            if (animTimer >= 0.56) {
                firingAnimation = false;
                animTimer = 0.0;
            }
        }
    }

    // Mengambil dan mereset sinyal tembakan garam satu kali agar Presenter memunculkan efek garam & menambah bar hujan.
    public boolean consumeFiredPulse() {
        if (firedPulse) {
            firedPulse = false;
            return true;
        }
        return false;
    }

    // Mengembalikan indeks frame (0..3) untuk sprite sheet cloud_seeder_anim.png.
    public int getAnimFrameIndex() {
        if (!firingAnimation) {
            return 0;
        }
        int frame = (int) ((animTimer / 0.56) * 4.0);
        return Math.max(0, Math.min(3, frame));
    }
}
