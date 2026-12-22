package zrodlo;

import model.Lot;
import model.RodzajOperacji;
import model.Samolot;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class StrategiaCSV implements ZrodloDanych {
    private final List<WpisLotu> oczekujace = new ArrayList<>();

    public StrategiaCSV(Path sciezkaPliku) {
        wczytajPlik(sciezkaPliku);
        oczekujace.sort(Comparator.comparing(w -> w.planowanyCzas));
    }

    private void wczytajPlik(Path sciezkaPliku) {
        if (sciezkaPliku == null || !Files.exists(sciezkaPliku)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(sciezkaPliku, StandardCharsets.UTF_8)) {
            String linia;
            boolean pierwszaLinia = true;
            while ((linia = reader.readLine()) != null) {
                String trimmed = linia.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (pierwszaLinia && trimmed.toLowerCase().startsWith("numerlotu,")) {
                    pierwszaLinia = false;
                    continue;
                }
                pierwszaLinia = false;

                String[] czesci = trimmed.split(",");
                if (czesci.length < 6) {
                    continue;
                }
                try {
                    String numer = czesci[0].trim();
                    String reg = czesci[1].trim();
                    String model = czesci[2].trim();
                    RodzajOperacji kierunek = RodzajOperacji.valueOf(czesci[3].trim().toUpperCase());
                    LocalTime czas = LocalTime.parse(czesci[4].trim());
                    double paliwo = Double.parseDouble(czesci[5].trim());
                    oczekujace.add(new WpisLotu(numer, reg, model, kierunek, czas, paliwo));
                } catch (IllegalArgumentException ignored) {
                    // Pomijamy uszkodzony wiersz, żeby nie wyłożyć całej symulacji
                }
            }
        } catch (IOException ignored) {
            // Brak pliku lub błąd odczytu -> pusta lista
        }
    }

    @Override
    public List<Lot> pobierzLotyDoCzasu(LocalTime czas) {
        LocalTime granica = (czas != null) ? czas : LocalTime.MAX;
        List<Lot> gotowe = new ArrayList<>();
        var it = oczekujace.iterator();
        while (it.hasNext()) {
            WpisLotu wpis = it.next();
            if (!wpis.planowanyCzas.isAfter(granica)) {
                Samolot samolot = new Samolot(wpis.rejestracja, wpis.model);
                gotowe.add(new Lot(wpis.numerLotu, samolot, wpis.kierunek, wpis.planowanyCzas, wpis.paliwoKg));
                it.remove();
            }
        }
        return gotowe;
    }

    private record WpisLotu(
            String numerLotu,
            String rejestracja,
            String model,
            RodzajOperacji kierunek,
            LocalTime planowanyCzas,
            double paliwoKg
    ) {
    }
    @Override
    public boolean czyWyczerpane() {
        return oczekujace.isEmpty();    }
}