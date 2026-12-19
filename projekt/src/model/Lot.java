package model;

public class Lot {
    private final String numerLotu;
    private final Samolot samolot;
    private StatusLotu status;

    public Lot(String numerLotu, Samolot samolot) {
        this.numerLotu = numerLotu;
        this.samolot = samolot;
        this.status = StatusLotu.ZBLIZANIE;
    }

    public void zmienStatus(StatusLotu status) {
        this.status = status;
    }

    public String getNumerLotu() {
        return numerLotu;
    }

    public Samolot getSamolot() {
        return samolot;
    }

    public StatusLotu getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return numerLotu + " | " + samolot + " | " + status;
    }
}