package zrodlo;

import model.Lot;
import model.Samolot;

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
    public List<Lot> pobierzNoweLoty() {
        List<Lot> noweLoty = new ArrayList<>();
        int liczbaLotow = 1 + random.nextInt(2);

        for (int i = 0; i < liczbaLotow; i++) {
            String linia = LINIE[random.nextInt(LINIE.length)];
            int numer = 100 + random.nextInt(900);
            String numerLotu = linia + numer;

            String znakWywolawczy = "SP-" + (char) ('A' + random.nextInt(26))
                    + (char) ('A' + random.nextInt(26))
                    + (char) ('A' + random.nextInt(26));
            String model = MODELE[random.nextInt(MODELE.length)];

            Samolot samolot = new Samolot(znakWywolawczy, model);
            noweLoty.add(new Lot(numerLotu, samolot));
        }

        return noweLoty;
    }
}