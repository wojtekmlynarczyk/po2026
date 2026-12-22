import model.LotniskoEPKK;
import model.PasStartowy;
import silnik.GeneratorZdarzen;
import silnik.SilnikSymulacji;
import silnik.ZegarSymulacji;
import widok.WidokKonsolowy;
import zrodlo.StrategiaCSV;
import zrodlo.StrategiaLokalna;
import zrodlo.ZrodloDanych;

import java.nio.file.Path;
import java.time.LocalTime;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== SYMULATOR DYSPOZYTORNI LOTNICZEJ EPKK ===");
        System.out.println("Wybierz źródło danych:");
        System.out.println("1. Generator losowy (StrategiaLokalna)");
        System.out.println("2. Plik CSV (projekt/loty_epkk.csv)");
        System.out.print("Wybór (domyślnie 1): ");
        String tryb = scanner.nextLine().trim();

        ZrodloDanych zrodlo;
        if ("2".equals(tryb)) {
            zrodlo = new StrategiaCSV(Path.of("projekt/loty_epkk.csv"));
            System.out.println("Wybrano źródło CSV: projekt/loty_epkk.csv");
        } else {
            zrodlo = new StrategiaLokalna();
            System.out.println("Wybrano generator lokalny.");
        }

        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        ZegarSymulacji zegar = new ZegarSymulacji(LocalTime.of(8, 0));
        GeneratorZdarzen generatorZdarzen = new GeneratorZdarzen(0.35);

        SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo, zegar, generatorZdarzen);
        WidokKonsolowy widok = new WidokKonsolowy();
        silnik.dodajObserwatora(widok);

        boolean dziala = true;
        widok.aktualizuj(lotnisko);

        while (dziala) {
            System.out.println("[ZEGAR EPKK: " + silnik.getZegar() + "] Wybierz akcję ATC:");
            System.out.println("1. Wykonaj krok (+10 min)");
            System.out.println("2. Przesuń czas o własną liczbę minut (np. 30 lub 60)");
            System.out.println("3. Wydaj zgodę na lądowanie");
            System.out.println("4. Wydaj zgodę na start");
            System.out.println("5. Przekieruj lot (divert)");
            System.out.println("6. Zgłoś incydent FOD (blokada pasa)");
            System.out.println("7. Usuń FOD (odblokowanie pasa)");
            System.out.println("8. Pokaż wszystkie loty (aktywne, odloty, archiwum, divert, awarie)");
            System.out.println("0. Zakończ symulację");
            System.out.print("Twój wybór: ");

            String wybor = scanner.nextLine().trim();

            switch (wybor) {
                case "1":
                    silnik.wykonajKrok(10);
                    break;
                case "2":
                    System.out.print("O ile minut przesunąć zegar? ");
                    try {
                        int minuty = Integer.parseInt(scanner.nextLine().trim());
                        silnik.wykonajKrok(minuty);
                    } catch (NumberFormatException e) {
                        System.out.println("Podaj poprawną liczbę całkowitą minut.");
                    }
                    break;
                case "3":
                    System.out.print("Podaj numer przylotu (np. LO101): ");
                    String numerPrzylotu = scanner.nextLine().trim();
                    boolean wymusLadowanie = zapytajORyzyko(scanner, silnik);
                    silnik.wydajZgodeNaLadowanie(numerPrzylotu, wymusLadowanie);
                    break;
                case "4":
                    System.out.print("Podaj numer odlotu (np. LH410): ");
                    String numerOdlotu = scanner.nextLine().trim();
                    boolean wymusStart = zapytajORyzyko(scanner, silnik);
                    silnik.wydajZgodeNaStart(numerOdlotu, wymusStart);
                    break;
                case "5":
                    System.out.print("Podaj numer lotu do przekierowania: ");
                    String numerDivert = scanner.nextLine().trim();
                    silnik.przekierujLot(numerDivert);
                    break;
                case "6":
                    silnik.zglosFOD();
                    break;
                case "7":
                    silnik.usunFOD();
                    break;
                case "8":
                    widok.wyswietlWszystkieLoty(lotnisko);
                    break;
                case "0":
                    dziala = false;
                    System.out.println("Zamykanie symulatora EPKK...");
                    break;
                default:
                    System.out.println("Nieprawidłowa opcja. Wybierz 0-8.");
            }
        }

        scanner.close();
    }

    private static boolean zapytajORyzyko(Scanner scanner, SilnikSymulacji silnik) {
        if (silnik.getAktywneZdarzenie() != null && silnik.getAktywneZdarzenie().czyWymagaDecyzjiRyzyka()) {
            System.out.print("Aktywne zagrożenie (" + silnik.getAktywneZdarzenie().getNazwa()
                    + "). Wymusić operację mimo ryzyka? (t/n): ");
            String odp = scanner.nextLine().trim().toLowerCase();
            return odp.equals("t") || odp.equals("tak");
        }
        return false;
    }
}