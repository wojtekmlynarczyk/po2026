package model;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class Lot {
    private static final DateTimeFormatter FORMAT_CZASU = DateTimeFormatter.ofPattern("HH:mm");

    private final String numerLotu;
    private final RodzajOperacji kierunek;
    private final LocalTime planowanyCzas;
    private final Samolot samolot;
    private int opoznienieMin;
    private double paliwoKg;
    private StatusLotu status;

    public Lot(String numerLotu, Samolot samolot) {
        this(
                numerLotu,
                samolot,
                RodzajOperacji.PRZYLOT,
                LocalTime.of(12, 0),
                domyslnePaliwoDlaSamolotu(samolot)
        );
    }

    public Lot(String numerLotu,
               Samolot samolot,
               RodzajOperacji kierunek,
               LocalTime planowanyCzas,
               double paliwoKg) {
        Objects.requireNonNull(numerLotu, "Numer lotu nie może być null");
        if (numerLotu.isBlank()) {
            throw new IllegalArgumentException("Numer lotu nie może być pusty");
        }
        this.numerLotu = numerLotu;
        this.samolot = Objects.requireNonNull(samolot, "Samolot nie może być null");
        this.kierunek = Objects.requireNonNull(kierunek, "Kierunek operacji nie może być null");
        this.planowanyCzas = Objects.requireNonNull(planowanyCzas, "Planowany czas nie może być null");
        this.paliwoKg = Math.max(0.0, paliwoKg);
        this.opoznienieMin = 0;
        this.status = (kierunek == RodzajOperacji.PRZYLOT)
                ? StatusLotu.ZBLIZANIE
                : StatusLotu.KOLOWANIE_DO_STARTU;
    }

    private static double domyslnePaliwoDlaSamolotu(Samolot samolot) {
        ProfilSpalania profil = samolot.getProfil();
        return profil.getSpalanieDivertKg() + 4.0 * profil.getSpalanieHoldingKgNaKrok();
    }

    public void aktualizujCzasIPaliwo(int minuty, ProfilSpalania profil) {
        aktualizujCzasIPaliwo(minuty, null, profil);
    }

    public void aktualizujCzasIPaliwo(int minuty, LocalTime aktualnyCzas, ProfilSpalania profil) {
        if (minuty <= 0) {
            return;
        }

        boolean czekaNaObsluge = status == StatusLotu.ZBLIZANIE
                || status == StatusLotu.ODEJSCIE_NA_DRUGI_KRAG
                || status == StatusLotu.OCZEKUJACY
                || status == StatusLotu.KOLOWANIE_DO_STARTU;

        if (czekaNaObsluge) {
            if (aktualnyCzas != null) {
                long roznica = Duration.between(planowanyCzas, aktualnyCzas).toMinutes();
                this.opoznienieMin = (int) Math.max(0, roznica);
            } else {
                this.opoznienieMin += minuty;
            }
        }

        // Spalanie w holdingu liczymy tylko dla przylotów czekających w powietrzu
        if (kierunek == RodzajOperacji.PRZYLOT
                && (status == StatusLotu.ZBLIZANIE || status == StatusLotu.ODEJSCIE_NA_DRUGI_KRAG)) {
            double mnoznikKroku = minuty / 10.0;
            double zuzycie = profil.getSpalanieHoldingKgNaKrok() * mnoznikKroku;
            this.paliwoKg = Math.max(0.0, this.paliwoKg - zuzycie);
        }
    }

    public boolean czyWymagaDivertu(ProfilSpalania profil) {
        return kierunek == RodzajOperacji.PRZYLOT && paliwoKg <= profil.getSpalanieDivertKg();
    }

    public void zmienStatus(StatusLotu status) {
        this.status = Objects.requireNonNull(status, "Status lotu nie może być null");
    }

    public String getNumerLotu() {
        return numerLotu;
    }

    public RodzajOperacji getKierunek() {
        return kierunek;
    }

    public LocalTime getPlanowanyCzas() {
        return planowanyCzas;
    }

    public int getOpoznienieMin() {
        return opoznienieMin;
    }

    public double getPaliwoKg() {
        return paliwoKg;
    }

    public Samolot getSamolot() {
        return samolot;
    }

    public StatusLotu getStatus() {
        return status;
    }

    @Override
    public String toString() {
        String opoznienie = (opoznienieMin > 0) ? (" +" + opoznienieMin + " min") : "";
        String paliwo = (kierunek == RodzajOperacji.PRZYLOT)
                ? String.format(" | paliwo: %.0f kg", paliwoKg)
                : "";
        return numerLotu + " [" + kierunek + " " + planowanyCzas.format(FORMAT_CZASU) + opoznienie + "]"
                + " | " + samolot + paliwo + " | " + status;
    }
}