package agh.po.symulator;

public class Samochod {
    private String model;
    private String nrRejestracyjny;
    private double waga;
    private double predkoscMax;
    private Silnik silnik;
    private SkrzyniaBiegow skrzynia;
    private Pozycja pozycja;

    public Samochod(String model, String nrRejestracyjny, double waga, double predkoscMax,
                    Silnik silnik, SkrzyniaBiegow skrzynia, Pozycja pozycja) {
        this.model = model;
        this.nrRejestracyjny = nrRejestracyjny;
        this.waga = waga;
        this.predkoscMax = predkoscMax;
        this.silnik = silnik;
        this.skrzynia = skrzynia;
        this.pozycja = pozycja;
    }

    public Samochod(Silnik silnik, SkrzyniaBiegow skrzynia, Pozycja pozycja) {
        this("BMW", "KR 12345", 1450.0, 240.0, silnik, skrzynia, pozycja);
    }

    public void wlacz() {
        silnik.uruchom();
    }

    public void wylacz() {
        silnik.zatrzymaj();
        skrzynia.wyzerujBieg();
    }

    public boolean isWlaczony() {
        return silnik.getObroty() > 0;
    }

    public double getPredkosc() {
        if (!isWlaczony() || skrzynia.getSprzeglo().isStanSprzegla() || skrzynia.getAktBieg() == 0) {
            return 0.0;
        }
        double v = silnik.getObroty() * skrzynia.getAktPrzelozenie() * 0.015;
        return Math.min(v, predkoscMax);
    }

    public String getModel() {
        return model;
    }

    public String getNrRejestracyjny() {
        return nrRejestracyjny;
    }

    public double getWaga() {
        return waga;
    }

    public double getPredkoscMax() {
        return predkoscMax;
    }

    public Silnik getSilnik() {
        return silnik;
    }

    public SkrzyniaBiegow getSkrzynia() {
        return skrzynia;
    }

    public Pozycja getPozycja() {
        return pozycja;
    }

    @Override
    public String toString() {
        return model + " (" + nrRejestracyjny + ")";
    }

    public void wyswietlStan() {
        System.out.println("Obroty: " + silnik.getObroty() + "/" + silnik.getMaxObroty());
        System.out.println("Bieg: " + skrzynia.getAktBieg() + "/" + skrzynia.getIloscBiegow());
        System.out.println("Sprzeglo wcisniete: " + skrzynia.getSprzeglo().isStanSprzegla());
        System.out.println("Pozycja: " + pozycja.getPozycja());
        System.out.println("---");
    }

    public static void main(String[] args) {
        Sprzeglo sprzeglo = new Sprzeglo("Sachs", "Sport", 500.0);
        SkrzyniaBiegow skrzynia = new SkrzyniaBiegow("ZF", "Manual 6", 2000.0, 6, sprzeglo);
        Silnik silnik = new Silnik("BMW", "V8", 15000.0, 7000);
        Pozycja pozycja = new Pozycja(0, 0);

        Samochod auto = new Samochod(silnik, skrzynia, pozycja);

        auto.wlacz();
        silnik.zwiekszObroty();
        sprzeglo.wcisnij();
        skrzynia.zwiekszBieg();
        skrzynia.zwiekszBieg();
        sprzeglo.zwolnij();
        auto.wyswietlStan();

        auto.wylacz();
        auto.wyswietlStan();
    }
}