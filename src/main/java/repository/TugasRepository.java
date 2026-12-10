package repository;

import model.Tugas;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TugasRepository {
    public static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final DatabaseManager dbManager;

    public TugasRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Tugas> ambilSemuaDenganBiaya() {
        List<Tugas> daftar = new ArrayList<>();
        String sql = """
                SELECT t.id, t.judul, t.mata_kuliah, t.tenggat, t.prioritas, t.selesai,
                       COALESCE(SUM(CASE WHEN k.jenis = 'PENGELUARAN' THEN tr.jumlah ELSE 0 END), 0) AS total_biaya
                FROM tugas t
                LEFT JOIN transaksi tr ON tr.tugas_id = t.id
                LEFT JOIN kategori k ON tr.kategori_id = k.id
                GROUP BY t.id, t.judul, t.mata_kuliah, t.tenggat, t.prioritas, t.selesai
                ORDER BY t.selesai ASC, t.tenggat ASC
                """;

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Tugas tugas = new Tugas(
                        rs.getInt("id"),
                        rs.getString("judul"),
                        rs.getString("mata_kuliah"),
                        LocalDateTime.parse(rs.getString("tenggat"), FORMAT_WAKTU),
                        rs.getString("prioritas"),
                        rs.getInt("selesai") == 1
                );
                tugas.setTotalBiaya(rs.getLong("total_biaya"));
                daftar.add(tugas);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat data tugas.", e);
        }
        return daftar;
    }

    public Tugas simpan(Tugas tugas) {
        String sql = "INSERT INTO tugas (judul, mata_kuliah, tenggat, prioritas, selesai) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tugas.getJudul().trim());
            ps.setString(2, tugas.getMataKuliah().trim());
            ps.setString(3, tugas.getTenggat().format(FORMAT_WAKTU));
            ps.setString(4, tugas.getPrioritas());
            ps.setInt(5, tugas.isSelesai() ? 1 : 0);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    tugas.setId(keys.getInt(1));
                }
            }
            return tugas;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan data tugas.", e);
        }
    }

    public void perbarui(Tugas tugas) {
        String sql = "UPDATE tugas SET judul = ?, mata_kuliah = ?, tenggat = ?, prioritas = ?, selesai = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tugas.getJudul().trim());
            ps.setString(2, tugas.getMataKuliah().trim());
            ps.setString(3, tugas.getTenggat().format(FORMAT_WAKTU));
            ps.setString(4, tugas.getPrioritas());
            ps.setInt(5, tugas.isSelesai() ? 1 : 0);
            ps.setInt(6, tugas.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui data tugas.", e);
        }
    }

    public void tandaiSelesai(int id, boolean selesai) {
        String sql = "UPDATE tugas SET selesai = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selesai ? 1 : 0);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengubah status selesai tugas.", e);
        }
    }

    public void hapus(int id) {
        String sql = "DELETE FROM tugas WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus data tugas.", e);
        }
    }
}
