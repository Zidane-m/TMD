package view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Stroke;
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
import java.util.ArrayList;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import model.Achievement;
import presenter.KontrakPresenter;
import presenter.KontrakView;
import presenter.ProsesAchievement;
import presenter.ProsesGame;

// Mengimplementasikan MenuView untuk merender menu utama berlatar hutan hijau cerah dan kartu menu krem hangat.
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
    private JButton creditsButton;
    private JButton quitButton;
    private JLabel feedbackLabel;
    private Border usernameNormalBorder;
    private Border usernameErrorBorder;
    private boolean usernameValidationError = false;

    private final CardLayout tableCards = new CardLayout();
    private final JPanel tableStatePanel = new JPanel(tableCards);
    private DefaultTableModel tableModel;
    private JTable achievementTable;
    private JScrollPane tableScrollPane;
    private JLabel loadingLabel;
    private JLabel errorDetailLabel;
    private JButton retryDbButton;

    private final List<Achievement> cachedAchievements = new ArrayList<>();
    private String highlightedUsername = "";

    private JButton muteMenuButton;
    private JSlider volumeMenuSlider;
    private JLabel volumeValueLabel;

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

    // Menyusun tampilan Menu Utama: latar hutan hijau cerah penuh, kolom kartu menu di kiri, dan tabel di kanan.
    private ScenicMenuBackdrop buildMenuCard() {
        ScenicMenuBackdrop backdrop = new ScenicMenuBackdrop();
        backdrop.setLayout(new BorderLayout(16, 0));
        backdrop.setPreferredSize(new Dimension(960, 640));

        backdrop.add(buildLeftMenuColumn(), BorderLayout.WEST);
        backdrop.add(buildRightLeaderboardArea(), BorderLayout.CENTER);
        return backdrop;
    }

    // Membuat kolom kiri berisi header judul Eco Warrior + kartu kontrol krem hangat (#FAF5E8).
    private JPanel buildLeftMenuColumn() {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        column.setPreferredSize(new Dimension(382, 640));
        column.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 12));

        // Plakat judul Deep Pine agar teks putih ECO WARRIOR dan Forest Guardian kontras tajam (> 10:1).
        JPanel titlePlaque = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(ThemePalette.DEEP_PINE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
                g2.setColor(ThemePalette.INK_FOREST);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 16, 16);

                // Garis jahit tipis Soft Meadow di dalam plakat judul.
                g2.setColor(new Color(0x86, 0xBC, 0x86, 170));
                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f, new float[] {5f, 4f}, 0f));
                g2.drawRoundRect(6, 6, w - 13, h - 13, 11, 11);
                g2.dispose();
            }
        };
        titlePlaque.setOpaque(false);
        titlePlaque.setLayout(new BoxLayout(titlePlaque, BoxLayout.Y_AXIS));
        titlePlaque.setAlignmentX(Component.LEFT_ALIGNMENT);
        titlePlaque.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        titlePlaque.setMaximumSize(new Dimension(340, 96));

        JLabel titleLine1 = new JLabel("ECO WARRIOR") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                int y = g2.getFontMetrics().getAscent();
                g2.setColor(ThemePalette.INK_FOREST);
                g2.drawString(getText(), 2, y + 2);
                g2.setColor(Color.WHITE);
                g2.drawString(getText(), 0, y);
                g2.dispose();
            }
        };
        titleLine1.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleLine1.setFont(ThemePalette.FONT_HERO);
        titleLine1.setForeground(Color.WHITE);

        JLabel titleLine2 = new JLabel("Forest Guardian");
        titleLine2.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleLine2.setFont(ThemePalette.FONT_HERO_SUB);
        titleLine2.setForeground(ThemePalette.WARM_CREAM);

        titlePlaque.add(titleLine1);
        titlePlaque.add(Box.createVerticalStrut(2));
        titlePlaque.add(titleLine2);

        // Kartu menu utama krem hangat (#FAF5E8) dengan sudut membulat 18px dan garis jahit #D5C8A9.
        JPanel menuCard = createWarmCreamCard();
        menuCard.setLayout(new BoxLayout(menuCard, BoxLayout.Y_AXIS));
        menuCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        menuCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));
        menuCard.setMaximumSize(new Dimension(340, 490));

        JLabel userLabel = new JLabel("Username");
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        userLabel.setFont(ThemePalette.FONT_HEADER);
        userLabel.setForeground(ThemePalette.INK_PINE);

        usernameField = new JTextField();
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        usernameField.setPreferredSize(new Dimension(296, 40));
        usernameField.setFont(ThemePalette.FONT_BODY);
        usernameField.setForeground(ThemePalette.INK_FOREST);
        usernameField.setBackground(Color.WHITE);
        usernameField.setCaretColor(ThemePalette.INK_FOREST);

        usernameNormalBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.BORDER_SAGE, 2),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        );
        usernameErrorBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.CORE_PYRO, 2),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        );
        Border usernameFocusBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.ACCENT_AMBER, 2),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        );
        usernameField.setBorder(usernameNormalBorder);
        usernameField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                usernameField.setBorder(usernameFocusBorder);
            }

            @Override
            public void focusLost(FocusEvent e) {
                usernameField.setBorder(usernameValidationError ? usernameErrorBorder : usernameNormalBorder);
            }
        });
        usernameField.addActionListener(e -> menuPresenter.onPlayClicked(usernameField.getText()));
        usernameField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onUsernameTextChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onUsernameTextChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onUsernameTextChanged();
            }
        });

        feedbackLabel = new JLabel("<html>Isi Username baru atau pilih baris dari papan peringkat.</html>");
        feedbackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        feedbackLabel.setFont(ThemePalette.FONT_SUBTITLE);
        feedbackLabel.setForeground(ThemePalette.INK_MUTED);
        feedbackLabel.setMaximumSize(new Dimension(296, 40));

        playButton = createMenuCardButton(
            "Play",
            ThemePalette.CORE_FOREST,
            ThemePalette.MEADOW_ACTIVE,
            ThemePalette.SOFT_MEADOW,
            Color.WHITE,
            true
        );
        playButton.addActionListener(e -> menuPresenter.onPlayClicked(usernameField.getText()));

        creditsButton = createMenuCardButton(
            "Info & Kredit",
            ThemePalette.SURFACE_SAGE,
            ThemePalette.SOFT_MEADOW,
            ThemePalette.INK_FOREST,
            ThemePalette.INK_FOREST,
            false
        );
        creditsButton.addActionListener(e -> showCreditsDialog());

        quitButton = createMenuCardButton(
            "Quit",
            ThemePalette.CORE_PYRO,
            ThemePalette.CORE_PYRO_HOVER,
            ThemePalette.INK_FOREST,
            Color.WHITE,
            false
        );
        quitButton.addActionListener(e -> menuPresenter.onQuitClicked());

        menuCard.add(userLabel);
        menuCard.add(Box.createVerticalStrut(6));
        menuCard.add(usernameField);
        menuCard.add(Box.createVerticalStrut(8));
        menuCard.add(feedbackLabel);
        menuCard.add(Box.createVerticalStrut(14));
        menuCard.add(playButton);
        menuCard.add(Box.createVerticalStrut(10));
        menuCard.add(creditsButton);
        menuCard.add(Box.createVerticalStrut(10));
        menuCard.add(quitButton);
        menuCard.add(Box.createVerticalStrut(16));
        menuCard.add(buildCardAudioBar());

        column.add(titlePlaque);
        column.add(Box.createVerticalStrut(14));
        column.add(menuCard);
        column.add(Box.createVerticalGlue());
        return column;
    }

    // Membuat baris kontrol audio di bagian bawah kartu krem, dipisahkan garis jahit putus-putus.
    private JPanel buildCardAudioBar() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);
        container.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel dashedRule = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(ThemePalette.WARM_PARCHMENT);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f, new float[] {5f, 4f}, 0f));
                g2.drawLine(0, getHeight() / 2, getWidth(), getHeight() / 2);
                g2.dispose();
            }
        };
        dashedRule.setOpaque(false);
        dashedRule.setPreferredSize(new Dimension(296, 8));
        dashedRule.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        dashedRule.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel audioTitle = new JLabel("Audio Menu");
        audioTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        audioTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        audioTitle.setForeground(ThemePalette.INK_PINE);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        controls.setOpaque(false);

        muteMenuButton = createStyledButton("Mute", ThemePalette.CORE_HYDRO, Color.WHITE);
        muteMenuButton.setPreferredSize(new Dimension(84, 32));
        muteMenuButton.addActionListener(e -> {
            soundManager.setMuted(!soundManager.isMuted());
            syncMenuAudioWidgets();
        });

        volumeMenuSlider = new JSlider(0, 100, soundManager.getVolumePercent());
        volumeMenuSlider.setOpaque(false);
        volumeMenuSlider.setPreferredSize(new Dimension(142, 28));
        volumeMenuSlider.setToolTipText("Volume Audio");
        Border sliderNormal = BorderFactory.createEmptyBorder(2, 2, 2, 2);
        Border sliderFocus = BorderFactory.createLineBorder(ThemePalette.ACCENT_AMBER, 2);
        volumeMenuSlider.setBorder(sliderNormal);
        volumeMenuSlider.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                volumeMenuSlider.setBorder(sliderFocus);
            }

            @Override
            public void focusLost(FocusEvent e) {
                volumeMenuSlider.setBorder(sliderNormal);
            }
        });
        volumeMenuSlider.addChangeListener(e -> {
            soundManager.setVolumePercent(volumeMenuSlider.getValue());
            volumeValueLabel.setText(soundManager.getVolumePercent() + "%");
        });

        volumeValueLabel = new JLabel(soundManager.getVolumePercent() + "%");
        volumeValueLabel.setFont(ThemePalette.FONT_HUD_NUM);
        volumeValueLabel.setForeground(ThemePalette.INK_FOREST);

        controls.add(muteMenuButton);
        controls.add(volumeMenuSlider);
        controls.add(volumeValueLabel);

        container.add(dashedRule);
        container.add(Box.createVerticalStrut(6));
        container.add(audioTitle);
        container.add(Box.createVerticalStrut(2));
        container.add(controls);
        return container;
    }

    // Membuat area kanan atas-tengah untuk kartu papan peringkat agar lanskap & bunker kanan bawah tetap lega.
    private JPanel buildRightLeaderboardArea() {
        JPanel area = new JPanel(new GridBagLayout());
        area.setOpaque(false);

        JPanel leaderboardCard = createWarmCreamCard();
        leaderboardCard.setLayout(new BorderLayout(0, 10));
        leaderboardCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        leaderboardCard.setPreferredSize(new Dimension(560, 380));
        leaderboardCard.setMinimumSize(new Dimension(460, 320));

        JPanel headerRow = new JPanel(new BorderLayout(8, 0));
        headerRow.setOpaque(false);

        JLabel tableTitle = new JLabel("Papan Peringkat (tachievement)");
        tableTitle.setFont(ThemePalette.FONT_HEADER);
        tableTitle.setForeground(ThemePalette.INK_PINE);

        JLabel tableHint = new JLabel("Klik baris untuk memilih pemain");
        tableHint.setFont(ThemePalette.FONT_SUBTITLE);
        tableHint.setForeground(ThemePalette.INK_MUTED);

        headerRow.add(tableTitle, BorderLayout.WEST);
        headerRow.add(tableHint, BorderLayout.EAST);

        leaderboardCard.add(headerRow, BorderLayout.NORTH);
        leaderboardCard.add(buildTableStateSection(), BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.insets = new Insets(26, 8, 150, 30);
        area.add(leaderboardCard, gbc);

        return area;
    }

    // Membuat kartu krem hangat standar (sudut 18px, border #17261C 2px, garis jahit putus-putus #D5C8A9).
    private JPanel createWarmCreamCard() {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                g2.setColor(ThemePalette.WARM_CREAM);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);

                g2.setColor(ThemePalette.INK_FOREST);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 18, 18);

                g2.setColor(ThemePalette.WARM_PARCHMENT);
                Stroke dashed = new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f, new float[] {6f, 5f}, 0f);
                g2.setStroke(dashed);
                g2.drawRoundRect(7, 7, w - 15, h - 15, 12, 12);
                g2.dispose();
            }
        };
    }

    // Membuat bagian tabel skor lengkap dengan 4 state tampilan: Data, Loading, Empty, dan DB Error.
    private JPanel buildTableStateSection() {
        tableStatePanel.setOpaque(false);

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
        achievementTable.setBackground(ThemePalette.WARM_CREAM);
        achievementTable.setForeground(ThemePalette.INK_FOREST);
        achievementTable.setSelectionBackground(ThemePalette.ACCENT_AMBER);
        achievementTable.setSelectionForeground(ThemePalette.INK_FOREST);
        achievementTable.setGridColor(ThemePalette.WARM_PARCHMENT);
        achievementTable.setShowVerticalLines(false);
        achievementTable.setFillsViewportHeight(true);

        DefaultTableCellRenderer rowRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setFont(column == 0 ? ThemePalette.FONT_BODY : ThemePalette.FONT_TABLE_NUM);

                Object rowNameObj = table.getModel().getValueAt(row, 0);
                String rowName = rowNameObj != null ? rowNameObj.toString() : "";
                boolean matchesInput = !highlightedUsername.isEmpty() && rowName.equalsIgnoreCase(highlightedUsername);

                if (isSelected) {
                    c.setBackground(ThemePalette.ACCENT_AMBER);
                    c.setForeground(ThemePalette.INK_FOREST);
                    if (column == 0) {
                        setFont(ThemePalette.FONT_BTN);
                    }
                } else if (matchesInput) {
                    c.setBackground(ThemePalette.SOFT_MEADOW);
                    c.setForeground(ThemePalette.INK_FOREST);
                    if (column == 0) {
                        setFont(ThemePalette.FONT_BTN);
                    }
                } else {
                    c.setBackground(row % 2 == 0 ? ThemePalette.WARM_CREAM : ThemePalette.SURFACE_SAGE);
                    c.setForeground(ThemePalette.INK_FOREST);
                }
                return c;
            }
        };
        for (int i = 0; i < columns.length; i++) {
            achievementTable.getColumnModel().getColumn(i).setCellRenderer(rowRenderer);
        }

        JTableHeader header = achievementTable.getTableHeader();
        header.setFont(ThemePalette.FONT_HEADER);
        header.setBackground(ThemePalette.DEEP_PINE);
        header.setForeground(ThemePalette.WARM_CREAM);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setReorderingAllowed(false);

        achievementTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectHighlightedTableRow();
            }
        });
        achievementTable.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pickRow");
        achievementTable.getActionMap().put("pickRow", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                selectHighlightedTableRow();
                playButton.requestFocusInWindow();
            }
        });

        tableScrollPane = new JScrollPane(achievementTable);
        tableScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        tableScrollPane.getViewport().setBackground(ThemePalette.WARM_CREAM);
        Border scrollNormalBorder = BorderFactory.createLineBorder(ThemePalette.BORDER_SAGE, 1);
        Border scrollFocusBorder = BorderFactory.createLineBorder(ThemePalette.ACCENT_AMBER, 2);
        tableScrollPane.setBorder(scrollNormalBorder);

        achievementTable.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                tableScrollPane.setBorder(scrollFocusBorder);
            }

            @Override
            public void focusLost(FocusEvent e) {
                tableScrollPane.setBorder(scrollNormalBorder);
            }
        });

        JPanel pineCorner = new JPanel();
        pineCorner.setBackground(ThemePalette.DEEP_PINE);
        tableScrollPane.setCorner(JScrollPane.UPPER_RIGHT_CORNER, pineCorner);

        // State 2: Loading state.
        JPanel loadingCard = new JPanel(new GridBagLayout());
        loadingCard.setBackground(ThemePalette.WARM_CREAM);
        loadingCard.setBorder(BorderFactory.createLineBorder(ThemePalette.WARM_PARCHMENT, 1));
        loadingLabel = new JLabel("Memuat data tachievement dari MySQL (dbecowarrior)...");
        loadingLabel.setFont(ThemePalette.FONT_BODY);
        loadingLabel.setForeground(ThemePalette.INK_MUTED);
        loadingCard.add(loadingLabel);

        // State 3: Empty state.
        JPanel emptyCard = new JPanel(new GridBagLayout());
        emptyCard.setBackground(ThemePalette.WARM_CREAM);
        emptyCard.setBorder(BorderFactory.createLineBorder(ThemePalette.WARM_PARCHMENT, 1));
        JLabel emptyText = new JLabel("<html><div style='text-align:center; width:400px;'>Belum ada data pemain di tabel tachievement.<br>Masukkan Username pada kartu di kiri lalu klik Play.</div></html>");
        emptyText.setFont(ThemePalette.FONT_BODY);
        emptyText.setForeground(ThemePalette.INK_MUTED);
        emptyCard.add(emptyText);

        // State 4: Database error state + tombol Coba Lagi.
        JPanel errorCard = new JPanel();
        errorCard.setLayout(new BoxLayout(errorCard, BoxLayout.Y_AXIS));
        errorCard.setBackground(ThemePalette.WARM_CREAM);
        errorCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.CORE_PYRO, 2),
            BorderFactory.createEmptyBorder(26, 20, 26, 20)
        ));
        errorDetailLabel = new JLabel("Koneksi ke basis data MySQL gagal.");
        errorDetailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        errorDetailLabel.setFont(ThemePalette.FONT_BODY);
        errorDetailLabel.setForeground(ThemePalette.CORE_PYRO);
        retryDbButton = createStyledButton("Coba Lagi", ThemePalette.CORE_HYDRO, Color.WHITE);
        retryDbButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        retryDbButton.addActionListener(e -> menuPresenter.loadAchievements());
        errorCard.add(Box.createVerticalGlue());
        errorCard.add(errorDetailLabel);
        errorCard.add(Box.createVerticalStrut(12));
        errorCard.add(retryDbButton);
        errorCard.add(Box.createVerticalGlue());

        tableStatePanel.add(tableScrollPane, TABLE_DATA);
        tableStatePanel.add(loadingCard, TABLE_LOADING);
        tableStatePanel.add(emptyCard, TABLE_EMPTY);
        tableStatePanel.add(errorCard, TABLE_ERROR);
        return tableStatePanel;
    }

    private void selectHighlightedTableRow() {
        int row = achievementTable.getSelectedRow();
        if (row >= 0) {
            Object nameVal = tableModel.getValueAt(row, 0);
            if (nameVal != null) {
                usernameValidationError = false;
                usernameField.setText(nameVal.toString());
                usernameField.setBorder(usernameNormalBorder);
            }
        }
    }

    private void onUsernameTextChanged() {
        usernameValidationError = false;
        if (!usernameField.hasFocus()) {
            usernameField.setBorder(usernameNormalBorder);
        }
        String typed = usernameField.getText().trim();
        highlightedUsername = typed;

        if (typed.isEmpty()) {
            feedbackLabel.setForeground(ThemePalette.INK_MUTED);
            feedbackLabel.setText("<html>Isi Username baru atau pilih baris dari papan peringkat.</html>");
        } else {
            Achievement matched = findCachedAchievement(typed);
            if (matched != null) {
                feedbackLabel.setForeground(ThemePalette.INK_PINE);
                feedbackLabel.setText(
                    "<html>Pangkat: <b>" + matched.getRankName() + "</b> | Subsidi awal: +"
                        + matched.getStartingCoinSubsidy() + " Coin</html>"
                );
            } else {
                feedbackLabel.setForeground(ThemePalette.INK_MUTED);
                feedbackLabel.setText("<html>Pemain baru (Recruit). Klik Play untuk memulai.</html>");
            }
        }
        if (achievementTable != null) {
            achievementTable.repaint();
        }
    }

    private Achievement findCachedAchievement(String username) {
        for (Achievement item : cachedAchievements) {
            if (item.getUsername() != null && item.getUsername().equalsIgnoreCase(username)) {
                return item;
            }
        }
        return null;
    }

    // Membuat tombol taktis di dalam kartu krem hangat dengan sorotan hover dan fokus keyboard #F5B041.
    private JButton createMenuCardButton(
        String text,
        Color baseColor,
        Color hoverColor,
        Color hoverBorderColor,
        Color fg,
        boolean primary
    ) {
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
                addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent e) {
                        repaint();
                    }

                    @Override
                    public void focusLost(FocusEvent e) {
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int radius = primary ? 10 : 8;

                g2.setColor(hovered ? hoverColor : baseColor);
                g2.fillRoundRect(1, 1, w - 3, h - 3, radius, radius);

                if (hasFocus()) {
                    g2.setColor(ThemePalette.ACCENT_AMBER);
                    g2.setStroke(new BasicStroke(2.6f));
                    g2.drawRoundRect(1, 1, w - 3, h - 3, radius, radius);
                } else {
                    g2.setColor(hovered ? hoverBorderColor : ThemePalette.INK_FOREST);
                    g2.setStroke(new BasicStroke(hovered ? 2.2f : 1.8f));
                    g2.drawRoundRect(1, 1, w - 3, h - 3, radius, radius);
                }

                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        int height = primary ? 46 : 40;
        btn.setPreferredSize(new Dimension(296, height));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        btn.setFont(primary ? new Font("Segoe UI", Font.BOLD, 15) : ThemePalette.FONT_BTN);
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
            BorderFactory.createLineBorder(ThemePalette.INK_FOREST, 1),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        );
        applyFocusRing(btn, normal);
        return btn;
    }

    // Memberikan garis bingkai fokus kontras (#F5B041) saat pengguna berpindah komponen memakai tombol Tab.
    private void applyFocusRing(JComponent comp, Border normalBorder) {
        comp.setBorder(normalBorder);
        Border focusedBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ThemePalette.ACCENT_AMBER, 2),
            BorderFactory.createEmptyBorder(5, 11, 5, 11)
        );
        comp.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                comp.setBorder(focusedBorder);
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
        dialog.setSize(560, 380);
        dialog.setLocationRelativeTo(this);

        JPanel body = new JPanel(new BorderLayout(10, 10));
        body.setBackground(ThemePalette.WARM_CREAM);
        body.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        JTextArea info = new JTextArea(
            "Eco Warrior: Forest Guardian\n\n" +
            "Kredit Aset Visual (assets/images/ & assets/maps/):\n" +
            "- Peta Tiled (.tmj): Sprout Lands (Cup Nooble) di-upscale 2x (32x32).\n" +
            "- Karakter 4 Arah  : Digenerate penulis via PixelLab (Komandan, Ranger, PyroRunner).\n" +
            "- Mesin/Bunker/Pohon: Digenerate penulis via skrip Python Pillow (Drone, Dozer, Meriam Garam, Bunker, Pohon 4 Tahap).\n" +
            "- Animasi Api      : sanctumpixel (pack_effect_fire_column).\n" +
            "- Animasi Air      : Pimen (Water Effect 2: WaterBall & Impact).\n\n" +
            "Kredit Aset Audio (assets/sounds/):\n" +
            "- BGM Menu         : Mixkit (Silent Descent: bgm_menu.wav).\n" +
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
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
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
        cachedAchievements.clear();
        tableModel.setRowCount(0);
        if (list == null || list.isEmpty()) {
            tableCards.show(tableStatePanel, TABLE_EMPTY);
            onUsernameTextChanged();
            return;
        }
        cachedAchievements.addAll(list);
        for (Achievement item : list) {
            tableModel.addRow(new Object[] {
                item.getUsername(),
                item.getAchievement(),
                item.getDestroyer(),
                item.getFire()
            });
        }
        tableCards.show(tableStatePanel, TABLE_DATA);
        onUsernameTextChanged();
    }

    // Menampilkan pesan error koneksi database lengkap dengan tombol Coba Lagi.
    @Override
    public void showDatabaseError(String errorMessage) {
        errorDetailLabel.setText("<html><div style='text-align:center; width:420px;'>" + errorMessage + "</div></html>");
        tableCards.show(tableStatePanel, TABLE_ERROR);
        feedbackLabel.setForeground(ThemePalette.CORE_PYRO);
        feedbackLabel.setText("<html>Basis data MySQL tidak dapat diakses.</html>");
    }

    // Menampilkan peringatan validasi jika username belum diisi lalu memfokuskan input kembali.
    @Override
    public void showValidationError(String errorMessage) {
        usernameValidationError = true;
        usernameField.setBorder(usernameErrorBorder);
        feedbackLabel.setForeground(ThemePalette.CORE_PYRO);
        feedbackLabel.setText("<html>" + errorMessage + "</html>");
        usernameField.requestFocusInWindow();
    }

    // Membuka layar Arena Permainan dan memulai Thread game loop untuk pemain yang dipilih.
    @Override
    public void openGameArena(Achievement activePlayer) {
        menuBackdrop.stopAmbientAnimation();
        usernameValidationError = false;
        usernameField.setBorder(usernameNormalBorder);
        feedbackLabel.setForeground(ThemePalette.INK_PINE);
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

    // Mencari file aset gambar dari direktori kerja src/ maupun root repositori.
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

    // Panel latar pemandangan hutan hijau cerah alami dengan bukit berlapis, pepohonan, dan markas Eco Bunker.
    private static final class ScenicMenuBackdrop extends JPanel {
        private BufferedImage customBg;
        private BufferedImage healthyTreeSprite;
        private BufferedImage bunkerEcoSprite;
        private final Timer ambientTimer;
        private double animTick = 0.0;

        ScenicMenuBackdrop() {
            setOpaque(true);
            loadBackdropSprites();
            ambientTimer = new Timer(45, e -> {
                animTick += 0.04;
                repaint();
            });
        }

        // Memuat sprite bunker_eco.png dan frame pohon sehat dari tree_states.png untuk sisi kanan bawah.
        private void loadBackdropSprites() {
            try {
                File bgFile = resolveAssetFile("assets/images/menu_bg.png");
                if (bgFile.exists() && bgFile.isFile()) {
                    customBg = ImageIO.read(bgFile);
                }
                File treeFile = resolveAssetFile("assets/images/tree_states.png");
                if (treeFile.exists() && treeFile.isFile()) {
                    BufferedImage treeSheet = ImageIO.read(treeFile);
                    if (treeSheet != null && treeSheet.getWidth() >= 64) {
                        int frameW = treeSheet.getWidth() / 4;
                        healthyTreeSprite = treeSheet.getSubimage(0, 0, frameW, treeSheet.getHeight());
                    }
                }
                File bunkerFile = resolveAssetFile("assets/images/bunker_eco.png");
                if (bunkerFile.exists() && bunkerFile.isFile()) {
                    bunkerEcoSprite = ImageIO.read(bunkerFile);
                }
            } catch (Exception ignored) {
            }
        }

        // Menyalakan animasi ambien ringan (awan dan rumput lembut) saat berada di Menu Utama.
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

            // 1. Langit mint hangat hutan siang (#CDECD8 -> #A8DFBA) sesuai UI.md.
            GradientPaint skyGrad = new GradientPaint(
                0, 0, ThemePalette.SUNLIT_MIST,
                0, (int) (h * 0.72), ThemePalette.MINT_CANOPY
            );
            g2.setPaint(skyGrad);
            g2.fillRect(0, 0, w, h);

            // 2. Cahaya matahari lembut di kanan atas menembus kanopi hutan.
            float sunX = w * 0.84f;
            float sunY = h * 0.14f;
            float sunRadius = Math.max(w, h) * 0.40f;
            RadialGradientPaint sunGlow = new RadialGradientPaint(
                new Point2D.Float(sunX, sunY),
                sunRadius,
                new float[] {0.0f, 0.30f, 0.70f, 1.0f},
                new Color[] {
                    new Color(0xFF, 0xFD, 0xE6, 220),
                    new Color(0xF5, 0xEC, 0xB8, 120),
                    new Color(0xCD, 0xEC, 0xD8, 45),
                    new Color(0xCD, 0xEC, 0xD8, 0)
                }
            );
            g2.setPaint(sunGlow);
            g2.fillRect(0, 0, w, h);

            // 3. Awan putih lembut bergerak perlahan melintasi langit mint.
            double cloudDrift = (animTick * 5.0) % (w + 320);
            g2.setColor(new Color(255, 255, 255, 138));
            drawCloud(g2, (int) ((w * 0.44 + cloudDrift * 0.30) % (w + 260)) - 130, (int) (h * 0.12), 1.08);
            drawCloud(g2, (int) ((w * 0.72 + cloudDrift * 0.20) % (w + 260)) - 130, (int) (h * 0.22), 0.82);

            // 4. Lapisan bukit & kanopi hijau cerah (#8BCF55 -> #4F9D48 -> #2B6834).
            drawHillLayer(g2, w, h, 0.62, 0.06, 0.4, ThemePalette.FOLIAGE_LIGHT);
            drawHillLayer(g2, w, h, 0.71, 0.055, 2.0, ThemePalette.FOLIAGE_MID);
            drawHillLayer(g2, w, h, 0.80, 0.045, 3.6, ThemePalette.FOLIAGE_DARK);

            // 5. Deretan kanopi pohon hutan, padang rumput depan, serta markas Eco Bunker & Pohon di kanan bawah.
            drawForestAndBaseScene(g2, w, h);

            // 6. Ranting kanopi hijau segar di sudut kanan atas dan partikel cahaya daun lembut.
            drawTopCanopyAccent(g2, w);
            drawSunlitPollen(g2, w, h);

            g2.dispose();
        }

        private void drawCoverImage(Graphics2D g2, BufferedImage img, int w, int h) {
            double scale = Math.max(w / (double) img.getWidth(), h / (double) img.getHeight());
            int dw = (int) Math.round(img.getWidth() * scale);
            int dh = (int) Math.round(img.getHeight() * scale);
            int dx = (w - dw) / 2;
            int dy = (h - dh) / 2;
            g2.drawImage(img, dx, dy, dw, dh, null);
        }

        private void drawCloud(Graphics2D g2, int x, int y, double s) {
            g2.fillOval(x, y, (int) (132 * s), (int) (34 * s));
            g2.fillOval(x + (int) (26 * s), y - (int) (14 * s), (int) (88 * s), (int) (36 * s));
            g2.fillOval(x + (int) (68 * s), y - (int) (6 * s), (int) (90 * s), (int) (30 * s));
        }

        private void drawHillLayer(Graphics2D g2, int w, int h, double baseYRatio, double ampRatio, double phase, Color color) {
            int points = 44;
            int[] xs = new int[points + 2];
            int[] ys = new int[points + 2];
            for (int i = 0; i < points; i++) {
                double t = i / (double) (points - 1);
                xs[i] = (int) Math.round(t * w);
                double wave = Math.sin(t * Math.PI * 2.3 + phase) * 0.65 + Math.cos(t * Math.PI * 4.1 + phase) * 0.35;
                ys[i] = (int) Math.round(h * (baseYRatio + wave * ampRatio));
            }
            xs[points] = w;
            ys[points] = h;
            xs[points + 1] = 0;
            ys[points + 1] = h;
            g2.setColor(color);
            g2.fillPolygon(xs, ys, points + 2);
        }

        private void drawForestAndBaseScene(Graphics2D g2, int w, int h) {
            int grassTop = (int) (h * 0.85);

            // Padang rumput depan dengan gradasi hijau cerah ke hijau hutan.
            GradientPaint meadow = new GradientPaint(0, grassTop, ThemePalette.FOLIAGE_MID, 0, h, ThemePalette.FOLIAGE_DARK);
            g2.setPaint(meadow);
            g2.fillRect(0, grassTop, w, h - grassTop);

            g2.setColor(ThemePalette.DEEP_PINE);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawLine(0, grassTop, w, grassTop);

            // Gambar sprite tree_states.png (kondisi sehat) dan bunker_eco.png di sisi kanan bawah dengan Nearest-Neighbor.
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            int bunkerSize = Math.max(120, Math.min(156, h / 4));
            int bunkerX = w - bunkerSize - 56;
            int bunkerY = grassTop - bunkerSize + 24;

            if (healthyTreeSprite != null) {
                int treeSize = Math.max(76, Math.min(96, h / 7));
                int[] treePositions = {
                    Math.max(400, (int) (w * 0.42)),
                    Math.max(470, (int) (w * 0.49)),
                    bunkerX - treeSize - 12,
                    w - treeSize - 14
                };
                for (int i = 0; i < treePositions.length; i++) {
                    int tx = treePositions[i];
                    int ty = grassTop - treeSize + 10 + (i % 2) * 4;
                    if (tx > 370 && tx + treeSize <= w) {
                        g2.drawImage(healthyTreeSprite, tx, ty, treeSize, treeSize, null);
                    }
                }
            }

            if (bunkerEcoSprite != null && bunkerX > 380) {
                g2.setColor(new Color(0x17, 0x26, 0x1C, 55));
                g2.fillOval(bunkerX + 10, bunkerY + bunkerSize - 16, bunkerSize - 20, 16);
                g2.drawImage(bunkerEcoSprite, bunkerX, bunkerY, bunkerSize, bunkerSize, null);
            }

            // Helaian rumput depan yang bergoyang lembut mengikuti angin.
            g2.setStroke(new BasicStroke(2.2f));
            for (int x = 370; x < w; x += 15) {
                double sway = Math.sin(animTick * 1.6 + x * 0.05) * 4.0;
                int bladeH = 14 + (x * 13) % 20;
                g2.setColor((x % 30 == 0) ? ThemePalette.FOLIAGE_LIGHT : ThemePalette.CORE_FOREST);
                g2.drawLine(x, h, (int) (x + sway), h - bladeH);
            }
        }

        private void drawTopCanopyAccent(Graphics2D g2, int w) {
            g2.setColor(new Color(0x2B, 0x68, 0x34, 210));
            for (int i = 0; i < 7; i++) {
                int lx = w - 40 - i * 34;
                int ly = -14 + (i % 3) * 12;
                g2.fillOval(lx, ly, 58, 34);
            }
            g2.setColor(new Color(0x4F, 0x9D, 0x48, 195));
            for (int i = 0; i < 5; i++) {
                int lx = w - 62 - i * 40;
                int ly = 2 + (i % 2) * 14;
                g2.fillOval(lx, ly, 44, 26);
            }
        }

        private void drawSunlitPollen(Graphics2D g2, int w, int h) {
            for (int i = 0; i < 12; i++) {
                double px = 390 + ((i * 97 + animTick * (8 + (i % 4) * 2)) % Math.max(200, w - 410));
                double py = h * (0.22 + (i % 6) * 0.10) + Math.sin(animTick * 1.2 + i) * 10.0;
                int alpha = 95 + (int) (Math.sin(animTick * 2.0 + i * 1.5) * 50);
                int r = 3 + (i % 2);
                g2.setColor(new Color(0xFF, 0xFA, 0xD2, Math.max(40, Math.min(185, alpha))));
                g2.fillOval((int) px, (int) py, r, r);
            }
        }
    }
}
