import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;
import model.RodzajOperacji;
import model.Samolot;
import model.StatusLotu;
import model.StatusPasa;
import silnik.GeneratorZdarzen;
import silnik.SilnikSymulacji;
import silnik.ZegarSymulacji;
import widok.ObserwatorSymulacji;
import zrodlo.ZrodloDanych;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class TestSymulacji {
    public static void main(String[] args) {
        int zaliczone = 0;
        int bledy = 0;

        if (uruchomTest("Ladowanie i archiwizacja", TestSymulacji::testLadowaniaIArchiwizacji)) {
            zaliczone++;
        } else {
            bledy++;
        }

        if (uruchomTest("FOD i odejscie na drugi krag", TestSymulacji::testFODIOdejsciaNaDrugiKrag)) {
            zaliczone++;
        } else {
            bledy++;
        }

        if (uruchomTest("Duplikaty i alerty FOD", TestSymulacji::testDuplikatowFOD)) {
            zaliczone++;
        } else {
            bledy++;
        }

        if (uruchomTest("Spalanie paliwa i opoznienie wzgledem zegara", TestSymulacji::testSpalaniaPaliwaIOpoznienia)) {
            zaliczone++;
        } else {
            bledy++;
        }

        if (uruchomTest("Przekierowanie lotu (divert)", TestSymulacji::testPrzekierowaniaLotu)) {
            zaliczone++;
        } else {
            bledy++;
        }

        if (uruchomTest("Start odlotu i archiwizacja", TestSymulacji::testStartuOdlotu)) {
            zaliczone++;
        } else {
            bledy++;
        }

        System.out.println("\nPodsumowanie: " + zaliczone + " PASS, " + bledy + " FAIL");
        if (bledy > 0) {
            System.exit(1);
        }
    }

    private static boolean uruchomTest(String nazwa, Runnable test) {
        try {
            test.run();
            System.out.println("[PASS] " + nazwa);
            return true;
        } catch (AssertionError | RuntimeException e) {
            System.out.println("[FAIL] " + nazwa + " -> " + e.getMessage());
            return false;
        }
    }

    private static void testLadowaniaIArchiwizacji() {
        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        List<Lot> kolejka = new ArrayList<>();
        kolejka.add(new Lot("LO101", new Samolot("SP-LWA", "Boeing 737-800")));
        ZrodloDanych zrodlo = czas -> {
            List<Lot> kopia = new ArrayList<>(kolejka);
            kolejka.clear();
            return kopia;
        };

        SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo);
        silnik.dodajObserwatora(new CichyObserwator());

        silnik.wykonajKrok();
        assertTrue(lotnisko.znajdzLot("LO101") != null, "Lot LO101 powinien być aktywny");

        assertTrue(silnik.wydajZgodeNaLadowanie("LO101"), "Zgoda na lądowanie powinna przejść");
        assertTrue(pas.getStatus() == StatusPasa.ZAJETY, "Pas powinien być zajęty");
        assertTrue(lotnisko.znajdzLot("LO101").getStatus() == StatusLotu.LADOWANIE, "Status powinien być LADOWANIE");

        silnik.wykonajKrok();
        assertTrue(pas.getStatus() == StatusPasa.WOLNY, "Pas powinien być wolny po lądowaniu");
        assertTrue(lotnisko.znajdzLot("LO101") == null, "LO101 powinien zniknąć z aktywnych");
        assertTrue(lotnisko.getZakonczoneLoty().size() == 1, "LO101 powinien trafić do archiwum");
        assertTrue(lotnisko.getZakonczoneLoty().get(0).getStatus() == StatusLotu.NA_ZIEMI, "Status w archiwum to NA_ZIEMI");
    }

    private static void testFODIOdejsciaNaDrugiKrag() {
        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        Lot lot = new Lot("FR202", new Samolot("SP-RKA", "Boeing 737 MAX 8"));
        ZrodloDanych zrodlo = czas -> List.of(lot);

        SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo);
        silnik.dodajObserwatora(new CichyObserwator());

        silnik.wykonajKrok();
        assertTrue(silnik.wydajZgodeNaLadowanie("FR202"), "FR202 powinien dostać zgodę");

        silnik.zglosFOD();
        assertTrue(pas.getStatus() == StatusPasa.ZABLOKOWANY_FOD, "Pas powinien być zablokowany przez FOD");
        assertTrue(pas.getZajmujacyLot() == null, "Pas nie powinien mieć zajmującego lotu po FOD");
        assertTrue(lot.getStatus() == StatusLotu.ODEJSCIE_NA_DRUGI_KRAG, "Lot powinien odejść na drugi krąg");

        silnik.wykonajKrok();
        assertTrue(lot.getStatus() == StatusLotu.ZBLIZANIE, "Po kroku lot powinien wrócić na ZBLIZANIE");

        silnik.usunFOD();
        assertTrue(pas.getStatus() == StatusPasa.WOLNY, "Po usunięciu FOD pas powinien być WOLNY");
        assertTrue(silnik.wydajZgodeNaLadowanie("FR202"), "Po usunięciu FOD lądowanie powinno znów działać");
    }

    private static void testDuplikatowFOD() {
        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        ZrodloDanych zrodlo = czas -> List.of();
        CichyObserwator obs = new CichyObserwator();

        SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo);
        silnik.dodajObserwatora(obs);

        silnik.usunFOD();
        assertTrue(obs.ostatniAlert != null && obs.ostatniAlert.contains("nie jest zablokowany"),
                "Powinien być alert przy usuwaniu nieistniejącego FOD");

        silnik.zglosFOD();
        obs.ostatniAlert = null;
        silnik.zglosFOD();
        assertTrue(obs.ostatniAlert != null && obs.ostatniAlert.contains("już zablokowany"),
                "Powinien być alert przy ponownym FOD");
    }

    private static void testSpalaniaPaliwaIOpoznienia() {
        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        Samolot samolot = new Samolot("SP-LWB", "Boeing 737-800");
        Lot lot = new Lot("LO303", samolot, RodzajOperacji.PRZYLOT, LocalTime.of(8, 10), 3000.0);
        ZrodloDanych zrodlo = czas -> List.of(lot);

        SilnikSymulacji silnik = new SilnikSymulacji(
                lotnisko,
                zrodlo,
                new ZegarSymulacji(LocalTime.of(8, 0)),
                new GeneratorZdarzen(0.0)
        );
        silnik.dodajObserwatora(new CichyObserwator());

        // Krok na 08:10 -> lot pojawia się o swoim czasie (opóźnienie 0), ale spala 1 krok holdingu (400 kg)
        silnik.wykonajKrok(10);
        assertTrue(lot.getOpoznienieMin() == 0, "O 08:10 opóźnienie powinno wynosić 0 min");
        assertTrue(Math.abs(lot.getPaliwoKg() - 2600.0) < 0.01, "Paliwo powinno spaść do 2600 kg");

        // Krok na 08:20 -> opóźnienie 10 min, paliwo 2200 kg
        silnik.wykonajKrok(10);
        assertTrue(lot.getOpoznienieMin() == 10, "O 08:20 opóźnienie powinno wynosić 10 min");
        assertTrue(Math.abs(lot.getPaliwoKg() - 2200.0) < 0.01, "Paliwo powinno spaść do 2200 kg");
    }

    private static void testPrzekierowaniaLotu() {
        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        Lot lot = new Lot("QR550", new Samolot("A7-BAX", "Boeing 777-300ER"), RodzajOperacji.PRZYLOT, LocalTime.of(8, 10), 9000.0);
        ZrodloDanych zrodlo = czas -> List.of(lot);

        SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo);
        silnik.dodajObserwatora(new CichyObserwator());

        silnik.wykonajKrok(10);
        assertTrue(silnik.przekierujLot("QR550"), "Przekierowanie powinno się udać");
        assertTrue(lotnisko.znajdzLot("QR550") == null, "Przekierowany lot nie powinien być aktywny");
        assertTrue(lotnisko.getPrzekierowaneLoty().size() == 1, "Lot powinien trafić do listy przekierowanych");
        assertTrue(lot.getStatus() == StatusLotu.PRZEKIEROWANY, "Status lotu powinien być PRZEKIEROWANY");
    }

    private static void testStartuOdlotu() {
        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        Lot odlot = new Lot("LH410", new Samolot("D-AIXA", "Airbus A320"), RodzajOperacji.ODLOT, LocalTime.of(8, 10), 0.0);
        ZrodloDanych zrodlo = czas -> List.of(odlot);

        SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo);
        silnik.dodajObserwatora(new CichyObserwator());

        silnik.wykonajKrok(10);
        assertTrue(lotnisko.getKolejkaOdlotow().size() == 1, "Odlot powinien być w kolejce odlotów");
        assertTrue(silnik.wydajZgodeNaStart("LH410", false), "Zgoda na start powinna przejść");
        assertTrue(odlot.getStatus() == StatusLotu.START, "Status odlotu powinien być START");
        assertTrue(pas.getStatus() == StatusPasa.ZAJETY, "Pas powinien być zajęty przez startujący lot");

        silnik.wykonajKrok(10);
        assertTrue(pas.getStatus() == StatusPasa.WOLNY, "Po starcie pas powinien być wolny");
        assertTrue(odlot.getStatus() == StatusLotu.W_POWIETRZU, "Po starcie status powinien być W_POWIETRZU");
        assertTrue(lotnisko.getZakonczoneLoty().size() == 1, "Odlot powinien trafić do archiwum");
    }

    private static void assertTrue(boolean warunek, String komunikat) {
        if (!warunek) {
            throw new AssertionError(komunikat);
        }
    }

    private static class CichyObserwator implements ObserwatorSymulacji {
        String ostatniAlert;

        @Override
        public void aktualizuj(LotniskoEPKK lotnisko) {
        }

        @Override
        public void zglosAlert(String komunikat) {
            this.ostatniAlert = komunikat;
        }
    }
}