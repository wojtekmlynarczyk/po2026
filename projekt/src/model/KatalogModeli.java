package model;

import java.util.Locale;

public class KatalogModeli {
    private static final ProfilSpalania PROFIL_MALY = new ProfilSpalania(
            KategoriaSamolotu.MALY, 25.0, 40.0, 120.0
    );
    private static final ProfilSpalania PROFIL_SREDNI = new ProfilSpalania(
            KategoriaSamolotu.SREDNI, 400.0, 600.0, 1800.0
    );
    private static final ProfilSpalania PROFIL_DUZY = new ProfilSpalania(
            KategoriaSamolotu.DUZY, 1200.0, 1800.0, 5500.0
    );

    public static KategoriaSamolotu rozpoznajKategorie(String model) {
        if (model == null || model.isBlank()) {
            return KategoriaSamolotu.SREDNI;
        }
        String m = model.toLowerCase(Locale.ROOT);

        if (m.contains("777") || m.contains("787") || m.contains("747") || m.contains("b77") || m.contains("b78")
                || m.contains("a330") || m.contains("a340") || m.contains("a350") || m.contains("a380")
                || m.contains("a33") || m.contains("a35")) {
            return KategoriaSamolotu.DUZY;
        }
        if (m.contains("cessna") || m.contains("piper") || m.contains("diamond")
                || m.contains("c172") || m.contains("c152") || m.contains("pa28") || m.contains("da40")) {
            return KategoriaSamolotu.MALY;
        }
        return KategoriaSamolotu.SREDNI;
    }

    public static ProfilSpalania pobierzProfilDlaModelu(String model) {
        return switch (rozpoznajKategorie(model)) {
            case MALY -> PROFIL_MALY;
            case DUZY -> PROFIL_DUZY;
            case SREDNI -> PROFIL_SREDNI;
        };
    }
}