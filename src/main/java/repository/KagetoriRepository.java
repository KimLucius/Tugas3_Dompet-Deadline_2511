package repository;

import model.Kategori;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class KategoriRepository {
    private final DatabaseManager dbManager;

    public KategoriRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Kategori> ambilSemua() {
        List<Kategori> daftar = new ArrayList<>();
        String sql = "SELECT id, nama, jenis FROM kategori ORDER BY jenis ASC, nama ASC";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(new Kategori(
                        rs.getInt("id"),
                        rs.getString("nama"),
                        rs.getString("jenis")
                ));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat data kategori.", e);
        }
        return daftar;
    }

    public Kategori simpan(Kategori kategori) {
        String sql = "INSERT INTO kategori (nama, jenis) VALUES (?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, kategori.getNama().trim());
            ps.setString(2, kategori.getJenis());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    kategori.setId(keys.getInt(1));
                }
            }
            return kategori;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                throw new IllegalArgumentException("Nama kategori sudah terdaftar.");
            }
            throw new IllegalStateException("Gagal menyimpan kategori baru.", e);
        }
    }

    public void hapus(int id) {
        String sql = "DELETE FROM kategori WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Kategori tidak dapat dihapus karena masih dipakai oleh transaksi.", e);
        }
    }
}
