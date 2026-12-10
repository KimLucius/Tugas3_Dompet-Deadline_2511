package service;

import model.Kategori;
import model.Transaksi;
import model.Tugas;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.DatabaseManager;
import repository.KategoriRepository;
import repository.TransaksiRepository;
import repository.TugasRepository;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DompetDeadlineServiceTest {
    @TempDir
    Path tempDir;

    private DompetDeadlineService service;

    @BeforeEach
    void setUp() {
        Path dbFile = tempDir.resolve("test_dompet_deadline.db");
        DatabaseManager dbManager = new DatabaseManager("jdbc:sqlite:" + dbFile.toAbsolutePath());
        dbManager.inisialisasiSkema();

        service = new DompetDeadlineService(
                new KategoriRepository(dbManager),
                new TugasRepository(dbManager),
                new TransaksiRepository(dbManager)
        );
    }

    @Test
    void testHitungSisaUangBulanBerjalan() {
        List<Kategori> kategori = service.ambilSemuaKategori();
        int idPemasukan = kategori.stream()
                .filter(k -> "PEMASUKAN".equals(k.getJenis()))
                .findFirst().orElseThrow().getId();
        int idPengeluaran = kategori.stream()
                .filter(k -> "PENGELUARAN".equals(k.getJenis()))
                .findFirst().orElseThrow().getId();

        YearMonth bulanUji = YearMonth.of(2026, 12);
        service.tambahTransaksi(new Transaksi(LocalDate.of(2026, 12, 1), 1_500_000L, idPemasukan, null, "Uang bulanan"));
        service.tambahTransaksi(new Transaksi(LocalDate.of(2026, 12, 5), 350_000L, idPengeluaran, null, "Makan"));
        service.tambahTransaksi(new Transaksi(LocalDate.of(2026, 11, 28), 500_000L, idPengeluaran, null, "Bulan lalu"));

        List<Transaksi> semua = service.ambilSemuaTransaksi();
        long sisa = service.hitungSisaUangBulan(semua, bulanUji);
        assertEquals(1_150_000L, sisa);
    }

    @Test
    void testTotalBiayaTugasAktifDanRelasiTransaksi() {
        Tugas tugasAktif = service.tambahTugas(new Tugas(
                "Laporan Praktikum PBO", "PBO", LocalDateTime.now().plusDays(2), "TINGGI", false
        ));
        Tugas tugasSelesai = service.tambahTugas(new Tugas(
                "Makalah Basis Data", "Basis Data", LocalDateTime.now().minusDays(1), "SEDANG", true
        ));

        int idPengeluaran = service.ambilSemuaKategori().stream()
                .filter(k -> "PENGELUARAN".equals(k.getJenis()))
                .findFirst().orElseThrow().getId();

        service.tambahTransaksi(new Transaksi(LocalDate.now(), 25_000L, idPengeluaran, tugasAktif.getId(), "Jilid laporan"));
        service.tambahTransaksi(new Transaksi(LocalDate.now(), 15_000L, idPengeluaran, tugasAktif.getId(), "Print warna"));
        service.tambahTransaksi(new Transaksi(LocalDate.now(), 40_000L, idPengeluaran, tugasSelesai.getId(), "Print makalah"));

        List<Tugas> daftarTugas = service.ambilSemuaTugas();
        long totalAktif = service.hitungTotalBiayaTugasAktif(daftarTugas);
        assertEquals(40_000L, totalAktif);

        Map<String, Long> perKategori = service.hitungPengeluaranPerKategori(
                service.ambilSemuaTransaksi(), YearMonth.now()
        );
        long totalKategori = perKategori.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(80_000L, totalKategori);
    }

    @Test
    void testCariTugasMendesakDalam24Jam() {
        LocalDateTime sekarang = LocalDateTime.of(2026, 12, 10, 10, 0);

        service.tambahTugas(new Tugas("Kuis PBO", "PBO", sekarang.plusHours(6), "TINGGI", false));
        service.tambahTugas(new Tugas("Proyek Akhir", "PBO", sekarang.plusHours(30), "TINGGI", false));
        service.tambahTugas(new Tugas("Tugas Lama", "Jarkom", sekarang.plusHours(3), "RENDAH", true));

        List<Tugas> mendesak = service.cariTugasMendesak(service.ambilSemuaTugas(), sekarang);
        assertEquals(1, mendesak.size());
        assertEquals("Kuis PBO", mendesak.get(0).getJudul());
    }

    @Test
    void testValidasiJumlahTransaksiNegatif() {
        int idKategori = service.ambilSemuaKategori().get(0).getId();
        Transaksi tidakValid = new Transaksi(LocalDate.now(), 0L, idKategori, null, "Nominal nol");
        assertThrows(IllegalArgumentException.class, () -> service.tambahTransaksi(tidakValid));
    }
}
