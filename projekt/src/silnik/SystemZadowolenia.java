package silnik;

import model.KategoriaSamolotu;
import model.Lot;
import model.RodzajOperacji;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class SystemZadowolenia {
    private double zadowolenie = 80.0;
    private double ostatniaZmiana = 0.0;
    private String ostatniPowod = "Początek zmiany";

    private int liczbaLadowan = 0;
    private int liczbaStartow = 0;
    private int liczbaNaCzas = 0;
    private int liczbaOpoznionych = 0;
    private int liczbaDivertow = 0;
    private int liczbaWypadkow = 0;
    private int liczbaDrugichKragow = 0;
    private int sumaOpoznienMin = 0;
    private int obsluzeniPasazerowie = 0;

    private final List<String> historiaZmian = new ArrayList<>();

    public double zarejestrujZakonczenieLotu(Lot lot) {
        if (lot == null) {
            return 0.0;
        }
        KategoriaSamolotu kat = lot.getSamolot().getProfil().getKategoria();
        int opoznienie = lot.getOpoznienieMin();

        if (lot.getKierunek() == RodzajOperacji.PRZYLOT) {
            liczbaLadowan++;
        } else {
            liczbaStartow++;
        }
        obsluzeniPasazerowie += szacujPasazerow(kat);
        sumaOpoznienMin += Math.max(0, opoznienie);

        double baza;
        String opis;
        if (opoznienie <= 5) {
            liczbaNaCzas++;
            baza = 4.0;
            opis = "punktualnie";
        } else if (opoznienie <= 15) {
            liczbaNaCzas++;
            baza = 2.0;
            opis = "w normie (+" + opoznienie + "m)";
        } else if (opoznienie <= 30) {
            liczbaOpoznionych++;
            baza = -3.0;
            opis = "opóźniony (+" + opoznienie + "m)";
        } else {
            liczbaOpoznionych++;
            baza = -6.0;
            opis = "duże opóźnienie (+" + opoznienie + "m)";
        }

        double zmiana = Math.round(baza * mnoznikKategorii(kat));
        return zastosujZmiane(zmiana, lot.getNumerLotu() + " (" + opis + ")");
    }

    public double zarejestrujDrugiKrag(Lot lot) {
        liczbaDrugichKragow++;
        KategoriaSamolotu kat = (lot != null) ? lot.getSamolot().getProfil().getKategoria() : KategoriaSamolotu.SREDNI;
        double zmiana = Math.round(-3.0 * mnoznikKategorii(kat));
        String nr = (lot != null) ? lot.getNumerLotu() : "Lot";
        return zastosujZmiane(zmiana, nr + " (odejście na 2. krąg)");
    }

    public double zarejestrujDivert(Lot lot) {
        liczbaDivertow++;
        KategoriaSamolotu kat = (lot != null) ? lot.getSamolot().getProfil().getKategoria() : KategoriaSamolotu.SREDNI;
        double zmiana = Math.round(-10.0 * mnoznikKategorii(kat));
        String nr = (lot != null) ? lot.getNumerLotu() : "Lot";
        return zastosujZmiane(zmiana, nr + " (przekierowanie / divert)");
    }

    public double zarejestrujWypadek(Lot lot) {
        liczbaWypadkow++;
        KategoriaSamolotu kat = (lot != null) ? lot.getSamolot().getProfil().getKategoria() : KategoriaSamolotu.SREDNI;
        double zmiana = Math.round(-35.0 * mnoznikKategorii(kat));
        String nr = (lot != null) ? lot.getNumerLotu() : "Lot";
        return zastosujZmiane(zmiana, nr + " (KATASTROFA)");
    }

    private double zastosujZmiane(double delta, String powod) {
        double przed = zadowolenie;
        zadowolenie = Math.max(0.0, Math.min(100.0, zadowolenie + delta));
        ostatniaZmiana = delta;
        ostatniPowod = powod;

        String wpis = String.format(Locale.ROOT, "%+.0f%% | %s (%.0f%% -> %.0f%%)", delta, powod, przed, zadowolenie);
        historiaZmian.add(wpis);
        return delta;
    }

    private double mnoznikKategorii(KategoriaSamolotu kat) {
        return switch (kat) {
            case MALY -> 0.6;
            case SREDNI -> 1.0;
            case DUZY -> 1.5;
        };
    }

    private int szacujPasazerow(KategoriaSamolotu kat) {
        return switch (kat) {
            case MALY -> 3;
            case SREDNI -> 165;
            case DUZY -> 340;
        };
    }

    public String getOcenaKoncowa() {
        if (liczbaWypadkow > 0) {
            return zadowolenie >= 40.0 ? "D" : "F";
        }
        if (zadowolenie >= 92.0) {
            return "S";
        }
        if (zadowolenie >= 82.0) {
            return "A";
        }
        if (zadowolenie >= 70.0) {
            return "B";
        }
        if (zadowolenie >= 55.0) {
            return "C";
        }
        if (zadowolenie >= 40.0) {
            return "D";
        }
        return "F";
    }

    public String getOpisOceny() {
        if (liczbaWypadkow > 0) {
            return "Kryzys bezpieczeństwa (wypadek na zmianie)";
        }
        return switch (getOcenaKoncowa()) {
            case "S" -> "Wzorowa zmiana ATC";
            case "A" -> "Bardzo sprawna dyspozytornia";
            case "B" -> "Dobra kontrola ruchu";
            case "C" -> "Poprawna, z wyraźnymi opóźnieniami";
            case "D" -> "Trudna zmiana — dużo skarg pasażerów";
            default -> "Paraliż operacyjny lotniska";
        };
    }

    public double getSrednieOpoznienieMin() {
        int razem = liczbaLadowan + liczbaStartow;
        return razem > 0 ? (double) sumaOpoznienMin / razem : 0.0;
    }

    public double getZadowolenie() {
        return zadowolenie;
    }

    public int getZadowolenieProcent() {
        return (int) Math.round(zadowolenie);
    }

    public double getOstatniaZmiana() {
        return ostatniaZmiana;
    }

    public String getOstatniPowod() {
        return ostatniPowod;
    }

    public int getLiczbaLadowan() {
        return liczbaLadowan;
    }

    public int getLiczbaStartow() {
        return liczbaStartow;
    }

    public int getLiczbaNaCzas() {
        return liczbaNaCzas;
    }

    public int getLiczbaOpoznionych() {
        return liczbaOpoznionych;
    }

    public int getLiczbaDivertow() {
        return liczbaDivertow;
    }

    public int getLiczbaWypadkow() {
        return liczbaWypadkow;
    }

    public int getLiczbaDrugichKragow() {
        return liczbaDrugichKragow;
    }

    public int getObsluzeniPasazerowie() {
        return obsluzeniPasazerowie;
    }

    public List<String> getHistoriaZmian() {
        return Collections.unmodifiableList(historiaZmian);
    }
}