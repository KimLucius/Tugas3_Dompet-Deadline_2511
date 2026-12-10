package view;

import model.Kategori;
import service.DompetDeadlineService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class KategoriDialog extends JDialog {
    private final DompetDeadlineService service;
    private final JTextField txtNama = new JTextField(18);
    private final JComboBox<String> cmbJenis = new JComboBox<>(new String[]{"PENGELUARAN", "PEMASUKAN"});
    private boolean berhasilDisimpan = false;

    public KategoriDialog(JFrame parent, DompetDeadlineService service) {
        super(parent, "Tambah Kategori Baru", true);
        this.service = service;
        bangunUi();
        pack();
        setLocationRelativeTo(parent);
    }

    private void bangunUi() {
        setLayout(new BorderLayout(10, 10));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 6, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblNama = new JLabel("Nama Kategori:");
        lblNama.setDisplayedMnemonic('N');
        lblNama.setLabelFor(txtNama);

        JLabel lblJenis = new JLabel("Jenis Kategori:");
        lblJenis.setDisplayedMnemonic('J');
        lblJenis.setLabelFor(cmbJenis);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(lblNama, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(txtNama, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        formPanel.add(lblJenis, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(cmbJenis, gbc);

        JPanel tombolPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnBatal = new JButton("Batal");
        JButton btnSimpan = new JButton("Simpan Kategori");

        btnBatal.addActionListener(e -> dispose());
        btnSimpan.addActionListener(e -> simpanKategori());

        tombolPanel.add(btnBatal);
        tombolPanel.add(btnSimpan);

        add(formPanel, BorderLayout.CENTER);
        add(tombolPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(btnSimpan);
    }

    private void simpanKategori() {
        try {
            Kategori baru = service.tambahKategori(txtNama.getText(), (String) cmbJenis.getSelectedItem());
            berhasilDisimpan = true;
            JOptionPane.showMessageDialog(this,
                    "Kategori '" + baru.getNama() + "' berhasil ditambahkan.",
                    "Berhasil",
                    JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Validasi Kategori",
                    JOptionPane.WARNING_MESSAGE);
            txtNama.requestFocusInWindow();
        }
    }

    public boolean isBerhasilDisimpan() {
        return berhasilDisimpan;
    }
}
