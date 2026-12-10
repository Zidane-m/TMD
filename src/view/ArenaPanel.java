package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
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
import presenter.GameSnapshot;
import presenter.KontrakPresenter;
import presenter.KontrakView;

// Mengimplementasikan GameView untuk merender peta .tmj, sprite 4 arah, HUD taktis, dan input pemain.
public class ArenaPanel extends JPanel implements KontrakView.GameView {
    public interface ArenaExitListener {
        void onReturnToMenu(int addedDestroyer, int addedFire, int addedAchievement, boolean isGameOver, String dbWarning);
    }

    public static final int LOGICAL_WIDTH = 960;
    public static final int LOGICAL_HEIGHT = 640;

    // 4-slot Tactile Action Dock di bagian bawah tengah (tidak menutupi kedua bunker).
    private static final Rectangle DOCK_DRONE = new Rectangle(248, 554, 108, 78);
    private static final Rectangle DOCK_RANGER = new Rectangle(366, 554, 108, 78);
    private static final Rectangle DOCK_SEEDER = new Rectangle(484, 554, 108, 78);
    private static final Rectangle DOCK_RAIN = new Rectangle(602, 554, 112, 78);

    // 4 kartu vertikal Toko Upgrade Pemerintah Antar-Wave + tombol lanjut Wave.
    private static final Rectangle SHOP_CARD_1 = new Rectangle(115, 200, 170, 224);
    private static final Rectangle SHOP_CARD_2 = new Rectangle(301, 200, 170, 224);
    private static final Rectangle SHOP_CARD_3 = new Rectangle(487, 200, 170, 224);
    private static final Rectangle SHOP_CARD_4 = new Rectangle(673, 200, 170, 224);
    private static final Rectangle SHOP_NEXT_BTN = new Rectangle(355, 452, 250, 46);

    private static final Font FONT_HUD_TITLE = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_DOCK_TITLE = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_DOCK_PRICE = new Font("Consolas", Font.BOLD, 12);
    private static final Font FONT_SHOP_HEAD = new Font("Segoe UI", Font.BOLD, 24);
    private static final Font FONT_SHOP_CARD = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_SHOP_DESC = new Font("Segoe UI", Font.PLAIN, 11);

    private final SoundManager soundManager;
    private final ArenaExitListener exitListener;

    // Sprite sheet 4 arah: index 0=east, 1=south, 2=west, 3=north.
    private final BufferedImage[][] commanderFrames = new BufferedImage[4][];
    private final BufferedImage[][] rangerFrames = new BufferedImage[4][];
    private final BufferedImage[][] runnerFrames = new BufferedImage[4][];
    private final BufferedImage[][] dozerFrames = new BufferedImage[4][];

    private BufferedImage[] droneFrames;
    private BufferedImage[] cloudSeederFrames;
    private BufferedImage[] bunkerEcoFrames;
    private BufferedImage[] bunkerDestroyerFrames;
    private BufferedImage[] treeStateFrames;
    private BufferedImage[] fireFrames;
    private BufferedImage[] waterShotFrames;
    private BufferedImage[] waterSplashFrames;
    private final Map<String, BufferedImage> optionalIcons = new HashMap<>();

    // Cache peta Tiled (.tmj) yang di-bake sekali ke BufferedImage agar stabil 60 FPS.
    private TiledMapData bakedMapRef;
    private BufferedImage cachedTiledMap;

    private KontrakPresenter.GamePresenter gamePresenter;
    private GameSnapshot snapshot;

    private boolean keyUp;
    private boolean keyDown;
    private boolean keyLeft;
    private boolean keyRight;
    private int hoverLogicalX = -1;
    private int hoverLogicalY = -1;

    private final JButton stopBtn;
    private final JButton muteBtn;
    private final JSlider volumeSlider;

