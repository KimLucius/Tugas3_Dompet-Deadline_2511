package view;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class GrafikPengeluaranPanel extends JPanel {
    private static final Color[] PALET_BATANG = {
            new Color(45, 106, 160),
            new Color(56, 142, 110),
            new Color(204, 119, 34),
            new Color(142, 68, 131),
            new Color(72, 126, 176),
            new Color(192, 57, 43)
    };

    private Map<String, Long> dataPengeluaran = new LinkedHashMap<>();
    private String labelBulan = "";

    public GrafikPengeluaranPanel() {
        setPreferredSize(new Dimension(560, 260));
        setBackground(Color.WHITE);
    }

    public void setData(Map<String, Long> dataPengeluaran, String labelBulan) {
        this.dataPengeluaran = dataPengeluaran != null ? new LinkedHashMap<>(dataPengeluaran) : new LinkedHashMap<>();
        this.labelBulan = labelBulan != null ? labelBulan : "";
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int lebarPanel = getWidth();
        int tinggiPanel = getHeight();

        int marginKiri = 95;
        int marginKanan = 25;
        int marginAtas = 42;
        int marginBawah = 62;

        g2.setColor(new Color(30, 41, 59));
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.drawString("Pengeluaran per Kategori (" + labelBulan + ")", marginKiri, 24);

        int areaLebar = lebarPanel - marginKiri - marginKanan;
        int areaTinggi = tinggiPanel - marginAtas - marginBawah;

        if (areaLebar <= 40 || areaTinggi <= 40) {
            g2.dispose();
            return;
        }

        if (dataPengeluaran.isEmpty()) {
            g2.setColor(new Color(100, 116, 139));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            String pesan = "Belum ada data pengeluaran pada bulan ini.";
            FontMetrics fm = g2.getFontMetrics();
            int xPesan = marginKiri + (areaLebar - fm.stringWidth(pesan)) / 2;
            int yPesan = marginAtas + areaTinggi / 2;
            g2.drawString(pesan, xPesan, yPesan);
            g2.dispose();
            return;
        }

        long nilaiMaks = 0L;
        for (Long val : dataPengeluaran.values()) {
            if (val > nilaiMaks) {
                nilaiMaks = val;
            }
        }
        if (nilaiMaks <= 0L) {
            nilaiMaks = 1L;
        }

        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();

        int jumlahGarisGrid = 4;
        for (int i = 0; i <= jumlahGarisGrid; i++) {
            int yGaris = marginAtas + areaTinggi - (i * areaTinggi / jumlahGarisGrid);
            long nilaiGrid = (nilaiMaks * i) / jumlahGarisGrid;

            g2.setColor(new Color(226, 232, 240));
            g2.drawLine(marginKiri, yGaris, marginKiri + areaLebar, yGaris);

            String teksY = "Rp" + formatRingkas(nilaiGrid, nf);
            int lebarTeksY = fm.stringWidth(teksY);
            g2.setColor(new Color(71, 85, 105));
            g2.drawString(teksY, marginKiri - lebarTeksY - 8, yGaris + 4);
        }

        g2.setColor(new Color(100, 116, 139));
        g2.drawLine(marginKiri, marginAtas, marginKiri, marginAtas + areaTinggi);
        g2.drawLine(marginKiri, marginAtas + areaTinggi, marginKiri + areaLebar, marginAtas + areaTinggi);

        int jumlahBatang = dataPengeluaran.size();
        int slotLebar = areaLebar / jumlahBatang;
        int lebarBatang = Math.max(18, Math.min(64, (int) (slotLebar * 0.55)));

        int indeks = 0;
        for (Map.Entry<String, Long> entry : dataPengeluaran.entrySet()) {
            String kategori = entry.getKey();
            long nilai = entry.getValue();

            int tinggiBatang = (int) ((nilai * (long) areaTinggi) / nilaiMaks);
            int xBatang = marginKiri + (indeks * slotLebar) + (slotLebar - lebarBatang) / 2;
            int yBatang = marginAtas + areaTinggi - tinggiBatang;

            g2.setColor(PALET_BATANG[indeks % PALET_BATANG.length]);
            g2.fillRoundRect(xBatang, yBatang, lebarBatang, tinggiBatang, 6, 6);

            String teksNilai = "Rp" + formatRingkas(nilai, nf);
            int lebarNilai = fm.stringWidth(teksNilai);
            int xNilai = xBatang + (lebarBatang - lebarNilai) / 2;
            int yNilai = Math.max(marginAtas - 4, yBatang - 5);
            g2.setColor(new Color(15, 23, 42));
            g2.drawString(teksNilai, xNilai, yNilai);

            int batasKarakter = Math.max(6, (slotLebar - 8) / 6);
            String labelX = potongTeks(kategori, batasKarakter);
            int lebarLabelX = fm.stringWidth(labelX);
            int xLabel = xBatang + (lebarBatang - lebarLabelX) / 2;
            int yLabel = marginAtas + areaTinggi + 18 + ((indeks % 2) * 14);
            g2.setColor(new Color(51, 65, 85));
            g2.drawString(labelX, xLabel, yLabel);

            indeks++;
        }

        g2.dispose();
    }

    private String formatRingkas(long nilai, NumberFormat nf) {
        if (nilai >= 1_000_000L) {
            long juta = nilai / 1_000_000L;
            long sisa = (nilai % 1_000_000L) / 100_000L;
            return sisa > 0 ? juta + "," + sisa + "jt" : juta + "jt";
        }
        if (nilai >= 10_000L) {
            return (nilai / 1_000L) + "rb";
        }
        return nf.format(nilai);
    }

    private String potongTeks(String teks, int maks) {
        if (teks.length() <= maks) {
            return teks;
        }
        return teks.substring(0, Math.max(3, maks - 2)) + "..";
    }
}
