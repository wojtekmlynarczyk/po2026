package widok;

import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;

import java.util.List;

public class WidokKonsolowy implements ObserwatorSymulacji {

    @Override
    public void aktualizuj(LotniskoEPKK lotnisko) {
        PasStartowy pas = lotnisko.getPasStartowy();
        List<Lot> przyloty = lotnisko.getAktywneLoty();
        List<Lot> odloty = lotnisko.getKolejkaOdlotow();

        System.out.println("\n====================================================");
        System.out.println("   LOTNISKO KRAKÓW-BALICE (EPKK) - STAN BIEŻĄCY     ");
        System.out.println("====================================================");

        String infoPas = pas.toString();
        if (pas.getZajmujacyLot() != null) {
            infoPas += " -> zajęty przez: " + pas.getZajmujacyLot().getNumerLotu();
        }
        System.out.println("STAN PASA: " + infoPas);
        System.out.println("----------------------------------------------------");

        System.out.println("PRZYLOTY (" + przyloty.size() + "):");
        if (przyloty.isEmpty()) {
            System.out.println("  (brak aktywnych przylotów)");
        } else {
            for (Lot lot : przyloty) {
                System.out.println("  - " + lot);
            }
        }

        System.out.println("----------------------------------------------------");
        System.out.println("ODLOTY / KOLEJKA DO STARTU (" + odloty.size() + "):");
        if (odloty.isEmpty()) {
            System.out.println("  (brak oczekujących odlotów)");
        } else {
            for (Lot lot : odloty) {
                System.out.println("  - " + lot);
            }
        }
        System.out.println("====================================================\n");
    }

    public void wyswietlWszystkieLoty(LotniskoEPKK lotnisko) {
        List<Lot> przyloty = lotnisko.getAktywneLoty();
        List<Lot> odloty = lotnisko.getKolejkaOdlotow();
        List<Lot> zakonczone = lotnisko.getZakonczoneLoty();
        List<Lot> przekierowane = lotnisko.getPrzekierowaneLoty();
        List<Lot> awarie = lotnisko.getZdarzeniaAwaryjne();

        System.out.println("\n====================================================");
        System.out.println("   LOTNISKO EPKK - PEŁNY WYKAZ OPERACJI             ");
        System.out.println("====================================================");
        wypiszListe("AKTYWNE PRZYLOTY", przyloty);
        wypiszListe("KOLEJKA ODLOTÓW", odloty);
        wypiszListe("ZAKOŃCZONE (NA_ZIEMI / W_POWIETRZU)", zakonczone);
        wypiszListe("PRZEKIEROWANE (DIVERT)", przekierowane);
        wypiszListe("ZDARZENIA AWARYJNE / WYPADKI", awarie);
        System.out.println("====================================================\n");
    }

    private void wypiszListe(String naglowek, List<Lot> lista) {
        System.out.println(naglowek + " (" + lista.size() + "):");
        if (lista.isEmpty()) {
            System.out.println("  (brak)");
        } else {
            for (Lot lot : lista) {
                System.out.println("  - " + lot);
            }
        }
        System.out.println("----------------------------------------------------");
    }

    @Override
    public void zglosAlert(String komunikat) {
        System.out.println("\n[!!! ALERT ATC !!!] " + komunikat + "\n");
    }
}