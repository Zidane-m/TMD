package view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import model.Achievement;
import presenter.KontrakPresenter;
import presenter.KontrakView;
import presenter.ProsesAchievement;
import presenter.ProsesGame;

// Mengimplementasikan MenuView untuk merender menu utama bergaya sidebar, latar hutan senja, dan tabel tachievement.
public class TampilMenu extends JFrame implements KontrakView.MenuView {
    private static final String CARD_MENU = "MENU";
    private static final String CARD_ARENA = "ARENA";

    private static final String TABLE_LOADING = "LOADING";
    private static final String TABLE_EMPTY = "EMPTY";
    private static final String TABLE_ERROR = "ERROR";
    private static final String TABLE_DATA = "DATA";

    private final SoundManager soundManager;
    private final KontrakPresenter.MenuPresenter menuPresenter;
    private final CardLayout rootCards = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootCards);

    private JTextField usernameField;
    private JButton playButton;
    private JButton quitButton;
    private JLabel feedbackLabel;

    private final CardLayout tableCards = new CardLayout();
    private final JPanel tableStatePanel = new JPanel(tableCards);
    private DefaultTableModel tableModel;
    private JTable achievementTable;
    private JLabel loadingLabel;
    private JLabel errorDetailLabel;
    private JButton retryDbButton;

    private JButton muteMenuButton;
    private JSlider volumeMenuSlider;
    private JLabel volumeValueLabel;
    private JButton creditsButton;

    private ScenicMenuBackdrop menuBackdrop;
    private ArenaPanel arenaPanel;

    // Menyiapkan komponen jendela utama, presenter menu, dan dua panel utama (Menu serta Arena).
    public TampilMenu() {
        this.soundManager = new SoundManager();
        this.menuPresenter = new ProsesAchievement(this);

        setTitle("Eco Warrior: Forest Guardian");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setResizable(true);
        setMinimumSize(new Dimension(960, 640));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                onWindowClose();
            }
        });

        this.menuBackdrop = buildMenuCard();
        this.arenaPanel = new ArenaPanel(soundManager, this::handleArenaExited);

        rootPanel.add(menuBackdrop, CARD_MENU);
        rootPanel.add(arenaPanel, CARD_ARENA);
        setContentPane(rootPanel);

        pack();
        setLocationRelativeTo(null);
    }

    // Menampilkan jendela menu dalam mode layar penuh (maximized), memutar musik, dan memuat tabel.
    public void tampil() {
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setVisible(true);
        menuBackdrop.startAmbientAnimation();
        soundManager.playMenuBgm();
        menuPresenter.loadAchievements();
    }

    // Menyusun tampilan Menu Utama: latar hutan senja penuh, sidebar navigasi di kiri, dan leaderboard di kanan.
    private ScenicMenuBackdrop buildMenuCard() {
        ScenicMenuBackdrop backdrop = new ScenicMenuBackdrop();
        backdrop.setLayout(new BorderLayout());
        backdrop.setPreferredSize(new Dimension(960, 640));

        backdrop.add(buildLeftSidebar(), BorderLayout.WEST);
        backdrop.add(buildRightLeaderboardArea(), BorderLayout.CENTER);
        return backdrop;
    }

    // Membuat sidebar gelap transparan di sisi kiri berisi judul emblem, input username, tombol utama, dan audio.
    private JPanel buildLeftSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(ThemePalette.MENU_RAIL_BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(0xF6, 0xC6, 0x5B, 95));
                g2.fillRect(getWidth() - 2, 0, 2, getHeight());
                g2.dispose();
            }
        };
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(350, 640));
        sidebar.setBorder(BorderFactory.createEmptyBorder(34, 28, 24, 30));

        // Bagian atas: emblem judul Eco Warrior dengan aksen garis ornamen.
        JPanel topBlock = new JPanel();
        topBlock.setLayout(new BoxLayout(topBlock, BoxLayout.Y_AXIS));
        topBlock.setOpaque(false);

        JLabel titleLine1 = new JLabel("ECO WARRIOR", SwingConstants.CENTER);
        titleLine1.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLine1.setFont(ThemePalette.FONT_HERO);
        titleLine1.setForeground(ThemePalette.MENU_GOLD);

        JLabel titleLine2 = new JLabel("FOREST GUARDIAN", SwingConstants.CENTER);
        titleLine2.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLine2.setFont(ThemePalette.FONT_HERO_SUB);
        titleLine2.setForeground(ThemePalette.MENU_TEXT_MUTED);

        JPanel ornament = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int cy = getHeight() / 2;
                g2.setColor(new Color(0xF6, 0xC6, 0x5B, 170));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawLine(18, cy, w / 2 - 14, cy);
                g2.drawLine(w / 2 + 14, cy, w - 18, cy);
                Polygon diamond = new Polygon(
                    new int[] {w / 2, w / 2 + 7, w / 2, w / 2 - 7},
                    new int[] {cy - 6, cy, cy + 6, cy},
                    4
                );
                g2.fillPolygon(diamond);
                g2.dispose();
            }
        };
        ornament.setOpaque(false);
        ornament.setPreferredSize(new Dimension(280, 18));
        ornament.setMaximumSize(new Dimension(292, 18));

        topBlock.add(titleLine1);
        topBlock.add(Box.createVerticalStrut(4));
        topBlock.add(titleLine2);
        topBlock.add(Box.createVerticalStrut(12));
        topBlock.add(ornament);

        // Bagian tengah: input username dan deretan tombol aksi bertumpuk ala referensi.
        JPanel middleBlock = new JPanel();
        middleBlock.setLayout(new BoxLayout(middleBlock, BoxLayout.Y_AXIS));
        middleBlock.setOpaque(false);
        middleBlock.setBorder(BorderFactory.createEmptyBorder(28, 0, 16, 0));

        JLabel userLabel = new JLabel("USERNAME PEMAIN");
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        userLabel.setFont(ThemePalette.FONT_HERO_SUB);
        userLabel.setForeground(ThemePalette.MENU_TEXT_MUTED);

        usernameField = new JTextField();
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        usernameField.setPreferredSize(new Dimension(280, 40));
        usernameField.setFont(ThemePalette.FONT_BODY);
        usernameField.setForeground(ThemePalette.INK_FOREST);
        usernameField.setBackground(ThemePalette.BG_MEADOW);
        usernameField.setCaretColor(ThemePalette.INK_FOREST);
        applyFocusRing(usernameField, BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.BORDER_SAGE, 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        usernameField.addActionListener(e -> menuPresenter.onPlayClicked(usernameField.getText()));

        feedbackLabel = new JLabel("<html>Ketik username baru atau pilih dari leaderboard.</html>");
        feedbackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        feedbackLabel.setFont(ThemePalette.FONT_SUBTITLE);
        feedbackLabel.setForeground(ThemePalette.MENU_TEXT_MUTED);
        feedbackLabel.setMaximumSize(new Dimension(292, 42));

        playButton = createRailButton("PLAY", ThemePalette.MENU_BTN_PRIMARY, ThemePalette.MENU_BTN_PRIMARY_HOVER, Color.WHITE, true);
        playButton.addActionListener(e -> menuPresenter.onPlayClicked(usernameField.getText()));

        creditsButton = createRailButton("INFO & KREDIT", ThemePalette.MENU_BTN_DARK, ThemePalette.MENU_BTN_DARK_HOVER, ThemePalette.MENU_TEXT_LIGHT, false);
        creditsButton.addActionListener(e -> showCreditsDialog());

        quitButton = createRailButton("QUIT", ThemePalette.MENU_BTN_DANGER, ThemePalette.MENU_BTN_DANGER_HOVER, ThemePalette.MENU_TEXT_LIGHT, false);
        quitButton.addActionListener(e -> menuPresenter.onQuitClicked());

        middleBlock.add(userLabel);
        middleBlock.add(Box.createVerticalStrut(6));
        middleBlock.add(usernameField);
        middleBlock.add(Box.createVerticalStrut(6));
        middleBlock.add(feedbackLabel);
        middleBlock.add(Box.createVerticalStrut(18));
        middleBlock.add(playButton);
        middleBlock.add(Box.createVerticalStrut(12));
        middleBlock.add(creditsButton);
        middleBlock.add(Box.createVerticalStrut(12));
        middleBlock.add(quitButton);
        middleBlock.add(Box.createVerticalGlue());

        sidebar.add(topBlock, BorderLayout.NORTH);
        sidebar.add(middleBlock, BorderLayout.CENTER);
        sidebar.add(buildSidebarAudioBar(), BorderLayout.SOUTH);
        return sidebar;
    }

    // Membuat area sisi kanan yang menampilkan latar pemandangan hutan sekaligus kartu Leaderboard mengambang.
    private JPanel buildRightLeaderboardArea() {
        JPanel area = new JPanel(new BorderLayout());
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder(38, 42, 44, 42));

        // Kartu kaca gelap transparan untuk menampung tabel skor tachievement agar tetap kontras di atas pemandangan.
        JPanel glassCard = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ThemePalette.MENU_CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(new Color(0xF6, 0xC6, 0x5B, 110));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g2.dispose();
            }
        };
        glassCard.setOpaque(false);
        glassCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JLabel tableTitle = new JLabel("LEADERBOARD PENJAGA HUTAN (tachievement)");
        tableTitle.setFont(ThemePalette.FONT_HEADER);
        tableTitle.setForeground(ThemePalette.MENU_GOLD);

        JLabel tableHint = new JLabel("Klik baris untuk memilih pemain");
        tableHint.setFont(ThemePalette.FONT_SUBTITLE);
        tableHint.setForeground(ThemePalette.MENU_TEXT_MUTED);

        headerRow.add(tableTitle, BorderLayout.WEST);
        headerRow.add(tableHint, BorderLayout.EAST);

        glassCard.add(headerRow, BorderLayout.NORTH);
        glassCard.add(buildTableStateSection(), BorderLayout.CENTER);

        // Posisikan kartu leaderboard dengan tinggi proporsional agar langit senja, bukit, dan rumput tetap luas terlihat.
        glassCard.setPreferredSize(new Dimension(620, 350));
        glassCard.setMaximumSize(new Dimension(760, 420));

        JPanel spacerHolder = new JPanel(new GridBagLayout());
        spacerHolder.setOpaque(false);
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gbc.anchor = java.awt.GridBagConstraints.CENTER;
        spacerHolder.add(glassCard, gbc);

        area.add(spacerHolder, BorderLayout.CENTER);
        return area;
    }

    // Membuat bagian tabel skor lengkap dengan 4 state tampilan: Data, Loading, Empty, dan DB Error.
    private JPanel buildTableStateSection() {
        tableStatePanel.setOpaque(false);

        // State 1: Data Table dengan vertical scroll sesuai wireframe soal.
        String[] columns = {"Username", "Achievement", "Destroyer", "Fire"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        achievementTable = new JTable(tableModel);
        achievementTable.setFont(ThemePalette.FONT_BODY);
        achievementTable.setRowHeight(32);
        achievementTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        achievementTable.setBackground(ThemePalette.MENU_ROW_DARK);
        achievementTable.setForeground(ThemePalette.MENU_TEXT_LIGHT);
        achievementTable.setSelectionBackground(ThemePalette.ACCENT_AMBER);
        achievementTable.setSelectionForeground(ThemePalette.INK_FOREST);
        achievementTable.setGridColor(new Color(0x30, 0x45, 0x38));
        achievementTable.setShowVerticalLines(false);
        achievementTable.setFillsViewportHeight(true);

        // Warna sel bergantian gelap-hutan agar mudah dibaca dan serasi dengan sidebar menu.
        DefaultTableCellRenderer rowRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                if (isSelected) {
                    c.setBackground(ThemePalette.ACCENT_AMBER);
                    c.setForeground(ThemePalette.INK_FOREST);
                } else {
                    c.setBackground(row % 2 == 0 ? ThemePalette.MENU_ROW_DARK : ThemePalette.MENU_ROW_ALT);
                    c.setForeground(ThemePalette.MENU_TEXT_LIGHT);
                }
                return c;
            }
        };
        for (int i = 0; i < columns.length; i++) {
            achievementTable.getColumnModel().getColumn(i).setCellRenderer(rowRenderer);
        }

        JTableHeader header = achievementTable.getTableHeader();
        header.setFont(ThemePalette.FONT_HEADER);
        header.setBackground(ThemePalette.MENU_HEADER_BG);
        header.setForeground(ThemePalette.MENU_GOLD);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setReorderingAllowed(false);

        // Memudahkan pemain memilih username yang sudah ada dengan mengklik baris tabel.
        achievementTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = achievementTable.getSelectedRow();
                if (row >= 0) {
                    Object nameVal = tableModel.getValueAt(row, 0);
                    if (nameVal != null) {
                        usernameField.setText(nameVal.toString());
                        feedbackLabel.setForeground(ThemePalette.MENU_GOLD);
                        feedbackLabel.setText("<html>Pemain '" + nameVal + "' dipilih. Klik PLAY untuk mulai.</html>");
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(achievementTable);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.getViewport().setBackground(ThemePalette.MENU_ROW_DARK);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(0x3B, 0x52, 0x43), 1));
        JPanel darkCorner = new JPanel();
        darkCorner.setBackground(ThemePalette.MENU_HEADER_BG);
        scrollPane.setCorner(JScrollPane.UPPER_RIGHT_CORNER, darkCorner);

        // State 2: Loading state.
        JPanel loadingCard = new JPanel(new GridBagLayout());
        loadingCard.setBackground(ThemePalette.MENU_ROW_DARK);
        loadingCard.setBorder(BorderFactory.createLineBorder(new Color(0x3B, 0x52, 0x43), 1));
        loadingLabel = new JLabel("Memuat data tachievement dari MySQL...");
        loadingLabel.setFont(ThemePalette.FONT_BODY);
        loadingLabel.setForeground(ThemePalette.MENU_TEXT_MUTED);
        loadingCard.add(loadingLabel);

        // State 3: Empty state.
        JPanel emptyCard = new JPanel(new GridBagLayout());
        emptyCard.setBackground(ThemePalette.MENU_ROW_DARK);
        emptyCard.setBorder(BorderFactory.createLineBorder(new Color(0x3B, 0x52, 0x43), 1));
        JLabel emptyText = new JLabel("Belum ada data pemain di tabel tachievement. Masukkan username lalu klik PLAY.");
        emptyText.setFont(ThemePalette.FONT_BODY);
        emptyText.setForeground(ThemePalette.MENU_TEXT_MUTED);
        emptyCard.add(emptyText);

        // State 4: Database error state + tombol coba ulang.
        JPanel errorCard = new JPanel();
        errorCard.setLayout(new BoxLayout(errorCard, BoxLayout.Y_AXIS));
        errorCard.setBackground(ThemePalette.MENU_ROW_DARK);
        errorCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.CORE_PYRO, 2),
            BorderFactory.createEmptyBorder(30, 24, 30, 24)
        ));
        errorDetailLabel = new JLabel("Koneksi ke basis data gagal.");
        errorDetailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        errorDetailLabel.setFont(ThemePalette.FONT_BODY);
        errorDetailLabel.setForeground(ThemePalette.ACCENT_AMBER);
        retryDbButton = createStyledButton("Coba Hubungkan Ulang", ThemePalette.CORE_HYDRO, Color.WHITE);
        retryDbButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        retryDbButton.addActionListener(e -> menuPresenter.loadAchievements());
        errorCard.add(Box.createVerticalGlue());
        errorCard.add(errorDetailLabel);
        errorCard.add(Box.createVerticalStrut(12));
        errorCard.add(retryDbButton);
        errorCard.add(Box.createVerticalGlue());

        tableStatePanel.add(scrollPane, TABLE_DATA);
        tableStatePanel.add(loadingCard, TABLE_LOADING);
        tableStatePanel.add(emptyCard, TABLE_EMPTY);
        tableStatePanel.add(errorCard, TABLE_ERROR);
        return tableStatePanel;
    }

    // Membuat bar kontrol audio ringkas di bagian bawah sidebar kiri (Mute, Slider Volume, dan Persentase).
    private JPanel buildSidebarAudioBar() {
        JPanel bar = new JPanel();
        bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xF6, 0xC6, 0x5B, 65)),
            BorderFactory.createEmptyBorder(14, 0, 0, 0)
        ));

        JLabel audioTitle = new JLabel("AUDIO & MUSIK MENU");
        audioTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        audioTitle.setFont(ThemePalette.FONT_HERO_SUB);
        audioTitle.setForeground(ThemePalette.MENU_TEXT_MUTED);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        controls.setOpaque(false);

        muteMenuButton = createStyledButton("Mute", ThemePalette.MENU_BTN_DARK, ThemePalette.MENU_TEXT_LIGHT);
        muteMenuButton.setPreferredSize(new Dimension(82, 30));
        muteMenuButton.addActionListener(e -> {
            soundManager.setMuted(!soundManager.isMuted());
            syncMenuAudioWidgets();
        });

        volumeMenuSlider = new JSlider(0, 100, soundManager.getVolumePercent());
        volumeMenuSlider.setOpaque(false);
        volumeMenuSlider.setPreferredSize(new Dimension(136, 26));
        volumeMenuSlider.addChangeListener(e -> {
            soundManager.setVolumePercent(volumeMenuSlider.getValue());
            volumeValueLabel.setText(soundManager.getVolumePercent() + "%");
        });

        volumeValueLabel = new JLabel(soundManager.getVolumePercent() + "%");
        volumeValueLabel.setFont(ThemePalette.FONT_HUD_NUM);
        volumeValueLabel.setForeground(ThemePalette.MENU_GOLD);

        controls.add(muteMenuButton);
        controls.add(volumeMenuSlider);
        controls.add(volumeValueLabel);

        bar.add(audioTitle);
        bar.add(Box.createVerticalStrut(4));
        bar.add(controls);
        return bar;
    }

    // Membuat tombol penuh lebar sidebar dengan efek hover dan aksen garis dekoratif ala game indie modern.
    private JButton createRailButton(String text, Color baseColor, Color hoverColor, Color fg, boolean primary) {
        JButton btn = new JButton(text) {
            private boolean hovered = false;

            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hovered ? hoverColor : baseColor);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);

                Color borderCol = primary
                    ? new Color(0xF6, 0xC6, 0x5B, hovered ? 240 : 170)
                    : new Color(0xB8, 0xCE, 0xBC, hovered ? 160 : 75);
                g2.setColor(borderCol);
                g2.setStroke(new BasicStroke(primary ? 2.0f : 1.2f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 6, 6);

                // Garis ornamen kecil di kiri dan kanan tombol agar menyerupai referensi sidebar game.
                int cy = getHeight() / 2;
                g2.setColor(new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), primary ? 190 : 120));
                g2.drawLine(18, cy, 42, cy);
                g2.drawLine(getWidth() - 42, cy, getWidth() - 18, cy);
                g2.fillOval(42, cy - 2, 4, 4);
                g2.fillOval(getWidth() - 46, cy - 2, 4, 4);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        int height = primary ? 48 : 42;
        btn.setPreferredSize(new Dimension(288, height));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        btn.setFont(primary ? new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 16) : ThemePalette.FONT_BTN);
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // Membentuk tombol standar dengan warna kontras tinggi dan penanda fokus keyboard.
    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(ThemePalette.FONT_BTN);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Border normal = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.BORDER_SAGE, 1),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        );
        applyFocusRing(btn, normal);
        return btn;
    }

    // Memberikan garis bingkai fokus kontras saat pengguna berpindah komponen memakai tombol Tab.
    private void applyFocusRing(JComponent comp, Border normalBorder) {
        comp.setBorder(normalBorder);
        Border focusedBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.MENU_GOLD, 2),
            BorderFactory.createEmptyBorder(5, 11, 5, 11)
        );
        Border inputFocusBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.MENU_GOLD, 2),
            BorderFactory.createEmptyBorder(7, 11, 7, 11)
        );
        comp.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                comp.setBorder((comp instanceof JTextField) ? inputFocusBorder : focusedBorder);
            }

            @Override
            public void focusLost(FocusEvent e) {
                comp.setBorder(normalBorder);
            }
        });
    }

    // Menyamakan tampilan tombol Mute dan slider di menu dengan state SoundManager terbaru.
    private void syncMenuAudioWidgets() {
        muteMenuButton.setText(soundManager.isMuted() ? "Unmute" : "Mute");
        volumeMenuSlider.setValue(soundManager.getVolumePercent());
        volumeValueLabel.setText(soundManager.getVolumePercent() + "%");
    }

    // Membuka dialog informasi aset, kontrol permainan, dan sumber kredit yang dapat ditutup via Esc.
    private void showCreditsDialog() {
        JDialog dialog = new JDialog(this, "Info dan Kredit Aset", true);
        dialog.setSize(540, 360);
        dialog.setLocationRelativeTo(this);

        JPanel body = new JPanel(new BorderLayout(10, 10));
        body.setBackground(ThemePalette.BG_MEADOW);
        body.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        JTextArea info = new JTextArea(
            "Eco Warrior: Forest Guardian\n\n" +
            "Kredit Aset Visual (assets/images/ & assets/maps/):\n" +
            "- Peta Tiled (.tmj): Sprout Lands (Cup Nooble) di-upscale 2x (32x32).\n" +
            "- Karakter 4 Arah  : Digenerate penulis via PixelLab (Komandan, Ranger, PyroRunner).\n" +
            "- Mesin/Bunker/Pohon: Digenerate penulis via skrip Python Pillow/Claude (Drone, Dozer, Meriam Garam, Bunker, Pohon 4 Tahap).\n" +
            "- Animasi Api      : sanctumpixel (pack_effect_fire_column).\n" +
            "- Animasi Air      : Pimen (Water Effect 2 - WaterBall & Impact).\n\n" +
            "Kredit Aset Audio (assets/sounds/):\n" +
            "- BGM Menu         : Mixkit (Silent Descent - bgm_menu.wav).\n" +
            "- SFX Permainan    : sfx_shoot, sfx_fire_out, sfx_destroyer_hit, sfx_gameover.\n\n" +
            "Kontrol:\n" +
            "- WASD / Panah     : Gerakkan Komandan Eco Warrior (masuk sungai untuk isi ulang air).\n" +
            "- Klik Kiri Mouse  : Eco Warrior terdekat yang punya air menembak Destroyer / Api.\n" +
            "- Klik Kanan Mouse : Arahkan titik fokus (Rally Point) pasukan otomatis.\n" +
            "- Tombol [1][2][3] : Summon HydroDrone, AquaRanger, atau Meriam Garam TMC pakai Coin.\n" +
            "- Tombol [E]       : Aktifkan Hujan Buatan TMC saat bar garam mencapai 100%.\n" +
            "- Tombol [Space]   : Hentikan permainan, simpan skor ke tachievement, kembali ke Menu."
        );
        info.setEditable(false);
        info.setFont(ThemePalette.FONT_BODY);
        info.setBackground(ThemePalette.SURFACE_SAGE);
        info.setForeground(ThemePalette.INK_FOREST);
        info.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JButton closeBtn = createStyledButton("Tutup [Esc]", ThemePalette.CORE_FOREST, Color.WHITE);
        closeBtn.addActionListener(e -> dialog.dispose());
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnRow.setOpaque(false);
        btnRow.add(closeBtn);

        body.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeDlg");
        body.getActionMap().put("closeDlg", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dialog.dispose();
            }
        });

        body.add(new JScrollPane(info), BorderLayout.CENTER);
        body.add(btnRow, BorderLayout.SOUTH);
        dialog.setContentPane(body);
        dialog.setVisible(true);
    }

    // Mengalihkan panel tabel ke mode memuat saat query sedang berjalan.
    @Override
    public void showLoading(String message) {
        loadingLabel.setText(message);
        tableCards.show(tableStatePanel, TABLE_LOADING);
    }

    // Mengisi seluruh baris tachievement ke JTable atau menampilkan Empty State jika kosong.
    @Override
    public void showAchievements(List<Achievement> list) {
        tableModel.setRowCount(0);
        if (list == null || list.isEmpty()) {
            tableCards.show(tableStatePanel, TABLE_EMPTY);
            return;
        }
        for (Achievement item : list) {
            tableModel.addRow(new Object[] {
                item.getUsername(),
                item.getAchievement(),
                item.getDestroyer(),
                item.getFire()
            });
        }
        tableCards.show(tableStatePanel, TABLE_DATA);
    }

    // Menampilkan pesan error koneksi database lengkap dengan tombol Coba Hubungkan Ulang.
    @Override
    public void showDatabaseError(String errorMessage) {
        errorDetailLabel.setText("<html><div style='text-align:center; width:460px;'>" + errorMessage + "</div></html>");
        tableCards.show(tableStatePanel, TABLE_ERROR);
        feedbackLabel.setForeground(ThemePalette.ACCENT_AMBER);
        feedbackLabel.setText("<html>Basis data tidak dapat diakses.</html>");
    }

    // Menampilkan peringatan validasi jika username belum diisi lalu memfokuskan input kembali.
    @Override
    public void showValidationError(String errorMessage) {
        feedbackLabel.setForeground(new Color(0xFF, 0x8A, 0x70));
        feedbackLabel.setText("<html>" + errorMessage + "</html>");
        usernameField.requestFocusInWindow();
    }

    // Membuka layar Arena Permainan dan memulai Thread game loop untuk pemain yang dipilih.
    @Override
    public void openGameArena(Achievement activePlayer) {
        menuBackdrop.stopAmbientAnimation();
        feedbackLabel.setForeground(ThemePalette.MENU_TEXT_MUTED);
        feedbackLabel.setText("<html>Pemain aktif: " + activePlayer.getUsername() + " (" + activePlayer.getRankName() + ")</html>");

        ProsesGame prosesGame = new ProsesGame(arenaPanel);
        arenaPanel.setGamePresenter(prosesGame);
        arenaPanel.syncAudioControls();

        rootCards.show(rootPanel, CARD_ARENA);
        arenaPanel.requestFocusInWindow();
        prosesGame.startGame(activePlayer, ArenaPanel.LOGICAL_WIDTH, ArenaPanel.LOGICAL_HEIGHT);
    }

    // Menampilkan dialog ringkasan sesi lalu memuat ulang tabel tachievement di Menu Utama.
    private void handleArenaExited(int addedDestroyer, int addedFire, int addedAchievement, boolean isGameOver, String dbWarning) {
        String title = isGameOver ? "Game Over: Hutan Habis Terbakar" : "Permainan Dihentikan";
        StringBuilder msg = new StringBuilder();
        msg.append("Hasil sesi ini:\n");
        msg.append("Destroyer dilumpuhkan: +").append(addedDestroyer).append("\n");
        msg.append("Api dipadamkan: +").append(addedFire).append("\n");
        msg.append("Achievement diraih: +").append(addedAchievement).append("\n");
        if (dbWarning != null) {
            msg.append("\nPeringatan: ").append(dbWarning);
        } else {
            msg.append("\nSkor telah ditambahkan ke tabel tachievement.");
        }

        JOptionPane.showMessageDialog(
            this,
            msg.toString(),
            title,
            isGameOver ? JOptionPane.WARNING_MESSAGE : JOptionPane.INFORMATION_MESSAGE
        );

        rootCards.show(rootPanel, CARD_MENU);
        menuBackdrop.startAmbientAnimation();
        syncMenuAudioWidgets();
        soundManager.playMenuBgm();
        menuPresenter.loadAchievements();
        usernameField.requestFocusInWindow();
    }

    // Menutup jendela dan menghentikan aplikasi saat tombol Quit ditekan.
    @Override
    public void closeApplication() {
        onWindowClose();
    }

    // Melepaskan resource audio dan menutup proses aplikasi dengan aman.
    private void onWindowClose() {
        menuBackdrop.stopAmbientAnimation();
        soundManager.dispose();
        dispose();
        System.exit(0);
    }

    // Panel latar pemandangan hutan senja beranimasi ringan (atau gambar menu_bg.png opsional jika tersedia).
    private static final class ScenicMenuBackdrop extends JPanel {
        private BufferedImage customBg;
        private BufferedImage treeSprite;
        private final Timer ambientTimer;
        private double animTick = 0.0;

        ScenicMenuBackdrop() {
            setOpaque(true);
            loadOptionalBackdropImages();
            ambientTimer = new Timer(40, e -> {
                animTick += 0.04;
                repaint();
            });
        }

        // Memuat gambar menu_bg.png opsional atau sprite pohon untuk memperkaya siluet hutan latar.
        private void loadOptionalBackdropImages() {
            try {
                File bgFile = new File("assets/images/menu_bg.png");
                if (bgFile.exists() && bgFile.isFile()) {
                    customBg = ImageIO.read(bgFile);
                }
                File treeFile = new File("assets/images/tree.png");
                if (treeFile.exists() && treeFile.isFile()) {
                    treeSprite = ImageIO.read(treeFile);
                }
            } catch (Exception ignored) {
            }
        }

        // Menyalakan animasi partikel cahaya senja saat berada di Menu Utama.
        void startAmbientAnimation() {
            if (!ambientTimer.isRunning()) {
                ambientTimer.start();
            }
        }

        // Menghentikan timer animasi latar saat pemain masuk ke Arena agar performa penuh untuk gameplay.
        void stopAmbientAnimation() {
            if (ambientTimer.isRunning()) {
                ambientTimer.stop();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            if (customBg != null) {
                drawCoverImage(g2, customBg, w, h);
                g2.dispose();
                return;
            }

            // 1. Gradasi langit senja keemasan terinspirasi referensi Arcane Blast dan Cessation.
            GradientPaint skyTop = new GradientPaint(0, 0, new Color(0xD8, 0x6C, 0x52), 0, (int) (h * 0.52), new Color(0xF6, 0xB8, 0x56));
            g2.setPaint(skyTop);
            g2.fillRect(0, 0, w, (int) (h * 0.56));

            GradientPaint skyLow = new GradientPaint(0, (int) (h * 0.50), new Color(0xF6, 0xB8, 0x56), 0, h, new Color(0xF8, 0xE2, 0x9C));
            g2.setPaint(skyLow);
            g2.fillRect(0, (int) (h * 0.50), w, h - (int) (h * 0.50));

            // 2. Cahaya matahari hangat di sisi kanan atas.
            float sunX = w * 0.78f;
            float sunY = h * 0.24f;
            float sunRadius = Math.max(w, h) * 0.42f;
            RadialGradientPaint sunGlow = new RadialGradientPaint(
                new Point2D.Float(sunX, sunY),
                sunRadius,
                new float[] {0.0f, 0.28f, 0.65f, 1.0f},
                new Color[] {
                    new Color(0xFF, 0xFA, 0xD2, 235),
                    new Color(0xFF, 0xDD, 0x7A, 155),
                    new Color(0xF5, 0xA8, 0x45, 55),
                    new Color(0xF5, 0xA8, 0x45, 0)
                }
            );
            g2.setPaint(sunGlow);
            g2.fillRect(0, 0, w, h);

            // 3. Awan lembut bergerak pelan melintasi langit.
            double cloudDrift = (animTick * 6.0) % (w + 300);
            g2.setColor(new Color(0xFF, 0xF5, 0xDC, 105));
            drawCloud(g2, (int) ((w * 0.42 + cloudDrift * 0.35) % (w + 260)) - 130, (int) (h * 0.16), 1.15);
            drawCloud(g2, (int) ((w * 0.72 + cloudDrift * 0.22) % (w + 260)) - 130, (int) (h * 0.28), 0.85);

            // 4. Lapisan pegunungan dan perbukitan hutan berjarak (kedalaman atmosfer).
            drawHillLayer(g2, w, h, 0.66, 0.08, 0.0, new Color(0x9A, 0x7B, 0x5C, 175));
            drawHillLayer(g2, w, h, 0.73, 0.07, 1.8, new Color(0x4E, 0x6A, 0x4B, 225));
            drawHillLayer(g2, w, h, 0.82, 0.05, 3.3, new Color(0x25, 0x47, 0x30, 248));

            // 5. Siluet deretan pohon cemara di kaki bukit dan padang rumput depan.
            drawForestSilhouette(g2, w, h);

            // 6. Ranting dedaunan atas di sudut kanan atas dan partikel kunang-kunang hangat.
            drawTopCanopyAccent(g2, w, h);
            drawFloatingFireflies(g2, w, h);

            g2.dispose();
        }

        // Menggambar gambar latar opsional memenuhi seluruh panel tanpa gepeng (mode cover).
        private void drawCoverImage(Graphics2D g2, BufferedImage img, int w, int h) {
            double scale = Math.max(w / (double) img.getWidth(), h / (double) img.getHeight());
            int dw = (int) Math.round(img.getWidth() * scale);
            int dh = (int) Math.round(img.getHeight() * scale);
            int dx = (w - dw) / 2;
            int dy = (h - dh) / 2;
            g2.drawImage(img, dx, dy, dw, dh, null);
        }

        // Menggambar satu gugusan awan lembut.
        private void drawCloud(Graphics2D g2, int x, int y, double s) {
            g2.fillOval(x, y, (int) (130 * s), (int) (34 * s));
            g2.fillOval(x + (int) (26 * s), y - (int) (14 * s), (int) (88 * s), (int) (36 * s));
            g2.fillOval(x + (int) (66 * s), y - (int) (6 * s), (int) (90 * s), (int) (30 * s));
        }

        // Menggambar kontur perbukitan bergelombang untuk efek kedalaman panorama.
        private void drawHillLayer(Graphics2D g2, int w, int h, double baseYRatio, double ampRatio, double phase, Color color) {
            int points = 42;
            int[] xs = new int[points + 2];
            int[] ys = new int[points + 2];
            for (int i = 0; i < points; i++) {
                double t = i / (double) (points - 1);
                xs[i] = (int) Math.round(t * w);
                double wave = Math.sin(t * Math.PI * 2.4 + phase) * 0.65 + Math.cos(t * Math.PI * 4.2 + phase) * 0.35;
                ys[i] = (int) Math.round(h * (baseYRatio + wave * ampRatio));
            }
            xs[points] = w;
            ys[points] = h;
            xs[points + 1] = 0;
            ys[points + 1] = h;
            g2.setColor(color);
            g2.fillPolygon(xs, ys, points + 2);
        }

        // Menggambar deretan siluet pohon dan helaian rumput bergoyang di bagian bawah layar.
        private void drawForestSilhouette(Graphics2D g2, int w, int h) {
            int grassTop = (int) (h * 0.87);
            if (treeSprite != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                int[] tx = {(int) (w * 0.38), (int) (w * 0.45), (int) (w * 0.86), (int) (w * 0.92)};
                for (int x : tx) {
                    g2.drawImage(treeSprite, x, grassTop - 58, 64, 64, null);
                }
            }

            GradientPaint meadow = new GradientPaint(0, grassTop, new Color(0x3B, 0x6B, 0x35), 0, h, new Color(0x16, 0x2F, 0x1D));
            g2.setPaint(meadow);
            g2.fillRect(0, grassTop, w, h - grassTop);

            // Helaian rumput depan yang bergoyang lembut mengikuti angin senja.
            g2.setStroke(new BasicStroke(2.2f));
            for (int x = 350; x < w; x += 14) {
                double sway = Math.sin(animTick * 1.8 + x * 0.05) * 5.0;
                int bladeH = 18 + (x * 13) % 24;
                g2.setColor((x % 28 == 0) ? new Color(0x6D, 0x9C, 0x3C, 190) : new Color(0x28, 0x52, 0x29, 210));
                g2.drawLine(x, h, (int) (x + sway), h - bladeH);
            }
        }

        // Menggambar aksen dedaunan di sudut kanan atas untuk membingkai layar seperti referensi.
        private void drawTopCanopyAccent(Graphics2D g2, int w, int h) {
            g2.setColor(new Color(0x24, 0x4A, 0x2A, 220));
            for (int i = 0; i < 8; i++) {
                int lx = w - 35 - i * 32;
                int ly = -12 + (i % 3) * 14;
                g2.fillOval(lx, ly, 58, 36);
            }
            g2.setColor(new Color(0x47, 0x7A, 0x38, 175));
            for (int i = 0; i < 5; i++) {
                int lx = w - 60 - i * 42;
                int ly = 4 + (i % 2) * 16;
                g2.fillOval(lx, ly, 44, 26);
            }
        }

        // Menggambar partikel cahaya hangat melayang pelan di atas hutan.
        private void drawFloatingFireflies(Graphics2D g2, int w, int h) {
            for (int i = 0; i < 16; i++) {
                double px = 360 + ((i * 97 + animTick * (10 + (i % 5) * 3)) % Math.max(200, w - 380));
                double py = h * (0.20 + (i % 7) * 0.10) + Math.sin(animTick * 1.4 + i) * 12.0;
                int alpha = 110 + (int) (Math.sin(animTick * 2.5 + i * 1.7) * 70);
                int r = 3 + (i % 3);
                g2.setColor(new Color(0xFF, 0xEE, 0x9C, Math.max(40, Math.min(230, alpha))));
                g2.fillOval((int) px, (int) py, r, r);
            }
        }
    }
}
