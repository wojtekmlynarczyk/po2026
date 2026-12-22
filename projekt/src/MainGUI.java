import model.LotniskoEPKK;
import model.PasStartowy;
import silnik.GeneratorZdarzen;
import silnik.SilnikSymulacji;
import silnik.ZegarSymulacji;
import widok.WidokGraficzny2D;
import zrodlo.StrategiaCSV;
import zrodlo.StrategiaLokalna;
import zrodlo.ZrodloDanych;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;

public class MainGUI {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            String[] opcje = {
                    "Generator losowy (StrategiaLokalna)",
                    "Plik CSV (loty_epkk.csv)"
            };
            int wybor = JOptionPane.showOptionDialog(
                    null,
                    "Wybierz źródło lotów dla symulatora EPKK:",
                    "EPKK Kraków-Balice — Start",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    opcje,
                    opcje[0]
            );

            if (wybor == JOptionPane.CLOSED_OPTION) {
                return;
            }

            ZrodloDanych zrodlo;
            if (wybor == 1) {
                Path sciezka = Files.exists(Path.of("projekt/loty_epkk.csv"))
                        ? Path.of("projekt/loty_epkk.csv")
                        : Path.of("loty_epkk.csv");
                zrodlo = new StrategiaCSV(sciezka);
            } else {
                zrodlo = new StrategiaLokalna();
            }

            PasStartowy pas = new PasStartowy("07/25");
            LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
            ZegarSymulacji zegar = new ZegarSymulacji(LocalTime.of(8, 0));
            GeneratorZdarzen generator = new GeneratorZdarzen(0.35);

            SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo, zegar, generator);
            WidokGraficzny2D okno = new WidokGraficzny2D(silnik);
            silnik.dodajObserwatora(okno);

            okno.setVisible(true);
            // Pierwszy krok na start, żeby od razu pojawiły się pierwsze loty na radarze
            silnik.wykonajKrok(10);
        });
    }
}