package model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

// Pathfinding A* berbasis grid Tiled (30x20, tile 32x32) murni Java tanpa dependensi Swing/AWT.
public class GridPathfinder {
    private static final double SQRT2 = Math.sqrt(2.0);
    private static final double COST_DIRT_PATH = 0.65;
    private static final double COST_GRASS = 1.0;
    private static final double COST_TREE_VICINITY = 1.35;

    private static final int[] DIRS_R = {-1, 1, 0, 0, -1, -1, 1, 1};
    private static final int[] DIRS_C = {0, 0, -1, 1, -1, 1, -1, 1};
    private static final double[] DIRS_COST = {1.0, 1.0, 1.0, 1.0, SQRT2, SQRT2, SQRT2, SQRT2};

    private final int mapWidth;
    private final int mapHeight;
    private final int tileWidth;
    private final int tileHeight;
    private final boolean[][] riverGrid;
    private final boolean[][] pathGrid;
    private final boolean[][] treeGrid;

    public GridPathfinder(
        TiledMapData mapData,
        List<TiledMapData.RiverZone> fallbackRivers,
        List<TreeZone> trees,
        int arenaWidth,
        int arenaHeight
    ) {
        if (mapData != null && mapData.getMapWidth() > 0 && mapData.getMapHeight() > 0) {
            this.mapWidth = mapData.getMapWidth();
            this.mapHeight = mapData.getMapHeight();
            this.tileWidth = Math.max(1, mapData.getTileWidth());
            this.tileHeight = Math.max(1, mapData.getTileHeight());
            this.riverGrid = mapData.getRiverGrid();
            this.pathGrid = mapData.getPathGrid();
        } else {
            this.tileWidth = 32;
            this.tileHeight = 32;
            this.mapWidth = Math.max(1, (int) Math.ceil(arenaWidth / 32.0));
            this.mapHeight = Math.max(1, (int) Math.ceil(arenaHeight / 32.0));
            this.riverGrid = TiledMapData.buildRiverGrid(mapWidth, mapHeight, tileWidth, tileHeight, fallbackRivers);
            this.pathGrid = new boolean[mapHeight][mapWidth];
        }
        this.treeGrid = buildTreePenaltyGrid(trees);
    }

    // Menandai sel di sekitar pusat pohon agar unit darat cenderung memutari batang pohon.
    private boolean[][] buildTreePenaltyGrid(List<TreeZone> trees) {
        boolean[][] grid = new boolean[mapHeight][mapWidth];
        if (trees == null || trees.isEmpty()) {
            return grid;
        }
        for (TreeZone tree : trees) {
            double tx = tree.getX();
            double ty = tree.getY();
            int centerR = toRow(ty);
            int centerC = toCol(tx);
            grid[centerR][centerC] = true;
            for (int r = Math.max(0, centerR - 1); r <= Math.min(mapHeight - 1, centerR + 1); r++) {
                for (int c = Math.max(0, centerC - 1); c <= Math.min(mapWidth - 1, centerC + 1); c++) {
                    double dx = cellCenterX(c) - tx;
                    double dy = cellCenterY(r) - ty;
                    if (dx * dx + dy * dy <= 26.0 * 26.0) {
                        grid[r][c] = true;
                    }
                }
            }
        }
        return grid;
    }

