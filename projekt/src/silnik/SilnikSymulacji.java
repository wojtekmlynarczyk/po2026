package silnik;

import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;
import model.StatusLotu;
import widok.ObserwatorSymulacji;
import zrodlo.ZrodloDanych;

import java.util.ArrayList;
import java.util.List;

public class SilnikSymulacji {
    private final LotniskoEPKK lotnisko;
    private final ZrodloDanych zrodlo;
    private final List<ObserwatorSymulacji> obserwatorzy = new ArrayList<>();

    public SilnikSymulacji(LotniskoEPKK lotnisko, ZrodloDanych zrodlo) {
        this.lotnisko = lotnisko;
        this.zrodlo = zrodlo;
    }

    public void dodajObserwatora(ObserwatorSymulacji obs) {
        if (obs != null && !obserwatorzy.contains(obs)) {
            obserwatorzy.add(obs);
        }
    }

    public void wykonajKrok() {
        PasStartowy pas = lotnisko.getPasStartowy();

        // 1. Jeśli jakiś samolot właśnie lądował, kończy lądowanie i zwalnia pas
        Lot ladujacy = pas.getZajmujacyLot();
        if (ladujacy != null && ladujacy.getStatus() == StatusLotu.LADOWANIE) {
            ladujacy.zmienStatus(StatusLotu.NA_ZIEMI);
            pas.zwolnij();
        }

        // 2. Samoloty po odejściu na drugi krąg wracają na podejście (ZBLIZANIE)
        for (Lot lot : lotnisko.getAktywneLoty()) {
            if (lot.getStatus() == StatusLotu.ODEJSCIE_NA_DRUGI_KRAG) {
                lot.zmienStatus(StatusLotu.ZBLIZANIE);
            }
        }

        // 3. Pobranie nowych lotów ze strategii (źródła danych)
        List<Lot> noweLoty = zrodlo.pobierzNoweLoty();
        for (Lot lot : noweLoty) {
            lotnisko.dodajLot(lot);
        }

        powiadomObserwatorow();
    }

    public boolean wydajZgodeNaLadowanie(String numerLotu) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            powiadomAlertem("Nie znaleziono lotu o numerze: " + numerLotu);
            return false;
        }

        if (lot.getStatus() != StatusLotu.ZBLIZANIE && lot.getStatus() != StatusLotu.ODEJSCIE_NA_DRUGI_KRAG) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " nie może teraz lądować (obecny status: " + lot.getStatus() + ").");
            return false;
        }

        PasStartowy pas = lotnisko.getPasStartowy();
        if (!pas.czyDostepny()) {
            powiadomAlertem("Odmowa lądowania dla " + lot.getNumerLotu() + " — pas " + pas.getOznaczenie()
                    + " jest niedostępny (" + pas.getStatus() + ")!");
            return false;
        }

        pas.zajmij(lot);
        lot.zmienStatus(StatusLotu.LADOWANIE);
        powiadomObserwatorow();
        return true;
    }

    public void zglosFOD() {
        PasStartowy pas = lotnisko.getPasStartowy();
        Lot ladujacy = pas.getZajmujacyLot();

        pas.zablokujFOD();

        if (ladujacy != null) {
            ladujacy.zmienStatus(StatusLotu.ODEJSCIE_NA_DRUGI_KRAG);
            powiadomAlertem("INCYDENT FOD! Pas " + pas.getOznaczenie() + " zablokowany. Lot "
                    + ladujacy.getNumerLotu() + " odesłany na drugi krąg!");
        } else {
            powiadomAlertem("INCYDENT FOD! Pas " + pas.getOznaczenie() + " został zablokowany.");
        }

        powiadomObserwatorow();
    }

    public void usunFOD() {
        PasStartowy pas = lotnisko.getPasStartowy();
        pas.odblokuj();
        powiadomObserwatorow();
    }

    private void powiadomObserwatorow() {
        for (ObserwatorSymulacji obs : obserwatorzy) {
            obs.aktualizuj(lotnisko);
        }
    }

    private void powiadomAlertem(String komunikat) {
        for (ObserwatorSymulacji obs : obserwatorzy) {
            obs.zglosAlert(komunikat);
        }
    }
}
