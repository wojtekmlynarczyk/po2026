package agh.po.symulator;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Samochod extends Thread {
    private String model;
    private String nrRejestracyjny;
    private double waga;
    private double predkoscMax;
    private Silnik silnik;
    private SkrzyniaBiegow skrzynia;
    private Pozycja pozycja;

    private volatile Pozycja cel;
    private final List<SamochodListener> listeners = new CopyOnWriteArrayList<>();

    public Samochod(String model, String nrRejestracyjny, double waga, double predkoscMax,
                    Silnik silnik, SkrzyniaBiegow skrzynia, Pozycja pozycja) {
        this.model = model;
        this.nrRejestracyjny = nrRejestracyjny;
        this.waga = waga;
        this.predkoscMax = predkoscMax;
        this.silnik = silnik;
        this.skrzynia = skrzynia;
        this.pozycja = pozycja;

        setDaemon(true);
        start();
    }

    public Samochod(Silnik silnik, SkrzyniaBiegow skrzynia, Pozycja pozycja) {
        this("BMW", "KR 12345", 1450.0, 240.0, silnik, skrzynia, pozycja);
    }

    // --- Wzorzec Obserwator ---
    public void addListener(SamochodListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeListener(SamochodListener l) {
        listeners.remove(l);
    }

    private void notifyListeners() {
        for (SamochodListener l : listeners) {
            l.update();
        }
    }

    // --- Akcje zmieniające stan (wszystkie powiadamiają słuchaczy) ---
    public void wlacz() {
        silnik.uruchom();
        notifyListeners();
    }

    public void wylacz() {
        silnik.zatrzymaj();
        skrzynia.wyzerujBieg();
        notifyListeners();
    }

    public void zwiekszObroty() {
        silnik.zwiekszObroty();
        notifyListeners();
    }

    public void zmniejszObroty() {
        silnik.zmniejszObroty();
        notifyListeners();
    }

    public void zwiekszBieg() {
        skrzynia.zwiekszBieg();
        notifyListeners();
    }

    public void zmniejszBieg() {
        skrzynia.zmniejszBieg();
        notifyListeners();
    }

    public void wcisnijSprzeglo() {
        skrzynia.getSprzeglo().wcisnij();
        notifyListeners();
    }

    public void zwolnijSprzeglo() {
        skrzynia.getSprzeglo().zwolnij();
        notifyListeners();
    }

    // --- Ruch w wątku ---
    public void jedzDo(Pozycja nowyCel) {
        this.cel = nowyCel;
    }

    @Override
    public void run() {
        double dt = 0.1;
        while (!isInterrupted()) {
            Pozycja docelowa = cel;
            double v = getPredkosc();
            if (docelowa != null && !pozycja.rowna(docelowa) && v > 0) {
                pozycja.przemiesc(dt, v, docelowa);
                notifyListeners();
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    // --- Gettery i stan ---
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

    // Test bez GUI (z części III instrukcji)
    public static void main(String[] args) throws InterruptedException {
        Sprzeglo sprzeglo = new Sprzeglo("Sachs", "Sport", 500.0);
        SkrzyniaBiegow skrzynia = new SkrzyniaBiegow("ZF", "Manual 6", 2000.0, 6, sprzeglo);
        Silnik silnik = new Silnik("BMW", "V8", 15000.0, 7000);
        Pozycja pozycja = new Pozycja(0, 0);

        Samochod auto = new Samochod(silnik, skrzynia, pozycja);

        auto.wlacz();
        auto.zwiekszObroty();
        auto.zwiekszObroty();
        auto.wcisnijSprzeglo();
        auto.zwiekszBieg();
        auto.zwolnijSprzeglo();

        auto.jedzDo(new Pozycja(200, 100));
        for (int i = 0; i < 10; i++) {
            System.out.println("Pozycja: " + auto.getPozycja().getPozycja());
            Thread.sleep(200);
        }
        auto.wylacz();
    }
}
