package view;

import model.Kategori;
import model.Transaksi;
import model.Tugas;
import repository.TugasRepository;
import repository.TransaksiRepository;
import service.DompetDeadlineService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainFrame extends JFrame {
    private final DompetDeadlineService service;
    private final NumberFormat formatRupiah = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    private List<Kategori> daftarKategori = new ArrayList<>();
    private List<Tugas> daftarTugas = new ArrayList<>();
    private List<Transaksi> daftarTransaksi = new ArrayList<>();

    private final JLabel lblSisaUang = new JLabel("Rp0");
    private final JLabel lblTotalBiayaTugasAktif = new JLabel("Rp0");
    private final JLabel lblStatusBar = new JLabel("Siap digunakan.");
    private final DefaultListModel<String> modelTenggatTerdekat = new DefaultListModel<>();
    private final JComboBox<YearMonth> cmbBulanGrafik = new JComboBox<>();
    private final GrafikPengeluaranPanel panelGrafik = new GrafikPengeluaranPanel();

    private final JTextField txtTrTanggal = new JTextField(LocalDate.now().format(TransaksiRepository.FORMAT_TANGGAL), 12);
    private final JTextField txtTrJumlah = new JTextField(12);
    private final JComboBox<Kategori> cmbTrKategori = new JComboBox<>();
    private final JComboBox<Tugas> cmbTrTugas = new JComboBox<>();
    private final JTextField txtTrCatatan = new JTextField(18);
    private DefaultTableModel modelTabelTransaksi;
    private JTable tabelTransaksi;
    private Integer idTransaksiTerpilih = null;

    private final JTextField txtTgJudul = new JTextField(16);
    private final JTextField txtTgMatkul = new JTextField(14);
    private final JTextField txtTgTenggat = new JTextField(LocalDateTime.now().plusDays(1).withHour(23).withMinute(59).format(TugasRepository.FORMAT_WAKTU), 14);
    private final JComboBox<String> cmbTgPrioritas = new JComboBox<>(new String[]{"TINGGI", "SEDANG", "RENDAH"});
    private final JCheckBox chkTgSelesai = new JCheckBox("Tandai Selesai");
    private DefaultTableModel modelTabelTugas;
    private JTable tabelTugas;
    private Integer idTugasTerpilih = null;

    private final Set<Integer> tugasSudahDinotifikasi = new HashSet<>();
    private TrayIcon trayIcon;
    private Timer timerPengingat;

    public MainFrame(DompetDeadlineService service) {
        this.service = service;
        formatRupiah.setMaximumFractionDigits(0);

        setTitle("Dompet Deadline - Keuangan & Tenggat Tugas Mahasiswa");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 680));
        setPreferredSize(new Dimension(1140, 740));

        bangunMenuBar();
        bangunKontenUtama();
        siapkanSystemTray();
        mulaiTimerPengingat();

        pack();
        setLocationRelativeTo(null);
        muatSemuaDataAsync(false);
    }

    private void bangunMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu menuBerkas = new JMenu("Berkas");
        menuBerkas.setMnemonic('B');

        JMenuItem itemEksporCsv = new JMenuItem("Ekspor Transaksi ke CSV...");
        itemEksporCsv.addActionListener(e -> eksporCsv());

        JMenuItem itemKeluar = new JMenuItem("Keluar");
        itemKeluar.addActionListener(e -> dispose());

        menuBerkas.add(itemEksporCsv);
        menuBerkas.addSeparator();
        menuBerkas.add(itemKeluar);

        JMenu menuData = new JMenu("Data");
        menuData.setMnemonic('D');

        JMenuItem itemTambahKategori = new JMenuItem("Tambah Kategori Baru...");
        itemTambahKategori.addActionListener(e -> bukaDialogKategori());

        JMenuItem itemCekPengingat = new JMenuItem("Periksa Tenggat Mendesak Sekarang");
        itemCekPengingat.addActionListener(e -> periksaPengingatTenggat(true));

        JMenuItem itemMuatUlang = new JMenuItem("Muat Ulang Data");
        itemMuatUlang.addActionListener(e -> muatSemuaDataAsync(false));

        menuData.add(itemTambahKategori);
        menuData.add(itemCekPengingat);
        menuData.add(itemMuatUlang);

        menuBar.add(menuBerkas);
        menuBar.add(menuData);
        setJMenuBar(menuBar);
    }

    private void bangunKontenUtama() {
        setLayout(new BorderLayout(8, 8));

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Dashboard & Grafik", bangunTabDashboard());
        tabbedPane.addTab("Transaksi Keuangan", bangunTabTransaksi());
        tabbedPane.addTab("Daftar Tugas Kuliah", bangunTabTugas());

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)
        ));
        lblStatusBar.setForeground(new Color(51, 65, 85));
        statusBar.add(lblStatusBar, BorderLayout.WEST);

        add(tabbedPane, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    private JPanel bangunTabDashboard() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel panelRingkasan = new JPanel(new GridLayout(1, 3, 12, 12));

        JPanel kartuSisaUang = buatKartuRingkasan("Sisa Uang Bulan Berjalan", lblSisaUang, new Color(236, 253, 245), new Color(6, 95, 70));
        JPanel kartuBiayaTugas = buatKartuRingkasan("Total Biaya Tugas Aktif", lblTotalBiayaTugasAktif, new Color(239, 246, 255), new Color(30, 64, 175));

        JPanel kartuTenggat = new JPanel(new BorderLayout(6, 6));
        kartuTenggat.setBackground(new Color(255, 251, 235));
        kartuTenggat.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(253, 230, 138)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        JLabel judulTenggat = new JLabel("3 Tenggat Terdekat (Belum Selesai)");
        judulTenggat.setFont(new Font("SansSerif", Font.BOLD, 13));
        judulTenggat.setForeground(new Color(146, 64, 14));

        JList<String> listTenggat = new JList<>(modelTenggatTerdekat);
        listTenggat.setBackground(new Color(255, 251, 235));
        listTenggat.setForeground(new Color(120, 53, 15));
        listTenggat.setFont(new Font("SansSerif", Font.PLAIN, 12));

        kartuTenggat.add(judulTenggat, BorderLayout.NORTH);
        kartuTenggat.add(new JScrollPane(listTenggat), BorderLayout.CENTER);

        panelRingkasan.add(kartuSisaUang);
        panelRingkasan.add(kartuBiayaTugas);
        panelRingkasan.add(kartuTenggat);
        panelRingkasan.setPreferredSize(new Dimension(900, 145));

        JPanel panelGrafikWrapper = new JPanel(new BorderLayout(8, 8));
        panelGrafikWrapper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));

        JPanel barFilterBulan = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel lblPilihBulan = new JLabel("Pilih Bulan Pengeluaran:");
        lblPilihBulan.setLabelFor(cmbBulanGrafik);

        YearMonth sekarang = YearMonth.now();
        for (int i = 0; i < 12; i++) {
            cmbBulanGrafik.addItem(sekarang.minusMonths(i));
        }
        cmbBulanGrafik.addActionListener(e -> perbaruiGrafik());

        JButton btnCekAlarm = new JButton("Cek Pengingat Tenggat");
        btnCekAlarm.addActionListener(e -> periksaPengingatTenggat(true));

        barFilterBulan.add(lblPilihBulan);
        barFilterBulan.add(cmbBulanGrafik);
        barFilterBulan.add(btnCekAlarm);

        panelGrafikWrapper.add(barFilterBulan, BorderLayout.NORTH);
        panelGrafikWrapper.add(panelGrafik, BorderLayout.CENTER);

        panel.add(panelRingkasan, BorderLayout.NORTH);
        panel.add(panelGrafikWrapper, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatKartuRingkasan(String judul, JLabel lblNilai, Color warnaLatar, Color warnaTeks) {
        JPanel kartu = new JPanel(new BorderLayout(6, 6));
        kartu.setBackground(warnaLatar);
        kartu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(warnaTeks.brighter()),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblJudul.setForeground(warnaTeks);

        lblNilai.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblNilai.setForeground(warnaTeks);

        kartu.add(lblJudul, BorderLayout.NORTH);
        kartu.add(lblNilai, BorderLayout.CENTER);
        return kartu;
    }

    private JPanel bangunTabTransaksi() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Form Transaksi Keuangan"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblTanggal = new JLabel("Tanggal (yyyy-MM-dd):");
        lblTanggal.setLabelFor(txtTrTanggal);
        JLabel lblJumlah = new JLabel("Jumlah (Rp):");
        lblJumlah.setLabelFor(txtTrJumlah);
        JLabel lblKategori = new JLabel("Kategori:");
        lblKategori.setLabelFor(cmbTrKategori);
        JLabel lblTugas = new JLabel("Tugas Terkait (Opsional):");
        lblTugas.setLabelFor(cmbTrTugas);
        JLabel lblCatatan = new JLabel("Catatan:");
        lblCatatan.setLabelFor(txtTrCatatan);

        JButton btnKategoriBaru = new JButton("+ Kategori");
        btnKategoriBaru.addActionListener(e -> bukaDialogKategori());

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(lblTanggal, gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        formPanel.add(txtTrTanggal, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(lblJumlah, gbc);
        gbc.gridx = 3; gbc.weightx = 1;
        formPanel.add(txtTrJumlah, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(lblKategori, gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JPanel panelKategori = new JPanel(new BorderLayout(4, 0));
        panelKategori.add(cmbTrKategori, BorderLayout.CENTER);
        panelKategori.add(btnKategoriBaru, BorderLayout.EAST);
        formPanel.add(panelKategori, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(lblTugas, gbc);
        gbc.gridx = 3; gbc.weightx = 1;
        formPanel.add(cmbTrTugas, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        formPanel.add(lblCatatan, gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 1;
        formPanel.add(txtTrCatatan, gbc);
        gbc.gridwidth = 1;

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton btnSimpan = new JButton("Simpan Transaksi");
        JButton btnUbah = new JButton("Ubah Transaksi");
        JButton btnHapus = new JButton("Hapus Transaksi");
        JButton btnReset = new JButton("Reset Form");
        JButton btnEkspor = new JButton("Ekspor CSV");

        btnSimpan.addActionListener(e -> simpanTransaksiBaru());
        btnUbah.addActionListener(e -> ubahTransaksiTerpilih());
        btnHapus.addActionListener(e -> hapusTransaksiTerpilih());
        btnReset.addActionListener(e -> resetFormTransaksi());
        btnEkspor.addActionListener(e -> eksporCsv());

        panelTombol.add(btnReset);
        panelTombol.add(btnEkspor);
        panelTombol.add(btnHapus);
        panelTombol.add(btnUbah);
        panelTombol.add(btnSimpan);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 4;
        formPanel.add(panelTombol, gbc);

        String[] kolom = {"ID", "Tanggal", "Kategori", "Jenis", "Jumlah (Rp)", "Tugas Terkait", "Catatan"};
        modelTabelTransaksi = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class;
                if (columnIndex == 4) return Long.class;
                return String.class;
            }
        };

        tabelTransaksi = new JTable(modelTabelTransaksi);
        tabelTransaksi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelTransaksi.setRowHeight(24);
        TableRowSorter<DefaultTableModel> sorterTransaksi = new TableRowSorter<>(modelTabelTransaksi);
        sorterTransaksi.setComparator(4, Comparator.comparingLong(a -> (Long) a));
        tabelTransaksi.setRowSorter(sorterTransaksi);

        tabelTransaksi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabelTransaksi();
            }
        });

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, formPanel, new JScrollPane(tabelTransaksi));
        splitPane.setResizeWeight(0.32);
        panel.add(splitPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel bangunTabTugas() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Form Tugas Kuliah"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblJudul = new JLabel("Judul Tugas:");
        lblJudul.setLabelFor(txtTgJudul);
        JLabel lblMatkul = new JLabel("Mata Kuliah:");
        lblMatkul.setLabelFor(txtTgMatkul);
        JLabel lblTenggat = new JLabel("Tenggat (yyyy-MM-dd HH:mm):");
        lblTenggat.setLabelFor(txtTgTenggat);
        JLabel lblPrioritas = new JLabel("Prioritas:");
        lblPrioritas.setLabelFor(cmbTgPrioritas);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(lblJudul, gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        formPanel.add(txtTgJudul, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(lblMatkul, gbc);
        gbc.gridx = 3; gbc.weightx = 1;
        formPanel.add(txtTgMatkul, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(lblTenggat, gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        formPanel.add(txtTgTenggat, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(lblPrioritas, gbc);
        gbc.gridx = 3; gbc.weightx = 1;
        JPanel panelPrioritasStatus = new JPanel(new BorderLayout(8, 0));
        panelPrioritasStatus.add(cmbTgPrioritas, BorderLayout.CENTER);
        panelPrioritasStatus.add(chkTgSelesai, BorderLayout.EAST);
        formPanel.add(panelPrioritasStatus, gbc);

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton btnReset = new JButton("Reset Form");
        JButton btnTandaiSelesai = new JButton("Tandai Selesai / Aktif");
        JButton btnHapus = new JButton("Hapus Tugas");
        JButton btnUbah = new JButton("Ubah Tugas");
        JButton btnSimpan = new JButton("Simpan Tugas");

        btnReset.addActionListener(e -> resetFormTugas());
        btnTandaiSelesai.addActionListener(e -> toggleSelesaiTugasTerpilih());
        btnHapus.addActionListener(e -> hapusTugasTerpilih());
        btnUbah.addActionListener(e -> ubahTugasTerpilih());
        btnSimpan.addActionListener(e -> simpanTugasBaru());

        panelTombol.add(btnReset);
        panelTombol.add(btnTandaiSelesai);
        panelTombol.add(btnHapus);
        panelTombol.add(btnUbah);
        panelTombol.add(btnSimpan);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 4;
        formPanel.add(panelTombol, gbc);

        String[] kolom = {"ID", "Judul Tugas", "Mata Kuliah", "Tenggat", "Prioritas", "Status", "Total Biaya (Rp)"};
        modelTabelTugas = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class;
                if (columnIndex == 6) return Long.class;
                return String.class;
            }
        };

        tabelTugas = new JTable(modelTabelTugas);
        tabelTugas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelTugas.setRowHeight(24);
        TableRowSorter<DefaultTableModel> sorterTugas = new TableRowSorter<>(modelTabelTugas);
        sorterTugas.setComparator(6, Comparator.comparingLong(a -> (Long) a));
        tabelTugas.setRowSorter(sorterTugas);

        tabelTugas.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabelTugas();
            }
        });

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, formPanel, new JScrollPane(tabelTugas));
        splitPane.setResizeWeight(0.28);
        panel.add(splitPane, BorderLayout.CENTER);
        return panel;
    }

    private void muatSemuaDataAsync(boolean tampilkanNotifAwal) {
        lblStatusBar.setText("Memuat data dari database...");
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private List<Kategori> kategoriBaru;
            private List<Tugas> tugasBaru;
            private List<Transaksi> transaksiBaru;

            @Override
            protected Void doInBackground() {
                kategoriBaru = service.ambilSemuaKategori();
                tugasBaru = service.ambilSemuaTugas();
                transaksiBaru = service.ambilSemuaTransaksi();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    daftarKategori = kategoriBaru;
                    daftarTugas = tugasBaru;
                    daftarTransaksi = transaksiBaru;

                    segarkanComboKategoriDanTugas();
                    segarkanTabelTransaksi();
                    segarkanTabelTugas();
                    segarkanDashboard();

                    lblStatusBar.setText("Data termuat (" + daftarTransaksi.size() + " transaksi, " + daftarTugas.size() + " tugas).");
                    if (tampilkanNotifAwal) {
                        periksaPengingatTenggat(false);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Terjadi kesalahan saat memuat data: " + ex.getMessage(),
                            "Kesalahan Database",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void segarkanComboKategoriDanTugas() {
        cmbTrKategori.removeAllItems();
        for (Kategori k : daftarKategori) {
            cmbTrKategori.addItem(k);
        }

        cmbTrTugas.removeAllItems();
        cmbTrTugas.addItem(new Tugas(0, "-- Tanpa Tugas Terkait --", "", LocalDateTime.now(), "RENDAH", false));
        for (Tugas t : daftarTugas) {
            cmbTrTugas.addItem(t);
        }
    }

    private void segarkanTabelTransaksi() {
        modelTabelTransaksi.setRowCount(0);
        for (Transaksi tr : daftarTransaksi) {
            modelTabelTransaksi.addRow(new Object[]{
                    tr.getId(),
                    tr.getTanggal().format(TransaksiRepository.FORMAT_TANGGAL),
                    tr.getNamaKategori(),
                    tr.getJenisKategori(),
                    tr.getJumlah(),
                    tr.getJudulTugas(),
                    tr.getCatatan()
            });
        }
    }

    private void segarkanTabelTugas() {
        modelTabelTugas.setRowCount(0);
        for (Tugas t : daftarTugas) {
            modelTabelTugas.addRow(new Object[]{
                    t.getId(),
                    t.getJudul(),
                    t.getMataKuliah(),
                    t.getTenggat().format(TugasRepository.FORMAT_WAKTU),
                    t.getPrioritas(),
                    t.isSelesai() ? "Selesai" : "Aktif",
                    t.getTotalBiaya()
            });
        }
    }

    private void segarkanDashboard() {
        YearMonth bulanIni = YearMonth.now();
        long sisaUang = service.hitungSisaUangBulan(daftarTransaksi, bulanIni);
        lblSisaUang.setText(formatRupiah.format(sisaUang));

        long totalBiayaAktif = service.hitungTotalBiayaTugasAktif(daftarTugas);
        lblTotalBiayaTugasAktif.setText(formatRupiah.format(totalBiayaAktif));

        modelTenggatTerdekat.clear();
        List<Tugas> terdekat = service.ambilTigaTenggatTerdekat(daftarTugas);
        if (terdekat.isEmpty()) {
            modelTenggatTerdekat.addElement("Tidak ada tugas aktif.");
        } else {
            for (Tugas t : terdekat) {
                modelTenggatTerdekat.addElement(
                        t.getTenggat().format(TugasRepository.FORMAT_WAKTU)
                                + " | " + t.getJudul() + " (" + t.getPrioritas() + ")"
                );
            }
        }

        perbaruiGrafik();
    }

    private void perbaruiGrafik() {
        YearMonth bulanDipilih = (YearMonth) cmbBulanGrafik.getSelectedItem();
        if (bulanDipilih == null) {
            bulanDipilih = YearMonth.now();
        }
        Map<String, Long> dataGrafik = service.hitungPengeluaranPerKategori(daftarTransaksi, bulanDipilih);
        panelGrafik.setData(dataGrafik, bulanDipilih.toString());
    }

    private Transaksi bacaFormTransaksi(boolean modeUbah) {
        if (modeUbah && idTransaksiTerpilih == null) {
            throw new IllegalArgumentException("Pilih baris transaksi pada tabel yang ingin diubah.");
        }

        LocalDate tanggal;
        try {
            tanggal = LocalDate.parse(txtTrTanggal.getText().trim(), TransaksiRepository.FORMAT_TANGGAL);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Format tanggal salah. Gunakan format yyyy-MM-dd (contoh: 2026-12-10).");
        }

        long jumlah;
        try {
            String bersih = txtTrJumlah.getText().trim().replace(".", "").replace(",", "");
            jumlah = Long.parseLong(bersih);
            if (jumlah <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Jumlah uang harus diisi angka bulat positif (contoh: 25000).");
        }

        Kategori kategori = (Kategori) cmbTrKategori.getSelectedItem();
        if (kategori == null) {
            throw new IllegalArgumentException("Pilih kategori transaksi terlebih dahulu.");
        }

        Tugas tugas = (Tugas) cmbTrTugas.getSelectedItem();
        Integer tugasId = (tugas != null && tugas.getId() > 0) ? tugas.getId() : null;

        int id = modeUbah ? idTransaksiTerpilih : 0;
        return new Transaksi(id, tanggal, jumlah, kategori.getId(), tugasId, txtTrCatatan.getText());
    }

    private void simpanTransaksiBaru() {
        try {
            Transaksi baru = bacaFormTransaksi(false);
            service.tambahTransaksi(baru);
            resetFormTransaksi();
            muatSemuaDataAsync(false);
            JOptionPane.showMessageDialog(this, "Transaksi berhasil disimpan.", "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Transaksi", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void ubahTransaksiTerpilih() {
        try {
            Transaksi diubah = bacaFormTransaksi(true);
            service.perbaruiTransaksi(diubah);
            resetFormTransaksi();
            muatSemuaDataAsync(false);
            JOptionPane.showMessageDialog(this, "Transaksi berhasil diperbarui.", "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Transaksi", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void hapusTransaksiTerpilih() {
        if (idTransaksiTerpilih == null) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi pada tabel terlebih dahulu.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus transaksi ID " + idTransaksiTerpilih + "?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION);
        if (konfirmasi == JOptionPane.YES_OPTION) {
            service.hapusTransaksi(idTransaksiTerpilih);
            resetFormTransaksi();
            muatSemuaDataAsync(false);
            lblStatusBar.setText("Transaksi berhasil dihapus.");
        }
    }

    private void isiFormDariTabelTransaksi() {
        int barisView = tabelTransaksi.getSelectedRow();
        if (barisView < 0) {
            return;
        }
        int barisModel = tabelTransaksi.convertRowIndexToModel(barisView);
        int id = (Integer) modelTabelTransaksi.getValueAt(barisModel, 0);

        for (Transaksi tr : daftarTransaksi) {
            if (tr.getId() == id) {
                idTransaksiTerpilih = tr.getId();
                txtTrTanggal.setText(tr.getTanggal().format(TransaksiRepository.FORMAT_TANGGAL));
                txtTrJumlah.setText(String.valueOf(tr.getJumlah()));
                txtTrCatatan.setText(tr.getCatatan());

                for (int i = 0; i < cmbTrKategori.getItemCount(); i++) {
                    if (cmbTrKategori.getItemAt(i).getId() == tr.getKategoriId()) {
                        cmbTrKategori.setSelectedIndex(i);
                        break;
                    }
                }

                cmbTrTugas.setSelectedIndex(0);
                if (tr.getTugasId() != null) {
                    for (int i = 0; i < cmbTrTugas.getItemCount(); i++) {
                        if (cmbTrTugas.getItemAt(i).getId() == tr.getTugasId()) {
                            cmbTrTugas.setSelectedIndex(i);
                            break;
                        }
                    }
                }
                break;
            }
        }
    }

    private void resetFormTransaksi() {
        idTransaksiTerpilih = null;
        txtTrTanggal.setText(LocalDate.now().format(TransaksiRepository.FORMAT_TANGGAL));
        txtTrJumlah.setText("");
        txtTrCatatan.setText("");
        if (cmbTrKategori.getItemCount() > 0) {
            cmbTrKategori.setSelectedIndex(0);
        }
        if (cmbTrTugas.getItemCount() > 0) {
            cmbTrTugas.setSelectedIndex(0);
        }
        tabelTransaksi.clearSelection();
    }

    private Tugas bacaFormTugas(boolean modeUbah) {
        if (modeUbah && idTugasTerpilih == null) {
            throw new IllegalArgumentException("Pilih baris tugas pada tabel yang ingin diubah.");
        }

        String judul = txtTgJudul.getText().trim();
        String matkul = txtTgMatkul.getText().trim();
        if (judul.isEmpty() || matkul.isEmpty()) {
            throw new IllegalArgumentException("Judul tugas dan mata kuliah wajib diisi.");
        }

        LocalDateTime tenggat;
        try {
            tenggat = LocalDateTime.parse(txtTgTenggat.getText().trim(), TugasRepository.FORMAT_WAKTU);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Format tenggat salah. Gunakan yyyy-MM-dd HH:mm (contoh: 2026-12-15 23:59).");
        }

        String prioritas = (String) cmbTgPrioritas.getSelectedItem();
        int id = modeUbah ? idTugasTerpilih : 0;
        return new Tugas(id, judul, matkul, tenggat, prioritas, chkTgSelesai.isSelected());
    }

    private void simpanTugasBaru() {
        try {
            Tugas baru = bacaFormTugas(false);
            service.tambahTugas(baru);
            resetFormTugas();
            muatSemuaDataAsync(false);
            JOptionPane.showMessageDialog(this, "Tugas berhasil ditambahkan.", "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Tugas", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void ubahTugasTerpilih() {
        try {
            Tugas diubah = bacaFormTugas(true);
            service.perbaruiTugas(diubah);
            resetFormTugas();
            muatSemuaDataAsync(false);
            JOptionPane.showMessageDialog(this, "Tugas berhasil diperbarui.", "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Tugas", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void toggleSelesaiTugasTerpilih() {
        if (idTugasTerpilih == null) {
            JOptionPane.showMessageDialog(this, "Pilih tugas pada tabel terlebih dahulu.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean statusBaru = !chkTgSelesai.isSelected();
        service.ubahStatusSelesaiTugas(idTugasTerpilih, statusBaru);
        resetFormTugas();
        muatSemuaDataAsync(false);
        lblStatusBar.setText("Status tugas berhasil diperbarui.");
    }

    private void hapusTugasTerpilih() {
        if (idTugasTerpilih == null) {
            JOptionPane.showMessageDialog(this, "Pilih tugas pada tabel terlebih dahulu.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus tugas ini? Transaksi terkait tidak akan ikut terhapus.",
                "Konfirmasi Hapus Tugas",
                JOptionPane.YES_NO_OPTION);
        if (konfirmasi == JOptionPane.YES_OPTION) {
            service.hapusTugas(idTugasTerpilih);
            resetFormTugas();
            muatSemuaDataAsync(false);
            lblStatusBar.setText("Tugas berhasil dihapus.");
        }
    }

    private void isiFormDariTabelTugas() {
        int barisView = tabelTugas.getSelectedRow();
        if (barisView < 0) {
            return;
        }
        int barisModel = tabelTugas.convertRowIndexToModel(barisView);
        int id = (Integer) modelTabelTugas.getValueAt(barisModel, 0);

        for (Tugas t : daftarTugas) {
            if (t.getId() == id) {
                idTugasTerpilih = t.getId();
                txtTgJudul.setText(t.getJudul());
                txtTgMatkul.setText(t.getMataKuliah());
                txtTgTenggat.setText(t.getTenggat().format(TugasRepository.FORMAT_WAKTU));
                cmbTgPrioritas.setSelectedItem(t.getPrioritas());
                chkTgSelesai.setSelected(t.isSelesai());
                break;
            }
        }
    }

    private void resetFormTugas() {
        idTugasTerpilih = null;
        txtTgJudul.setText("");
        txtTgMatkul.setText("");
        txtTgTenggat.setText(LocalDateTime.now().plusDays(1).withHour(23).withMinute(59).format(TugasRepository.FORMAT_WAKTU));
        cmbTgPrioritas.setSelectedIndex(0);
        chkTgSelesai.setSelected(false);
        tabelTugas.clearSelection();
    }

    private void bukaDialogKategori() {
        KategoriDialog dialog = new KategoriDialog(this, service);
        dialog.setVisible(true);
        if (dialog.isBerhasilDisimpan()) {
            muatSemuaDataAsync(false);
        }
    }

    private void eksporCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Transaksi ke CSV");
        chooser.setSelectedFile(new File("transaksi_dompet_deadline.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));

        int pilihan = chooser.showSaveDialog(this);
        if (pilihan == JFileChooser.APPROVE_OPTION) {
            Path target = chooser.getSelectedFile().toPath();
            if (!target.toString().toLowerCase().endsWith(".csv")) {
                target = Path.of(target + ".csv");
            }
            try {
                service.eksporKeCsv(daftarTransaksi, target);
                JOptionPane.showMessageDialog(this,
                        "Data berhasil diekspor ke:\n" + target.toAbsolutePath(),
                        "Ekspor CSV Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Gagal mengekspor CSV: " + ex.getMessage(),
                        "Kesalahan Ekspor",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void siapkanSystemTray() {
        if (!SystemTray.isSupported()) {
            return;
        }
        try {
            SystemTray tray = SystemTray.getSystemTray();
            Image ikon = buatIkonSederhana();
            trayIcon = new TrayIcon(ikon, "Dompet Deadline");
            trayIcon.setImageAutoSize(true);
            tray.add(trayIcon);
        } catch (AWTException e) {
            trayIcon = null;
        }
    }

    private Image buatIkonSederhana() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        var g = img.createGraphics();
        g.setColor(new Color(37, 99, 235));
        g.fillRoundRect(0, 0, 16, 16, 4, 4);
        g.setColor(Color.WHITE);
        g.fillRect(4, 4, 8, 8);
        g.dispose();
        return img;
    }

    private void mulaiTimerPengingat() {
        timerPengingat = new Timer(60_000, e -> periksaPengingatTenggat(false));
        timerPengingat.setInitialDelay(3_000);
        timerPengingat.start();
    }

    private void periksaPengingatTenggat(boolean paksaTampilSemua) {
        if (paksaTampilSemua) {
            tugasSudahDinotifikasi.clear();
        }
        List<Tugas> mendesak = service.cariTugasMendesak(daftarTugas, LocalDateTime.now());
        List<Tugas> baruDitemukan = new ArrayList<>();

        for (Tugas t : mendesak) {
            if (!tugasSudahDinotifikasi.contains(t.getId())) {
                tugasSudahDinotifikasi.add(t.getId());
                baruDitemukan.add(t);
            }
        }

        if (baruDitemukan.isEmpty()) {
            if (paksaTampilSemua) {
                JOptionPane.showMessageDialog(this,
                        "Tidak ada tugas aktif dengan tenggat dalam 24 jam ke depan.",
                        "Pengingat Tenggat",
                        JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }

        StringBuilder pesan = new StringBuilder("Tugas dengan tenggat dalam 24 jam:\n");
        for (Tugas t : baruDitemukan) {
            pesan.append("- ")
                 .append(t.getJudul())
                 .append(" (")
                 .append(t.getMataKuliah())
                 .append(") -> ")
                 .append(t.getTenggat().format(TugasRepository.FORMAT_WAKTU))
                 .append("\n");
        }

        if (trayIcon != null) {
            trayIcon.displayMessage("Pengingat Tenggat Tugas", pesan.toString(), TrayIcon.MessageType.WARNING);
        } else {
            JOptionPane.showMessageDialog(this, pesan.toString(), "Pengingat Tenggat Tugas", JOptionPane.WARNING_MESSAGE);
        }
    }
}
