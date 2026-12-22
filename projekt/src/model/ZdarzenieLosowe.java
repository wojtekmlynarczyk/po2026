package model;

import java.util.Objects;

public class ZdarzenieLosowe {
    private final String id;
    private final String nazwa;
    private final RodzajOperacji rodzaj;
    private final TypZagrozenia zagrozenie;
    private final double waga;
    private final double szansaWypadkuPrzyRyzyku;
    private final int minTury;
    private final int maxTury;
    private final boolean wymagaSluzb;

    public ZdarzenieLosowe(String id,
                           String nazwa,
                           RodzajOperacji rodzaj,
                           TypZagrozenia zagrozenie,
                           double waga,
                           double szansaWypadkuPrzyRyzyku) {
        this(
                id,
                nazwa,
                rodzaj,
                zagrozenie,
                waga,
                szansaWypadkuPrzyRyzyku,
                zagrozenie == TypZagrozenia.BLOKADA_PASA ? 2 : 2,
                zagrozenie == TypZagrozenia.BLOKADA_PASA ? 2 : 4,
                zagrozenie == TypZagrozenia.BLOKADA_PASA
        );
    }

    public ZdarzenieLosowe(String id,
                           String nazwa,
                           RodzajOperacji rodzaj,
                           TypZagrozenia zagrozenie,
                           double waga,
                           double szansaWypadkuPrzyRyzyku,
                           int minTury,
                           int maxTury,
                           boolean wymagaSluzb) {
        this.id = Objects.requireNonNull(id, "ID zdarzenia nie może być null");
        this.nazwa = Objects.requireNonNull(nazwa, "Nazwa zdarzenia nie może być null");
        this.rodzaj = rodzaj;
        this.zagrozenie = Objects.requireNonNull(zagrozenie, "Typ zagrożenia nie może być null");
        this.waga = Math.max(0.0, waga);
        this.szansaWypadkuPrzyRyzyku = Math.max(0.0, Math.min(1.0, szansaWypadkuPrzyRyzyku));
        this.minTury = Math.max(1, minTury);
        this.maxTury = Math.max(this.minTury, maxTury);
        this.wymagaSluzb = wymagaSluzb;
    }

    public boolean czyWymagaDecyzjiRyzyka() {
        return zagrozenie == TypZagrozenia.RYZYKO_PTAKI;
    }

    public boolean isWymagaSluzb() {
        return wymagaSluzb;
    }

    public int getMinTury() {
        return minTury;
    }

    public int getMaxTury() {
        return maxTury;
    }

    public String getId() {
        return id;
    }

    public String getNazwa() {
        return nazwa;
    }

    public RodzajOperacji getRodzaj() {
        return rodzaj;
    }

    public TypZagrozenia getZagrozenie() {
        return zagrozenie;
    }

    public double getWaga() {
        return waga;
    }

    public double getSzansaWypadkuPrzyRyzyku() {
        return szansaWypadkuPrzyRyzyku;
    }
}