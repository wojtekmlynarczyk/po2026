package model;

import java.util.Objects;

public class ZdarzenieLosowe {
    private final String id;
    private final String nazwa;
    private final RodzajOperacji rodzaj;
    private final TypZagrozenia zagrozenie;
    private final double waga;
    private final double szansaWypadkuPrzyRyzyku;

    public ZdarzenieLosowe(String id,
                           String nazwa,
                           RodzajOperacji rodzaj,
                           TypZagrozenia zagrozenie,
                           double waga,
                           double szansaWypadkuPrzyRyzyku) {
        this.id = Objects.requireNonNull(id, "ID zdarzenia nie może być null");
        this.nazwa = Objects.requireNonNull(nazwa, "Nazwa zdarzenia nie może być null");
        this.rodzaj = rodzaj;
        this.zagrozenie = Objects.requireNonNull(zagrozenie, "Typ zagrożenia nie może być null");
        this.waga = Math.max(0.0, waga);
        this.szansaWypadkuPrzyRyzyku = Math.max(0.0, Math.min(1.0, szansaWypadkuPrzyRyzyku));
    }

    public boolean czyWymagaDecyzjiRyzyka() {
        return zagrozenie == TypZagrozenia.RYZYKO_PTAKI;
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