package model;

// Destroyer lambat (HP 3) yang membutuhkan beberapa tembakan air untuk dilumpuhkan.
public class HeavyDozer extends Destroyer {

    // Membuat HeavyDozer berukuran 48x38, kecepatan 50 px/s, HP 3, dan interval api 4 detik.
    public HeavyDozer(double x, double y) {
        super(x, y, 48, 38, 50.0, 3, 4.0, 25);
    }

    // Mengembalikan identitas tipe unit HeavyDozer untuk kebutuhan render di View.
    @Override
    public String getUnitType() {
        return "HeavyDozer";
    }
}
