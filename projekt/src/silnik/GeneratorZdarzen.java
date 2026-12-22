package silnik;

import model.RodzajOperacji;
import model.TypZagrozenia;
import model.ZdarzenieLosowe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GeneratorZdarzen {
    private final double prawdopodobienstwoOgolne;
    private final List<ZdarzenieLosowe> pulaZdarzen = new ArrayList<>();
    private final Random random = new Random();

    public GeneratorZdarzen(double prawdopodobienstwoOgolne) {
        this.prawdopodobienstwoOgolne = Math.max(0.0, Math.min(1.0, prawdopodobienstwoOgolne));
        inicjalizujDomyslneScenariusze();
    }

    private void inicjalizujDomyslneScenariusze() {
        // Zjawiska pogodowe / zewnętrzne: losowy czas trwania [minTury, maxTury], bez służb (przycisk Poczekaj)
        pulaZdarzen.add(new ZdarzenieLosowe("Z01", "Stado ptaków w osi podejścia", RodzajOperacji.PRZYLOT, TypZagrozenia.RYZYKO_PTAKI, 1.5, 0.25, 2, 4, false));
        pulaZdarzen.add(new ZdarzenieLosowe("Z02", "Ptaki nad progiem pasa przy starcie", RodzajOperacji.ODLOT, TypZagrozenia.RYZYKO_PTAKI, 1.5, 0.25, 2, 3, false));
        pulaZdarzen.add(new ZdarzenieLosowe("Z05", "Silny boczny podmuch wiatru", null, TypZagrozenia.OGRANICZENIE_RUCHU, 1.4, 0.12, 3, 5, false));
        pulaZdarzen.add(new ZdarzenieLosowe("Z06", "Chwilowe zamglenie przy progu 07", RodzajOperacji.PRZYLOT, TypZagrozenia.OGRANICZENIE_RUCHU, 1.2, 0.10, 2, 4, false));
        pulaZdarzen.add(new ZdarzenieLosowe("Z12", "Turbulencja na niskiej wysokości", RodzajOperacji.PRZYLOT, TypZagrozenia.RYZYKO_PTAKI, 1.0, 0.18, 2, 4, false));
        pulaZdarzen.add(new ZdarzenieLosowe("Z13", "Zator w sektorze TMA Kraków", RodzajOperacji.PRZYLOT, TypZagrozenia.OGRANICZENIE_RUCHU, 1.3, 0.0, 2, 5, false));
        pulaZdarzen.add(new ZdarzenieLosowe("Z14", "Burza / szkwał z wyładowaniami", null, TypZagrozenia.OGRANICZENIE_RUCHU, 1.0, 0.20, 3, 5, false));
        pulaZdarzen.add(new ZdarzenieLosowe("Z15", "Brak łączności z załogą na pierwszym wezwaniu", RodzajOperacji.ODLOT, TypZagrozenia.OGRANICZENIE_RUCHU, 0.6, 0.0, 1, 2, false));

        // Incydenty na pasie: stały czas trwania, wymagają wysłania służb
        pulaZdarzen.add(new ZdarzenieLosowe("Z03", "Wtargnięcie osoby na płytę lotniska", null, TypZagrozenia.BLOKADA_PASA, 0.7, 0.0, 2, 2, true));
        pulaZdarzen.add(new ZdarzenieLosowe("Z04", "Odłamki gumy i FOD na pasie", null, TypZagrozenia.BLOKADA_PASA, 1.2, 0.0, 2, 2, true));
        pulaZdarzen.add(new ZdarzenieLosowe("Z07", "Awaria oświetlenia krawędziowego pasa", null, TypZagrozenia.BLOKADA_PASA, 0.6, 0.08, 2, 2, true));
        pulaZdarzen.add(new ZdarzenieLosowe("Z08", "Zwierzyna leśna w pobliżu ogrodzenia", null, TypZagrozenia.BLOKADA_PASA, 0.8, 0.0, 2, 2, true));
        pulaZdarzen.add(new ZdarzenieLosowe("Z09", "Opóźniony wypychaniec / korek na płycie", RodzajOperacji.ODLOT, TypZagrozenia.BLOKADA_PASA, 1.1, 0.0, 1, 1, true));
        pulaZdarzen.add(new ZdarzenieLosowe("Z10", "Usterka pojazdu follow-me na drodze kołowania", RodzajOperacji.ODLOT, TypZagrozenia.BLOKADA_PASA, 0.7, 0.0, 2, 2, true));
        pulaZdarzen.add(new ZdarzenieLosowe("Z11", "Kontrola czystości pasa po opadach", null, TypZagrozenia.BLOKADA_PASA, 0.9, 0.0, 2, 2, true));
    }

    public ZdarzenieLosowe losujZdarzenie() {
        if (pulaZdarzen.isEmpty() || random.nextDouble() >= prawdopodobienstwoOgolne) {
            return null;
        }
        double sumaWag = 0.0;
        for (ZdarzenieLosowe z : pulaZdarzen) {
            sumaWag += z.getWaga();
        }
        if (sumaWag <= 0.0) {
            return null;
        }
        double los = random.nextDouble() * sumaWag;
        double kumulacja = 0.0;
        for (ZdarzenieLosowe z : pulaZdarzen) {
            kumulacja += z.getWaga();
            if (los <= kumulacja) {
                return z;
            }
        }
        return pulaZdarzen.get(pulaZdarzen.size() - 1);
    }

    public int losujCzasTrwaniaTur(ZdarzenieLosowe zdarzenie) {
        if (zdarzenie == null) {
            return 0;
        }
        int min = zdarzenie.getMinTury();
        int max = zdarzenie.getMaxTury();
        if (max <= min) {
            return min;
        }
        return min + random.nextInt(max - min + 1);
    }

    public boolean losujSzanseWypadku(ZdarzenieLosowe zdarzenie) {
        if (zdarzenie == null) {
            return false;
        }
        return random.nextDouble() < zdarzenie.getSzansaWypadkuPrzyRyzyku();
    }

    public List<ZdarzenieLosowe> getPulaZdarzen() {
        return Collections.unmodifiableList(pulaZdarzen);
    }
}