    // Mencari jalur waypoint koordinat dunia [x, y] menggunakan A* 8-arah (atau langsung untuk unit terbang).
    public List<double[]> findPath(double startX, double startY, double goalX, double goalY, boolean flying) {
        if (flying) {
            List<double[]> direct = new ArrayList<>(1);
            direct.add(new double[] {clampWorldX(goalX), clampWorldY(goalY)});
            return direct;
        }

        int startR = toRow(startY);
        int startC = toCol(startX);
        if (riverGrid[startR][startC]) {
            int[] snappedStart = findNearestWalkableCell(startR, startC);
            if (snappedStart != null) {
                startR = snappedStart[0];
                startC = snappedStart[1];
            }
        }

        int goalR = toRow(goalY);
        int goalC = toCol(goalX);
        boolean goalSnapped = false;
        if (riverGrid[goalR][goalC]) {
            int[] snappedGoal = findNearestWalkableCell(goalR, goalC);
            if (snappedGoal != null) {
                goalR = snappedGoal[0];
                goalC = snappedGoal[1];
                goalSnapped = true;
            }
        }

        double finalX = goalSnapped ? cellCenterX(goalC) : clampWorldX(goalX);
        double finalY = goalSnapped ? cellCenterY(goalR) : clampWorldY(goalY);

        if (startR == goalR && startC == goalC) {
            List<double[]> single = new ArrayList<>(1);
            single.add(new double[] {finalX, finalY});
            return single;
        }

        int totalCells = mapHeight * mapWidth;
        double[] gScore = new double[totalCells];
        Arrays.fill(gScore, Double.POSITIVE_INFINITY);
        int[] parent = new int[totalCells];
        Arrays.fill(parent, -1);
        boolean[] closed = new boolean[totalCells];

        int startIdx = startR * mapWidth + startC;
        int goalIdx = goalR * mapWidth + goalC;
        gScore[startIdx] = 0.0;

        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));
        open.add(new Node(startIdx, heuristic(startR, startC, goalR, goalC)));

        boolean found = false;
        while (!open.isEmpty()) {
            Node current = open.poll();
            int curIdx = current.index;
            if (closed[curIdx]) {
                continue;
            }
            if (curIdx == goalIdx) {
                found = true;
                break;
            }
            closed[curIdx] = true;

            int r = curIdx / mapWidth;
            int c = curIdx % mapWidth;

            for (int d = 0; d < 8; d++) {
                int dr = DIRS_R[d];
                int dc = DIRS_C[d];
                int nr = r + dr;
                int nc = c + dc;
                if (nr < 0 || nr >= mapHeight || nc < 0 || nc >= mapWidth) {
                    continue;
                }
                if (riverGrid[nr][nc]) {
                    continue;
                }
                // Cegah unit darat memotong sudut sel sungai secara diagonal.
                if (dr != 0 && dc != 0) {
                    if (riverGrid[r + dr][c] || riverGrid[r][c + dc]) {
                        continue;
                    }
                }

                int nextIdx = nr * mapWidth + nc;
                if (closed[nextIdx]) {
                    continue;
                }

                double stepCost = DIRS_COST[d] * getGroundCellCost(nr, nc);
                double tentativeG = gScore[curIdx] + stepCost;
                if (tentativeG < gScore[nextIdx]) {
                    gScore[nextIdx] = tentativeG;
                    parent[nextIdx] = curIdx;
                    double f = tentativeG + heuristic(nr, nc, goalR, goalC);
                    open.add(new Node(nextIdx, f));
                }
            }
        }

        if (!found) {
            List<double[]> fallback = new ArrayList<>(1);
            fallback.add(new double[] {finalX, finalY});
            return fallback;
        }

        List<int[]> cellPath = new ArrayList<>();
        int trace = goalIdx;
        while (trace != -1) {
            cellPath.add(new int[] {trace / mapWidth, trace % mapWidth});
            if (trace == startIdx) {
                break;
            }
            trace = parent[trace];
        }
        Collections.reverse(cellPath);

        // Hapus titik perantara yang segaris agar gerakan unit mulus mengikuti rute tanpa patah-patah.
        List<double[]> waypoints = new ArrayList<>();
        int prevDr = Integer.MIN_VALUE;
        int prevDc = Integer.MIN_VALUE;
        for (int i = 1; i < cellPath.size(); i++) {
            int[] prev = cellPath.get(i - 1);
            int[] curr = cellPath.get(i);
            int dr = curr[0] - prev[0];
            int dc = curr[1] - prev[1];
            boolean isLast = (i == cellPath.size() - 1);
            if (!isLast) {
                int[] next = cellPath.get(i + 1);
                int nextDr = next[0] - curr[0];
                int nextDc = next[1] - curr[1];
                if (dr == nextDr && dc == nextDc && dr == prevDr && dc == prevDc) {
                    continue;
                }
                if (dr == nextDr && dc == nextDc) {
                    prevDr = dr;
                    prevDc = dc;
                    continue;
                }
            }
            prevDr = dr;
            prevDc = dc;
            if (isLast) {
                waypoints.add(new double[] {finalX, finalY});
            } else {
                waypoints.add(new double[] {cellCenterX(curr[1]), cellCenterY(curr[0])});
            }
        }

        if (waypoints.isEmpty()) {
            waypoints.add(new double[] {finalX, finalY});
        }
        return waypoints;
    }

    // Mencari pusat sel daratan terdekat yang bersebelahan langsung (4-arah) dengan RiverZone tertentu.
    public double[] findNearestRiverBank(double fromX, double fromY, TiledMapData.RiverZone riverZone) {
        if (riverZone == null) {
            return findNearestRiverBank(fromX, fromY);
        }
        double bestX = -1.0;
        double bestY = -1.0;
        double bestDistSq = Double.MAX_VALUE;

        for (int r = 0; r < mapHeight; r++) {
            for (int c = 0; c < mapWidth; c++) {
                if (riverGrid[r][c]) {
                    continue;
                }
                if (!isCellAdjacentToZone(r, c, riverZone)) {
                    continue;
                }
                double cx = cellCenterX(c);
                double cy = cellCenterY(r);
                double dx = cx - fromX;
                double dy = cy - fromY;
                double dSq = dx * dx + dy * dy;
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    bestX = cx;
                    bestY = cy;
                }
            }
        }

        if (bestX >= 0.0) {
            return new double[] {bestX, bestY};
        }
        return findNearestRiverBank(fromX, fromY);
    }

    // Mencari pusat sel daratan terdekat yang bersebelahan 4-arah dengan sel sungai mana pun.
    public double[] findNearestRiverBank(double fromX, double fromY) {
        double bestX = clampWorldX(fromX);
        double bestY = clampWorldY(fromY);
        double bestDistSq = Double.MAX_VALUE;

        for (int r = 0; r < mapHeight; r++) {
            for (int c = 0; c < mapWidth; c++) {
                if (riverGrid[r][c] || !isCellAdjacentToAnyRiver(r, c)) {
                    continue;
                }
                double cx = cellCenterX(c);
                double cy = cellCenterY(r);
                double dx = cx - fromX;
                double dy = cy - fromY;
                double dSq = dx * dx + dy * dy;
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    bestX = cx;
                    bestY = cy;
                }
            }
        }
        return new double[] {bestX, bestY};
    }

    public boolean isRiverAt(double x, double y) {
        return riverGrid[toRow(y)][toCol(x)];
    }

    public boolean isAdjacentToRiver(double x, double y, TiledMapData.RiverZone riverZone) {
        int r = toRow(y);
        int c = toCol(x);
        if (riverGrid[r][c]) {
            return false;
        }
        if (riverZone != null) {
            return isCellAdjacentToZone(r, c, riverZone);
        }
        return isCellAdjacentToAnyRiver(r, c);
    }

    public double[] findNearestWalkablePoint(double x, double y) {
        int r = toRow(y);
        int c = toCol(x);
        if (!riverGrid[r][c]) {
            return new double[] {clampWorldX(x), clampWorldY(y)};
        }
        int[] snapped = findNearestWalkableCell(r, c);
        if (snapped != null) {
            return new double[] {cellCenterX(snapped[1]), cellCenterY(snapped[0])};
        }
        return new double[] {clampWorldX(x), clampWorldY(y)};
    }

    private double getGroundCellCost(int row, int col) {
        if (treeGrid[row][col]) {
            return COST_TREE_VICINITY;
        }
        if (pathGrid[row][col]) {
            return COST_DIRT_PATH;
        }
        return COST_GRASS;
    }

    private double heuristic(int r, int c, int goalR, int goalC) {
        int dx = Math.abs(c - goalC);
        int dy = Math.abs(r - goalR);
        double octile = (dx + dy) + (SQRT2 - 2.0) * Math.min(dx, dy);
        return octile * COST_DIRT_PATH;
    }

    private boolean isCellAdjacentToAnyRiver(int r, int c) {
        for (int d = 0; d < 4; d++) {
            int nr = r + DIRS_R[d];
            int nc = c + DIRS_C[d];
            if (nr >= 0 && nr < mapHeight && nc >= 0 && nc < mapWidth && riverGrid[nr][nc]) {
                return true;
            }
        }
        return false;
    }

    private boolean isCellAdjacentToZone(int r, int c, TiledMapData.RiverZone rz) {
        for (int d = 0; d < 4; d++) {
            int nr = r + DIRS_R[d];
            int nc = c + DIRS_C[d];
            if (nr >= 0 && nr < mapHeight && nc >= 0 && nc < mapWidth && riverGrid[nr][nc]) {
                double cx0 = nc * (double) tileWidth;
                double cy0 = nr * (double) tileHeight;
                double cx1 = cx0 + tileWidth;
                double cy1 = cy0 + tileHeight;
                if (rz.x < cx1 && (rz.x + rz.width) > cx0 && rz.y < cy1 && (rz.y + rz.height) > cy0) {
                    return true;
                }
            }
        }
        return false;
    }

    private int[] findNearestWalkableCell(int startR, int startC) {
        int bestR = -1;
        int bestC = -1;
        int bestDistSq = Integer.MAX_VALUE;
        for (int r = 0; r < mapHeight; r++) {
            for (int c = 0; c < mapWidth; c++) {
                if (riverGrid[r][c]) {
                    continue;
                }
                int dr = r - startR;
                int dc = c - startC;
                int distSq = dr * dr + dc * dc;
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestR = r;
                    bestC = c;
                }
            }
        }
        return bestR >= 0 ? new int[] {bestR, bestC} : null;
    }

    private int toCol(double x) {
        int c = (int) Math.floor(x / tileWidth);
        return Math.max(0, Math.min(mapWidth - 1, c));
    }

    private int toRow(double y) {
        int r = (int) Math.floor(y / tileHeight);
        return Math.max(0, Math.min(mapHeight - 1, r));
    }

    private double cellCenterX(int col) {
        return col * (double) tileWidth + tileWidth * 0.5;
    }

    private double cellCenterY(int row) {
        return row * (double) tileHeight + tileHeight * 0.5;
    }

    private double clampWorldX(double x) {
        return Math.max(16.0, Math.min(mapWidth * (double) tileWidth - 16.0, x));
    }

    private double clampWorldY(double y) {
        return Math.max(16.0, Math.min(mapHeight * (double) tileHeight - 16.0, y));
    }

    private static final class Node {
        final int index;
        final double f;

        Node(int index, double f) {
            this.index = index;
            this.f = f;
        }
    }
}
