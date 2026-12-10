package model;

// Merepresentasikan pohon di arena tengah yang menjadi sasaran pembakaran Destroyer.
public class TreeZone extends GameEntity {
    private double burnLevel;

    // Menempatkan pohon pada posisi tertentu dengan tingkat kehangusan awal nol.
    public TreeZone(double x, double y, int size) {
        super(x, y, size, size, 0.0);
        this.burnLevel = 0.0;
    }

    // Memulihkan warna daun secara perlahan ketika api di dekatnya sudah dipadamkan.
    @Override
    public void update(double dt) {
        if (burnLevel > 0.0) {
            burnLevel = Math.max(0.0, burnLevel - dt * 0.05);
        }
    }

    // Menaikkan tingkat panas/hangus pohon hingga batas maksimal 1.0 akibat api di dekatnya.
    public void applyHeat(double amount) {
        burnLevel = Math.min(1.0, burnLevel + amount);
    }

    // Mengambil rasio kehangusan pohon (0.0 segar hingga 1.0 hangus) untuk pewarnaan di View.
    public double getBurnLevel() {
        return burnLevel;
    }
}
