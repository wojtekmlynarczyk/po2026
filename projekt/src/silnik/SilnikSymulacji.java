package silnik;

import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;
import model.RodzajOperacji;
import model.StatusLotu;
import model.StatusPasa;
import model.TypZagrozenia;
import model.ZdarzenieLosowe;
import widok.ObserwatorSymulacji;
import zrodlo.ZrodloDanych;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SilnikSymulacji {
    private final LotniskoEPKK lotnisko;
    private final ZegarSymulacji zegar;
    private final ZrodloDanych zrodlo;
    private final GeneratorZdarzen generatorZdarzen;
    private final List<ObserwatorSymulacji> obserwatorzy = new ArrayList<>();
    private ZdarzenieLosowe aktywneZdarzenie;

    public SilnikSymulacji(LotniskoEPKK lotnisko, ZrodloDanych zrodlo) {
        this(lotnisko, zrodlo, new ZegarSymulacji(LocalTime.of(8, 0)), new GeneratorZdarzen(0.0));
    }

    public SilnikSymulacji(LotniskoEPKK lotnisko,
                           ZrodloDanych zrodlo,
                           ZegarSymulacji zegar,
                           GeneratorZdarzen generatorZdarzen) {
        this.lotnisko = Objects.requireNonNull(lotnisko, "Lotnisko nie może być null");
        this.zrodlo = Objects.requireNonNull(zrodlo, "Źródło danych nie może być null");
        this.zegar = Objects.requireNonNull(zegar, "Zegar symulacji nie może być null");
        this.generatorZdarzen = Objects.requireNonNull(generatorZdarzen, "Generator zdarzeń nie może być null");
    }

    public void dodajObserwatora(ObserwatorSymulacji obs) {
        if (obs != null && !obserwatorzy.contains(obs)) {
            obserwatorzy.add(obs);
        }
    }

    public void wykonajKrok() {
        wykonajKrok(10);
    }

    public void wykonajKrok(int minuty) {
        if (minuty <= 0) {
            powiadomAlertem("Skok czasu musi być większy od 0 minut.");
            return;
        }

        zegar.przesun(minuty);
        PasStartowy pas = lotnisko.getPasStartowy();

        // 1. Zakończenie bieżącej operacji na pasie (lądowanie lub start)
        Lot zajmujacy = pas.getZajmujacyLot();
        if (zajmujacy != null) {
            if (zajmujacy.getStatus() == StatusLotu.LADOWANIE) {
                zajmujacy.zmienStatus(StatusLotu.NA_ZIEMI);
                pas.zwolnij();
                lotnisko.archiwizujLot(zajmujacy);
            } else if (zajmujacy.getStatus() == StatusLotu.START) {
                zajmujacy.zmienStatus(StatusLotu.W_POWIETRZU);
                pas.zwolnij();
                lotnisko.archiwizujLot(zajmujacy);
            }
        }

        // 2. Powrót lotów po odejściu na drugi krąg
        for (Lot lot : lotnisko.getAktywneLoty()) {
            if (lot.getStatus() == StatusLotu.ODEJSCIE_NA_DRUGI_KRAG) {
                lot.zmienStatus(StatusLotu.ZBLIZANIE);
            }
        }

        // 3. Pobranie nowych lotów do bieżącego czasu zegara
        List<Lot> noweLoty = zrodlo.pobierzLotyDoCzasu(zegar.getAktualnyCzas());
        for (Lot lot : noweLoty) {
            lotnisko.dodajLot(lot);
        }

        // 4. Aktualizacja opóźnień i paliwa dla aktywnych przylotów + opóźnień dla odlotów
        List<Lot> doPrzekierowaniaKrytycznego = new ArrayList<>();
        for (Lot lot : lotnisko.getAktywneLoty()) {
            lot.aktualizujCzasIPaliwo(minuty, zegar.getAktualnyCzas(), lot.getSamolot().getProfil());
            if (lot.czyWymagaDivertu(lot.getSamolot().getProfil()) && lot.getStatus() != StatusLotu.LADOWANIE) {
                powiadomAlertem("KRYTYCZNE PALIWO! Lot " + lot.getNumerLotu() + " osiągnął rezerwę divertu.");
                if (lot.getPaliwoKg() <= 0.0) {
                    doPrzekierowaniaKrytycznego.add(lot);
                }
            }
        }
        for (Lot lot : lotnisko.getKolejkaOdlotow()) {
            lot.aktualizujCzasIPaliwo(minuty, zegar.getAktualnyCzas(), lot.getSamolot().getProfil());
        }
        for (Lot lot : doPrzekierowaniaKrytycznego) {
            lotnisko.przekieruj(lot);
            powiadomAlertem("Lot " + lot.getNumerLotu() + " przekierowany z powodu wyczerpania paliwa.");
        }

        // 5. Losowanie zdarzenia z puli (jeśli aktywne)
        ZdarzenieLosowe wylosowane = generatorZdarzen.losujZdarzenie();
        if (wylosowane != null) {
            aktywneZdarzenie = wylosowane;
            if (wylosowane.getZagrozenie() == TypZagrozenia.BLOKADA_PASA) {
                zglosFOD();
            } else {
                powiadomAlertem("ZDARZENIE [" + wylosowane.getId() + "]: " + wylosowane.getNazwa()
                        + (wylosowane.czyWymagaDecyzjiRyzyka() ? " (ryzyko przy decyzji ATC!)" : ""));
            }
        }

        powiadomObserwatorow();
    }

    public boolean wydajZgodeNaLadowanie(String numerLotu) {
        return wydajZgodeNaLadowanie(numerLotu, false);
    }

    public boolean wydajZgodeNaLadowanie(String numerLotu, boolean wymusPrzyRyzyku) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            powiadomAlertem("Nie znaleziono lotu o numerze: " + numerLotu);
            return false;
        }
        if (lot.getKierunek() != RodzajOperacji.PRZYLOT) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " jest odlotem — użyj zgody na start.");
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

        if (aktywneZdarzenie != null && aktywneZdarzenie.czyWymagaDecyzjiRyzyka() && !wymusPrzyRyzyku) {
            powiadomAlertem("RYZYKO (" + aktywneZdarzenie.getNazwa() + ") dla " + lot.getNumerLotu()
                    + " — potwierdź decyzję z wymuszeniem ryzyka.");
            return false;
        }

        if (aktywneZdarzenie != null && wymusPrzyRyzyku && generatorZdarzen.losujSzanseWypadku(aktywneZdarzenie)) {
            lotnisko.zarejestrujWypadek(lot);
            powiadomAlertem("WYPADEK PRZY LĄDOWANIU! Lot " + lot.getNumerLotu() + " rozbity (" + aktywneZdarzenie.getNazwa() + ").");
            aktywneZdarzenie = null;
            powiadomObserwatorow();
            return false;
        }

        pas.zajmij(lot);
        lot.zmienStatus(StatusLotu.LADOWANIE);
        aktywneZdarzenie = null;
        powiadomObserwatorow();
        return true;
    }

    public boolean wydajZgodeNaStart(String numerLotu, boolean wymusPrzyRyzyku) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            powiadomAlertem("Nie znaleziono lotu o numerze: " + numerLotu);
            return false;
        }
        if (lot.getKierunek() != RodzajOperacji.ODLOT) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " jest przylotem — użyj zgody na lądowanie.");
            return false;
        }
        if (lot.getStatus() != StatusLotu.KOLOWANIE_DO_STARTU) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " nie może teraz wystartować (status: " + lot.getStatus() + ").");
            return false;
        }

        PasStartowy pas = lotnisko.getPasStartowy();
        if (!pas.czyDostepny()) {
            powiadomAlertem("Odmowa startu dla " + lot.getNumerLotu() + " — pas " + pas.getOznaczenie()
                    + " jest niedostępny (" + pas.getStatus() + ")!");
            return false;
        }

        if (aktywneZdarzenie != null && aktywneZdarzenie.czyWymagaDecyzjiRyzyka() && !wymusPrzyRyzyku) {
            powiadomAlertem("RYZYKO (" + aktywneZdarzenie.getNazwa() + ") dla startu " + lot.getNumerLotu()
                    + " — potwierdź decyzję z wymuszeniem ryzyka.");
            return false;
        }

        if (aktywneZdarzenie != null && wymusPrzyRyzyku && generatorZdarzen.losujSzanseWypadku(aktywneZdarzenie)) {
            lotnisko.zarejestrujWypadek(lot);
            powiadomAlertem("WYPADEK PRZY STARCIE! Lot " + lot.getNumerLotu() + " rozbity (" + aktywneZdarzenie.getNazwa() + ").");
            aktywneZdarzenie = null;
            powiadomObserwatorow();
            return false;
        }

        pas.zajmij(lot);
        lot.zmienStatus(StatusLotu.START);
        aktywneZdarzenie = null;
        powiadomObserwatorow();
        return true;
    }

    public boolean przekierujLot(String numerLotu) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            powiadomAlertem("Nie znaleziono lotu o numerze: " + numerLotu);
            return false;
        }
        PasStartowy pas = lotnisko.getPasStartowy();
        if (pas.getZajmujacyLot() == lot) {
            pas.zwolnij();
        }
        lotnisko.przekieruj(lot);
        powiadomAlertem("Lot " + lot.getNumerLotu() + " został przekierowany na inne lotnisko.");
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
            if (ladujacy.getKierunek() == RodzajOperacji.PRZYLOT) {
                ladujacy.zmienStatus(StatusLotu.ODEJSCIE_NA_DRUGI_KRAG);
                powiadomAlertem("INCYDENT FOD! Pas " + pas.getOznaczenie() + " zablokowany. Lot "
                        + ladujacy.getNumerLotu() + " odesłany na drugi krąg!");
            } else {
                ladujacy.zmienStatus(StatusLotu.KOLOWANIE_DO_STARTU);
                powiadomAlertem("INCYDENT FOD! Pas " + pas.getOznaczenie() + " zablokowany. Start "
                        + ladujacy.getNumerLotu() + " wstrzymany!");
            }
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
        aktywneZdarzenie = null;
        powiadomAlertem("FOD usunięty: Pas " + pas.getOznaczenie() + " jest ponownie wolny.");
        powiadomObserwatorow();
    }

    public ZegarSymulacji getZegar() {
        return zegar;
    }

    public ZdarzenieLosowe getAktywneZdarzenie() {
        return aktywneZdarzenie;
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