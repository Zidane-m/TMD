package model;

// Destroyer cepat (HP 1) yang sering memicu titik api di area hutan.
public class PyroRunner extends Destroyer {

    // Membuat PyroRunner berukuran 38x38, kecepatan 84 px/s, HP 1, dan interval api 3 detik.
    public PyroRunner(double x, double y) {
        super(x, y, 38, 38, 84.0, 1, 3.0, 25);
    }

    // Mengembalikan identitas tipe unit PyroRunner untuk kebutuhan render di View.
    @Override
    public String getUnitType() {
        return "PyroRunner";
    }
}
