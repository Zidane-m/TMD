package model;

// Unit Eco Warrior terbang yang gesit untuk memadamkan api di berbagai sisi arena.
public class HydroDrone extends EcoWarrior {

    // Membuat HydroDrone dengan ukuran 44x44, gerak 112 px/s, jeda 0.85s, dan tangki awal 4 tembakan.
    public HydroDrone(double x, double y) {
        super(x, y, 44, 44, 112.0, 0.85, 475.0, 4);
    }

    @Override
    public boolean isFlying() {
        return true;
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
