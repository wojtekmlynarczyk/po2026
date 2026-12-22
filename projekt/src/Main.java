import model.LotniskoEPKK;
import model.PasStartowy;
import silnik.SilnikSymulacji;
import widok.WidokKonsolowy;
import zrodlo.StrategiaLokalna;
import zrodlo.ZrodloDanych;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        PasStartowy pas = new PasStartowy("07/25");
        LotniskoEPKK lotnisko = new LotniskoEPKK(pas);
        ZrodloDanych zrodlo = new StrategiaLokalna();
        SilnikSymulacji silnik = new SilnikSymulacji(lotnisko, zrodlo);

        WidokKonsolowy widok = new WidokKonsolowy();
        silnik.dodajObserwatora(widok);

        Scanner scanner = new Scanner(System.in);
        boolean dziala = true;

        System.out.println("=== SYMULATOR LOTNISKA KRAKÓW-BALICE (EPKK) ===");
        widok.aktualizuj(lotnisko);

        while (dziala) {
            System.out.println("Wybierz akcję ATC:");
            System.out.println("1. Wykonaj krok symulacji (nowe loty / postęp lądowania)");
            System.out.println("2. Wydaj zgodę na lądowanie");
            System.out.println("3. Zgłoś incydent FOD (blokada pasa)");
            System.out.println("4. Usuń FOD (odblokowanie pasa)");
            System.out.println("5. Pokaż wszystkie loty (aktywne i zakończone)");
            System.out.println("0. Zakończ symulację");
            System.out.print("Twój wybór: ");

            String wybor = scanner.nextLine().trim();

            switch (wybor) {
                case "1":
                    silnik.wykonajKrok();
                    break;
                case "2":
                    System.out.print("Podaj numer lotu (np. LO123): ");
                    String numerLotu = scanner.nextLine().trim();
                    silnik.wydajZgodeNaLadowanie(numerLotu);
                    break;
                case "3":
                    silnik.zglosFOD();
                    break;
                case "4":
                    silnik.usunFOD();
                    break;
                case "5":
                    widok.wyswietlWszystkieLoty(lotnisko);
                    break;
                case "0":
                    dziala = false;
                    System.out.println("Zamykanie symulatora EPKK...");
                    break;
                default:
                    System.out.println("Nieprawidłowa opcja. Wybierz 0-5.");
            }
        }

        scanner.close();
    }
}