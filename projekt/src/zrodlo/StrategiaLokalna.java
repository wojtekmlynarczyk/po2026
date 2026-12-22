package zrodlo;

import model.Lot;
import model.RodzajOperacji;
import model.Samolot;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class StrategiaLokalna implements ZrodloDanych {
    private static final String[] LINIE = {"LO", "FR", "W6", "LH", "KL", "GA"};
    private static final String[] MODELE = {
            "Cessna 172",
            "Piper PA-28",
            "Diamond DA40",
            "Boeing 737-800",
            "Airbus A320",
            "Embraer 195",
            "Boeing 737 MAX 8",
            "Airbus A321neo",
            "Boeing 777-300ER",
            "Boeing 787-9",
            "Airbus A350-900"
    };

    private final Random random = new Random();

    @Override
    public List<Lot> pobierzLotyDoCzasu(LocalTime czas) {
        List<Lot> noweLoty = new ArrayList<>();
        int liczbaLotow = 1 + random.nextInt(2);
        LocalTime plan = (czas != null) ? czas : LocalTime.of(12, 0);

        for (int i = 0; i < liczbaLotow; i++) {
            String linia = LINIE[random.nextInt(LINIE.length)];
            int numer = 100 + random.nextInt(900);
            String numerLotu = linia + numer;

            String znakWywolawczy = "SP-" + (char) ('A' + random.nextInt(26))
                    + (char) ('A' + random.nextInt(26))
                    + (char) ('A' + random.nextInt(26));
            String model = MODELE[random.nextInt(MODELE.length)];
            RodzajOperacji kierunek = random.nextBoolean() ? RodzajOperacji.PRZYLOT : RodzajOperacji.ODLOT;

            Samolot samolot = new Samolot(znakWywolawczy, model);
            double paliwoStartowe = samolot.getProfil().getSpalanieDivertKg()
                    + (3 + random.nextInt(5)) * samolot.getProfil().getSpalanieHoldingKgNaKrok();

            noweLoty.add(new Lot(numerLotu, samolot, kierunek, plan, paliwoStartowe));
        }

        return noweLoty;
    }
}