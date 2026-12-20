package widok;

import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;

import java.util.List;

public class WidokKonsolowy implements ObserwatorSymulacji {

    @Override
    public void aktualizuj(LotniskoEPKK lotnisko) {
        PasStartowy pas = lotnisko.getPasStartowy();
        List<Lot> loty = lotnisko.getAktywneLoty();

        System.out.println("\n==========================================");
        System.out.println("   LOTNISKO KRAKÓW-BALICE (EPKK) - STAN   ");
        System.out.println("==========================================");

        String infoPas = pas.toString();
        if (pas.getZajmujacyLot() != null) {
            infoPas += " -> zajęty przez: " + pas.getZajmujacyLot().getNumerLotu();
        }
        System.out.println("STAN PASA: " + infoPas);
        System.out.println("------------------------------------------");
        System.out.println("AKTYWNE LOTY (" + loty.size() + "):");

        if (loty.isEmpty()) {
            System.out.println("  (brak aktywnych lotów)");
        } else {
            for (Lot lot : loty) {
                System.out.println("  - " + lot);
            }
        }
        System.out.println("==========================================\n");
    }

    @Override
    public void zglosAlert(String komunikat) {
        System.out.println("\n[!!! ALERT ATC !!!] " + komunikat + "\n");
    }
}
