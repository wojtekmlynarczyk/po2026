import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;
import model.Samolot;
import model.StatusLotu;
import model.StatusPasa;
import silnik.SilnikSymulacji;
import widok.ObserwatorSymulacji;
import zrodlo.ZrodloDanych;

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