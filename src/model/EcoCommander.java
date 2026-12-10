package model;

import java.util.Collections;
import java.util.List;

// Unit Komandan Eco Warrior yang dikendalikan langsung pemain dengan tombol WASD / Panah.
public class EcoCommander extends EcoWarrior {

    // Membuat Komandan berukuran 48x48 dengan gerak responsif, jeda 0.70 detik, dan tangki air awal 6 tembakan.
    public EcoCommander(double x, double y) {
        super(x, y, 48, 48, 175.0, 0.70, 460.0, 6);
    }

    @Override
    public boolean isFlying() {
        return false;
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
        updateCommanderMovement(
            dt, moveUp, moveDown, moveLeft, moveRight,
            minX, maxX, minY, maxY, Collections.emptyList()
        );
    }

    // Menggerakkan Komandan sekaligus menahan posisi agar tidak masuk ke kotak RiverZone (sliding di tepi sungai).
    public void updateCommanderMovement(
        double dt,
        boolean moveUp,
        boolean moveDown,
        boolean moveLeft,
        boolean moveRight,
        double minX,
        double maxX,
        double minY,
        double maxY,
        List<TiledMapData.RiverZone> riverZones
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
            double nextX = Math.max(minX, Math.min(maxX, x + vx * speed * dt));
            double nextY = Math.max(minY, Math.min(maxY, y + vy * speed * dt));

            boolean currentlyBlocked = isBlockedByRiver(x, y, riverZones);
            if (currentlyBlocked || !isBlockedByRiver(nextX, y, riverZones)) {
                x = nextX;
            }
            if (currentlyBlocked || !isBlockedByRiver(x, nextY, riverZones)) {
                y = nextY;
            }

            facingAngle = Math.atan2(vy, vx);
            walkPhase += dt * 10.5;
            moving = true;
        } else {
            moving = false;
        }
    }

    private boolean isBlockedByRiver(double px, double py, List<TiledMapData.RiverZone> riverZones) {
        if (riverZones == null || riverZones.isEmpty()) {
            return false;
        }
        for (TiledMapData.RiverZone rz : riverZones) {
            if (rz.containsWithMargin(px, py, 6.0)) {
                return true;
            }
        }
        return false;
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
