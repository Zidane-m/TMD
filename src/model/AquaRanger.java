package model;

// Unit Eco Warrior berat yang efektif melumpuhkan HeavyDozer dan api yang berdekatan.
public class AquaRanger extends EcoWarrior {

    // Membuat AquaRanger berukuran 46x46 dengan jeda tembak 0.80 detik dan tangki awal 6 tembakan.
    public AquaRanger(double x, double y) {
        super(x, y, 46, 46, 94.0, 0.80, 400.0, 6);
    }

    @Override
    public WaterProjectile shootAt(double targetX, double targetY, double cooldownMult, double speedMult, boolean splashUpgrade) {
        aimAt(targetX, targetY);
        this.cooldownTimer = this.baseCooldown * cooldownMult;
        consumeWater();
        double splash = splashUpgrade ? 58.0 : 28.0;
        return new WaterProjectile(this.x, this.y, targetX, targetY, this.projectileSpeed * speedMult, 2, splash);
    }

    @Override
    public String getUnitType() {
        return "AquaRanger";
    }
}
