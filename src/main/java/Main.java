import repository.DatabaseManager;
import repository.KategoriRepository;
import repository.TransaksiRepository;
import repository.TugasRepository;
import service.DompetDeadlineService;
import view.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        DatabaseManager dbManager = new DatabaseManager();
        dbManager.inisialisasiSkema();

        KategoriRepository kategoriRepo = new KategoriRepository(dbManager);
        TugasRepository tugasRepo = new TugasRepository(dbManager);
        TransaksiRepository transaksiRepo = new TransaksiRepository(dbManager);
        DompetDeadlineService service = new DompetDeadlineService(kategoriRepo, tugasRepo, transaksiRepo);

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(service);
            frame.setVisible(true);
        });
    }
}
