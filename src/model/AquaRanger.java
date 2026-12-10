package model;

// Unit Eco Warrior darat bertekanan tinggi yang efektif melumpuhkan HeavyDozer dan api yang berdekatan.
public class AquaRanger extends EcoWarrior {

    // Membuat AquaRanger berukuran 46x46 dengan kecepatan 90 px/s, jeda tembak 1.20 detik, dan tangki awal 5 tembakan.
    public AquaRanger(double x, double y) {
        super(x, y, 46, 46, 90.0, 1.20, 400.0, 5);
    }

    @Override
    public boolean isFlying() {
        return false;
    }

    @Override
    public WaterProjectile shootAt(double targetX, double targetY, double cooldownMult, double speedMult, boolean splashUpgrade) {
        aimAt(targetX, targetY);
        this.cooldownTimer = this.baseCooldown * cooldownMult;
        consumeWater();
        double splash = splashUpgrade ? 58.0 : 28.0;
        return new WaterProjectile(this.x, this.y, targetX, targetY, this.projectileSpeed * speedMult, 3, splash);
    }

    @Override
    public String getUnitType() {
        return "AquaRanger";
    }
}
