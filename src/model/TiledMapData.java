package model;

import java.util.Collections;
import java.util.List;

// Menyimpan data peta Tiled (.tmj) murni tanpa dependensi Swing/AWT untuk menjaga batas arsitektur MVP.
public class TiledMapData {

    // Metadata satu tileset (firstgid, nama file PNG relatif, lebar/tinggi tile, dan jumlah kolom).
    public static class TilesetInfo {
        public final int firstGid;
        public final String imageFileName;
        public final int tileWidth;
        public final int tileHeight;
        public final int columns;

        public TilesetInfo(int firstGid, String imageFileName, int tileWidth, int tileHeight, int columns) {
            this.firstGid = firstGid;
            this.imageFileName = imageFileName;
            this.tileWidth = tileWidth;
            this.tileHeight = tileHeight;
            this.columns = columns;
        }
    }

    // Data satu tile layer (susunan GID per sel dari kiri atas ke kanan bawah).
    public static class TileLayerData {
        public final String name;
        public final int[] gids;

        public TileLayerData(String name, int[] gids) {
            this.name = name;
            this.gids = gids;
        }
    }

    // Area persegi panjang zona sungai tempat Eco Warrior mengisi ulang tangki air.
    public static class RiverZone {
        public final double x;
        public final double y;
        public final double width;
        public final double height;

        public RiverZone(double x, double y, double width, double height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        // Mengecek apakah koordinat unit berada di dalam atau di tepi zona sungai (margin 14 px).
        public boolean containsWithMargin(double px, double py, double margin) {
            return px >= (x - margin) && px <= (x + width + margin)
                && py >= (y - margin) && py <= (y + height + margin);
        }

        public double getCenterX() {
            return x + width * 0.5;
        }

        public double getCenterY() {
            return y + height * 0.5;
        }

        public double distanceToCenter(double px, double py) {
            double dx = getCenterX() - px;
            double dy = getCenterY() - py;
            return Math.sqrt(dx * dx + dy * dy);
        }
    }

    // Titik koordinat sederhana untuk posisi pohon atau bunker dari Object Layer.
    public static class MapPoint {
        public final double x;
        public final double y;

        public MapPoint(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    private final String baseDir;
    private final int mapWidth;
    private final int mapHeight;
    private final int tileWidth;
    private final int tileHeight;
    private final List<TilesetInfo> tilesets;
    private final List<TileLayerData> tileLayers;
    private final List<RiverZone> riverZones;
    private final List<MapPoint> treePoints;

    public TiledMapData(
        String baseDir,
        int mapWidth,
        int mapHeight,
        int tileWidth,
        int tileHeight,
        List<TilesetInfo> tilesets,
        List<TileLayerData> tileLayers,
        List<RiverZone> riverZones,
        List<MapPoint> treePoints
    ) {
        this.baseDir = baseDir;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.tilesets = Collections.unmodifiableList(tilesets);
        this.tileLayers = Collections.unmodifiableList(tileLayers);
        this.riverZones = Collections.unmodifiableList(riverZones);
        this.treePoints = Collections.unmodifiableList(treePoints);
    }

    public String getBaseDir() {
        return baseDir;
    }

    public int getMapWidth() {
        return mapWidth;
    }

    public int getMapHeight() {
        return mapHeight;
    }

    public int getTileWidth() {
        return tileWidth;
    }

    public int getTileHeight() {
        return tileHeight;
    }

    public List<TilesetInfo> getTilesets() {
        return tilesets;
    }

    public List<TileLayerData> getTileLayers() {
        return tileLayers;
    }

    public List<RiverZone> getRiverZones() {
        return riverZones;
    }

    public List<MapPoint> getTreePoints() {
        return treePoints;
    }
}