    public ArenaPanel(SoundManager soundManager, ArenaExitListener exitListener) {
        this.soundManager = soundManager;
        this.exitListener = exitListener;

        setPreferredSize(new Dimension(LOGICAL_WIDTH, LOGICAL_HEIGHT));
        setBackground(ThemePalette.INK_FOREST);
        setLayout(null);
        setFocusable(true);

        loadAllSprites();

        stopBtn = new JButton("Menu [Space]");
        stopBtn.setFont(ThemePalette.FONT_BTN);
        stopBtn.setBackground(ThemePalette.CORE_PYRO);
        stopBtn.setForeground(Color.WHITE);
        stopBtn.setFocusPainted(false);
        stopBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        stopBtn.addActionListener(e -> triggerStopAndSave());
        add(stopBtn);

        muteBtn = new JButton(soundManager.isMuted() ? "Unmute" : "Mute");
        muteBtn.setFont(ThemePalette.FONT_BTN);
        muteBtn.setBackground(ThemePalette.CORE_HYDRO);
        muteBtn.setForeground(Color.WHITE);
        muteBtn.setFocusPainted(false);
        muteBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        muteBtn.addActionListener(e -> {
            soundManager.setMuted(!soundManager.isMuted());
            muteBtn.setText(soundManager.isMuted() ? "Unmute" : "Mute");
            requestFocusInWindow();
        });
        add(muteBtn);

        volumeSlider = new JSlider(0, 100, soundManager.getVolumePercent());
        volumeSlider.setOpaque(false);
        volumeSlider.setToolTipText("Volume Audio");
        volumeSlider.addChangeListener(e -> soundManager.setVolumePercent(volumeSlider.getValue()));
        add(volumeSlider);

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                double scale = getRenderScale();
                hoverLogicalX = (int) Math.round((e.getX() - getRenderOffsetX(scale)) / scale);
                hoverLogicalY = (int) Math.round((e.getY() - getRenderOffsetY(scale)) / scale);
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (gamePresenter == null) {
                    return;
                }
                double scale = getRenderScale();
                int lx = Math.max(0, Math.min(LOGICAL_WIDTH, (int) Math.round((e.getX() - getRenderOffsetX(scale)) / scale)));
                int ly = Math.max(0, Math.min(LOGICAL_HEIGHT, (int) Math.round((e.getY() - getRenderOffsetY(scale)) / scale)));

                if (snapshot != null && snapshot.waveShopOpen) {
                    handleShopClick(lx, ly);
                    return;
                }

                // Cek klik pada 4-slot Tactile Action Dock di bawah tengah terlebih dahulu.
                if (SwingUtilities.isLeftMouseButton(e)) {
                    if (DOCK_DRONE.contains(lx, ly)) {
                        gamePresenter.summonUnit(1);
                        return;
                    }
                    if (DOCK_RANGER.contains(lx, ly)) {
                        gamePresenter.summonUnit(2);
                        return;
                    }
                    if (DOCK_SEEDER.contains(lx, ly)) {
                        gamePresenter.summonUnit(3);
                        return;
                    }
                    if (DOCK_RAIN.contains(lx, ly)) {
                        gamePresenter.triggerRainSkill();
                        return;
                    }
                }

                if (SwingUtilities.isRightMouseButton(e)) {
                    gamePresenter.handleRightClickRally(lx, ly);
                } else {
                    gamePresenter.handleMouseTargetClick(lx, ly);
                }
            }
        });

        registerKeyboardBindings();
    }

    private void handleShopClick(int lx, int ly) {
        if (SHOP_CARD_1.contains(lx, ly)) {
            gamePresenter.buyWaveUpgrade(1);
        } else if (SHOP_CARD_2.contains(lx, ly)) {
            gamePresenter.buyWaveUpgrade(2);
        } else if (SHOP_CARD_3.contains(lx, ly)) {
            gamePresenter.buyWaveUpgrade(3);
        } else if (SHOP_CARD_4.contains(lx, ly)) {
            gamePresenter.buyWaveUpgrade(4);
        } else if (SHOP_NEXT_BTN.contains(lx, ly)) {
            gamePresenter.startNextWave();
        }
    }

    private void registerKeyboardBindings() {
        bindMoveKey(KeyEvent.VK_W, "up");
        bindMoveKey(KeyEvent.VK_UP, "up");
        bindMoveKey(KeyEvent.VK_S, "down");
        bindMoveKey(KeyEvent.VK_DOWN, "down");
        bindMoveKey(KeyEvent.VK_A, "left");
        bindMoveKey(KeyEvent.VK_LEFT, "left");
        bindMoveKey(KeyEvent.VK_D, "right");
        bindMoveKey(KeyEvent.VK_RIGHT, "right");

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "stopGame");
        getActionMap().put("stopGame", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                triggerStopAndSave();
            }
        });

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_E, 0), "rainSkill");
        getActionMap().put("rainSkill", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (gamePresenter != null) {
                    gamePresenter.triggerRainSkill();
                }
            }
        });

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "nextWave");
        getActionMap().put("nextWave", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (gamePresenter != null && snapshot != null && snapshot.waveShopOpen) {
                    gamePresenter.startNextWave();
                }
            }
        });

        int[] keys = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4};
        for (int i = 0; i < keys.length; i++) {
            final int code = i + 1;
            String action = "slotKey" + code;
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keys[i], 0), action);
            getActionMap().put(action, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (gamePresenter == null) {
                        return;
                    }
                    if (snapshot != null && snapshot.waveShopOpen) {
                        gamePresenter.buyWaveUpgrade(code);
                    } else if (code <= 3) {
                        gamePresenter.summonUnit(code);
                    }
                }
            });
        }
    }

    private void bindMoveKey(int vk, String dir) {
        String pressName = "movePress_" + vk;
        String releaseName = "moveRelease_" + vk;
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(vk, 0, false), pressName);
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(vk, 0, true), releaseName);
        getActionMap().put(pressName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setMoveFlag(dir, true);
            }
        });
        getActionMap().put(releaseName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setMoveFlag(dir, false);
            }
        });
    }

    private void setMoveFlag(String dir, boolean pressed) {
        if ("up".equals(dir)) keyUp = pressed;
        else if ("down".equals(dir)) keyDown = pressed;
        else if ("left".equals(dir)) keyLeft = pressed;
        else if ("right".equals(dir)) keyRight = pressed;
        if (gamePresenter != null) {
            gamePresenter.setCommanderMoveInput(keyUp, keyDown, keyLeft, keyRight);
        }
    }

    @Override
    public void doLayout() {
        super.doLayout();
        int rightEdge = (getWidth() > 0 ? getWidth() : LOGICAL_WIDTH) - 14;
        volumeSlider.setBounds(rightEdge - 84, 14, 84, 30);
        muteBtn.setBounds(rightEdge - 166, 14, 78, 30);
        stopBtn.setBounds(rightEdge - 298, 14, 126, 30);
    }

    private double getRenderScale() {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return 1.0;
        }
        return Math.min(getWidth() / (double) LOGICAL_WIDTH, getHeight() / (double) LOGICAL_HEIGHT);
    }

    private double getRenderOffsetX(double scale) {
        return (getWidth() - LOGICAL_WIDTH * scale) / 2.0;
    }

    private double getRenderOffsetY(double scale) {
        return (getHeight() - LOGICAL_HEIGHT * scale) / 2.0;
    }

    public void setGamePresenter(KontrakPresenter.GamePresenter gamePresenter) {
        this.gamePresenter = gamePresenter;
        this.keyUp = false;
        this.keyDown = false;
        this.keyLeft = false;
        this.keyRight = false;
    }

    public void syncAudioControls() {
        muteBtn.setText(soundManager.isMuted() ? "Unmute" : "Mute");
        volumeSlider.setValue(soundManager.getVolumePercent());
    }

    private void triggerStopAndSave() {
        if (gamePresenter != null) {
            gamePresenter.stopGameAndSave();
        }
    }

    private void loadAllSprites() {
        String[] dirs = {"east", "south", "west", "north"};
        for (int i = 0; i < 4; i++) {
            commanderFrames[i] = loadHorizontalSheet("eco_commander_" + dirs[i] + ".png", 8);
            rangerFrames[i] = loadHorizontalSheet("eco_ranger_" + dirs[i] + ".png", 8);
            runnerFrames[i] = loadHorizontalSheet("destroyer_runner_" + dirs[i] + ".png", 8);
            dozerFrames[i] = loadHorizontalSheet("destroyer_dozer_" + dirs[i] + ".png", 4);
        }
        droneFrames = loadHorizontalSheet("eco_drone_anim.png", 4);
        cloudSeederFrames = loadHorizontalSheet("cloud_seeder_anim.png", 4);
        bunkerEcoFrames = loadHorizontalSheet("bunker_eco_anim.png", 4);
        bunkerDestroyerFrames = loadHorizontalSheet("bunker_destroyer_anim.png", 4);
        treeStateFrames = loadHorizontalSheet("tree_states.png", 4);
        fireFrames = loadHorizontalSheet("fire_anim.png", 5);
        waterShotFrames = loadHorizontalSheet("water_shot_anim.png", 5);
        waterSplashFrames = loadHorizontalSheet("water_splash_anim.png", 8);

        // Slot opsional ikon senjata upgrade (diisi di tahap akhir bila pengguna menambah aset).
        String[] iconNames = {
            "icon_upgrade_damage.png", "icon_upgrade_tank.png",
            "icon_upgrade_refill.png", "icon_upgrade_heal.png"
        };
        for (String name : iconNames) {
            File f = resolveAssetFile("assets/images/" + name);
            if (f.exists() && f.isFile()) {
                try {
                    optionalIcons.put(name, ImageIO.read(f));
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static File resolveAssetFile(String relativePath) {
        File direct = new File(relativePath);
        if (direct.exists() && direct.isFile()) {
            return direct;
        }
        File fromRoot = new File("src/" + relativePath);
        if (fromRoot.exists() && fromRoot.isFile()) {
            return fromRoot;
        }
        return direct;
    }

    private BufferedImage[] loadHorizontalSheet(String fileName, int frameCount) {
        File f = resolveAssetFile("assets/images/" + fileName);
        if (!f.exists() || !f.isFile() || frameCount <= 0) {
            return null;
        }
        try {
            BufferedImage sheet = ImageIO.read(f);
            if (sheet == null || sheet.getWidth() < frameCount) {
                return null;
            }
            int frameW = sheet.getWidth() / frameCount;
            int frameH = sheet.getHeight();
            BufferedImage[] frames = new BufferedImage[frameCount];
            for (int i = 0; i < frameCount; i++) {
                frames[i] = sheet.getSubimage(i * frameW, 0, frameW, frameH);
            }
            return frames;
        } catch (Exception ex) {
            return null;
        }
    }

    // Merender 4 Tile Layer dari arena_map.tmj satu kali ke BufferedImage agar performa 60 FPS tetap ringan.
    private void ensureBakedTiledMap(TiledMapData mapData) {
        if (mapData == null || mapData == bakedMapRef) {
            return;
        }
        bakedMapRef = mapData;
        int w = mapData.getMapWidth() * mapData.getTileWidth();
        int h = mapData.getMapHeight() * mapData.getTileHeight();
        BufferedImage canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setColor(ThemePalette.ARENA_GRASS);
        g.fillRect(0, 0, w, h);

        Map<String, BufferedImage> loadedTilesets = new HashMap<>();
        for (TiledMapData.TilesetInfo ts : mapData.getTilesets()) {
            if (!loadedTilesets.containsKey(ts.imageFileName)) {
                File f = new File(mapData.getBaseDir(), ts.imageFileName);
                if (f.exists() && f.isFile()) {
                    try {
                        loadedTilesets.put(ts.imageFileName, ImageIO.read(f));
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        List<TiledMapData.TilesetInfo> tilesets = mapData.getTilesets();
        int mapCols = mapData.getMapWidth();
        int tileW = mapData.getTileWidth();
        int tileH = mapData.getTileHeight();

        for (TiledMapData.TileLayerData layer : mapData.getTileLayers()) {
            int[] gids = layer.gids;
            for (int idx = 0; idx < gids.length; idx++) {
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
                if (matched == null) {
                    continue;
                }
                BufferedImage tsImg = loadedTilesets.get(matched.imageFileName);
                if (tsImg == null) {
                    continue;
                }
                int cols = matched.columns > 0 ? matched.columns : Math.max(1, tsImg.getWidth() / matched.tileWidth);
                int localId = gid - matched.firstGid;
                int sx = (localId % cols) * matched.tileWidth;
                int sy = (localId / cols) * matched.tileHeight;
                if (sx + matched.tileWidth > tsImg.getWidth() || sy + matched.tileHeight > tsImg.getHeight()) {
                    continue;
                }
                int dx = (idx % mapCols) * tileW;
                int dy = (idx / mapCols) * tileH;
                g.drawImage(
                    tsImg,
                    dx, dy, dx + tileW, dy + tileH,
                    sx, sy, sx + matched.tileWidth, sy + matched.tileHeight,
                    null
                );
            }
        }
        g.dispose();
        cachedTiledMap = canvas;
    }

    @Override
    public void renderFrame(GameSnapshot snapshot) {
        this.snapshot = snapshot;
        repaint();
    }

    @Override
    public void playShootSfx() {
        soundManager.playShoot();
    }

    @Override
    public void playFireOutSfx() {
        soundManager.playFireOut();
    }

    @Override
    public void playDestroyerHitSfx() {
        soundManager.playDestroyerHit();
    }

    @Override
    public void playGameOverSfx() {
        soundManager.playGameOver();
    }

    @Override
    public void onGameFinished(int addedDestroyer, int addedFire, int addedAchievement, boolean isGameOver, String dbWarning) {
        if (exitListener != null) {
            exitListener.onReturnToMenu(addedDestroyer, addedFire, addedAchievement, isGameOver, dbWarning);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setColor(ThemePalette.INK_FOREST);
        g2.fillRect(0, 0, getWidth(), getHeight());

        double scale = getRenderScale();
        double ox = getRenderOffsetX(scale);
        double oy = getRenderOffsetY(scale);
        g2.translate(ox, oy);
        g2.scale(scale, scale);
        g2.clipRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);

        if (snapshot != null && snapshot.mapData != null) {
            ensureBakedTiledMap(snapshot.mapData);
        }

        // Gunakan Nearest-Neighbor untuk menggambar map & sprite pixel art agar tetap tajam saat fullscreen.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        drawTerrainBackground(g2);

        if (snapshot != null) {
            drawRiverHints(g2);
            drawRallyMarker(g2);
            drawTrees(g2);
            drawBunkers(g2);
            drawCloudSeeders(g2);
            drawFires(g2);
            drawDestroyers(g2);
            drawEcoWarriors(g2);
            drawProjectiles(g2);
            drawEffects(g2);
            drawRainOverlay(g2);
            drawFloatingTexts(g2);

            drawCoordinateAxes(g2);
            drawTopLeftHud(g2);
            drawTopCenterWaveAndCoinBar(g2);
            drawBottomActionDock(g2);
            drawBanner(g2);

            if (snapshot.waveShopOpen) {
                drawWaveShopOverlay(g2);
            }
        } else {
            drawCoordinateAxes(g2);
        }

        g2.dispose();
    }

    private void drawTerrainBackground(Graphics2D g2) {
        if (cachedTiledMap != null) {
            g2.drawImage(cachedTiledMap, 0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT, null);
        } else {
            g2.setColor(ThemePalette.ARENA_GRASS);
            g2.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        }
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(2.0f));
        g2.drawRect(1, 1, LOGICAL_WIDTH - 2, LOGICAL_HEIGHT - 2);
    }

    // Menandai area sungai dengan riak air kecil 6-8 px dan kilau air natural sebagai petunjuk isi ulang.
    private void drawRiverHints(Graphics2D g2) {
        long t = System.currentTimeMillis();
        g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (TiledMapData.RiverZone rz : snapshot.riverZones) {
            int rw = (int) Math.round(rz.width);
            int rh = (int) Math.round(rz.height);
            if (rw < 20 || rh < 16) {
                continue;
            }
            int rx0 = (int) Math.round(rz.x);
            int ry0 = (int) Math.round(rz.y);
            int rippleCount = Math.max(2, Math.min(5, rw / 36));
            for (int i = 0; i < rippleCount; i++) {
                double phase = (t / 420.0) + i * 1.45 + rx0 * 0.03;
                int spanX = Math.max(12, rw - 22);
                int rpx = rx0 + 8 + ((i * 34 + (int) Math.round(Math.sin(phase) * 4.0) + spanX) % spanX);
                int rpy = ry0 + 7 + ((i * 19 + (int) Math.round(Math.cos(phase * 0.8) * 2.0)) % Math.max(8, rh - 14));
                int rippleW = 6 + (i % 3); // panjang riak 6-8 px
                int alpha = 85 + (int) Math.round(35 * Math.sin(phase));
                g2.setColor(new Color(235, 250, 255, Math.max(55, Math.min(140, alpha))));
                g2.drawArc(rpx, rpy, rippleW, 4, 15, 150);

                if (i % 2 == 0) {
                    int glintX = rx0 + 10 + ((i * 41 + 17) % Math.max(10, rw - 16));
                    int glintY = ry0 + 6 + ((i * 23 + 9) % Math.max(8, rh - 12));
                    g2.setColor(new Color(255, 255, 255, Math.max(60, Math.min(155, alpha + 15))));
                    g2.fillOval(glintX, glintY, 2, 2);
                }
            }
        }
    }

    private void drawRallyMarker(Graphics2D g2) {
        if (!snapshot.rallyActive) {
            return;
        }
        int rx = (int) Math.round(snapshot.rallyX);
        int ry = (int) Math.round(snapshot.rallyY);
        g2.setColor(new Color(0xF5, 0xB0, 0x41, 195));
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f, new float[] {5f, 4f}, 0f));
        g2.drawOval(rx - 22, ry - 22, 44, 44);
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawLine(rx, ry - 12, rx, ry + 8);
        Polygon flag = new Polygon(new int[] {rx, rx + 13, rx}, new int[] {ry - 12, ry - 7, ry - 2}, 3);
        g2.fillPolygon(flag);
    }

    // Merender 18 pohon dinamis dari tree_states.png sesuai burnLevel (0=Sehat, 1=Layu, 2=Terbakar, 3=Hangus).
    private void drawTrees(Graphics2D g2) {
        for (TreeZone tree : snapshot.trees) {
            int cx = (int) Math.round(tree.getX());
            int cy = (int) Math.round(tree.getY());
            double burn = tree.getBurnLevel();

            if (treeStateFrames != null && treeStateFrames.length == 4) {
                int stateIdx = 0;
                if (burn >= 0.82) stateIdx = 3;
                else if (burn >= 0.50) stateIdx = 2;
                else if (burn >= 0.22) stateIdx = 1;

                int size = 58;
                g2.drawImage(treeStateFrames[stateIdx], cx - size / 2, cy - size / 2 - 4, size, size, null);
            } else {
                g2.setColor(new Color(0x17, 0x26, 0x1C, 55));
                g2.fillOval(cx - 18, cy + 10, 36, 12);
                g2.setColor(burn > 0.5 ? ThemePalette.CORE_PYRO : ThemePalette.CORE_FOREST);
                g2.fillOval(cx - 18, cy - 22, 36, 34);
                g2.setColor(ThemePalette.INK_FOREST);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawOval(cx - 18, cy - 22, 36, 34);
            }
        }
    }

    private void drawBunkers(Graphics2D g2) {
        int animIdx = (int) ((System.currentTimeMillis() / 220L) % 4);
        drawSingleBunker(g2, snapshot.destroyerBunker, bunkerDestroyerFrames, animIdx, "BUNKER DESTROYER", 96);
        drawSingleBunker(g2, snapshot.ecoBunker, bunkerEcoFrames, animIdx, "BUNKER ECO WARRIOR", 116);
    }

    private void drawSingleBunker(Graphics2D g2, Bunker bunker, BufferedImage[] frames, int animIdx, String label, int drawSize) {
        if (bunker == null) {
            return;
        }
        int cx = (int) Math.round(bunker.getX());
        int cy = (int) Math.round(bunker.getY());
        if (frames != null && frames.length > 0) {
            BufferedImage img = frames[animIdx % frames.length];
            g2.drawImage(img, cx - drawSize / 2, cy - drawSize / 2, drawSize, drawSize, null);
        } else {
            g2.setColor(bunker.getType() == Bunker.Type.ECO_WARRIOR ? ThemePalette.CORE_FOREST : ThemePalette.BUNKER_DARK);
            g2.fillOval(cx - 40, cy - 40, 80, 80);
            g2.setColor(ThemePalette.INK_FOREST);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawOval(cx - 40, cy - 40, 80, 80);
        }

        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        FontMetrics fm = g2.getFontMetrics();
        int lw = fm.stringWidth(label) + 10;
        int lx = Math.max(6, Math.min(LOGICAL_WIDTH - lw - 6, cx - lw / 2));
        int ly = Math.min(LOGICAL_HEIGHT - 18, cy + drawSize / 2 - 4);
        g2.setColor(new Color(0x17, 0x26, 0x1C, 215));
        g2.fillRoundRect(lx, ly, lw, 15, 5, 5);
        g2.setColor(Color.WHITE);
        g2.drawString(label, lx + 5, ly + 11);
    }

    private void drawCloudSeeders(Graphics2D g2) {
        for (CloudSeeder cs : snapshot.cloudSeeders) {
            int cx = (int) Math.round(cs.getX());
            int cy = (int) Math.round(cs.getY());
            int frameIdx = cs.getAnimFrameIndex();
            if (cloudSeederFrames != null && cloudSeederFrames.length > 0) {
                g2.drawImage(cloudSeederFrames[frameIdx % cloudSeederFrames.length], cx - 30, cy - 30, 60, 60, null);
            } else {
                g2.setColor(ThemePalette.CORE_FOREST);
                g2.fillRect(cx - 16, cy - 16, 32, 32);
            }
            // Efek butiran garam putih NaCl terbang ke langit saat meriam sedang menembak.
            if (frameIdx >= 2) {
                g2.setColor(new Color(240, 248, 255, 220));
                int lift = (frameIdx - 1) * 12;
                g2.fillOval(cx + 12, cy - 26 - lift, 5, 5);
                g2.fillOval(cx + 20, cy - 32 - lift, 4, 4);
                g2.fillOval(cx + 6, cy - 34 - lift, 3, 3);
            }
        }
    }

    private void drawFires(Graphics2D g2) {
        long t = System.currentTimeMillis();
        for (FireSpot fire : snapshot.fires) {
            int cx = (int) Math.round(fire.getX());
            int cy = (int) Math.round(fire.getY());
            int size = (int) Math.round(36 + Math.sin(fire.getAnimPhase()) * 3.0);
            if (fireFrames != null && fireFrames.length > 0) {
                int idx = (int) (((t / 95L) + Math.abs(cx)) % fireFrames.length);
                g2.drawImage(fireFrames[idx], cx - size / 2, cy - size / 2 - 4, size, size, null);
            } else {
                g2.setColor(ThemePalette.CORE_PYRO);
                g2.fillOval(cx - 14, cy - 16, 28, 28);
            }
        }
    }

    private void drawDestroyers(Graphics2D g2) {
        long t = System.currentTimeMillis();
        for (Destroyer d : snapshot.destroyers) {
            int cx = (int) Math.round(d.getX());
            int cy = (int) Math.round(d.getY());
            int dirIdx = angleToDirIndex(d.getFacingAngle());
            boolean isDozer = "HeavyDozer".equals(d.getUnitType());

            g2.setColor(new Color(0x17, 0x26, 0x1C, 65));
            g2.fillOval(cx - 18, cy + 14, 36, 11);

            BufferedImage[] sheet = isDozer ? dozerFrames[dirIdx] : runnerFrames[dirIdx];
            int drawSize = isDozer ? 58 : 52;
            if (sheet != null && sheet.length > 0) {
                int idx = (int) (((t / (isDozer ? 130L : 85L)) + Math.abs(cx / 10)) % sheet.length);
                g2.drawImage(sheet[idx], cx - drawSize / 2, cy - drawSize / 2, drawSize, drawSize, null);
            } else {
                g2.setColor(ThemePalette.CORE_PYRO);
                g2.fillOval(cx - 16, cy - 16, 32, 32);
            }

            // HP bar ringkas di atas kepala Destroyer.
            if (d.getMaxHp() > 1) {
                int bw = 34;
                int bx = cx - bw / 2;
                int by = cy - drawSize / 2 - 4;
                g2.setColor(ThemePalette.INK_FOREST);
                g2.fillRect(bx, by, bw, 5);
                g2.setColor(ThemePalette.CORE_PYRO);
                int fill = (int) Math.round((bw - 2) * (d.getHp() / (double) d.getMaxHp()));
                g2.fillRect(bx + 1, by + 1, fill, 3);
            }
        }
    }

    private void drawEcoWarriors(Graphics2D g2) {
        long t = System.currentTimeMillis();
        for (EcoWarrior ew : snapshot.ecoWarriors) {
            int cx = (int) Math.round(ew.getX());
            int cy = (int) Math.round(ew.getY());
            int dirIdx = angleToDirIndex(ew.getFacingAngle());
            boolean isCommander = ew instanceof EcoCommander;
            boolean isDrone = "HydroDrone".equals(ew.getUnitType());

            // Cincin emas khusus Komandan agar pemain langsung mengenali karakternya saat gerak WASD.
            if (isCommander) {
                g2.setColor(new Color(0xF5, 0xB0, 0x41, 210));
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawOval(cx - 20, cy + 8, 40, 14);
            } else if (isDrone) {
                g2.setColor(new Color(0x17, 0x26, 0x1C, 50));
                g2.fillOval(cx - 12, cy + 10, 24, 8);
            } else {
                g2.setColor(new Color(0x17, 0x26, 0x1C, 60));
                g2.fillOval(cx - 16, cy + 12, 32, 10);
            }

            if (isCommander && commanderFrames[dirIdx] != null) {
                BufferedImage[] sheet = commanderFrames[dirIdx];
                int idx = ew.isMoving() ? ((int) ew.getWalkPhase()) % sheet.length : 0;
                g2.drawImage(sheet[idx], cx - 26, cy - 28, 52, 52, null);
            } else if (isDrone && droneFrames != null) {
                int idx = (int) ((t / 80L) % droneFrames.length);
                int bob = (int) Math.round(Math.sin(ew.getRotorPhase() * 0.4) * 2.5);
                g2.drawImage(droneFrames[idx], cx - 18, cy - 20 + bob, 36, 36, null);
            } else if (rangerFrames[dirIdx] != null) {
                BufferedImage[] sheet = rangerFrames[dirIdx];
                int idx = ew.isMoving() ? ((int) ew.getWalkPhase()) % sheet.length : 0;
                g2.drawImage(sheet[idx], cx - 26, cy - 28, 52, 52, null);
            } else {
                g2.setColor(ThemePalette.CORE_HYDRO);
                g2.fillOval(cx - 16, cy - 16, 32, 32);
            }

            // Bar biru tangki air di bawah unit + label ISI AIR saat mengisi ulang di sungai.
            int bw = 34;
            int bx = cx - bw / 2;
            int by = cy + 22;
            g2.setColor(ThemePalette.INK_FOREST);
            g2.fillRect(bx, by, bw, 6);
            double ratio = ew.isRefilling()
                ? ew.getRefillProgress()
                : (ew.getWaterAmmo() / (double) Math.max(1, ew.getMaxWaterAmmo()));
            g2.setColor(ew.needsWater() && !ew.isRefilling() ? ThemePalette.CORE_PYRO : new Color(0x38, 0xB6, 0xFF));
            g2.fillRect(bx + 1, by + 1, (int) Math.round((bw - 2) * Math.max(0.0, Math.min(1.0, ratio))), 4);

            if (ew.isRefilling()) {
                g2.setColor(new Color(0x17, 0x26, 0x1C, 220));
                g2.fillRoundRect(cx - 20, cy - 39, 40, 13, 4, 4);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                g2.setColor(Color.WHITE);
                g2.drawString("ISI AIR", cx - 16, cy - 29);
            }
        }
    }

    private void drawProjectiles(Graphics2D g2) {
        long t = System.currentTimeMillis();
        for (WaterProjectile p : snapshot.projectiles) {
            int cx = (int) Math.round(p.getX());
            int cy = (int) Math.round(p.getY());
            if (waterShotFrames != null && waterShotFrames.length > 0) {
                int idx = (int) ((t / 55L) % waterShotFrames.length);
                g2.drawImage(waterShotFrames[idx], cx - 14, cy - 14, 28, 28, null);
            } else {
                g2.setColor(ThemePalette.CORE_HYDRO);
                g2.fillOval(cx - 7, cy - 7, 14, 14);
            }
        }
    }

    private void drawEffects(Graphics2D g2) {
        for (SplashEffect e : snapshot.effects) {
            int cx = (int) Math.round(e.getX());
            int cy = (int) Math.round(e.getY());
            double prog = e.getProgress();
            int alpha = Math.max(0, (int) Math.round(230 * (1.0 - prog)));
            if (!e.isTargetRing() && waterSplashFrames != null && waterSplashFrames.length > 0) {
                int idx = Math.min(waterSplashFrames.length - 1, (int) (prog * waterSplashFrames.length));
                int sz = (int) Math.round(e.getMaxRadius() * 1.8);
                g2.drawImage(waterSplashFrames[idx], cx - sz / 2, cy - sz / 2, sz, sz, null);
            } else {
                int r = Math.max(6, (int) Math.round(e.getMaxRadius() * prog));
                g2.setColor(e.isTargetRing() ? new Color(0xF5, 0xB0, 0x41, alpha) : new Color(0x15, 0x65, 0xA8, alpha));
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawOval(cx - r, cy - r, r * 2, r * 2);
            }
        }
    }

    private void drawRainOverlay(Graphics2D g2) {
        if (!snapshot.rainActive) {
            return;
        }
        g2.setColor(new Color(0x15, 0x65, 0xA8, 42));
        g2.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);
        g2.setColor(new Color(220, 242, 255, 190));
        g2.setStroke(new BasicStroke(1.8f));
        long t = System.currentTimeMillis();
        for (int i = 0; i < 65; i++) {
            int rx = (int) ((i * 37 + (t / 7) * 3) % LOGICAL_WIDTH);
            int ry = (int) ((i * 53 + (t / 4) * 5) % LOGICAL_HEIGHT);
            g2.drawLine(rx, ry, rx - 5, ry + 15);
        }
    }

    private void drawFloatingTexts(Graphics2D g2) {
        g2.setFont(ThemePalette.FONT_HUD_NUM);
        FontMetrics fm = g2.getFontMetrics();
        for (FloatingText ft : snapshot.floatingTexts) {
            int alpha = Math.max(0, (int) Math.round(255 * (1.0 - ft.getProgress())));
            int tx = (int) Math.round(ft.getX()) - fm.stringWidth(ft.getText()) / 2;
            int ty = (int) Math.round(ft.getY());
            g2.setColor(new Color(0x17, 0x26, 0x1C, alpha));
            g2.drawString(ft.getText(), tx + 1, ty + 1);
            g2.setColor(ft.isHighlight() ? new Color(0xF5, 0xB0, 0x41, alpha) : new Color(255, 255, 255, alpha));
            g2.drawString(ft.getText(), tx, ty);
        }
    }

    // Sumbu koordinat (0,0) dengan panah X dan Y sesuai spesifikasi wajib PDF.
    private void drawCoordinateAxes(Graphics2D g2) {
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(2.0f));
        g2.drawLine(14, 14, 108, 14);
        g2.drawLine(108, 14, 101, 10);
        g2.drawLine(108, 14, 101, 18);

        g2.drawLine(14, 14, 14, 96);
        g2.drawLine(14, 96, 10, 89);
        g2.drawLine(14, 96, 18, 89);

        g2.setFont(new Font("Consolas", Font.BOLD, 11));
        g2.drawString("0,0", 18, 25);
        g2.drawString("x", 112, 18);
        g2.drawString("y", 11, 108);
    }

    // Panel HUD pojok kiri atas (Wajib PDF: achievement, destroyer, fire + Forest Health).
    private void drawTopLeftHud(Graphics2D g2) {
        int x = 28;
        int y = 30;
        int w = 212;
        int h = 116;

        g2.setColor(new Color(0x17, 0x26, 0x1C, 228));
        g2.fillRoundRect(x, y, w, h, 10, 10);
        g2.setColor(ThemePalette.ACCENT_AMBER);
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawRoundRect(x, y, w, h, 10, 10);

        g2.setFont(FONT_HUD_TITLE);
        g2.setColor(ThemePalette.ACCENT_AMBER);
        g2.drawString(snapshot.username + " (" + snapshot.rankName + ")", x + 10, y + 18);

        g2.setFont(ThemePalette.FONT_HUD_NUM);
        g2.setColor(Color.WHITE);
        g2.drawString("achievement : " + snapshot.displayAchievement, x + 10, y + 38);
        g2.drawString("destroyer   : " + snapshot.displayDestroyer, x + 10, y + 55);
        g2.drawString("fire        : " + snapshot.displayFire, x + 10, y + 72);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(new Color(0xE4, 0xEC, 0xE0));
        g2.drawString("Forest Health: " + (int) Math.round(snapshot.forestHealth) + "%", x + 10, y + 90);

        int bx = x + 10;
        int by = y + 96;
        int bw = w - 20;
        g2.setColor(new Color(45, 62, 50));
        g2.fillRoundRect(bx, by, bw, 10, 5, 5);
        g2.setColor(snapshot.forestHealth > 35.0 ? ThemePalette.CORE_FOREST : ThemePalette.CORE_PYRO);
        g2.fillRoundRect(bx, by, (int) Math.round(bw * (snapshot.forestHealth / 100.0)), 10, 5, 5);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawRoundRect(bx, by, bw, 10, 5, 5);
    }

    // Bar ringkas tengah atas (adaptasi Referensi 2): Coin Pemerintah + Progress Wave.
    private void drawTopCenterWaveAndCoinBar(Graphics2D g2) {
        int barW = 248;
        int barH = 48;
        int x = (LOGICAL_WIDTH - barW) / 2;
        int y = 12;

        g2.setColor(new Color(0xFA, 0xF5, 0xE8, 242));
        g2.fillRoundRect(x, y, barW, barH, 10, 10);
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(2.0f));
        g2.drawRoundRect(x, y, barW, barH, 10, 10);

        // Kiri: Ikon Koin Emas + angka Coin.
        int coinX = x + 14;
        int coinY = y + 10;
        g2.setColor(ThemePalette.ACCENT_AMBER);
        g2.fillOval(coinX, coinY, 18, 18);
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(coinX, coinY, 18, 18);
        g2.setFont(new Font("Consolas", Font.BOLD, 11));
        g2.drawString("C", coinX + 6, coinY + 13);

        g2.setFont(new Font("Consolas", Font.BOLD, 14));
        g2.setColor(ThemePalette.INK_FOREST);
        g2.drawString(String.valueOf(snapshot.coins), coinX + 24, coinY + 14);

        // Kanan: Badge Wave + sisa target.
        String waveText = "WAVE " + snapshot.currentWave;
        g2.setColor(ThemePalette.CORE_FOREST);
        g2.fillRoundRect(x + barW - 86, y + 7, 74, 22, 6, 6);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.drawString(waveText, x + barW - 72, y + 22);

        // Progress bar Wave di bawahnya.
        int px = x + 12;
        int py = y + 34;
        int pw = barW - 24;
        int defeated = Math.max(0, snapshot.waveTargetTotal - snapshot.waveRemainingTargets);
        double pct = snapshot.waveTargetTotal > 0 ? (defeated / (double) snapshot.waveTargetTotal) : 0.0;
        g2.setColor(ThemePalette.SURFACE_SAGE);
        g2.fillRoundRect(px, py, pw, 8, 4, 4);
        g2.setColor(ThemePalette.CORE_HYDRO);
        g2.fillRoundRect(px, py, (int) Math.round(pw * Math.min(1.0, pct)), 8, 4, 4);
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawRoundRect(px, py, pw, 8, 4, 4);
    }

    // 4-Slot Tactile Action Dock di bawah tengah (adaptasi Referensi 2, bebas AI slop).
    private void drawBottomActionDock(Graphics2D g2) {
        drawSummonDockCard(
            g2, DOCK_DRONE, "[1] DRONE",
            droneFrames != null ? droneFrames[0] : null,
            snapshot.hydroDroneCost + " C",
            snapshot.coins >= snapshot.hydroDroneCost && snapshot.ecoUnitCount < snapshot.maxEcoUnits,
            "Unit " + snapshot.ecoUnitCount + "/" + snapshot.maxEcoUnits
        );
        drawSummonDockCard(
            g2, DOCK_RANGER, "[2] RANGER",
            rangerFrames[0] != null ? rangerFrames[0][0] : null,
            snapshot.aquaRangerCost + " C",
            snapshot.coins >= snapshot.aquaRangerCost && snapshot.ecoUnitCount < snapshot.maxEcoUnits,
            "Anti-Dozer"
        );
        drawSummonDockCard(
            g2, DOCK_SEEDER, "[3] GARAM",
            cloudSeederFrames != null ? cloudSeederFrames[0] : null,
            snapshot.cloudSeederCount >= snapshot.maxCloudSeeders ? "MAKS" : snapshot.cloudSeederCost + " C",
            snapshot.coins >= snapshot.cloudSeederCost && snapshot.cloudSeederCount < snapshot.maxCloudSeeders,
            "Alat " + snapshot.cloudSeederCount + "/" + snapshot.maxCloudSeeders
        );
        drawRainDockCard(g2, DOCK_RAIN);
    }

    private void drawSummonDockCard(
        Graphics2D g2,
        Rectangle rect,
        String title,
        BufferedImage icon,
        String priceLabel,
        boolean affordable,
        String subText
    ) {
        boolean hovered = !snapshot.waveShopOpen && rect.contains(hoverLogicalX, hoverLogicalY);
        g2.setColor(new Color(0xFA, 0xF5, 0xE8, 240));
        g2.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
        g2.setColor(hovered && affordable ? ThemePalette.ACCENT_AMBER : ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(hovered && affordable ? 2.6f : 2.0f));
        g2.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);

        g2.setFont(FONT_DOCK_TITLE);
        g2.setColor(ThemePalette.INK_FOREST);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, rect.x + (rect.width - fm.stringWidth(title)) / 2, rect.y + 14);

        if (icon != null) {
            g2.drawImage(icon, rect.x + (rect.width - 34) / 2, rect.y + 15, 34, 34, null);
        }

        // Sub-info ringkas.
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        g2.setColor(ThemePalette.INK_MUTED);
        FontMetrics sfm = g2.getFontMetrics();
        g2.drawString(subText, rect.x + (rect.width - sfm.stringWidth(subText)) / 2, rect.y + 54);

        // Strip harga di bagian bawah kartu.
        Rectangle btn = new Rectangle(rect.x + 6, rect.y + 57, rect.width - 12, 16);
        g2.setColor(affordable ? ThemePalette.CORE_HYDRO : ThemePalette.BORDER_SAGE);
        g2.fillRoundRect(btn.x, btn.y, btn.width, btn.height, 5, 5);
        g2.setFont(FONT_DOCK_PRICE);
        g2.setColor(Color.WHITE);
        FontMetrics pfm = g2.getFontMetrics();
        g2.drawString(priceLabel, btn.x + (btn.width - pfm.stringWidth(priceLabel)) / 2, btn.y + 12);
    }

    private void drawRainDockCard(Graphics2D g2, Rectangle rect) {
        boolean ready = snapshot.rainEnergy >= 100.0 && !snapshot.rainActive;
        boolean hovered = !snapshot.waveShopOpen && rect.contains(hoverLogicalX, hoverLogicalY);

        g2.setColor(ready ? new Color(0x21, 0x5E, 0x3C, 245) : new Color(0xFA, 0xF5, 0xE8, 240));
        g2.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
        g2.setColor(ready || (hovered && ready) ? ThemePalette.ACCENT_AMBER : ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(ready ? 2.8f : 2.0f));
        g2.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);

        g2.setFont(FONT_DOCK_TITLE);
        g2.setColor(ready ? Color.WHITE : ThemePalette.INK_FOREST);
        String title = "[E] HUJAN TMC";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, rect.x + (rect.width - fm.stringWidth(title)) / 2, rect.y + 15);

        // Bar pengisian awan garam (0% - 100%).
        int bx = rect.x + 10;
        int by = rect.y + 26;
        int bw = rect.width - 20;
        g2.setColor(new Color(0x17, 0x26, 0x1C, 180));
        g2.fillRoundRect(bx, by, bw, 14, 6, 6);
        g2.setColor(ready ? ThemePalette.ACCENT_AMBER : ThemePalette.CORE_HYDRO);
        g2.fillRoundRect(bx + 1, by + 1, (int) Math.round((bw - 2) * (snapshot.rainEnergy / 100.0)), 12, 5, 5);

        String pctText = snapshot.rainActive ? "AKTIF" : ((int) Math.round(snapshot.rainEnergy) + "%");
        g2.setFont(FONT_DOCK_PRICE);
        g2.setColor(Color.WHITE);
        FontMetrics pfm = g2.getFontMetrics();
        g2.drawString(pctText, bx + (bw - pfm.stringWidth(pctText)) / 2, by + 11);

        String cta = ready ? "TEKAN [E]" : "ISI VIA GARAM";
        Rectangle btn = new Rectangle(rect.x + 6, rect.y + 52, rect.width - 12, 19);
        g2.setColor(ready ? ThemePalette.ACCENT_AMBER : ThemePalette.BORDER_SAGE);
        g2.fillRoundRect(btn.x, btn.y, btn.width, btn.height, 5, 5);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g2.setColor(ready ? ThemePalette.INK_FOREST : Color.WHITE);
        FontMetrics cfm = g2.getFontMetrics();
        g2.drawString(cta, btn.x + (btn.width - cfm.stringWidth(cta)) / 2, btn.y + 13);
    }

    private void drawBanner(Graphics2D g2) {
        if (snapshot.bannerText == null || snapshot.bannerText.isEmpty() || snapshot.waveShopOpen) {
            return;
        }
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(snapshot.bannerText) + 28;
        int x = (LOGICAL_WIDTH - w) / 2;
        int y = 68;
        g2.setColor(new Color(0x17, 0x26, 0x1C, 225));
        g2.fillRoundRect(x, y, w, 26, 8, 8);
        g2.setColor(ThemePalette.ACCENT_AMBER);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x, y, w, 26, 8, 8);
        g2.setColor(Color.WHITE);
        g2.drawString(snapshot.bannerText, x + 14, y + 17);
    }

    // Overlay Toko Upgrade Pemerintah Antar-Wave (adaptasi Referensi 3: kartu vertikal biru + bingkai Amber).
    private void drawWaveShopOverlay(Graphics2D g2) {
        g2.setColor(new Color(14, 24, 19, 185));
        g2.fillRect(0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT);

        g2.setFont(FONT_SHOP_HEAD);
        g2.setColor(Color.WHITE);
        String heading = "UPGRADE PERALATAN PEMERINTAH";
        FontMetrics hfm = g2.getFontMetrics();
        g2.drawString(heading, (LOGICAL_WIDTH - hfm.stringWidth(heading)) / 2, 136);

        g2.setFont(new Font("Consolas", Font.BOLD, 15));
        g2.setColor(ThemePalette.ACCENT_AMBER);
        String sub = "WAVE " + snapshot.currentWave + " SELESAI   |   COIN TERSEDIA: " + snapshot.coins;
        FontMetrics sfm = g2.getFontMetrics();
        g2.drawString(sub, (LOGICAL_WIDTH - sfm.stringWidth(sub)) / 2, 164);

        drawUpgradeCard(
            g2, SHOP_CARD_1, "[1] TEKANAN AIR", "Lv." + snapshot.damageUpgradeLevel,
            "+1 Damage & +12 Splash", snapshot.damageUpgradeCost,
            snapshot.coins >= snapshot.damageUpgradeCost, 1
        );
        drawUpgradeCard(
            g2, SHOP_CARD_2, "[2] TANGKI AIR", "Lv." + snapshot.tankUpgradeLevel,
            "+2 Tembakan per Tangki", snapshot.tankUpgradeCost,
            snapshot.coins >= snapshot.tankUpgradeCost, 2
        );
        drawUpgradeCard(
            g2, SHOP_CARD_3, "[3] POMPA SUNGAI", "Lv." + snapshot.refillUpgradeLevel,
            "Isi Ulang Sungai Lebih Cepat", snapshot.refillUpgradeCost,
            snapshot.coins >= snapshot.refillUpgradeCost, 3
        );
        drawUpgradeCard(
            g2, SHOP_CARD_4, "[4] REHAB HUTAN", (int) Math.round(snapshot.forestHealth) + "% HP",
            "Pulihkan +20% Kesehatan Hutan", snapshot.healForestCost,
            snapshot.coins >= snapshot.healForestCost && snapshot.forestHealth < 100.0, 4
        );

        // Tombol Amber Lanjut Wave di bawah tengah.
        boolean nextHover = SHOP_NEXT_BTN.contains(hoverLogicalX, hoverLogicalY);
        g2.setColor(nextHover ? new Color(0xFF, 0xC4, 0x5C) : ThemePalette.ACCENT_AMBER);
        g2.fillRoundRect(SHOP_NEXT_BTN.x, SHOP_NEXT_BTN.y, SHOP_NEXT_BTN.width, SHOP_NEXT_BTN.height, 10, 10);
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(2.4f));
        g2.drawRoundRect(SHOP_NEXT_BTN.x, SHOP_NEXT_BTN.y, SHOP_NEXT_BTN.width, SHOP_NEXT_BTN.height, 10, 10);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
        String nextLabel = "MULAI WAVE " + (snapshot.currentWave + 1) + " [ENTER]";
        FontMetrics nfm = g2.getFontMetrics();
        g2.drawString(nextLabel, SHOP_NEXT_BTN.x + (SHOP_NEXT_BTN.width - nfm.stringWidth(nextLabel)) / 2, SHOP_NEXT_BTN.y + 29);
    }

    private void drawUpgradeCard(
        Graphics2D g2,
        Rectangle r,
        String title,
        String levelText,
        String desc,
        int cost,
        boolean canBuy,
        int iconType
    ) {
        boolean hovered = r.contains(hoverLogicalX, hoverLogicalY);
        g2.setColor(canBuy ? ThemePalette.CORE_HYDRO : new Color(0x3B, 0x4D, 0x59));
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);

        g2.setColor(hovered && canBuy ? ThemePalette.ACCENT_AMBER : new Color(0xFA, 0xF5, 0xE8));
        g2.setStroke(new BasicStroke(hovered && canBuy ? 3.2f : 2.0f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);

        // Header kartu.
        g2.setFont(FONT_SHOP_CARD);
        g2.setColor(Color.WHITE);
        FontMetrics tfm = g2.getFontMetrics();
        g2.drawString(title, r.x + (r.width - tfm.stringWidth(title)) / 2, r.y + 28);

        g2.setFont(new Font("Consolas", Font.BOLD, 12));
        g2.setColor(ThemePalette.ACCENT_AMBER);
        FontMetrics lfm = g2.getFontMetrics();
        g2.drawString(levelText, r.x + (r.width - lfm.stringWidth(levelText)) / 2, r.y + 46);

        // Ikon vektor taktis (atau slot PNG opsional untuk senjata upgrade di tahap akhir).
        drawUpgradeIcon(g2, r.x + r.width / 2, r.y + 98, iconType);

        // Deskripsi singkat.
        g2.setFont(FONT_SHOP_DESC);
        g2.setColor(new Color(0xEC, 0xF4, 0xFA));
        FontMetrics dfm = g2.getFontMetrics();
        g2.drawString(desc, r.x + (r.width - dfm.stringWidth(desc)) / 2, r.y + 158);

        // Tombol harga Coin di bagian bawah kartu.
        Rectangle priceRect = new Rectangle(r.x + 18, r.y + 176, r.width - 36, 30);
        g2.setColor(canBuy ? ThemePalette.ACCENT_AMBER : ThemePalette.BORDER_SAGE);
        g2.fillRoundRect(priceRect.x, priceRect.y, priceRect.width, priceRect.height, 7, 7);
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(priceRect.x, priceRect.y, priceRect.width, priceRect.height, 7, 7);

        g2.setFont(new Font("Consolas", Font.BOLD, 13));
        g2.setColor(canBuy ? ThemePalette.INK_FOREST : ThemePalette.WARM_CREAM);
        String costStr = "BELI " + cost + " C";
        FontMetrics cfm = g2.getFontMetrics();
        g2.drawString(costStr, priceRect.x + (priceRect.width - cfm.stringWidth(costStr)) / 2, priceRect.y + 20);
    }

    private void drawUpgradeIcon(Graphics2D g2, int cx, int cy, int type) {
        String key = type == 1 ? "icon_upgrade_damage.png"
            : type == 2 ? "icon_upgrade_tank.png"
            : type == 3 ? "icon_upgrade_refill.png"
            : "icon_upgrade_heal.png";
        BufferedImage custom = optionalIcons.get(key);
        if (custom != null) {
            g2.drawImage(custom, cx - 24, cy - 24, 48, 48, null);
            return;
        }
        g2.setColor(new Color(0xFA, 0xF5, 0xE8));
        g2.fillOval(cx - 24, cy - 24, 48, 48);
        g2.setColor(ThemePalette.INK_FOREST);
        g2.setStroke(new BasicStroke(2.0f));
        g2.drawOval(cx - 24, cy - 24, 48, 48);

        if (type == 1) {
            // Tetes air bertekanan.
            Polygon drop = new Polygon(new int[] {cx, cx + 12, cx, cx - 12}, new int[] {cy - 15, cy + 4, cy + 14, cy + 4}, 4);
            g2.setColor(ThemePalette.CORE_HYDRO);
            g2.fillPolygon(drop);
            g2.setColor(ThemePalette.INK_FOREST);
            g2.drawPolygon(drop);
        } else if (type == 2) {
            // Tabung tangki air.
            g2.setColor(ThemePalette.CORE_HYDRO);
            g2.fillRoundRect(cx - 10, cy - 13, 20, 26, 6, 6);
            g2.setColor(ThemePalette.INK_FOREST);
            g2.drawRoundRect(cx - 10, cy - 13, 20, 26, 6, 6);
            g2.fillRect(cx - 5, cy - 17, 10, 4);
        } else if (type == 3) {
            // Gelombang aliran pompa sungai.
            g2.setColor(ThemePalette.CORE_HYDRO);
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawArc(cx - 14, cy - 8, 14, 14, 0, 180);
            g2.drawArc(cx, cy - 8, 14, 14, 180, 180);
        } else {
            // Daun pemulihan hutan.
            g2.setColor(ThemePalette.CORE_FOREST);
            g2.fillOval(cx - 12, cy - 10, 24, 20);
            g2.setColor(ThemePalette.INK_FOREST);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawOval(cx - 12, cy - 10, 24, 20);
            g2.drawLine(cx - 8, cy + 6, cx + 8, cy - 6);
        }
    }

    private int angleToDirIndex(double rad) {
        if (rad >= -Math.PI / 4.0 && rad < Math.PI / 4.0) {
            return 0; // east
        }
        if (rad >= Math.PI / 4.0 && rad < 3.0 * Math.PI / 4.0) {
            return 1; // south
        }
        if (rad >= -3.0 * Math.PI / 4.0 && rad < -Math.PI / 4.0) {
            return 3; // north
        }
        return 2; // west
    }
}
