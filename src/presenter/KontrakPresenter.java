package presenter;

import model.Achievement;

// Mendefinisikan perintah pengguna yang diproses oleh logika bisnis di paket presenter.
public interface KontrakPresenter {

    // Kontrak aksi pada layar Menu Utama (muat data, mulai game saat klik Play, dan keluar).
    interface MenuPresenter {
        void loadAchievements();
        void onPlayClicked(String rawUsername);
        void onQuitClicked();
    }

    // Kontrak aksi selama di Arena Permainan (komandan WASD, klik bidik, rally, summon, hujan [E], toko wave, Space).
    interface GamePresenter {
        void startGame(Achievement playerData, int arenaWidth, int arenaHeight);
        void setCommanderMoveInput(boolean up, boolean down, boolean left, boolean right);
        void handleMouseTargetClick(int mouseX, int mouseY);
        void handleRightClickRally(int mouseX, int mouseY);
        void summonUnit(int unitCode);
        void triggerRainSkill();
        void buyWaveUpgrade(int upgradeCode);
        void startNextWave();
        void stopGameAndSave();
    }
}
