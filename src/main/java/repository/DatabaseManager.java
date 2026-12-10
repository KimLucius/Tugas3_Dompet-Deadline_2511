package repository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String FOLDER_APP = ".dompet-deadline";
    private static final String NAMA_DB = "dompet_deadline.db";
    private final String jdbcUrl;

    public DatabaseManager() {
        this.jdbcUrl = bangunDefaultJdbcUrl();
    }

    public DatabaseManager(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    private String bangunDefaultJdbcUrl() {
        try {
            String userHome = System.getProperty("user.home");
            Path folderDb = Paths.get(userHome, FOLDER_APP);
            if (!Files.exists(folderDb)) {
                Files.createDirectories(folderDb);
            }
            Path fileDb = folderDb.resolve(NAMA_DB);
            return "jdbc:sqlite:" + fileDb.toAbsolutePath();
        } catch (Exception e) {
            throw new IllegalStateException("Gagal menyiapkan direktori database pengguna.", e);
        }
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public void inisialisasiSkema() {
        String sqlKategori = """
                CREATE TABLE IF NOT EXISTS kategori (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nama TEXT NOT NULL UNIQUE,
                    jenis TEXT NOT NULL CHECK(jenis IN ('PEMASUKAN', 'PENGELUARAN'))
                );
                """;

        String sqlTugas = """
                CREATE TABLE IF NOT EXISTS tugas (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    judul TEXT NOT NULL,
                    mata_kuliah TEXT NOT NULL,
                    tenggat TEXT NOT NULL,
                    prioritas TEXT NOT NULL CHECK(prioritas IN ('TINGGI', 'SEDANG', 'RENDAH')),
                    selesai INTEGER NOT NULL DEFAULT 0
                );
                """;

        String sqlTransaksi = """
                CREATE TABLE IF NOT EXISTS transaksi (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    tanggal TEXT NOT NULL,
                    jumlah INTEGER NOT NULL CHECK(jumlah > 0),
                    kategori_id INTEGER NOT NULL,
                    tugas_id INTEGER NULL,
                    catatan TEXT,
                    FOREIGN KEY (kategori_id) REFERENCES kategori(id) ON DELETE RESTRICT,
                    FOREIGN KEY (tugas_id) REFERENCES tugas(id) ON DELETE SET NULL
                );
                """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sqlKategori);
            stmt.execute(sqlTugas);
            stmt.execute(sqlTransaksi);
            isiKategoriBawaan(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menginisialisasi skema database SQLite.", e);
        }
    }

    private void isiKategoriBawaan(Connection conn) throws SQLException {
        String cekSql = "SELECT COUNT(*) FROM kategori";
        try (PreparedStatement ps = conn.prepareStatement(cekSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String insertSql = "INSERT INTO kategori (nama, jenis) VALUES (?, ?)";
        String[][] bawaan = {
                {"Uang Saku", "PEMASUKAN"},
                {"Beasiswa / Honor", "PEMASUKAN"},
                {"Makan & Minum", "PENGELUARAN"},
                {"Cetak & Fotokopi", "PENGELUARAN"},
                {"Kuota & Internet", "PENGELUARAN"},
                {"Transportasi", "PENGELUARAN"},
                {"Perlengkapan Kuliah", "PENGELUARAN"}
        };

        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            for (String[] item : bawaan) {
                ps.setString(1, item[0]);
                ps.setString(2, item[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
