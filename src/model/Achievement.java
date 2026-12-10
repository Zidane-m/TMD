package model;

// Menyimpan skor pemain dan menghitung tingkat upgrade Eco Warrior berdasarkan total achievement.
public class Achievement {
    private String username;
    private int destroyer;
    private int fire;
    private int achievement;

    // Mengisi seluruh data skor pemain dari basis data atau nilai awal.
    public Achievement(String username, int destroyer, int fire, int achievement) {
        this.username = username;
        this.destroyer = destroyer;
        this.fire = fire;
        this.achievement = achievement;
    }

    // Mengambil username pemain.
    public String getUsername() {
        return username;
    }

    // Mengubah username pemain.
    public void setUsername(String username) {
        this.username = username;
    }

    // Mengambil jumlah destroyer yang telah dilumpuhkan.
    public int getDestroyer() {
        return destroyer;
    }

    // Mengubah jumlah destroyer yang dilumpuhkan.
    public void setDestroyer(int destroyer) {
        this.destroyer = destroyer;
    }

    // Mengambil jumlah titik api yang telah dipadamkan.
    public int getFire() {
        return fire;
    }

    // Mengubah jumlah titik api yang dipadamkan.
    public void setFire(int fire) {
        this.fire = fire;
    }

    // Mengambil total skor achievement pemain.
    public int getAchievement() {
        return achievement;
    }

    // Mengubah total skor achievement pemain.
    public void setAchievement(int achievement) {
        this.achievement = achievement;
    }

    // Pangkat Eco Warrior ditentukan oleh total achievement historis di database.
    public String getRankName() {
        if (achievement >= 600) {
            return "Eco Commander";
        }
        if (achievement >= 300) {
            return "Aqua Ranger";
        }
        if (achievement >= 100) {
            return "Forest Scout";
        }
        return "Recruit";
    }

    // Mempercepat jeda antar tembakan Eco Warrior sesuai pangkat yang dicapai.
    public double getCooldownMultiplier() {
        if (achievement >= 600) {
            return 0.65;
        }
        if (achievement >= 300) {
            return 0.75;
        }
        if (achievement >= 100) {
            return 0.80;
        }
        return 1.0;
    }

    // Menambah kecepatan laju peluru air pada permainan berikutnya.
    public double getProjectileSpeedMultiplier() {
        if (achievement >= 600) {
            return 1.30;
        }
        if (achievement >= 300) {
            return 1.20;
        }
        if (achievement >= 100) {
            return 1.15;
        }
        return 1.0;
    }

    // Menambah batas jumlah Eco Warrior aktif di arena untuk skor tinggi.
    public int getMaxActiveEcoWarriors() {
        if (achievement >= 600) {
            return 6;
        }
        if (achievement >= 300) {
            return 5;
        }
        return 4;
    }

    // Membuka efek percikan area air mulai pangkat Aqua Ranger (achievement >= 300).
    public boolean hasSplashUpgrade() {
        return achievement >= 300;
    }

    // Memberikan subsidi Coin awal pemerintah pada sesi berikutnya berdasarkan total achievement di DB.
    public int getStartingCoinSubsidy() {
        if (achievement >= 600) {
            return 150;
        }
        if (achievement >= 300) {
            return 100;
        }
        if (achievement >= 100) {
            return 50;
        }
        return 0;
    }
}
