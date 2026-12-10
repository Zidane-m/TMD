package model;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Memuat file peta Tiled JSON (.tmj) menggunakan parser JSON murni Java tanpa library eksternal.
public class TiledMapLoader {

    // Membaca file .tmj dan mengembalikan TiledMapData, atau null jika file tidak tersedia.
    @SuppressWarnings("unchecked")
    public static TiledMapData load(String tmjFilePath) {
        File file = new File(tmjFilePath);
        if (!file.exists() || !file.isFile()) {
            return null;
        }

        try {
            String rawJson = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            Object parsed = new SimpleJsonParser(rawJson).parseValue();
            if (!(parsed instanceof Map)) {
                return null;
            }
            Map<String, Object> root = (Map<String, Object>) parsed;
            int mapW = asInt(root.get("width"), 30);
            int mapH = asInt(root.get("height"), 20);
            int tileW = asInt(root.get("tilewidth"), 32);
            int tileH = asInt(root.get("tileheight"), 32);

            String baseDir = file.getParent() != null ? file.getParent() : "assets/maps";

            // 1. Parse daftar tileset (mendukung embedded tileset maupun fallback .tsx -> .png lokal).
            List<TiledMapData.TilesetInfo> tilesets = new ArrayList<>();
            Object tsObj = root.get("tilesets");
            if (tsObj instanceof List) {
                for (Object item : (List<Object>) tsObj) {
                    if (!(item instanceof Map)) {
                        continue;
                    }
                    Map<String, Object> ts = (Map<String, Object>) item;
                    int firstGid = asInt(ts.get("firstgid"), 1);
                    String image = asString(ts.get("image"));
                    int tsTileW = asInt(ts.get("tilewidth"), tileW);
                    int tsTileH = asInt(ts.get("tileheight"), tileH);
                    int columns = asInt(ts.get("columns"), 0);

                    if (image == null || image.isEmpty()) {
                        String source = asString(ts.get("source"));
                        if (source != null && !source.isEmpty()) {
                            String baseName = new File(source).getName();
                            if (baseName.endsWith(".tsx") || baseName.endsWith(".tsj")) {
                                baseName = baseName.substring(0, baseName.lastIndexOf('.')) + ".png";
                            }
                            image = baseName;
                        }
                    } else {
                        image = new File(image).getName();
                    }

                    if (image != null && !image.isEmpty()) {
                        tilesets.add(new TiledMapData.TilesetInfo(firstGid, image, tsTileW, tsTileH, columns));
                    }
                }
            }
            tilesets.sort(Comparator.comparingInt(a -> a.firstGid));

            // 2. Parse tile layers dan object layers (tree & river).
            List<TiledMapData.TileLayerData> tileLayers = new ArrayList<>();
            List<TiledMapData.RiverZone> riverZones = new ArrayList<>();
            List<TiledMapData.MapPoint> treePoints = new ArrayList<>();

            Object layersObj = root.get("layers");
            if (layersObj instanceof List) {
                for (Object item : (List<Object>) layersObj) {
                    if (!(item instanceof Map)) {
                        continue;
                    }
                    Map<String, Object> layer = (Map<String, Object>) item;
                    boolean visible = !Boolean.FALSE.equals(layer.get("visible"));
                    String type = asString(layer.get("type"));
                    String name = asString(layer.get("name"));

                    if ("tilelayer".equals(type) && visible) {
                        Object dataObj = layer.get("data");
                        if (dataObj instanceof List) {
                            List<Object> list = (List<Object>) dataObj;
                            int[] gids = new int[list.size()];
                            for (int i = 0; i < list.size(); i++) {
                                gids[i] = (int) (asLong(list.get(i), 0L) & 0x1FFFFFFFL);
                            }
                            tileLayers.add(new TiledMapData.TileLayerData(name != null ? name : "layer", gids));
                        }
                    } else if ("objectgroup".equals(type)) {
                        Object objs = layer.get("objects");
                        if (objs instanceof List) {
                            for (Object oItem : (List<Object>) objs) {
                                if (!(oItem instanceof Map)) {
                                    continue;
                                }
                                Map<String, Object> obj = (Map<String, Object>) oItem;
                                String objName = asString(obj.get("name"));
                                if (objName == null || objName.isEmpty()) {
                                    objName = asString(obj.get("type"));
                                }
                                if (objName == null || objName.isEmpty()) {
                                    objName = asString(obj.get("class"));
                                }
                                if (objName == null) {
                                    continue;
                                }
                                String key = objName.trim().toLowerCase();
                                double ox = asDouble(obj.get("x"), 0.0);
                                double oy = asDouble(obj.get("y"), 0.0);
                                double ow = asDouble(obj.get("width"), 0.0);
                                double oh = asDouble(obj.get("height"), 0.0);

                                if (key.contains("tree")) {
                                    double cx = ow > 0 ? ox + ow * 0.5 : ox;
                                    double cy = oh > 0 ? oy + oh * 0.5 : oy;
                                    treePoints.add(new TiledMapData.MapPoint(cx, cy));
                                } else if (key.contains("river") || key.contains("water")) {
                                    if (ow <= 0 || oh <= 0) {
                                        Object polyObj = obj.get("polygon");
                                        if (polyObj instanceof List) {
                                            double minX = Double.MAX_VALUE;
                                            double minY = Double.MAX_VALUE;
                                            double maxX = -Double.MAX_VALUE;
                                            double maxY = -Double.MAX_VALUE;
                                            for (Object pt : (List<Object>) polyObj) {
                                                if (pt instanceof Map) {
                                                    Map<String, Object> pMap = (Map<String, Object>) pt;
                                                    double px = ox + asDouble(pMap.get("x"), 0.0);
                                                    double py = oy + asDouble(pMap.get("y"), 0.0);
                                                    minX = Math.min(minX, px);
                                                    minY = Math.min(minY, py);
                                                    maxX = Math.max(maxX, px);
                                                    maxY = Math.max(maxY, py);
                                                }
                                            }
                                            if (maxX > minX && maxY > minY) {
                                                riverZones.add(new TiledMapData.RiverZone(minX, minY, maxX - minX, maxY - minY));
                                            }
                                        }
                                    } else {
                                        riverZones.add(new TiledMapData.RiverZone(ox, oy, ow, oh));
                                    }
                                }
                            }
                        }
                    }
                }
            }

            boolean[][] riverGrid = TiledMapData.buildRiverGrid(mapW, mapH, tileW, tileH, riverZones);
            boolean[][] pathGrid = buildDirtPathGrid(mapW, mapH, tilesets, tileLayers);

            return new TiledMapData(baseDir, mapW, mapH, tileW, tileH, tilesets, tileLayers, riverZones, treePoints, riverGrid, pathGrid);
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    // Mengidentifikasi sel jalan tanah dari GID tile layer yang berasal dari tileset Tilled_Dirt_32.
    private static boolean[][] buildDirtPathGrid(
        int mapW,
        int mapH,
        List<TiledMapData.TilesetInfo> tilesets,
        List<TiledMapData.TileLayerData> tileLayers
    ) {
        boolean[][] pathGrid = new boolean[Math.max(1, mapH)][Math.max(1, mapW)];
        if (tilesets.isEmpty() || tileLayers.isEmpty()) {
            return pathGrid;
        }
        for (TiledMapData.TileLayerData layer : tileLayers) {
            int[] gids = layer.gids;
            for (int row = 0; row < mapH; row++) {
                for (int col = 0; col < mapW; col++) {
                    int idx = row * mapW + col;
                    if (idx >= gids.length) {
                        continue;
                    }
                    int gid = gids[idx];
                    if (gid <= 0) {
                        continue;
                    }
                    TiledMapData.TilesetInfo matched = null;
                    for (int t = tilesets.size() - 1; t >= 0; t--) {
                        if (gid >= tilesets.get(t).firstGid) {
                            matched = tilesets.get(t);
                            break;
                        }
                    }
                    if (matched != null && matched.imageFileName != null) {
                        String lower = matched.imageFileName.toLowerCase();
                        if (lower.contains("tilled_dirt_32") || lower.contains("tilled_dirt")) {
                            pathGrid[row][col] = true;
                        }
                    }
                }
            }
        }
        return pathGrid;
    }

    private static int asInt(Object val, int fallback) {
        return val instanceof Number ? ((Number) val).intValue() : fallback;
    }

    private static long asLong(Object val, long fallback) {
        return val instanceof Number ? ((Number) val).longValue() : fallback;
    }

    private static double asDouble(Object val, double fallback) {
        return val instanceof Number ? ((Number) val).doubleValue() : fallback;
    }

    private static String asString(Object val) {
        return val instanceof String ? (String) val : null;
    }

    // Parser JSON rekursif ringan khusus membaca berkas .tmj tanpa tambahan file .jar eksternal.
    private static class SimpleJsonParser {
        private final String src;
        private int pos;

        SimpleJsonParser(String src) {
            this.src = src;
            this.pos = 0;
        }

        Object parseValue() {
            skipWhitespace();
            if (pos >= src.length()) {
                return null;
            }
            char c = src.charAt(pos);
            if (c == '{') {
                return parseObject();
            }
            if (c == '[') {
                return parseArray();
            }
            if (c == '"') {
                return parseString();
            }
            if (c == 't' && src.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (c == 'f' && src.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            if (c == 'n' && src.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            return parseNumber();
        }

        private Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++; // '{'
            skipWhitespace();
            if (pos < src.length() && src.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (pos < src.length()) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                if (pos < src.length() && src.charAt(pos) == ':') {
                    pos++;
                }
                Object val = parseValue();
                map.put(key, val);
                skipWhitespace();
                if (pos < src.length() && src.charAt(pos) == ',') {
                    pos++;
                } else {
                    if (pos < src.length() && src.charAt(pos) == '}') {
                        pos++;
                    }
                    break;
                }
            }
            return map;
        }

        private List<Object> parseArray() {
            List<Object> list = new ArrayList<>();
            pos++; // '['
            skipWhitespace();
            if (pos < src.length() && src.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (pos < src.length()) {
                list.add(parseValue());
                skipWhitespace();
                if (pos < src.length() && src.charAt(pos) == ',') {
                    pos++;
                } else {
                    if (pos < src.length() && src.charAt(pos) == ']') {
                        pos++;
                    }
                    break;
                }
            }
            return list;
        }

        private String parseString() {
            StringBuilder sb = new StringBuilder();
            pos++; // '"'
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == '"') {
                    break;
                }
                if (c == '\\' && pos < src.length()) {
                    char esc = src.charAt(pos++);
                    if (esc == 'n') sb.append('\n');
                    else if (esc == 'r') sb.append('\r');
                    else if (esc == 't') sb.append('\t');
                    else if (esc == 'u' && pos + 4 <= src.length()) {
                        sb.append((char) Integer.parseInt(src.substring(pos, pos + 4), 16));
                        pos += 4;
                    } else {
                        sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        private Number parseNumber() {
            int start = pos;
            if (pos < src.length() && src.charAt(pos) == '-') {
                pos++;
            }
            boolean isFloat = false;
            while (pos < src.length()) {
                char c = src.charAt(pos);
                if (Character.isDigit(c)) {
                    pos++;
                } else if (c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') {
                    isFloat = true;
                    pos++;
                } else {
                    break;
                }
            }
            String num = src.substring(start, pos);
            if (isFloat) {
                return Double.parseDouble(num);
            }
            return Long.parseLong(num);
        }

        private void skipWhitespace() {
            while (pos < src.length()) {
                char c = src.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                    pos++;
                } else {
                    break;
                }
            }
        }
    }
}
