package presenter;

import java.util.Collections;
import java.util.List;
import model.Bunker;
import model.CloudSeeder;
import model.Destroyer;
import model.EcoCommander;
import model.EcoWarrior;
import model.FireSpot;
import model.FloatingText;
import model.SplashEffect;
import model.TiledMapData;
import model.TreeZone;
import model.WaterProjectile;

// Membungkus seluruh data HUD, peta Tiled, ekonomi Coin, status Wave/Hujan, dan daftar entitas read-only untuk View.
public class GameSnapshot {
    public final int arenaWidth;
    public final int arenaHeight;
    public final TiledMapData mapData;
    public final String username;
    public final String rankName;
    public final int displayAchievement;
    public final int displayDestroyer;
    public final int displayFire;
    public final int coins;
    public final double forestHealth;
    public final boolean gameOver;
    public final int currentWave;
    public final int waveTargetTotal;
    public final int waveRemainingTargets;
    public final boolean waveShopOpen;
    public final String bannerText;
    public final double rainEnergy;
    public final boolean rainActive;
    public final boolean rallyActive;
    public final double rallyX;
    public final double rallyY;
    public final int ecoUnitCount;
    public final int maxEcoUnits;
    public final int cloudSeederCount;
    public final int maxCloudSeeders;
    public final int hydroDroneCost;
    public final int aquaRangerCost;
    public final int cloudSeederCost;
    public final int damageUpgradeLevel;
    public final int tankUpgradeLevel;
    public final int refillUpgradeLevel;
    public final int damageUpgradeCost;
    public final int tankUpgradeCost;
    public final int refillUpgradeCost;
    public final int healForestCost;
    public final Bunker ecoBunker;
    public final Bunker destroyerBunker;
    public final EcoCommander commander;
    public final List<TiledMapData.RiverZone> riverZones;
    public final List<TreeZone> trees;
    public final List<EcoWarrior> ecoWarriors;
    public final List<CloudSeeder> cloudSeeders;
    public final List<Destroyer> destroyers;
    public final List<FireSpot> fires;
    public final List<WaterProjectile> projectiles;
    public final List<SplashEffect> effects;
    public final List<FloatingText> floatingTexts;

    public GameSnapshot(
        int arenaWidth,
        int arenaHeight,
        TiledMapData mapData,
        String username,
        String rankName,
        int displayAchievement,
        int displayDestroyer,
        int displayFire,
        int coins,
        double forestHealth,
        boolean gameOver,
        int currentWave,
        int waveTargetTotal,
        int waveRemainingTargets,
        boolean waveShopOpen,
        String bannerText,
        double rainEnergy,
        boolean rainActive,
        boolean rallyActive,
        double rallyX,
        double rallyY,
        int ecoUnitCount,
        int maxEcoUnits,
        int cloudSeederCount,
        int maxCloudSeeders,
        int hydroDroneCost,
        int aquaRangerCost,
        int cloudSeederCost,
        int damageUpgradeLevel,
        int tankUpgradeLevel,
        int refillUpgradeLevel,
        int damageUpgradeCost,
        int tankUpgradeCost,
        int refillUpgradeCost,
        int healForestCost,
        Bunker ecoBunker,
        Bunker destroyerBunker,
        EcoCommander commander,
        List<TiledMapData.RiverZone> riverZones,
        List<TreeZone> trees,
        List<EcoWarrior> ecoWarriors,
        List<CloudSeeder> cloudSeeders,
        List<Destroyer> destroyers,
        List<FireSpot> fires,
        List<WaterProjectile> projectiles,
        List<SplashEffect> effects,
        List<FloatingText> floatingTexts
    ) {
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        this.mapData = mapData;
        this.username = username;
        this.rankName = rankName;
        this.displayAchievement = displayAchievement;
        this.displayDestroyer = displayDestroyer;
        this.displayFire = displayFire;
        this.coins = coins;
        this.forestHealth = forestHealth;
        this.gameOver = gameOver;
        this.currentWave = currentWave;
        this.waveTargetTotal = waveTargetTotal;
        this.waveRemainingTargets = waveRemainingTargets;
        this.waveShopOpen = waveShopOpen;
        this.bannerText = bannerText;
        this.rainEnergy = rainEnergy;
        this.rainActive = rainActive;
        this.rallyActive = rallyActive;
        this.rallyX = rallyX;
        this.rallyY = rallyY;
        this.ecoUnitCount = ecoUnitCount;
        this.maxEcoUnits = maxEcoUnits;
        this.cloudSeederCount = cloudSeederCount;
        this.maxCloudSeeders = maxCloudSeeders;
        this.hydroDroneCost = hydroDroneCost;
        this.aquaRangerCost = aquaRangerCost;
        this.cloudSeederCost = cloudSeederCost;
        this.damageUpgradeLevel = damageUpgradeLevel;
        this.tankUpgradeLevel = tankUpgradeLevel;
        this.refillUpgradeLevel = refillUpgradeLevel;
        this.damageUpgradeCost = damageUpgradeCost;
        this.tankUpgradeCost = tankUpgradeCost;
        this.refillUpgradeCost = refillUpgradeCost;
        this.healForestCost = healForestCost;
        this.ecoBunker = ecoBunker;
        this.destroyerBunker = destroyerBunker;
        this.commander = commander;
        this.riverZones = Collections.unmodifiableList(riverZones);
        this.trees = Collections.unmodifiableList(trees);
        this.ecoWarriors = Collections.unmodifiableList(ecoWarriors);
        this.cloudSeeders = Collections.unmodifiableList(cloudSeeders);
        this.destroyers = Collections.unmodifiableList(destroyers);
        this.fires = Collections.unmodifiableList(fires);
        this.projectiles = Collections.unmodifiableList(projectiles);
        this.effects = Collections.unmodifiableList(effects);
        this.floatingTexts = Collections.unmodifiableList(floatingTexts);
    }
}
