package model;

import java.util.Objects;

public class PasStartowy {
    private final String oznaczenie;
    private StatusPasa status;
    private Lot zajmujacyLot;

    public PasStartowy(String oznaczenie) {
        Objects.requireNonNull(oznaczenie, "Oznaczenie pasa nie może być null");
        if (oznaczenie.isBlank()) {
            throw new IllegalArgumentException("Oznaczenie pasa nie może być puste");
        }
        this.oznaczenie = oznaczenie;
        this.status = StatusPasa.WOLNY;
        this.zajmujacyLot = null;
    }

    public boolean czyDostepny() {
        return status == StatusPasa.WOLNY;
    }

    public boolean zajmij(Lot lot) {
        if (lot == null || !czyDostepny()) {
            return false;
        }
        this.zajmujacyLot = lot;
        this.status = StatusPasa.ZAJETY;
        return true;
    }

    public void zwolnij() {
        this.zajmujacyLot = null;
        if (this.status == StatusPasa.ZAJETY) {
            this.status = StatusPasa.WOLNY;
        }
    }

    public void zablokujFOD() {
        this.zajmujacyLot = null;
        this.status = StatusPasa.ZABLOKOWANY_FOD;
    }

    public void odblokuj() {
        if (this.status == StatusPasa.ZABLOKOWANY_FOD) {
            this.status = StatusPasa.WOLNY;
        }
    }

    public String getOznaczenie() {
        return oznaczenie;
    }

    public StatusPasa getStatus() {
        return status;
    }

    public Lot getZajmujacyLot() {
        return zajmujacyLot;
    }

    @Override
    public String toString() {
        return "Pas " + oznaczenie + " [" + status + "]";
    }
}