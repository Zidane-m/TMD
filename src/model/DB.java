package model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Mengatur pembukaan koneksi, eksekusi query SQL, dan penutupan resource JDBC.
public class DB {
    private static final String CONN_URL =
        "jdbc:mysql://localhost:3306/dbecowarrior?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    protected Connection conn;
    protected Statement stmt;
    protected ResultSet rs;

    // Membuka koneksi ke MySQL lokal dan menyiapkan statement awal.
    public DB() throws SQLException {
        // Muat driver MySQL Connector/J secara eksplisit untuk kompatibilitas kompilasi manual CLI.
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL Connector/J tidak ditemukan di classpath lib/.", e);
        }
        this.conn = DriverManager.getConnection(CONN_URL, DB_USER, DB_PASS);
        this.stmt = this.conn.createStatement();
    }

    // Menjalankan query SELECT dan menyimpan hasilnya ke atribut rs.
    public void createQuery(String query) throws SQLException {
        this.rs = this.stmt.executeQuery(query);
    }

    // Menjalankan query INSERT, UPDATE, atau DELETE dan mengembalikan jumlah baris terdampak.
    public int createUpdate(String query) throws SQLException {
        return this.stmt.executeUpdate(query);
    }

    // Mengambil objek ResultSet hasil query SELECT terakhir.
    public ResultSet getResult() {
        return this.rs;
    }

    // Mengembalikan objek koneksi JDBC agar kelas turunan dapat membuat PreparedStatement.
    public Connection getConnection() {
        return this.conn;
    }

    // Menutup ResultSet jika masih terbuka setelah data selesai dibaca.
    public void closeResult() throws SQLException {
        if (this.rs != null) {
            this.rs.close();
            this.rs = null;
        }
    }

    // Menutup seluruh resource database (ResultSet, Statement, dan Connection) secara berurutan.
    public void closeConnection() throws SQLException {
        if (this.rs != null) {
            this.rs.close();
            this.rs = null;
        }
        if (this.stmt != null) {
            this.stmt.close();
            this.stmt = null;
        }
        if (this.conn != null) {
            this.conn.close();
            this.conn = null;
        }
    }
}
