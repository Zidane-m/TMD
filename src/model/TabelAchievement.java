package model;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Mewarisi DB untuk menjalankan operasi tabel tachievement secara aman dengan PreparedStatement.
public class TabelAchievement extends DB {

    // Membuka koneksi database melalui konstruktor kelas induk DB.
    public TabelAchievement() throws SQLException {
        super();
    }

    // Mengambil seluruh data pemain terurut dari skor achievement tertinggi untuk tabel menu awal.
    public List<Achievement> getAllAchievements() throws SQLException {
        List<Achievement> list = new ArrayList<>();
        String sql = "SELECT username, destroyer, fire, achievement FROM tachievement ORDER BY achievement DESC, username ASC";
        createQuery(sql);
        ResultSet result = getResult();
        while (result != null && result.next()) {
            list.add(new Achievement(
                result.getString("username"),
                result.getInt("destroyer"),
                result.getInt("fire"),
                result.getInt("achievement")
            ));
        }
        closeResult();
        return list;
    }

    // Mencari data satu pemain berdasarkan username; mengembalikan null jika belum terdaftar.
    public Achievement findByUsername(String username) throws SQLException {
        String sql = "SELECT username, destroyer, fire, achievement FROM tachievement WHERE username = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet result = ps.executeQuery()) {
                if (result.next()) {
                    return new Achievement(
                        result.getString("username"),
                        result.getInt("destroyer"),
                        result.getInt("fire"),
                        result.getInt("achievement")
                    );
                }
            }
        }
        return null;
    }

    // Username baru hanya disimpan saat pemain benar-benar menekan Play; jika sudah ada, ambil skor lamanya.
    public Achievement registerOrGetOnPlay(String username) throws SQLException {
        Achievement existing = findByUsername(username);
        if (existing != null) {
            return existing;
        }

        String insertSql = "INSERT INTO tachievement (username, destroyer, fire, achievement) VALUES (?, 0, 0, 0)";
        try (PreparedStatement ps = getConnection().prepareStatement(insertSql)) {
            ps.setString(1, username);
            ps.executeUpdate();
        }
        return new Achievement(username, 0, 0, 0);
    }

    // Menambahkan perolehan skor sesi ke total nilai lama pemain agar progres terus terakumulasi.
    public void addSessionResult(String username, int addDestroyer, int addFire, int addAchievement) throws SQLException {
        String updateSql = "UPDATE tachievement SET destroyer = destroyer + ?, fire = fire + ?, achievement = achievement + ? WHERE username = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(updateSql)) {
            ps.setInt(1, addDestroyer);
            ps.setInt(2, addFire);
            ps.setInt(3, addAchievement);
            ps.setString(4, username);
            ps.executeUpdate();
        }
    }
}
