package model;

// Unit Eco Warrior gesit untuk memadamkan api secara cepat di berbagai sisi arena.
public class HydroDrone extends EcoWarrior {

    // Membuat HydroDrone dengan ukuran 44x44, gerak cepat 126 px/s, dan tangki awal 5 tembakan.
    public HydroDrone(double x, double y) {
        super(x, y, 44, 44, 126.0, 0.48, 475.0, 5);
    }

    @Override
    public WaterProjectile shootAt(double targetX, double targetY, double cooldownMult, double speedMult, boolean splashUpgrade) {
        aimAt(targetX, targetY);
        this.cooldownTimer = this.baseCooldown * cooldownMult;
        consumeWater();
        double splash = splashUpgrade ? 38.0 : 14.0;
        return new WaterProjectile(this.x, this.y, targetX, targetY, this.projectileSpeed * speedMult, 1, splash);
    }

    @Override
    public String getUnitType() {
        return "HydroDrone";
    }
}
