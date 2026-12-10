package model;

// Mewakili nyala api di hutan yang harus dipadamkan oleh tembakan air Eco Warrior.
public class FireSpot extends GameEntity {
    private int hp;
    private double animPhase;
    private double ageSeconds;

    // Memunculkan titik api baru pada koordinat tertentu dengan 1 tingkat kekuatan nyala.
    public FireSpot(double x, double y) {
        super(x, y, 36, 40, 0.0);
        this.hp = 1;
        this.animPhase = (x + y) * 0.05;
        this.ageSeconds = 0.0;
    }

    // Memajukan fase denyut lidah api dan mencatat lama api menyala di arena.
    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        this.animPhase += dt * 7.0;
        this.ageSeconds += dt;
    }

    // Mengurangi kekuatan api ketika terkena air; padam dan nonaktif jika HP habis.
    public void extinguish(int power) {
        this.hp -= power;
        if (this.hp <= 0) {
            this.hp = 0;
            this.active = false;
        }
    }

    // Mengambil nilai fase gelombang untuk animasi ukuran lidah api di View.
    public double getAnimPhase() {
        return animPhase;
    }

    // Mengambil durasi berapa detik titik api sudah menyala.
    public double getAgeSeconds() {
        return ageSeconds;
    }
}
