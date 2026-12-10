package presenter;

import java.sql.SQLException;
import java.util.List;
import model.Achievement;
import model.TabelAchievement;

// Menjembatani TampilMenu dengan TabelAchievement tanpa membuka akses SQL ke lapisan View.
public class ProsesAchievement implements KontrakPresenter.MenuPresenter {
    private final KontrakView.MenuView menuView;

    // Menyimpan referensi MenuView agar hasil query atau pesan error bisa ditampilkan ke layar.
    public ProsesAchievement(KontrakView.MenuView menuView) {
        this.menuView = menuView;
    }

    // Mengambil seluruh baris tabel tachievement saat menu tampil atau saat tombol coba ulang diklik.
    @Override
    public void loadAchievements() {
        menuView.showLoading("Memuat data tachievement dari basis data MySQL...");
        TabelAchievement tabel = null;
        try {
            tabel = new TabelAchievement();
            List<Achievement> list = tabel.getAllAchievements();
            menuView.showAchievements(list);
        } catch (SQLException e) {
            menuView.showDatabaseError(
                "Gagal terhubung ke basis data MySQL (dbecowarrior). Pastikan server MySQL aktif. Detail: " + e.getMessage()
            );
        } finally {
            closeQuietly(tabel);
        }
    }

    // Memvalidasi username saat Play diklik, menyimpan jika baru, lalu membuka Arena Permainan.
    @Override
    public void onPlayClicked(String rawUsername) {
        String username = (rawUsername == null) ? "" : rawUsername.trim();
        if (username.isEmpty()) {
            menuView.showValidationError("Username wajib diisi sebelum memulai permainan.");
            return;
        }
        if (username.length() > 50) {
            menuView.showValidationError("Username maksimal 50 karakter.");
            return;
        }

        TabelAchievement tabel = null;
        try {
            tabel = new TabelAchievement();
            Achievement player = tabel.registerOrGetOnPlay(username);
            menuView.openGameArena(player);
        } catch (SQLException e) {
            menuView.showDatabaseError(
                "Gagal menyimpan atau mengambil data pemain dari MySQL: " + e.getMessage()
            );
        } finally {
            closeQuietly(tabel);
        }
    }

    // Meneruskan perintah keluar aplikasi tanpa menyimpan username jika Play tidak ditekan.
    @Override
    public void onQuitClicked() {
        menuView.closeApplication();
    }

    // Menutup koneksi database dengan aman agar tidak meninggalkan koneksi menggantung.
    private void closeQuietly(TabelAchievement tabel) {
        if (tabel != null) {
            try {
                tabel.closeConnection();
            } catch (SQLException ignored) {
            }
        }
    }
}
