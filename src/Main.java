/*
 * Saya Muhammad Zidan Mirza Fedrieka sebagai manusia yang berTuhan, saya mengerjakan evaluasi
 * Tugas Masa Depan dalam mata kuliah Desain dan Pemrograman Berorientasi Objek
 * untuk keberkahanNya maka saya tidak melakukan kecurangan seperti yang telah dispesifikasikan. Aamiin.
 */

import javax.swing.SwingUtilities;
import view.TampilMenu;

// Kelas Main memanggil modul View sebagai tampilan awal aplikasi desktop.
public class Main {
    public static void main(String[] args) {
        // Jalankan pembuatan antarmuka Swing di Event Dispatch Thread agar thread-safe.
        SwingUtilities.invokeLater(() -> {
            TampilMenu menu = new TampilMenu();
            menu.tampil();
        });
    }
}
