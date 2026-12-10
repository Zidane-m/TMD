package model;

// Mengelola timer kemunculan (spawn) unit baru dari masing-masing kubu di arena.
public class Bunker extends GameEntity {
    public enum Type {
        ECO_WARRIOR,
        DESTROYER
    }

    private final Type type;
    private double spawnTimer;
    private double spawnInterval;

    // Mengatur posisi markas, jenis kubu, ukuran gambar, dan jeda antar kemunculan unit.
    public Bunker(Type type, double x, double y, int size, double spawnInterval) {
        super(x, y, size, size, 0.0);
        this.type = type;
        this.spawnInterval = spawnInterval;
        // Mulai hampir siap spawn agar pemain langsung melihat aksi saat game dimulai.
        this.spawnTimer = spawnInterval * 0.65;
    }

    // Menambahkan waktu tunggu menuju kemunculan unit berikutnya.
    @Override
    public void update(double dt) {
        this.spawnTimer += dt;
    }

    // Memeriksa apakah bunker sudah siap melahirkan unit baru.
    public boolean isReadyToSpawn() {
        return this.spawnTimer >= this.spawnInterval;
    }

    // Mengulang timer spawn ke nol setelah unit dilahirkan.
    public void resetSpawnTimer() {
        this.spawnTimer = 0.0;
    }

    // Mengambil jenis kubu bunker (ECO_WARRIOR atau DESTROYER).
    public Type getType() {
        return type;
    }

    // Mengambil durasi jeda antar spawn unit dalam detik.
    public double getSpawnInterval() {
        return spawnInterval;
    }

    // Mengatur ulang durasi jeda spawn untuk menyesuaikan tingkat kesulitan atau pangkat.
    public void setSpawnInterval(double spawnInterval) {
        this.spawnInterval = spawnInterval;
    }
}
