package silnik;

import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;
import model.StatusLotu;
import model.StatusPasa;
import widok.ObserwatorSymulacji;
import zrodlo.ZrodloDanych;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SilnikSymulacji {
    private final LotniskoEPKK lotnisko;
    private final ZrodloDanych zrodlo;
    private final List<ObserwatorSymulacji> obserwatorzy = new ArrayList<>();

    public SilnikSymulacji(LotniskoEPKK lotnisko, ZrodloDanych zrodlo) {
        this.lotnisko = Objects.requireNonNull(lotnisko, "Lotnisko nie może być null");
        this.zrodlo = Objects.requireNonNull(zrodlo, "Źródło danych nie może być null");
    }

    public void dodajObserwatora(ObserwatorSymulacji obs) {
        if (obs != null && !obserwatorzy.contains(obs)) {
            obserwatorzy.add(obs);
        }
    }

    public void wykonajKrok() {
        PasStartowy pas = lotnisko.getPasStartowy();

        // 1. Jeśli jakiś samolot właśnie lądował, kończy lądowanie, zwalnia pas i trafia do archiwum
        Lot ladujacy = pas.getZajmujacyLot();
        if (ladujacy != null && ladujacy.getStatus() == StatusLotu.LADOWANIE) {
            ladujacy.zmienStatus(StatusLotu.NA_ZIEMI);
            pas.zwolnij();
            lotnisko.archiwizujLot(ladujacy);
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
        if (pas.getStatus() == StatusPasa.ZABLOKOWANY_FOD) {
            powiadomAlertem("INCYDENT FOD! Pas " + pas.getOznaczenie() + " jest już zablokowany.");
            return;
        }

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
        if (pas.getStatus() != StatusPasa.ZABLOKOWANY_FOD) {
            powiadomAlertem("FOD: Pas " + pas.getOznaczenie() + " nie jest zablokowany przez FOD.");
            return;
        }

        pas.odblokuj();
        powiadomAlertem("FOD usunięty: Pas " + pas.getOznaczenie() + " jest ponownie wolny.");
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