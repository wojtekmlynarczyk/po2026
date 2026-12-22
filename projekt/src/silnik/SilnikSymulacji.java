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
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public class SilnikSymulacji {
    private final LotniskoEPKK lotnisko;
    private final ZegarSymulacji zegar;
    private final ZrodloDanych zrodlo;
    private final GeneratorZdarzen generatorZdarzen;
    private final List<ObserwatorSymulacji> obserwatorzy = new ArrayList<>();
    private final List<Lot> kolejkaZgod = new ArrayList<>();
    private final Random randomRyzyka = new Random();

    private ZdarzenieLosowe aktywneZdarzenie;
    private boolean zdarzenieWymagaDecyzji;
    private boolean ryzykoZaakceptowane;

    private int pozostaleTuryBlokady = 0;
    private String nazwaAktywnejEkipy = null;
    private boolean ekipaWTrakcie = false;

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
                kolejkaZgod.remove(zajmujacy);
            } else if (zajmujacy.getStatus() == StatusLotu.START) {
                zajmujacy.zmienStatus(StatusLotu.W_POWIETRZU);
                pas.zwolnij();
                lotnisko.archiwizujLot(zajmujacy);
                kolejkaZgod.remove(zajmujacy);
            }
        }

        // 2. Postęp prac służb na pasie (odliczanie tur)
        if (pas.getStatus() == StatusPasa.ZABLOKOWANY_FOD || pas.getStatus() == StatusPasa.ZAMKNIETY_WYPADEK) {
            if (ekipaWTrakcie && pozostaleTuryBlokady > 0) {
                pozostaleTuryBlokady--;
                if (pozostaleTuryBlokady <= 0) {
                    zakonczPraceEkipy();
                } else {
                    powiadomAlertem(nazwaAktywnejEkipy + ": pozostało " + pozostaleTuryBlokady + " tur(y).");
                }
            }
        }

        // 3. Powrót lotów po odejściu na drugi krąg
        for (Lot lot : lotnisko.getAktywneLoty()) {
            if (lot.getStatus() == StatusLotu.ODEJSCIE_NA_DRUGI_KRAG) {
                lot.zmienStatus(StatusLotu.ZBLIZANIE);
            }
        }

        // 4. Pobranie nowych lotów do bieżącego czasu zegara
        List<Lot> noweLoty = zrodlo.pobierzLotyDoCzasu(zegar.getAktualnyCzas());
        for (Lot lot : noweLoty) {
            lotnisko.dodajLot(lot);
        }

        // 5. Aktualizacja opóźnień i paliwa
        List<Lot> doPrzekierowaniaKrytycznego = new ArrayList<>();
        for (Lot lot : lotnisko.getAktywneLoty()) {
            lot.aktualizujCzasIPaliwo(minuty, zegar.getAktualnyCzas(), lot.getSamolot().getProfil());
            if (lot.getPaliwoKg() <= 0.0 && lot.getStatus() != StatusLotu.LADOWANIE) {
                doPrzekierowaniaKrytycznego.add(lot);
            }
        }
        for (Lot lot : lotnisko.getKolejkaOdlotow()) {
            lot.aktualizujCzasIPaliwo(minuty, zegar.getAktualnyCzas(), lot.getSamolot().getProfil());
        }
        for (Lot lot : doPrzekierowaniaKrytycznego) {
            kolejkaZgod.remove(lot);
            lotnisko.przekieruj(lot);
            powiadomAlertem("Lot " + lot.getNumerLotu() + " awaryjnie przekierowany — wyczerpano paliwo (0 kg).");
        }

        // 6. Losowanie nowego zdarzenia (tylko jeśli nie ma już otwartej decyzji ani blokady)
        if (!zdarzenieWymagaDecyzji && pas.czyDostepny()) {
            ZdarzenieLosowe wylosowane = generatorZdarzen.losujZdarzenie();
            if (wylosowane != null) {
                aktywneZdarzenie = wylosowane;
                zdarzenieWymagaDecyzji = true;
                ryzykoZaakceptowane = false;
                powiadomAlertem("UWAGA [" + wylosowane.getId() + "]: " + wylosowane.getNazwa()
                        + " — auto-tury wstrzymane, wymagana decyzja ATC.");
            } else if (ryzykoZaakceptowane) {
                aktywneZdarzenie = null;
                ryzykoZaakceptowane = false;
            }
        }

        // 7. Kolejka zgód FIFO
        przetworzKolejkeZgod(false);

        powiadomObserwatorow();
    }

    public void decyzjaZamknijPasDlaZdarzenia() {
        int tury = 2;
        String ekipa = "Ekipa FOD / inspekcja pasa";
        if (aktywneZdarzenie != null) {
            if (aktywneZdarzenie.getZagrozenie() == TypZagrozenia.RYZYKO_PTAKI) {
                tury = 1;
                ekipa = "Służba płoszenia ptaków";
            } else if (aktywneZdarzenie.getZagrozenie() == TypZagrozenia.OGRANICZENIE_RUCHU) {
                tury = 2;
                ekipa = "Ekipa techniczna pasa";
            }
        }
        zdarzenieWymagaDecyzji = false;
        ryzykoZaakceptowane = false;
        zablokujPasZTura(tury, ekipa, true);
    }

    public void decyzjaIgnorujZdarzenie() {
        if (aktywneZdarzenie == null) {
            return;
        }
        zdarzenieWymagaDecyzji = false;
        ryzykoZaakceptowane = true;
        powiadomAlertem("Decyzja ATC: pas pozostaje OTWARTY mimo zagrożenia (" + aktywneZdarzenie.getNazwa() + ").");
        przetworzKolejkeZgod(false);
        powiadomObserwatorow();
    }

    public void wyslijEkipeNaPas() {
        PasStartowy pas = lotnisko.getPasStartowy();
        if (pas.getStatus() != StatusPasa.ZABLOKOWANY_FOD && pas.getStatus() != StatusPasa.ZAMKNIETY_WYPADEK) {
            powiadomAlertem("Pas jest wolny — nie trzeba wysyłać ekipy.");
            return;
        }
        if (ekipaWTrakcie) {
            powiadomAlertem(nazwaAktywnejEkipy + " już pracuje (pozostało " + pozostaleTuryBlokady + " tur).");
            return;
        }
        ekipaWTrakcie = true;
        if (pozostaleTuryBlokady <= 0) {
            pozostaleTuryBlokady = (pas.getStatus() == StatusPasa.ZAMKNIETY_WYPADEK) ? 3 : 2;
        }
        if (nazwaAktywnejEkipy == null) {
            nazwaAktywnejEkipy = (pas.getStatus() == StatusPasa.ZAMKNIETY_WYPADEK)
                    ? "Służby ratownicze"
                    : "Ekipa sprzątająca FOD";
        }
        powiadomAlertem("Wysłano: " + nazwaAktywnejEkipy + " (szacowany czas: " + pozostaleTuryBlokady + " tur).");
        powiadomObserwatorow();
    }

    private void zablokujPasZTura(int tury, String nazwaEkipy, boolean autoStartEkipy) {
        PasStartowy pas = lotnisko.getPasStartowy();
        Lot zajmujacy = pas.getZajmujacyLot();
        pas.zablokujFOD();

        if (zajmujacy != null) {
            if (zajmujacy.getKierunek() == RodzajOperacji.PRZYLOT) {
                zajmujacy.zmienStatus(StatusLotu.ODEJSCIE_NA_DRUGI_KRAG);
                powiadomAlertem("Pas zamknięty — lot " + zajmujacy.getNumerLotu() + " odesłany na drugi krąg.");
            } else {
                zajmujacy.zmienStatus(StatusLotu.KOLOWANIE_DO_STARTU);
                powiadomAlertem("Pas zamknięty — start " + zajmujacy.getNumerLotu() + " wstrzymany.");
            }
        }

        this.pozostaleTuryBlokady = Math.max(1, tury);
        this.nazwaAktywnejEkipy = nazwaEkipy;
        this.ekipaWTrakcie = autoStartEkipy;

        powiadomAlertem("Pas zablokowany. " + nazwaEkipy + " — pozostało " + pozostaleTuryBlokady + " tur(y)"
                + (autoStartEkipy ? " (w toku)." : " (wymaga wysłania ekipy!)."));
        powiadomObserwatorow();
    }

    private void zakonczPraceEkipy() {
        PasStartowy pas = lotnisko.getPasStartowy();
        String zakonczona = (nazwaAktywnejEkipy != null) ? nazwaAktywnejEkipy : "Ekipa pasa";
        pozostaleTuryBlokady = 0;
        nazwaAktywnejEkipy = null;
        ekipaWTrakcie = false;
        aktywneZdarzenie = null;
        zdarzenieWymagaDecyzji = false;
        ryzykoZaakceptowane = false;

        pas.odblokuj();
        powiadomAlertem(zakonczona + " zakończyła pracę — pas 07/25 jest ponownie WOLNY.");
        przetworzKolejkeZgod(false);
    }

    public boolean dodajDoKolejkiZgod(String numerLotu) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            powiadomAlertem("Nie znaleziono lotu o numerze: " + numerLotu);
            return false;
        }
        if (lot.getStatus() == StatusLotu.LADOWANIE || lot.getStatus() == StatusLotu.START) {
            return true;
        }
        if (!kolejkaZgod.contains(lot)) {
            kolejkaZgod.add(lot);
            powiadomAlertem("Lot " + lot.getNumerLotu() + " dodany do kolejki zgód (#" + kolejkaZgod.size() + ").");
        }
        przetworzKolejkeZgod(false);
        powiadomObserwatorow();
        return true;
    }

    public boolean usunZKolejkiZgod(String numerLotu) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            return false;
        }
        boolean usunieto = kolejkaZgod.remove(lot);
        if (usunieto) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " zdjęty z kolejki zgód.");
            powiadomObserwatorow();
        }
        return usunieto;
    }

    public int pobierzPozycjeWKolejce(Lot lot) {
        int idx = kolejkaZgod.indexOf(lot);
        return idx >= 0 ? idx + 1 : 0;
    }

    public List<Lot> getKolejkaZgod() {
        return Collections.unmodifiableList(kolejkaZgod);
    }

    public boolean czyWymagaDecyzjiZdarzenia() {
        return aktywneZdarzenie != null && zdarzenieWymagaDecyzji;
    }

    public boolean czyRyzykoZaakceptowane() {
        return aktywneZdarzenie != null && ryzykoZaakceptowane;
    }

    public int getPozostaleTuryBlokady() {
        return pozostaleTuryBlokady;
    }

    public String getNazwaAktywnejEkipy() {
        return nazwaAktywnejEkipy;
    }

    public boolean isEkipaWTrakcie() {
        return ekipaWTrakcie;
    }

    private void przetworzKolejkeZgod(boolean powiadom) {
        if (czyWymagaDecyzjiZdarzenia()) {
            return;
        }
        PasStartowy pas = lotnisko.getPasStartowy();
        while (pas.czyDostepny() && !kolejkaZgod.isEmpty()) {
            Lot nastepny = kolejkaZgod.remove(0);
            if (lotnisko.znajdzLot(nastepny.getNumerLotu()) == null) {
                continue;
            }
            boolean wymus = ryzykoZaakceptowane;
            boolean ok = (nastepny.getKierunek() == RodzajOperacji.PRZYLOT)
                    ? wydajZgodeNaLadowanieWewnetrzna(nastepny, wymus)
                    : wydajZgodeNaStartWewnetrzna(nastepny, wymus);
            if (ok) {
                break;
            }
        }
        if (powiadom) {
            powiadomObserwatorow();
        }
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
        boolean wynik = wydajZgodeNaLadowanieWewnetrzna(lot, wymusPrzyRyzyku || ryzykoZaakceptowane);
        powiadomObserwatorow();
        return wynik;
    }

    private boolean wydajZgodeNaLadowanieWewnetrzna(Lot lot, boolean wymusPrzyRyzyku) {
        if (lot.getKierunek() != RodzajOperacji.PRZYLOT) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " jest odlotem — użyj zgody na start.");
            return false;
        }
        if (lot.getStatus() != StatusLotu.ZBLIZANIE && lot.getStatus() != StatusLotu.ODEJSCIE_NA_DRUGI_KRAG) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " nie może teraz lądować (" + lot.getStatus() + ").");
            return false;
        }

        PasStartowy pas = lotnisko.getPasStartowy();
        if (!pas.czyDostepny()) {
            powiadomAlertem("Odmowa lądowania dla " + lot.getNumerLotu() + " — pas " + pas.getStatus() + ".");
            return false;
        }

        if (aktywneZdarzenie != null && (aktywneZdarzenie.czyWymagaDecyzjiRyzyka() || zdarzenieWymagaDecyzji) && !wymusPrzyRyzyku) {
            powiadomAlertem("RYZYKO (" + aktywneZdarzenie.getNazwa() + ") dla " + lot.getNumerLotu() + ".");
            return false;
        }

        if (aktywneZdarzenie != null && wymusPrzyRyzyku && czyDoszloDoWypadku(aktywneZdarzenie)) {
            kolejkaZgod.remove(lot);
            lotnisko.zarejestrujWypadek(lot);
            aktywneZdarzenie = null;
            zdarzenieWymagaDecyzji = false;
            ryzykoZaakceptowane = false;
            zablokujPasZTura(3, "Służby ratownicze (po wypadku)", true);
            return false;
        }

        kolejkaZgod.remove(lot);
        pas.zajmij(lot);
        lot.zmienStatus(StatusLotu.LADOWANIE);
        if (wymusPrzyRyzyku) {
            zdarzenieWymagaDecyzji = false;
        }
        return true;
    }

    public boolean wydajZgodeNaStart(String numerLotu, boolean wymusPrzyRyzyku) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            powiadomAlertem("Nie znaleziono lotu o numerze: " + numerLotu);
            return false;
        }
        boolean wynik = wydajZgodeNaStartWewnetrzna(lot, wymusPrzyRyzyku || ryzykoZaakceptowane);
        powiadomObserwatorow();
        return wynik;
    }

    private boolean wydajZgodeNaStartWewnetrzna(Lot lot, boolean wymusPrzyRyzyku) {
        if (lot.getKierunek() != RodzajOperacji.ODLOT) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " jest przylotem — użyj zgody na lądowanie.");
            return false;
        }
        if (lot.getStatus() != StatusLotu.KOLOWANIE_DO_STARTU) {
            powiadomAlertem("Lot " + lot.getNumerLotu() + " nie może teraz wystartować (" + lot.getStatus() + ").");
            return false;
        }

        PasStartowy pas = lotnisko.getPasStartowy();
        if (!pas.czyDostepny()) {
            powiadomAlertem("Odmowa startu dla " + lot.getNumerLotu() + " — pas " + pas.getStatus() + ".");
            return false;
        }

        if (aktywneZdarzenie != null && (aktywneZdarzenie.czyWymagaDecyzjiRyzyka() || zdarzenieWymagaDecyzji) && !wymusPrzyRyzyku) {
            powiadomAlertem("RYZYKO (" + aktywneZdarzenie.getNazwa() + ") dla startu " + lot.getNumerLotu() + ".");
            return false;
        }

        if (aktywneZdarzenie != null && wymusPrzyRyzyku && czyDoszloDoWypadku(aktywneZdarzenie)) {
            kolejkaZgod.remove(lot);
            lotnisko.zarejestrujWypadek(lot);
            aktywneZdarzenie = null;
            zdarzenieWymagaDecyzji = false;
            ryzykoZaakceptowane = false;
            zablokujPasZTura(3, "Służby ratownicze (po wypadku)", true);
            return false;
        }

        kolejkaZgod.remove(lot);
        pas.zajmij(lot);
        lot.zmienStatus(StatusLotu.START);
        if (wymusPrzyRyzyku) {
            zdarzenieWymagaDecyzji = false;
        }
        return true;
    }

    private boolean czyDoszloDoWypadku(ZdarzenieLosowe zdarzenie) {
        if (zdarzenie == null) {
            return false;
        }
        if (zdarzenie.getSzansaWypadkuPrzyRyzyku() > 0.0) {
            return generatorZdarzen.losujSzanseWypadku(zdarzenie);
        }
        if (zdarzenie.getZagrozenie() == TypZagrozenia.BLOKADA_PASA) {
            return randomRyzyka.nextDouble() < 0.40;
        }
        return false;
    }

    public boolean przekierujLot(String numerLotu) {
        Lot lot = lotnisko.znajdzLot(numerLotu);
        if (lot == null) {
            powiadomAlertem("Nie znaleziono lotu o numerze: " + numerLotu);
            return false;
        }
        kolejkaZgod.remove(lot);
        PasStartowy pas = lotnisko.getPasStartowy();
        if (pas.getZajmujacyLot() == lot) {
            pas.zwolnij();
        }
        lotnisko.przekieruj(lot);
        powiadomAlertem("Lot " + lot.getNumerLotu() + " przekierowany (divert).");
        przetworzKolejkeZgod(false);
        powiadomObserwatorow();
        return true;
    }

    public void zglosFOD() {
        PasStartowy pas = lotnisko.getPasStartowy();
        zdarzenieWymagaDecyzji = false;
        ryzykoZaakceptowane = false;

        if (pas.getStatus() == StatusPasa.ZABLOKOWANY_FOD || pas.getStatus() == StatusPasa.ZAMKNIETY_WYPADEK) {
            powiadomAlertem("Pas jest już zablokowany (pozostało " + pozostaleTuryBlokady + " tur).");
            powiadomObserwatorow();
            return;
        }
        zablokujPasZTura(2, "Ekipa sprzątająca FOD", false);
    }

    public void usunFOD() {
        PasStartowy pas = lotnisko.getPasStartowy();
        if (pas.getStatus() != StatusPasa.ZABLOKOWANY_FOD && pas.getStatus() != StatusPasa.ZAMKNIETY_WYPADEK) {
            powiadomAlertem("Pas nie jest zablokowany.");
            return;
        }
        zakonczPraceEkipy();
        powiadomObserwatorow();
    }

    public LotniskoEPKK getLotnisko() {
        return lotnisko;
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