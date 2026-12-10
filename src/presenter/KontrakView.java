package presenter;

import java.util.List;
import model.Achievement;

// Mendefinisikan metode pembaruan tampilan yang wajib diimplementasikan oleh kelas di paket view.
public interface KontrakView {

    // Kontrak tampilan layar Menu Utama dan tabel tachievement.
    interface MenuView {
        void showLoading(String message);
        void showAchievements(List<Achievement> list);
        void showDatabaseError(String errorMessage);
        void showValidationError(String errorMessage);
        void openGameArena(Achievement activePlayer);
        void closeApplication();
    }

    // Kontrak tampilan Arena Permainan untuk menggambar frame, memutar SFX, dan keluar ke menu.
    interface GameView {
        void renderFrame(GameSnapshot snapshot);
        void playShootSfx();
        void playFireOutSfx();
        void playDestroyerHitSfx();
        void playGameOverSfx();
        void onGameFinished(int addedDestroyer, int addedFire, int addedAchievement, boolean isGameOver, String dbWarning);
    }
}
