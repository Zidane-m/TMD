package model;

import java.util.ArrayList;
import java.util.List;

// Mewarisi GameEntity dan menjadi induk bagi PyroRunner serta HeavyDozer.
public abstract class Destroyer extends GameEntity {
    protected int hp;
    protected int maxHp;
    protected double fireSpawnTimer;
    protected double fireSpawnInterval;
    protected int scoreValue;
    protected double targetX;
    protected double targetY;
    protected double facingAngle;

    // Dukungan jalur waypoint A* dan jeda sejenak di pohon target agar pergerakan lebih terarah.
    protected final List<double[]> waypoints = new ArrayList<>();
    protected int waypointIndex;
    protected double idleWaitTimer;
    protected boolean targetWaitPending;

    // Mengatur ketahanan HP, jeda menyalakan api, dan poin skor saat Destroyer dilumpuhkan.
    public Destroyer(double x, double y, int width, int height, double speed, int maxHp, double fireSpawnInterval, int scoreValue) {
        super(x, y, width, height, speed);
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.fireSpawnInterval = fireSpawnInterval;
        this.fireSpawnTimer = fireSpawnInterval * 0.45;
        this.scoreValue = scoreValue;
        this.targetX = x;
        this.targetY = y;
        this.facingAngle = -Math.PI / 4.0;
        this.waypointIndex = 0;
        this.idleWaitTimer = 0.0;
        this.targetWaitPending = false;
    }

    // Menggerakkan Destroyer mengikuti waypoint A* menuju pohon target sekaligus menambah timer pembuat api.
    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        fireSpawnTimer += dt;

        if (idleWaitTimer > 0.0) {
            idleWaitTimer = Math.max(0.0, idleWaitTimer - dt);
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

        double curTargetX = targetX;
        double curTargetY = targetY;
        if (waypointIndex < waypoints.size()) {
            double[] wp = waypoints.get(waypointIndex);
            curTargetX = wp[0];
            curTargetY = wp[1];
        }

        double dx = curTargetX - x;
        double dy = curTargetY - y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist > 4.0) {
            double step = Math.min(dist, speed * dt);
            x += (dx / dist) * step;
            y += (dy / dist) * step;
            facingAngle = Math.atan2(dy, dx);
        }
    }

    // Memeriksa apakah Destroyer sudah mencapai lokasi target untuk memilih pohon berikutnya.
    public boolean needsNewTarget() {
        return !isWaitingIdle() && !hasWaypointsRemaining() && getDistanceTo(targetX, targetY) <= 8.0;
    }

    // Menentukan koordinat tujuan pergerakan Destroyer selanjutnya di area hutan.
    public void setMoveTarget(double tx, double ty) {
        this.targetX = tx;
        this.targetY = ty;
        this.waypoints.clear();
        this.waypointIndex = 0;
        this.idleWaitTimer = 0.0;
        this.targetWaitPending = true;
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
            this.targetX = last[0];
            this.targetY = last[1];
        }
        this.targetWaitPending = true;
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

    public boolean consumeTargetWaitPending() {
        if (targetWaitPending) {
            targetWaitPending = false;
            return true;
        }
        return false;
    }

    // Mengecek apakah sudah waktunya Destroyer memunculkan titik api baru di posisinya.
    public boolean shouldSpawnFire() {
        return active && fireSpawnTimer >= fireSpawnInterval;
    }

    // Mengulang timer pemunculan api setelah titik api baru dibuat.
    public void resetFireSpawnTimer() {
        this.fireSpawnTimer = 0.0;
    }

    // Mengurangi HP Destroyer saat terkena tembakan air; menonaktifkan unit jika HP habis.
    public void takeDamage(int dmg) {
        this.hp -= dmg;
        if (this.hp <= 0) {
            this.hp = 0;
            this.active = false;
        }
    }

    // Mengembalikan nama tipe unit Destroyer untuk kebutuhan render di View.
    public abstract String getUnitType();

    // Mengambil sisa HP unit saat ini.
    public int getHp() {
        return hp;
    }

    // Mengambil HP maksimal unit untuk menggambar persentase bar HP.
    public int getMaxHp() {
        return maxHp;
    }

    // Mengambil poin achievement yang didapat pemain saat melumpuhkan unit ini.
    public int getScoreValue() {
        return scoreValue;
    }

    // Mengambil sudut arah gerak unit dalam radian.
    public double getFacingAngle() {
        return facingAngle;
    }
}
