package presenter;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import model.Achievement;
import model.AquaRanger;
import model.Bunker;
import model.CloudSeeder;
import model.Destroyer;
import model.EcoCommander;
import model.EcoWarrior;
import model.FireSpot;
import model.FloatingText;
import model.HeavyDozer;
import model.HydroDrone;
import model.PyroRunner;
import model.SplashEffect;
import model.TabelAchievement;
import model.TiledMapData;
import model.TiledMapLoader;
import model.TreeZone;
import model.WaterProjectile;

// Mengatur alur permainan real-time (~60 FPS), peta Tiled .tmj, Komandan WASD, Sungai isi air, Coin TDS, dan Meriam Garam TMC.
public class ProsesGame implements KontrakPresenter.GamePresenter, Runnable {
    private static final int MAX_DESTROYERS = 9;
    private static final int MAX_FIRES = 16;
    private static final int MAX_CLOUD_SEEDERS = 4;

    private static final int COST_HYDRO_DRONE = 60;
    private static final int COST_AQUA_RANGER = 90;
    private static final int COST_CLOUD_SEEDER = 120;
    private static final int COST_HEAL_FOREST = 65;

    // 4 slot strategis pemasangan Meriam Garam TMC di sisi pertahanan kanan/bawah.
    private static final double[][] CLOUD_SEEDER_SLOTS = {
        {828, 492},
        {906, 434},
        {756, 566},
        {906, 352}
    };

    private final KontrakView.GameView gameView;
    private final Random random = new Random();
    private final Object stateLock = new Object();
    private final AtomicBoolean finishTriggered = new AtomicBoolean(false);

    private volatile boolean running;
    private Thread gameThread;

    private Achievement playerData;
    private int arenaWidth;
    private int arenaHeight;
    private TiledMapData mapData;

    private Bunker ecoBunker;
    private Bunker destroyerBunker;
    private EcoCommander commander;
    private final List<TiledMapData.RiverZone> riverZones = new ArrayList<>();
    private final List<TreeZone> trees = new ArrayList<>();
    private final List<EcoWarrior> ecoWarriors = new ArrayList<>();
    private final List<CloudSeeder> cloudSeeders = new ArrayList<>();
    private final List<Destroyer> destroyers = new ArrayList<>();
    private final List<FireSpot> fires = new ArrayList<>();
    private final List<WaterProjectile> projectiles = new ArrayList<>();
    private final List<SplashEffect> effects = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();

    // Input gerak Komandan (WASD / Panah).
    private volatile boolean moveUp;
    private volatile boolean moveDown;
    private volatile boolean moveLeft;
    private volatile boolean moveRight;

    // Statistik sesi & ekonomi Coin pemerintah.
    private int sessionDestroyer;
    private int sessionFire;
    private int sessionAchievement;
    private int coins;
    private double forestHealth;
    private boolean gameOver;
    private double elapsedPlaySeconds;

    // State Wave, Toko Upgrade Antar-Wave, dan Hujan Buatan [E].
    private int currentWave;
    private int waveTargetDestroyers;
    private int waveDefeatedDestroyers;
    private boolean waveShopOpen;
    private String bannerText;
    private double bannerTimer;

    private int damageUpgradeLevel;
    private int tankUpgradeLevel;
    private int refillUpgradeLevel;

    private double rainEnergy;
    private boolean rainActive;
    private double rainDurationTimer;
    private double rainExtinguishTick;

    private boolean rallyActive;
    private double rallyX;
    private double rallyY;
    private double rallyTimer;

    public ProsesGame(KontrakView.GameView gameView) {
        this.gameView = gameView;
    }

    @Override
    public void startGame(Achievement playerData, int arenaWidth, int arenaHeight) {
        this.playerData = playerData;
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        this.finishTriggered.set(false);
        this.moveUp = false;
        this.moveDown = false;
        this.moveLeft = false;
        this.moveRight = false;

        TiledMapData loadedMap = TiledMapLoader.load("assets/maps/arena_map.tmj");

        synchronized (stateLock) {
            this.mapData = loadedMap;
            riverZones.clear();
            trees.clear();
            ecoWarriors.clear();
            cloudSeeders.clear();
            destroyers.clear();
            fires.clear();
            projectiles.clear();
            effects.clear();
            floatingTexts.clear();

            this.sessionDestroyer = 0;
            this.sessionFire = 0;
            this.sessionAchievement = 0;
            this.coins = 60 + playerData.getStartingCoinSubsidy();
            this.forestHealth = 100.0;
            this.gameOver = false;
            this.elapsedPlaySeconds = 0.0;

            this.currentWave = 1;
            this.waveTargetDestroyers = 4;
            this.waveDefeatedDestroyers = 0;
            this.waveShopOpen = false;
            this.bannerText = "WAVE 1 - JAGA HUTAN";
            this.bannerTimer = 2.4;

            this.damageUpgradeLevel = 0;
            this.tankUpgradeLevel = 0;
            this.refillUpgradeLevel = 0;

            this.rainEnergy = 0.0;
            this.rainActive = false;
            this.rainDurationTimer = 0.0;
            this.rainExtinguishTick = 0.0;

            this.rallyActive = false;
            this.rallyX = arenaWidth * 0.5;
            this.rallyY = arenaHeight * 0.5;
            this.rallyTimer = 0.0;

            this.destroyerBunker = new Bunker(Bunker.Type.DESTROYER, 64, arenaHeight - 58, 96, 2.8);
            this.ecoBunker = new Bunker(Bunker.Type.ECO_WARRIOR, arenaWidth - 70, arenaHeight - 66, 112, 6.0);

            initMapZonesAndTrees();
            spawnInitialUnits();
        }

        this.running = true;
        this.gameThread = new Thread(this, "EcoWarrior-GameLoop");
        this.gameThread.start();
    }

