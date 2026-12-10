package view;

import java.awt.Color;
import java.awt.Font;

// Menyimpan palet warna terverifikasi kontras WCAG AA dan jenis huruf agar tampilan seragam.
public final class ThemePalette {
    // Warna netral untuk latar jendela, kartu krem hangat, permukaan panel, dan dasar rumput arena.
    public static final Color BG_MEADOW = new Color(0xF4, 0xF7, 0xF2);
    public static final Color WARM_CREAM = new Color(0xFA, 0xF5, 0xE8);
    public static final Color WARM_PARCHMENT = new Color(0xD5, 0xC8, 0xA9);
    public static final Color SURFACE_SAGE = new Color(0xE4, 0xEC, 0xE0);
    public static final Color ARENA_GRASS = new Color(0xDF, 0xEA, 0xD8);

    // Palet lanskap hutan hijau cerah untuk latar belakang Menu Utama.
    public static final Color SUNLIT_MIST = new Color(0xCD, 0xEC, 0xD8);
    public static final Color MINT_CANOPY = new Color(0xA8, 0xDF, 0xBA);
    public static final Color FOLIAGE_LIGHT = new Color(0x8B, 0xCF, 0x55);
    public static final Color FOLIAGE_MID = new Color(0x4F, 0x9D, 0x48);
    public static final Color FOLIAGE_DARK = new Color(0x2B, 0x68, 0x34);
    public static final Color DEEP_PINE = new Color(0x1E, 0x3F, 0x2B);
    public static final Color SOFT_MEADOW = new Color(0x86, 0xBC, 0x86);
    public static final Color MEADOW_ACTIVE = new Color(0x2E, 0x7D, 0x4A);

    // Warna teks gelap dan garis batas agar mudah dibaca di atas kartu krem dan latar terang.
    public static final Color INK_FOREST = new Color(0x17, 0x26, 0x1C);
    public static final Color INK_PINE = new Color(0x1F, 0x4A, 0x2E);
    public static final Color INK_MUTED = new Color(0x3D, 0x52, 0x42);
    public static final Color BORDER_SAGE = new Color(0x4A, 0x5D, 0x4E);

    // Tiga warna inti (hutan, air, api), satu warna aksen amber, dan warna gelap bunker musuh.
    public static final Color CORE_FOREST = new Color(0x21, 0x5E, 0x3C);
    public static final Color CORE_HYDRO = new Color(0x15, 0x65, 0xA8);
    public static final Color CORE_HYDRO_HOVER = new Color(0x1E, 0x78, 0xC2);
    public static final Color CORE_PYRO = new Color(0xB9, 0x38, 0x15);
    public static final Color CORE_PYRO_HOVER = new Color(0x98, 0x2B, 0x0E);
    public static final Color ACCENT_AMBER = new Color(0xF5, 0xB0, 0x41);
    public static final Color BUNKER_DARK = new Color(0x26, 0x2A, 0x2C);

    // Palet kartu menu krem hangat dan tabel peringkat bergaya hutan cerah (UI.md).
    public static final Color MENU_RAIL_BG = WARM_CREAM;
    public static final Color MENU_CARD_BG = WARM_CREAM;
    public static final Color MENU_ROW_DARK = WARM_CREAM;
    public static final Color MENU_ROW_ALT = SURFACE_SAGE;
    public static final Color MENU_HEADER_BG = DEEP_PINE;
    public static final Color MENU_TEXT_LIGHT = WARM_CREAM;
    public static final Color MENU_TEXT_MUTED = INK_MUTED;
    public static final Color MENU_GOLD = ACCENT_AMBER;
    public static final Color MENU_BTN_PRIMARY = CORE_FOREST;
    public static final Color MENU_BTN_PRIMARY_HOVER = MEADOW_ACTIVE;
    public static final Color MENU_BTN_DARK = SURFACE_SAGE;
    public static final Color MENU_BTN_DARK_HOVER = SOFT_MEADOW;
    public static final Color MENU_BTN_DANGER = CORE_PYRO;
    public static final Color MENU_BTN_DANGER_HOVER = CORE_PYRO_HOVER;

    // Jenis huruf antarmuka dan font angka lebar tetap khusus untuk HUD live skor dan angka tabel.
    public static final Font FONT_HERO = new Font("Georgia", Font.BOLD, 34);
    public static final Font FONT_HERO_SUB = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 26);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BTN = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_HUD_NUM = new Font("Consolas", Font.BOLD, 13);
    public static final Font FONT_TABLE_NUM = new Font("Consolas", Font.BOLD, 13);

    // Konstruktor privat agar kelas utilitas konstanta tidak diinstansiasi.
    private ThemePalette() {
    }
}
