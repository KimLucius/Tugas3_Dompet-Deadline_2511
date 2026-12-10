package repository;

import model.Transaksi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TransaksiRepository {
    public static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final DatabaseManager dbManager;

    public TransaksiRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Transaksi> ambilSemua() {
        List<Transaksi> daftar = new ArrayList<>();
        String sql = """
                SELECT tr.id, tr.tanggal, tr.jumlah, tr.kategori_id,
                       k.nama AS nama_kategori, k.jenis AS jenis_kategori,
                       tr.tugas_id, tg.judul AS judul_tugas, tr.catatan
                FROM transaksi tr
                JOIN kategori k ON tr.kategori_id = k.id
                LEFT JOIN tugas tg ON tr.tugas_id = tg.id
                ORDER BY tr.tanggal DESC, tr.id DESC
                """;

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Transaksi tr = new Transaksi();
                tr.setId(rs.getInt("id"));
                tr.setTanggal(LocalDate.parse(rs.getString("tanggal"), FORMAT_TANGGAL));
                tr.setJumlah(rs.getLong("jumlah"));
                tr.setKategoriId(rs.getInt("kategori_id"));
                tr.setNamaKategori(rs.getString("nama_kategori"));
                tr.setJenisKategori(rs.getString("jenis_kategori"));

                int tugasId = rs.getInt("tugas_id");
                if (rs.wasNull()) {
                    tr.setTugasId(null);
                    tr.setJudulTugas("-");
                } else {
                    tr.setTugasId(tugasId);
                    tr.setJudulTugas(rs.getString("judul_tugas"));
                }

                tr.setCatatan(rs.getString("catatan") == null ? "" : rs.getString("catatan"));
                daftar.add(tr);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat data transaksi.", e);
        }
        return daftar;
    }

    public Transaksi simpan(Transaksi transaksi) {
        String sql = "INSERT INTO transaksi (tanggal, jumlah, kategori_id, tugas_id, catatan) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, transaksi.getTanggal().format(FORMAT_TANGGAL));
            ps.setLong(2, transaksi.getJumlah());
            ps.setInt(3, transaksi.getKategoriId());
            if (transaksi.getTugasId() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, transaksi.getTugasId());
            }
            ps.setString(5, transaksi.getCatatan() == null ? "" : transaksi.getCatatan().trim());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    transaksi.setId(keys.getInt(1));
                }
            }
            return transaksi;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan transaksi.", e);
        }
    }

    public void perbarui(Transaksi transaksi) {
        String sql = "UPDATE transaksi SET tanggal = ?, jumlah = ?, kategori_id = ?, tugas_id = ?, catatan = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transaksi.getTanggal().format(FORMAT_TANGGAL));
            ps.setLong(2, transaksi.getJumlah());
            ps.setInt(3, transaksi.getKategoriId());
            if (transaksi.getTugasId() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, transaksi.getTugasId());
            }
            ps.setString(5, transaksi.getCatatan() == null ? "" : transaksi.getCatatan().trim());
            ps.setInt(6, transaksi.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui transaksi.", e);
        }
    }

    public void hapus(int id) {
        String sql = "DELETE FROM transaksi WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus transaksi.", e);
        }
    }
}