    @Override
    public void setCommanderMoveInput(boolean up, boolean down, boolean left, boolean right) {
        this.moveUp = up;
        this.moveDown = down;
        this.moveLeft = left;
        this.moveRight = right;
    }

    @Override
    public void run() {
        long lastNanos = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            double dt = (now - lastNanos) / 1_000_000_000.0;
            lastNanos = now;
            if (dt > 0.05) {
                dt = 0.05;
            }

            boolean playFireSfx = false;
            boolean playDestroyerSfx = false;
            boolean playGameOverSfx = false;
            GameSnapshot snapshot;

            synchronized (stateLock) {
                if (!gameOver && !waveShopOpen) {
                    elapsedPlaySeconds += dt;
                    updateBannerAndRally(dt);
                    updateSpawners(dt);
                    updateUnitsAndRivers(dt);
                    updateCloudSeeders(dt);
                    int[] rainHits = updateRainSkill(dt);
                    if (rainHits[0] > 0) {
                        playFireSfx = true;
                    }
                    int[] hitCounts = updateProjectilesAndCollisions(dt);
                    if (hitCounts[0] > 0) {
                        playFireSfx = true;
                    }
                    if (hitCounts[1] > 0) {
                        playDestroyerSfx = true;
                    }
                    updateFiresAndForest(dt);
                    updateEffects(dt);
                    if (forestHealth <= 0.0) {
                        forestHealth = 0.0;
                        gameOver = true;
                        playGameOverSfx = true;
                    }
                } else {
                    updateEffects(dt);
                }
                snapshot = buildSnapshot();
            }

            final boolean fireSfx = playFireSfx;
            final boolean destSfx = playDestroyerSfx;
            final boolean overSfx = playGameOverSfx;
            final GameSnapshot frame = snapshot;

            SwingUtilities.invokeLater(() -> {
                if (fireSfx) {
                    gameView.playFireOutSfx();
                }
                if (destSfx) {
                    gameView.playDestroyerHitSfx();
                }
                if (overSfx) {
                    gameView.playGameOverSfx();
                }
                gameView.renderFrame(frame);
            });

            if (overSfx) {
                running = false;
                saveAndNotifyFinished(true);
                break;
            }

            try {
                Thread.sleep(16);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    // Menangani klik kiri mouse: mencari Eco Warrior terdekat yang masih memiliki air di tangki.
    @Override
    public void handleMouseTargetClick(int mouseX, int mouseY) {
        if (!running || gameOver || waveShopOpen) {
            return;
        }
        boolean shotFired = false;

        synchronized (stateLock) {
            double aimX = mouseX;
            double aimY = mouseY;

            // Bantu penguncian bidikan agar klik dekat Destroyer atau Api tepat sasaran.
            Destroyer snappedDestroyer = findNearestDestroyer(mouseX, mouseY, 44.0);
            FireSpot snappedFire = findNearestFire(mouseX, mouseY, 40.0);
            if (snappedDestroyer != null && (snappedFire == null
                    || snappedDestroyer.getDistanceTo(mouseX, mouseY) <= snappedFire.getDistanceTo(mouseX, mouseY))) {
                aimX = snappedDestroyer.getX();
                aimY = snappedDestroyer.getY();
            } else if (snappedFire != null) {
                aimX = snappedFire.getX();
                aimY = snappedFire.getY();
            }

            EcoWarrior shooter = findNearestReadyEcoWarrior(aimX, aimY);
            if (shooter != null) {
                WaterProjectile baseShot = shooter.shootAt(
                    aimX,
                    aimY,
                    playerData.getCooldownMultiplier(),
                    playerData.getProjectileSpeedMultiplier(),
                    playerData.hasSplashUpgrade()
                );
                int totalDamage = baseShot.getDamage() + damageUpgradeLevel;
                double totalSplash = baseShot.getSplashRadius() + (damageUpgradeLevel * 12.0);
                WaterProjectile boosted = new WaterProjectile(
                    baseShot.getX(),
                    baseShot.getY(),
                    baseShot.getTargetX(),
                    baseShot.getTargetY(),
                    baseShot.getSpeed(),
                    totalDamage,
                    totalSplash
                );
                projectiles.add(boosted);
                effects.add(new SplashEffect(aimX, aimY, 22.0, 0.25, true));
                shotFired = true;
            } else {
                effects.add(new SplashEffect(aimX, aimY, 16.0, 0.20, true));
                floatingTexts.add(new FloatingText(aimX, aimY - 10, "AIR HABIS! KE SUNGAI", true, 0.85));
            }
        }

        if (shotFired) {
            SwingUtilities.invokeLater(gameView::playShootSfx);
        }
    }

    // Mengarahkan pasukan otomatis (selain Komandan) untuk fokus menjaga zona di sekitar titik klik kanan.
    @Override
    public void handleRightClickRally(int mouseX, int mouseY) {
        if (!running || gameOver || waveShopOpen) {
            return;
        }
        synchronized (stateLock) {
            rallyX = Math.max(85.0, Math.min(arenaWidth - 85.0, mouseX));
            rallyY = Math.max(95.0, Math.min(arenaHeight - 105.0, mouseY));
            rallyActive = true;
            rallyTimer = 10.0;
            effects.add(new SplashEffect(rallyX, rallyY, 34.0, 0.40, true));
            floatingTexts.add(new FloatingText(rallyX, rallyY - 12, "FOKUS PASUKAN!", true, 0.95));

            for (EcoWarrior ew : ecoWarriors) {
                if (ew instanceof EcoCommander || ew.needsWater() || ew.isRefilling()) {
                    continue;
                }
                double ox = (random.nextDouble() - 0.5) * 90.0;
                double oy = (random.nextDouble() - 0.5) * 75.0;
                ew.setPatrolTarget(
                    Math.max(85.0, Math.min(arenaWidth - 75.0, rallyX + ox)),
                    Math.max(95.0, Math.min(arenaHeight - 95.0, rallyY + oy))
                );
            }
        }
    }

    // Summon unit/alat kapan saja selama Wave berjalan bila Coin cukup (1=Drone, 2=Ranger, 3=Meriam Garam).
    @Override
    public void summonUnit(int unitCode) {
        if (!running || gameOver || waveShopOpen) {
            return;
        }
        synchronized (stateLock) {
            if (unitCode == 1) {
                if (ecoWarriors.size() >= getMaxEcoCapacity()) {
                    floatingTexts.add(new FloatingText(ecoBunker.getX() - 40, ecoBunker.getY() - 50, "PASUKAN PENUH!", false, 0.9));
                    return;
                }
                if (coins < COST_HYDRO_DRONE) {
                    floatingTexts.add(new FloatingText(ecoBunker.getX() - 40, ecoBunker.getY() - 50, "COIN KURANG!", false, 0.9));
                    return;
                }
                coins -= COST_HYDRO_DRONE;
                HydroDrone drone = new HydroDrone(ecoBunker.getX() - 28, ecoBunker.getY() - 24);
                drone.increaseMaxWaterAmmo(tankUpgradeLevel * 2);
                assignPatrolPoint(drone);
                ecoWarriors.add(drone);
                floatingTexts.add(new FloatingText(drone.getX(), drone.getY() - 20, "+HYDRO DRONE", true, 1.0));
            } else if (unitCode == 2) {
                if (ecoWarriors.size() >= getMaxEcoCapacity()) {
                    floatingTexts.add(new FloatingText(ecoBunker.getX() - 40, ecoBunker.getY() - 50, "PASUKAN PENUH!", false, 0.9));
                    return;
                }
                if (coins < COST_AQUA_RANGER) {
                    floatingTexts.add(new FloatingText(ecoBunker.getX() - 40, ecoBunker.getY() - 50, "COIN KURANG!", false, 0.9));
                    return;
                }
                coins -= COST_AQUA_RANGER;
                AquaRanger ranger = new AquaRanger(ecoBunker.getX() - 32, ecoBunker.getY() - 28);
                ranger.increaseMaxWaterAmmo(tankUpgradeLevel * 2);
                assignPatrolPoint(ranger);
                ecoWarriors.add(ranger);
                floatingTexts.add(new FloatingText(ranger.getX(), ranger.getY() - 20, "+AQUA RANGER", true, 1.0));
            } else if (unitCode == 3) {
                if (cloudSeeders.size() >= MAX_CLOUD_SEEDERS) {
                    floatingTexts.add(new FloatingText(arenaWidth - 140, arenaHeight - 130, "MERIAM GARAM MAKS!", false, 0.9));
                    return;
                }
                if (coins < COST_CLOUD_SEEDER) {
                    floatingTexts.add(new FloatingText(arenaWidth - 140, arenaHeight - 130, "COIN KURANG!", false, 0.9));
                    return;
                }
                coins -= COST_CLOUD_SEEDER;
                double[] slot = CLOUD_SEEDER_SLOTS[cloudSeeders.size()];
                CloudSeeder cs = new CloudSeeder(slot[0], slot[1]);
                cloudSeeders.add(cs);
                floatingTexts.add(new FloatingText(cs.getX(), cs.getY() - 24, "+MERIAM GARAM", true, 1.1));
            }
        }
    }

    // Mengaktifkan Hujan Buatan secara manual saat Bar Hujan dari Meriam Garam sudah 100%.
    @Override
    public void triggerRainSkill() {
        if (!running || gameOver || waveShopOpen) {
            return;
        }
        boolean activated = false;
        synchronized (stateLock) {
            if (!rainActive && rainEnergy >= 100.0) {
                rainEnergy = 0.0;
                rainActive = true;
                rainDurationTimer = 4.0;
                rainExtinguishTick = 0.0;
                bannerText = "HUJAN BUATAN TMC AKTIF!";
                bannerTimer = 2.2;
                floatingTexts.add(new FloatingText(arenaWidth * 0.5, 118, "HUJAN BUATAN!", true, 1.4));
                activated = true;
            }
        }
        if (activated) {
            SwingUtilities.invokeLater(gameView::playFireOutSfx);
        }
    }

    // Membeli upgrade senjata/tangki/sungai/hutan dengan Coin saat jeda antar-Wave.
    @Override
    public void buyWaveUpgrade(int upgradeCode) {
        if (!running || gameOver) {
            return;
        }
        synchronized (stateLock) {
            if (!waveShopOpen) {
                return;
            }
            if (upgradeCode == 1) {
                int cost = getDamageUpgradeCost();
                if (coins >= cost) {
                    coins -= cost;
                    damageUpgradeLevel++;
                    floatingTexts.add(new FloatingText(arenaWidth * 0.5, 130, "TEKANAN AIR LV." + damageUpgradeLevel, true, 1.1));
                }
            } else if (upgradeCode == 2) {
                int cost = getTankUpgradeCost();
                if (coins >= cost) {
                    coins -= cost;
                    tankUpgradeLevel++;
                    for (EcoWarrior ew : ecoWarriors) {
                        ew.increaseMaxWaterAmmo(2);
                    }
                    floatingTexts.add(new FloatingText(arenaWidth * 0.5, 130, "TANGKI AIR +2!", true, 1.1));
                }
            } else if (upgradeCode == 3) {
                int cost = getRefillUpgradeCost();
                if (coins >= cost) {
                    coins -= cost;
                    refillUpgradeLevel++;
                    floatingTexts.add(new FloatingText(arenaWidth * 0.5, 130, "POMPA SUNGAI LV." + refillUpgradeLevel, true, 1.1));
                }
            } else if (upgradeCode == 4) {
                if (coins >= COST_HEAL_FOREST && forestHealth < 100.0) {
                    coins -= COST_HEAL_FOREST;
                    forestHealth = Math.min(100.0, forestHealth + 20.0);
                    for (TreeZone t : trees) {
                        t.update(6.0);
                    }
                    floatingTexts.add(new FloatingText(arenaWidth * 0.5, 130, "HUTAN PULIH +20%", true, 1.1));
                }
            }
        }
    }

    // Menutup Toko Upgrade Antar-Wave dan memulai Wave berikutnya.
    @Override
    public void startNextWave() {
        if (!running || gameOver) {
            return;
        }
        synchronized (stateLock) {
            if (!waveShopOpen) {
                return;
            }
            waveShopOpen = false;
            currentWave++;
            waveDefeatedDestroyers = 0;
            waveTargetDestroyers = 4 + (currentWave - 1) * 2;
            bannerText = "WAVE " + currentWave + " DIMULAI!";
            bannerTimer = 2.4;
        }
    }

    @Override
    public void stopGameAndSave() {
        running = false;
        saveAndNotifyFinished(false);
    }

    // Memuat 18 titik pohon dan 3 zona sungai dari arena_map.tmj (dengan fallback aman).
    private void initMapZonesAndTrees() {
        if (mapData != null && !mapData.getRiverZones().isEmpty()) {
            riverZones.addAll(mapData.getRiverZones());
        } else {
            riverZones.add(new TiledMapData.RiverZone(680, 210, 96, 128));
            riverZones.add(new TiledMapData.RiverZone(576, 416, 128, 96));
        }

        if (mapData != null && !mapData.getTreePoints().isEmpty()) {
            for (TiledMapData.MapPoint pt : mapData.getTreePoints()) {
                trees.add(new TreeZone(pt.x, pt.y, 60));
            }
        } else {
            double[][] fallback = {
                {255, 118}, {395, 96}, {540, 122}, {210, 260}, {365, 235},
                {490, 285}, {250, 390}, {425, 410}, {315, 515}, {495, 520}
            };
            for (double[] pos : fallback) {
                trees.add(new TreeZone(pos[0], pos[1], 60));
            }
        }
    }

    // Menurunkan 1 Komandan (WASD) + 2 pasukan awal dari Bunker Eco Warrior (bukan one man show).
    private void spawnInitialUnits() {
        commander = new EcoCommander(arenaWidth - 190, arenaHeight - 135);
        ecoWarriors.add(commander);

        HydroDrone drone = new HydroDrone(ecoBunker.getX() - 42, ecoBunker.getY() - 32);
        assignPatrolPoint(drone);
        ecoWarriors.add(drone);

        AquaRanger ranger = new AquaRanger(ecoBunker.getX() - 78, ecoBunker.getY() - 54);
        assignPatrolPoint(ranger);
        ecoWarriors.add(ranger);

        spawnDestroyerUnit();
    }

    private void updateBannerAndRally(double dt) {
        if (bannerTimer > 0.0) {
            bannerTimer = Math.max(0.0, bannerTimer - dt);
            if (bannerTimer == 0.0) {
                bannerText = "";
            }
        }
        if (rallyActive) {
            rallyTimer -= dt;
            if (rallyTimer <= 0.0) {
                rallyActive = false;
            }
        }
    }

    private void updateSpawners(double dt) {
        int remainingToSpawn = (waveTargetDestroyers - waveDefeatedDestroyers) - destroyers.size();
        double waveDifficulty = 1.0 + (currentWave - 1) * 0.14 + Math.min(0.45, elapsedPlaySeconds / 150.0);
        destroyerBunker.update(dt * waveDifficulty);
        if (remainingToSpawn > 0 && destroyers.size() < MAX_DESTROYERS && destroyerBunker.isReadyToSpawn()) {
            spawnDestroyerUnit();
            destroyerBunker.resetSpawnTimer();
        }
        // Bunker Eco menjaga minimal 2 pasukan pendamping (total 3 dengan Komandan) agar tidak pernah one man show.
        ecoBunker.update(dt);
        if (ecoWarriors.size() < 3 && ecoBunker.isReadyToSpawn()) {
            HydroDrone backup = new HydroDrone(ecoBunker.getX() - 24, ecoBunker.getY() - 24);
            backup.increaseMaxWaterAmmo(tankUpgradeLevel * 2);
            assignPatrolPoint(backup);
            ecoWarriors.add(backup);
            ecoBunker.resetSpawnTimer();
        }
    }

    private void spawnDestroyerUnit() {
        double sx = destroyerBunker.getX() + 28;
        double sy = destroyerBunker.getY() - 20;
        double dozerChance = currentWave == 1 ? 0.0 : Math.min(0.45, 0.22 + (currentWave - 2) * 0.08);
        Destroyer unit = random.nextDouble() < dozerChance
            ? new HeavyDozer(sx, sy)
            : new PyroRunner(sx, sy);
        assignDestroyerTarget(unit);
        destroyers.add(unit);
    }

    private void updateUnitsAndRivers(double dt) {
        double refillDuration = getRefillDuration();

        // 1. Update Komandan (WASD) & isi ulang air otomatis jika berada di area sungai.
        if (commander != null && commander.isActive()) {
            commander.update(dt);
            commander.updateCommanderMovement(
                dt, moveUp, moveDown, moveLeft, moveRight,
                28.0, arenaWidth - 28.0, 28.0, arenaHeight - 28.0
            );
            if (isInsideAnyRiver(commander.getX(), commander.getY())) {
                if (commander.stepRefill(dt, refillDuration)) {
                    floatingTexts.add(new FloatingText(commander.getX(), commander.getY() - 24, "AIR PENUH!", true, 0.85));
                }
            } else {
                commander.cancelRefillIfOutside();
            }
        }

        // 2. Update pasukan otomatis: otomatis ke sungai bila tangki air kosong, lalu kembali patroli/rally.
        for (EcoWarrior ew : ecoWarriors) {
            if (ew instanceof EcoCommander) {
                continue;
            }
            if (ew.needsWater() || ew.isRefilling()) {
                TiledMapData.RiverZone nearestRiver = findNearestRiver(ew.getX(), ew.getY());
                if (nearestRiver != null) {
                    if (nearestRiver.containsWithMargin(ew.getX(), ew.getY(), 16.0)) {
                        if (ew.stepRefill(dt, refillDuration)) {
                            floatingTexts.add(new FloatingText(ew.getX(), ew.getY() - 22, "AIR PENUH!", false, 0.8));
                            assignPatrolPoint(ew);
                        }
                    } else {
                        ew.cancelRefillIfOutside();
                        ew.setPatrolTarget(nearestRiver.getCenterX(), nearestRiver.getCenterY());
                    }
                }
            } else if (ew.needsNewPatrolTarget()) {
                assignPatrolPoint(ew);
            }
            ew.update(dt);
        }

        // 3. Update Destroyer (melambat saat hujan buatan aktif) & pembuatan titik api.
        double enemyDt = rainActive ? dt * 0.45 : dt;
        for (Destroyer d : destroyers) {
            d.update(enemyDt);
            if (d.needsNewTarget()) {
                assignDestroyerTarget(d);
            }
            if (!rainActive && d.shouldSpawnFire() && fires.size() < MAX_FIRES) {
                double fx = Math.max(95.0, Math.min(arenaWidth - 110.0, d.getX() + (random.nextDouble() - 0.5) * 26.0));
                double fy = Math.max(95.0, Math.min(arenaHeight - 125.0, d.getY() + (random.nextDouble() - 0.5) * 26.0));
                if (!isInsideAnyRiver(fx, fy)) {
                    fires.add(new FireSpot(fx, fy));
                }
                d.resetFireSpawnTimer();
            }
        }
    }

    // Update setiap alat Meriam Garam TMC: menembakkan garam ke langit & mengisi Bar Hujan Buatan.
    private void updateCloudSeeders(double dt) {
        for (CloudSeeder cs : cloudSeeders) {
            cs.update(dt);
            if (cs.consumeFiredPulse() && !rainActive) {
                if (rainEnergy < 100.0) {
                    rainEnergy = Math.min(100.0, rainEnergy + 7.5);
                    if (rainEnergy >= 100.0) {
                        floatingTexts.add(new FloatingText(cs.getX(), cs.getY() - 26, "HUJAN SIAP [E]!", true, 1.3));
                    }
                }
            }
        }
    }

    private int[] updateRainSkill(double dt) {
        int extinguishedByRain = 0;
        if (!rainActive) {
            return new int[] {0};
        }
        rainDurationTimer -= dt;
        rainExtinguishTick += dt;
        for (TreeZone t : trees) {
            t.update(dt * 4.5);
        }
        if (rainExtinguishTick >= 0.30) {
            rainExtinguishTick = 0.0;
            Iterator<FireSpot> it = fires.iterator();
            if (it.hasNext()) {
                FireSpot f = it.next();
                f.extinguish(1);
                it.remove();
                effects.add(new SplashEffect(f.getX(), f.getY(), 26.0, 0.32, false));
                sessionFire++;
                sessionAchievement += 10;
                coins += 15;
                floatingTexts.add(new FloatingText(f.getX(), f.getY() - 10, "+15 COIN", true, 0.85));
                extinguishedByRain++;
            }
        }
        if (rainDurationTimer <= 0.0) {
            rainActive = false;
        }
        return new int[] {extinguishedByRain};
    }

    private int[] updateProjectilesAndCollisions(double dt) {
        int fireHits = 0;
        int destroyerHits = 0;

        Iterator<WaterProjectile> pIt = projectiles.iterator();
        while (pIt.hasNext()) {
            WaterProjectile p = pIt.next();
            p.update(dt);

            boolean impacted = false;
            for (Destroyer d : destroyers) {
                if (d.isActive() && d.getDistanceTo(p.getX(), p.getY()) <= (d.getWidth() * 0.5 + 12.0)) {
                    d.takeDamage(p.getDamage());
                    impacted = true;
                    break;
                }
            }

            if (!impacted) {
                for (FireSpot f : fires) {
                    if (f.isActive() && f.getDistanceTo(p.getX(), p.getY()) <= 26.0) {
                        f.extinguish(p.getDamage());
                        impacted = true;
                        break;
                    }
                }
            }

            if (impacted || p.hasReachedDestination()) {
                double splash = Math.max(26.0, p.getSplashRadius());
                effects.add(new SplashEffect(p.getX(), p.getY(), splash, 0.34, false));

                for (FireSpot f : fires) {
                    if (f.isActive() && f.getDistanceTo(p.getX(), p.getY()) <= splash) {
                        f.extinguish(p.getDamage());
                    }
                }
                if (p.getSplashRadius() > 0.0) {
                    for (Destroyer d : destroyers) {
                        if (d.isActive() && d.getDistanceTo(p.getX(), p.getY()) <= splash) {
                            d.takeDamage(1);
                        }
                    }
                }
                pIt.remove();
            }
        }

        Iterator<FireSpot> fIt = fires.iterator();
        while (fIt.hasNext()) {
            FireSpot f = fIt.next();
            if (!f.isActive()) {
                sessionFire++;
                sessionAchievement += 10;
                coins += 15;
                floatingTexts.add(new FloatingText(f.getX(), f.getY() - 10, "+15 COIN", false, 0.85));
                fireHits++;
                fIt.remove();
            }
        }

        Iterator<Destroyer> dIt = destroyers.iterator();
        while (dIt.hasNext()) {
            Destroyer d = dIt.next();
            if (!d.isActive()) {
                int coinReward = "HeavyDozer".equals(d.getUnitType()) ? 65 : 35;
                sessionDestroyer++;
                sessionAchievement += d.getScoreValue();
                coins += coinReward;
                waveDefeatedDestroyers++;
                floatingTexts.add(new FloatingText(d.getX(), d.getY() - 14, "+" + coinReward + " COIN", true, 1.0));
                destroyerHits++;
                dIt.remove();
            }
        }

        // Jika seluruh Destroyer pada Wave ini sudah lumpuh, cairkan bonus pemerintah dan buka Toko Upgrade.
        if (waveDefeatedDestroyers >= waveTargetDestroyers && destroyers.isEmpty() && !waveShopOpen) {
            int waveBonus = 60 + (int) Math.round(forestHealth * 0.4);
            coins += waveBonus;
            sessionAchievement += 50;
            waveShopOpen = true;
            bannerText = "WAVE " + currentWave + " SELESAI! BONUS +" + waveBonus + " COIN";
            bannerTimer = 3.5;
            floatingTexts.add(new FloatingText(arenaWidth * 0.5, 136, "BONUS PEMERINTAH +" + waveBonus + " COIN", true, 1.5));
        }

        return new int[] {fireHits, destroyerHits};
    }

    private void updateFiresAndForest(double dt) {
        for (TreeZone t : trees) {
            t.update(dt);
        }
        double totalDrain = 0.0;
        for (FireSpot f : fires) {
            f.update(dt);
            double burnRate = 0.52 + Math.min(0.28, f.getAgeSeconds() * 0.02);
            totalDrain += burnRate * dt;
            for (TreeZone t : trees) {
                if (t.getDistanceTo(f.getX(), f.getY()) <= 68.0) {
                    t.applyHeat(dt * 0.30);
                }
            }
        }
        if (totalDrain > 0.0) {
            forestHealth = Math.max(0.0, forestHealth - totalDrain);
        }
    }

    private void updateEffects(double dt) {
        Iterator<SplashEffect> it = effects.iterator();
        while (it.hasNext()) {
            SplashEffect e = it.next();
            e.update(dt);
            if (e.isFinished()) {
                it.remove();
            }
        }
        Iterator<FloatingText> ftIt = floatingTexts.iterator();
        while (ftIt.hasNext()) {
            FloatingText ft = ftIt.next();
            ft.update(dt);
            if (ft.isFinished()) {
                ftIt.remove();
            }
        }
    }

    private boolean isInsideAnyRiver(double x, double y) {
        for (TiledMapData.RiverZone rz : riverZones) {
            if (rz.containsWithMargin(x, y, 16.0)) {
                return true;
            }
        }
        return false;
    }

    private TiledMapData.RiverZone findNearestRiver(double x, double y) {
        TiledMapData.RiverZone best = null;
        double bestDist = Double.MAX_VALUE;
        for (TiledMapData.RiverZone rz : riverZones) {
            double d = rz.distanceToCenter(x, y);
            if (d < bestDist) {
                bestDist = d;
                best = rz;
            }
        }
        return best;
    }

    private void assignPatrolPoint(EcoWarrior unit) {
        if (rallyActive) {
            double rx = Math.max(90.0, Math.min(arenaWidth - 80.0, rallyX + (random.nextDouble() - 0.5) * 95.0));
            double ry = Math.max(95.0, Math.min(arenaHeight - 105.0, rallyY + (random.nextDouble() - 0.5) * 80.0));
            unit.setPatrolTarget(rx, ry);
            return;
        }
        double px = arenaWidth * 0.34 + random.nextDouble() * (arenaWidth * 0.50);
        double py = 105.0 + random.nextDouble() * (arenaHeight - 235.0);
        unit.setPatrolTarget(px, py);
    }

    private void assignDestroyerTarget(Destroyer unit) {
        if (!trees.isEmpty()) {
            TreeZone targetTree = trees.get(random.nextInt(trees.size()));
            double ox = (random.nextDouble() - 0.5) * 32.0;
            double oy = (random.nextDouble() - 0.5) * 32.0;
            unit.setMoveTarget(
                Math.max(100.0, Math.min(arenaWidth - 130.0, targetTree.getX() + ox)),
                Math.max(95.0, Math.min(arenaHeight - 120.0, targetTree.getY() + oy))
            );
        } else {
            unit.setMoveTarget(180.0 + random.nextDouble() * (arenaWidth - 360.0), 110.0 + random.nextDouble() * (arenaHeight - 240.0));
        }
    }

    private EcoWarrior findNearestReadyEcoWarrior(double tx, double ty) {
        EcoWarrior best = null;
        double bestDist = Double.MAX_VALUE;
        for (EcoWarrior ew : ecoWarriors) {
            if (ew.canShoot()) {
                double d = ew.getDistanceTo(tx, ty);
                if (d < bestDist) {
                    bestDist = d;
                    best = ew;
                }
            }
        }
        return best;
    }

    private Destroyer findNearestDestroyer(double x, double y, double maxDist) {
        Destroyer best = null;
        double bestDist = maxDist;
        for (Destroyer d : destroyers) {
            if (!d.isActive()) {
                continue;
            }
            double dist = d.getDistanceTo(x, y);
            if (dist < bestDist) {
                bestDist = dist;
                best = d;
            }
        }
        return best;
    }

    private FireSpot findNearestFire(double x, double y, double maxDist) {
        FireSpot best = null;
        double bestDist = maxDist;
        for (FireSpot f : fires) {
            if (!f.isActive()) {
                continue;
            }
            double dist = f.getDistanceTo(x, y);
            if (dist < bestDist) {
                bestDist = dist;
                best = f;
            }
        }
        return best;
    }

    private int getMaxEcoCapacity() {
        return playerData.getMaxActiveEcoWarriors() + 3;
    }

    private double getRefillDuration() {
        return Math.max(0.45, 1.40 * Math.pow(0.82, refillUpgradeLevel));
    }

    private int getDamageUpgradeCost() {
        return 80 + damageUpgradeLevel * 40;
    }

    private int getTankUpgradeCost() {
        return 75 + tankUpgradeLevel * 35;
    }

    private int getRefillUpgradeCost() {
        return 70 + refillUpgradeLevel * 35;
    }

    private GameSnapshot buildSnapshot() {
        int remaining = Math.max(0, waveTargetDestroyers - waveDefeatedDestroyers);
        return new GameSnapshot(
            arenaWidth,
            arenaHeight,
            mapData,
            playerData.getUsername(),
            playerData.getRankName(),
            playerData.getAchievement() + sessionAchievement,
            playerData.getDestroyer() + sessionDestroyer,
            playerData.getFire() + sessionFire,
            coins,
            forestHealth,
            gameOver,
            currentWave,
            waveTargetDestroyers,
            remaining,
            waveShopOpen,
            bannerText,
            rainEnergy,
            rainActive,
            rallyActive,
            rallyX,
            rallyY,
            ecoWarriors.size(),
            getMaxEcoCapacity(),
            cloudSeeders.size(),
            MAX_CLOUD_SEEDERS,
            COST_HYDRO_DRONE,
            COST_AQUA_RANGER,
            COST_CLOUD_SEEDER,
            damageUpgradeLevel,
            tankUpgradeLevel,
            refillUpgradeLevel,
            getDamageUpgradeCost(),
            getTankUpgradeCost(),
            getRefillUpgradeCost(),
            COST_HEAL_FOREST,
            ecoBunker,
            destroyerBunker,
            commander,
            new ArrayList<>(riverZones),
            new ArrayList<>(trees),
            new ArrayList<>(ecoWarriors),
            new ArrayList<>(cloudSeeders),
            new ArrayList<>(destroyers),
            new ArrayList<>(fires),
            new ArrayList<>(projectiles),
            new ArrayList<>(effects),
            new ArrayList<>(floatingTexts)
        );
    }

    private void saveAndNotifyFinished(boolean isGameOver) {
        if (!finishTriggered.compareAndSet(false, true)) {
            return;
        }
        final int addD;
        final int addF;
        final int addA;
        final String user;

        synchronized (stateLock) {
            addD = sessionDestroyer;
            addF = sessionFire;
            addA = sessionAchievement;
            user = playerData.getUsername();
        }

        new Thread(() -> {
            String warning = null;
            try {
                TabelAchievement tabel = new TabelAchievement();
                try {
                    tabel.addSessionResult(user, addD, addF, addA);
                } finally {
                    tabel.closeConnection();
                }
            } catch (SQLException ex) {
                warning = "Skor sesi belum tersimpan ke MySQL: " + ex.getMessage();
            }
            final String dbWarning = warning;
            SwingUtilities.invokeLater(() -> gameView.onGameFinished(addD, addF, addA, isGameOver, dbWarning));
        }, "EcoWarrior-SaveScore").start();
    }
}
