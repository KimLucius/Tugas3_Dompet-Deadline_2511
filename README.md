# Dompet Deadline

Aplikasi desktop berbasis Java Swing untuk mengelola keuangan mahasiswa dan tenggat tugas kuliah secara terintegrasi dalam satu tempat.

## Deskripsi Masalah
Mahasiswa sering menghadapi masalah habisnya uang bulanan dan menumpuknya tenggat tugas kuliah secara bersamaan. Pencatatan keuangan yang terpisah dari daftar tugas membuat biaya nyata penyelesaian suatu tugas—seperti biaya cetak, jilid, atau pembelian komponen—tidak terpantau dengan jelas. **Dompet Deadline** menghubungkan setiap pengeluaran langsung ke tugas kuliah terkait sehingga pengeluaran terukur dan tenggat tugas terpantau tepat waktu.

## Demo Aplikasi
*(Tambahkan tangkapan layar atau GIF demo aplikasi di folder `docs/` lalu tautkan di bagian ini)*

## Fitur Utama
* **Manajemen Transaksi Keuangan:** Tambah, ubah, hapus, dan urutkan transaksi pemasukan maupun pengeluaran, lengkap dengan penambahan kategori kustom dan penautan opsional ke tugas kuliah.
* **Manajemen Tugas Kuliah:** Tambah, ubah, hapus, dan tandai selesai pada tugas dengan atribut mata kuliah, tenggat waktu, tingkat prioritas, serta akumulasi otomatis total biaya per tugas.
* **Dashboard Satu Layar:** Menampilkan sisa uang bulan berjalan, total biaya dari seluruh tugas yang masih aktif, dan tiga tenggat tugas terdekat yang belum selesai.
* **Grafik Batang Pengeluaran:** Visualisasi pengeluaran per kategori berdasarkan bulan pilihan yang digambar langsung menggunakan `Graphics2D` pada `paintComponent`.
* **Pengingat Tenggat Otomatis:** Pemeriksaan berkala menggunakan `Timer` untuk tugas aktif dengan tenggat dalam 24 jam ke depan melalui `SystemTray` atau dialog peringatan cadangan tanpa pengulangan notifikasi yang sama.
* **Ekspor CSV & Penyimpanan Permanen:** Ekspor seluruh riwayat transaksi ke berkas `.csv` melalui `JFileChooser`, dengan penyimpanan data permanen di SQLite (`~/.dompet-deadline/dompet_deadline.db`).

## Struktur Proyek
```text
DompetDeadline/
├── pom.xml
├── .gitignore
├── LICENSE
├── README.md
└── src/
    ├── main/java/
    │   ├── Main.java
    │   ├── model/          # Entitas data (Kategori, Tugas, Transaksi)
    │   ├── repository/     # Koneksi SQLite dan akses data JDBC (PreparedStatement)
    │   ├── service/        # Logika perhitungan keuangan, tenggat, validasi, dan CSV
    │   └── view/           # Antarmuka pengguna Java Swing dan grafik kustom
    └── test/java/
        └── service/        # Pengujian unit JUnit 5
```

## Prasyarat & Cara Menjalankan
* **Java Development Kit (JDK):** Versi 17 atau lebih baru.
* **Apache Maven:** Versi 3.8 atau lebih baru.

### Menjalankan Unit Test
```bash
mvn test
```

### Membangun File JAR & Menjalankan Aplikasi
```bash
mvn clean package
java -jar target/DompetDeadline-1.0.0.jar
```
