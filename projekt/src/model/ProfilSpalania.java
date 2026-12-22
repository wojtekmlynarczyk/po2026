package model;

import java.util.Objects;

public class ProfilSpalania {
    private final KategoriaSamolotu kategoria;
    private final double spalanieHoldingKgNaKrok;
    private final double spalanieGoAroundKg;
    private final double spalanieDivertKg;

    public ProfilSpalania(KategoriaSamolotu kategoria,
                          double spalanieHoldingKgNaKrok,
                          double spalanieGoAroundKg,
                          double spalanieDivertKg) {
        this.kategoria = Objects.requireNonNull(kategoria, "Kategoria nie może być null");
        this.spalanieHoldingKgNaKrok = spalanieHoldingKgNaKrok;
        this.spalanieGoAroundKg = spalanieGoAroundKg;
        this.spalanieDivertKg = spalanieDivertKg;
    }

    public KategoriaSamolotu getKategoria() {
        return kategoria;
    }

    public double getSpalanieHoldingKgNaKrok() {
        return spalanieHoldingKgNaKrok;
    }

    public double getSpalanieGoAroundKg() {
        return spalanieGoAroundKg;
    }

    public double getSpalanieDivertKg() {
        return spalanieDivertKg;
    }

    @Override
    public String toString() {
        return kategoria.name();
    }
}