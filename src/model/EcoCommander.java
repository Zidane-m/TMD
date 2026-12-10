package model;

// Unit Komandan Eco Warrior yang dikendalikan langsung pemain dengan tombol WASD / Panah.
public class EcoCommander extends EcoWarrior {

    // Membuat Komandan berukuran 48x48 dengan gerak responsif dan tangki air awal 7 tembakan.
    public EcoCommander(double x, double y) {
        super(x, y, 48, 48, 175.0, 0.42, 460.0, 7);
    }

    // Komandan tidak berpatroli acak; geraknya diatur melalui updateCommanderMovement().
    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        if (cooldownTimer > 0.0) {
            cooldownTimer = Math.max(0.0, cooldownTimer - dt);
        }
        rotorPhase += dt * 10.0;
    }

    // Menggerakkan Komandan sesuai masukan keyboard WASD/Panah dan menjaga posisi di dalam arena.
    public void updateCommanderMovement(
        double dt,
        boolean moveUp,
        boolean moveDown,
        boolean moveLeft,
        boolean moveRight,
        double minX,
        double maxX,
        double minY,
        double maxY
    ) {
        if (!active) {
            return;
        }
        double vx = 0.0;
        double vy = 0.0;
        if (moveUp) vy -= 1.0;
        if (moveDown) vy += 1.0;
        if (moveLeft) vx -= 1.0;
        if (moveRight) vx += 1.0;

        double len = Math.sqrt(vx * vx + vy * vy);
        if (len > 0.001) {
            vx /= len;
            vy /= len;
            x = Math.max(minX, Math.min(maxX, x + vx * speed * dt));
            y = Math.max(minY, Math.min(maxY, y + vy * speed * dt));
            facingAngle = Math.atan2(vy, vx);
            walkPhase += dt * 10.5;
            moving = true;
        } else {
            moving = false;
        }
    }

    // Meluncurkan tembakan air Komandan dengan damage 2 dan percikan area.
    @Override
    public WaterProjectile shootAt(double targetX, double targetY, double cooldownMult, double speedMult, boolean splashUpgrade) {
        aimAt(targetX, targetY);
        this.cooldownTimer = this.baseCooldown * cooldownMult;
        consumeWater();
        double splash = splashUpgrade ? 44.0 : 22.0;
        return new WaterProjectile(this.x, this.y, targetX, targetY, this.projectileSpeed * speedMult, 2, splash);
    }

    @Override
    public String getUnitType() {
        return "EcoCommander";
    }
}
