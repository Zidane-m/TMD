package view;

import java.awt.Color;
import java.awt.Font;

// Menyimpan palet warna terverifikasi kontras WCAG AA dan jenis huruf agar tampilan seragam.
public final class ThemePalette {
    // Warna netral untuk latar jendela, permukaan panel, dan dasar rumput arena.
    public static final Color BG_MEADOW = new Color(0xF4, 0xF7, 0xF2);
    public static final Color SURFACE_SAGE = new Color(0xE4, 0xEC, 0xE0);
    public static final Color ARENA_GRASS = new Color(0xDF, 0xEA, 0xD8);

    // Warna teks gelap dan garis batas agar mudah dibaca di atas latar terang.
    public static final Color INK_FOREST = new Color(0x17, 0x26, 0x1C);
    public static final Color INK_MUTED = new Color(0x3D, 0x52, 0x42);
    public static final Color BORDER_SAGE = new Color(0x4A, 0x5D, 0x4E);

    // Tiga warna inti (hutan, air, api), satu warna aksen amber, dan warna gelap bunker musuh.
    public static final Color CORE_FOREST = new Color(0x21, 0x5E, 0x3C);
    public static final Color CORE_HYDRO = new Color(0x15, 0x65, 0xA8);
    public static final Color CORE_PYRO = new Color(0xB9, 0x38, 0x15);
    public static final Color ACCENT_AMBER = new Color(0xF5, 0xB0, 0x41);
    public static final Color BUNKER_DARK = new Color(0x26, 0x2A, 0x2C);

    // Palet khusus sidebar gelap transparan dan kartu leaderboard pada Main Menu sinematik.
    public static final Color MENU_RAIL_BG = new Color(0x13, 0x1C, 0x17, 234);
    public static final Color MENU_CARD_BG = new Color(0x14, 0x20, 0x19, 214);
    public static final Color MENU_ROW_DARK = new Color(0x18, 0x26, 0x1E);
    public static final Color MENU_ROW_ALT = new Color(0x1E, 0x2F, 0x25);
    public static final Color MENU_HEADER_BG = new Color(0x10, 0x1B, 0x14);
    public static final Color MENU_TEXT_LIGHT = new Color(0xF4, 0xF7, 0xF2);
    public static final Color MENU_TEXT_MUTED = new Color(0xB8, 0xCE, 0xBC);
    public static final Color MENU_GOLD = new Color(0xF6, 0xC6, 0x5B);
    public static final Color MENU_BTN_PRIMARY = new Color(0x23, 0x7A, 0x4B);
    public static final Color MENU_BTN_PRIMARY_HOVER = new Color(0x2C, 0x94, 0x5C);
    public static final Color MENU_BTN_DARK = new Color(0x2A, 0x38, 0x30);
    public static final Color MENU_BTN_DARK_HOVER = new Color(0x38, 0x4B, 0x40);
    public static final Color MENU_BTN_DANGER = new Color(0x52, 0x29, 0x25);
    public static final Color MENU_BTN_DANGER_HOVER = new Color(0x73, 0x35, 0x2F);

    // Jenis huruf antarmuka dan font angka lebar tetap khusus untuk HUD live skor.
    public static final Font FONT_HERO = new Font("Georgia", Font.BOLD, 34);
    public static final Font FONT_HERO_SUB = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 26);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BTN = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_HUD_NUM = new Font("Consolas", Font.BOLD, 13);

    // Konstruktor privat agar kelas utilitas konstanta tidak diinstansiasi.
    private ThemePalette() {
    }
}
