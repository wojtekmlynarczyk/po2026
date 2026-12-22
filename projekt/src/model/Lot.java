package model;

import java.util.Objects;

public class Lot {
    private final String numerLotu;
    private final Samolot samolot;
    private StatusLotu status;

    public Lot(String numerLotu, Samolot samolot) {
        Objects.requireNonNull(numerLotu, "Numer lotu nie może być null");
        if (numerLotu.isBlank()) {
            throw new IllegalArgumentException("Numer lotu nie może być pusty");
        }
        this.numerLotu = numerLotu;
        this.samolot = Objects.requireNonNull(samolot, "Samolot nie może być null");
        this.status = StatusLotu.ZBLIZANIE;
    }

    public void zmienStatus(StatusLotu status) {
        this.status = Objects.requireNonNull(status, "Status lotu nie może być null");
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