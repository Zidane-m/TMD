package model;

import java.util.ArrayList;
import java.util.List;

// Mewarisi GameEntity dan menjadi induk bagi Komandan, HydroDrone, serta AquaRanger.
public abstract class EcoWarrior extends GameEntity {
    protected double cooldownTimer;
    protected double baseCooldown;
    protected double projectileSpeed;
    protected double patrolTargetX;
    protected double patrolTargetY;
    protected double facingAngle;
    protected double rotorPhase;
    protected double walkPhase;
    protected boolean moving;

    // Dukungan jalur waypoint A* dan jeda diam di pos patroli agar gerakan tidak rusuh.
    protected final List<double[]> waypoints = new ArrayList<>();
    protected int waypointIndex;
    protected double idleWaitTimer;
    protected boolean patrolWaitPending;
    protected boolean headingToWater;

    // Sistem tangki air: unit harus ke sungai saat tangki air kosong.
    protected int maxWaterAmmo;
    protected int waterAmmo;
    protected boolean refilling;
    protected double refillProgress;

    public EcoWarrior(double x, double y, int width, int height, double speed, double baseCooldown, double projectileSpeed, int maxWaterAmmo) {
        super(x, y, width, height, speed);
        this.baseCooldown = baseCooldown;
        this.projectileSpeed = projectileSpeed;
        this.cooldownTimer = 0.0;
        this.patrolTargetX = x;
        this.patrolTargetY = y;
        this.facingAngle = Math.PI;
        this.rotorPhase = 0.0;
        this.walkPhase = 0.0;
        this.moving = false;
        this.waypointIndex = 0;
        this.idleWaitTimer = 0.0;
        this.patrolWaitPending = false;
        this.headingToWater = false;
        this.maxWaterAmmo = Math.max(1, maxWaterAmmo);
        this.waterAmmo = this.maxWaterAmmo;
        this.refilling = false;
        this.refillProgress = 0.0;
    }

    // Mengurangi jeda tembak, memutar animasi, dan menggerakkan unit mengikuti waypoint tujuan/sungai.
    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        if (cooldownTimer > 0.0) {
            cooldownTimer = Math.max(0.0, cooldownTimer - dt);
        }
        rotorPhase += dt * 12.0;

        if (refilling) {
            moving = false;
            return;
        }

        if (idleWaitTimer > 0.0) {
            idleWaitTimer = Math.max(0.0, idleWaitTimer - dt);
            moving = false;
            return;
        }

        while (waypointIndex < waypoints.size()) {
            double[] wp = waypoints.get(waypointIndex);
            if (getDistanceTo(wp[0], wp[1]) <= 6.0) {
                waypointIndex++;
            } else {
                break;
            }
        }

        double targetX = patrolTargetX;
        double targetY = patrolTargetY;
        if (waypointIndex < waypoints.size()) {
            double[] wp = waypoints.get(waypointIndex);
            targetX = wp[0];
            targetY = wp[1];
        }

        double dx = targetX - x;
        double dy = targetY - y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist > 4.0) {
            double step = Math.min(dist, speed * dt);
            x += (dx / dist) * step;
            y += (dy / dist) * step;
            facingAngle = Math.atan2(dy, dx);
            walkPhase += dt * 10.0;
            moving = true;
        } else {
            moving = false;
        }
    }

    public boolean needsNewPatrolTarget() {
        return !isWaitingIdle() && !hasWaypointsRemaining() && getDistanceTo(patrolTargetX, patrolTargetY) <= 10.0;
    }

    public void setPatrolTarget(double tx, double ty) {
        this.patrolTargetX = tx;
        this.patrolTargetY = ty;
        this.waypoints.clear();
        this.waypointIndex = 0;
        this.idleWaitTimer = 0.0;
        this.patrolWaitPending = true;
    }

    public void setWaypoints(List<double[]> path) {
        this.waypoints.clear();
        this.waypointIndex = 0;
        this.idleWaitTimer = 0.0;
        if (path != null) {
            for (double[] pt : path) {
                if (pt != null && pt.length >= 2) {
                    this.waypoints.add(new double[] {pt[0], pt[1]});
                }
            }
        }
        if (!this.waypoints.isEmpty()) {
            double[] last = this.waypoints.get(this.waypoints.size() - 1);
            this.patrolTargetX = last[0];
            this.patrolTargetY = last[1];
        }
        this.patrolWaitPending = true;
    }

    public void clearWaypoints() {
        this.waypoints.clear();
        this.waypointIndex = 0;
    }

    public boolean hasWaypointsRemaining() {
        return waypointIndex < waypoints.size();
    }

    public void setIdleWaitTimer(double seconds) {
        this.idleWaitTimer = Math.max(0.0, seconds);
    }

    public double getIdleWaitTimer() {
        return idleWaitTimer;
    }

    public boolean isWaitingIdle() {
        return idleWaitTimer > 0.0;
    }

    public boolean consumePatrolWaitPending() {
        if (patrolWaitPending) {
            patrolWaitPending = false;
            return true;
        }
        return false;
    }

    public boolean isHeadingToWater() {
        return headingToWater;
    }

    public void setHeadingToWater(boolean headingToWater) {
        this.headingToWater = headingToWater;
    }

    public boolean isFlying() {
        return false;
    }

    // Unit dapat menembak jika aktif, cooldown habis, tidak sedang isi air, dan tangki air masih terisi.
    public boolean canShoot() {
        return active && cooldownTimer <= 0.0 && !refilling && waterAmmo > 0;
    }

    public boolean needsWater() {
        return waterAmmo <= 0;
    }

    public void consumeWater() {
        if (waterAmmo > 0) {
            waterAmmo--;
        }
    }

    // Mengisi ulang tangki air secara bertahap ketika berada di zona sungai.
    public boolean stepRefill(double dt, double refillDuration) {
        if (waterAmmo >= maxWaterAmmo) {
            refilling = false;
            refillProgress = 0.0;
            return false;
        }
        refilling = true;
        double dur = Math.max(0.35, refillDuration);
        refillProgress += dt / dur;
        if (refillProgress >= 1.0) {
            waterAmmo = maxWaterAmmo;
            refilling = false;
            refillProgress = 0.0;
            return true;
        }
        return false;
    }

    public void cancelRefillIfOutside() {
        if (refilling && waterAmmo < maxWaterAmmo) {
            refilling = false;
        }
    }

    // Menambah kapasitas tangki air dari upgrade antar-Wave sekaligus menambah isi saat ini.
    public void increaseMaxWaterAmmo(int bonus) {
        if (bonus <= 0) {
            return;
        }
        this.maxWaterAmmo += bonus;
        this.waterAmmo = Math.min(this.maxWaterAmmo, this.waterAmmo + bonus);
    }

    public void aimAt(double targetX, double targetY) {
        this.facingAngle = Math.atan2(targetY - y, targetX - x);
    }

    public abstract WaterProjectile shootAt(double targetX, double targetY, double cooldownMult, double speedMult, boolean splashUpgrade);

    public abstract String getUnitType();

    public double getFacingAngle() {
        return facingAngle;
    }

    public double getRotorPhase() {
        return rotorPhase;
    }

    public double getWalkPhase() {
        return walkPhase;
    }

    public boolean isMoving() {
        return moving;
    }

    public double getCooldownTimer() {
        return cooldownTimer;
    }

    public int getWaterAmmo() {
        return waterAmmo;
    }

    public int getMaxWaterAmmo() {
        return maxWaterAmmo;
    }

    public boolean isRefilling() {
        return refilling;
    }

    public double getRefillProgress() {
        return refillProgress;
    }
}
