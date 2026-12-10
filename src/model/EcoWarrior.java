package model;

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
        this.maxWaterAmmo = Math.max(1, maxWaterAmmo);
        this.waterAmmo = this.maxWaterAmmo;
        this.refilling = false;
        this.refillProgress = 0.0;
    }

    // Mengurangi jeda tembak, memutar animasi, dan menggerakkan unit ke titik tujuan/sungai.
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

        double dx = patrolTargetX - x;
        double dy = patrolTargetY - y;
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
        return getDistanceTo(patrolTargetX, patrolTargetY) <= 10.0;
    }

    public void setPatrolTarget(double tx, double ty) {
        this.patrolTargetX = tx;
        this.patrolTargetY = ty;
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
