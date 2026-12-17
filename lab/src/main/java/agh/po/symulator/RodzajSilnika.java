package agh.po.symulator;

public enum RodzajSilnika {
    BENZYNOWY("VW", "1.6 Benzyna", 6000.0, 6500),
    DIESEL("VW", "2.0 TDI", 9500.0, 4500),
    SPORTOWY("BMW", "3.0 TwinTurbo", 22000.0, 7500);

    private final String marka;
    private final String model;
    private final double cena;
    private final int maxObroty;

    RodzajSilnika(String marka, String model, double cena, int maxObroty) {
        this.marka = marka;
        this.model = model;
        this.cena = cena;
        this.maxObroty = maxObroty;
    }

    public Silnik utworz() {
        return new Silnik(marka, model, cena, maxObroty);
    }

    @Override
    public String toString() {
        return marka + " " + model + " (max " + maxObroty + " RPM)";
    }
}
