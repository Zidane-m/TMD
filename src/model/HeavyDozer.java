package model;

// Destroyer berat (HP dasar 6 + bonus wave) yang jauh lebih cepat dilumpuhkan oleh AquaRanger/Komandan.
public class HeavyDozer extends Destroyer {

    // Membuat HeavyDozer berukuran 48x38, kecepatan 50 px/s, HP dasar 6, dan interval api 4 detik.
    public HeavyDozer(double x, double y) {
        this(x, y, 0);
    }

    // Membuat HeavyDozer dengan tambahan HP bonus berdasarkan gelombang saat ini.
    public HeavyDozer(double x, double y, int waveBonusHp) {
        super(x, y, 48, 38, 50.0, 6 + Math.max(0, waveBonusHp), 4.0, 35);
    }

    // Mengembalikan identitas tipe unit HeavyDozer untuk kebutuhan render di View.
    @Override
    public String getUnitType() {
        return "HeavyDozer";
    }
}
