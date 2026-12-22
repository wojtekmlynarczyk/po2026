package silnik;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class ZegarSymulacji {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private LocalTime aktualnyCzas;

    public ZegarSymulacji(LocalTime start) {
        this.aktualnyCzas = Objects.requireNonNull(start, "Czas startowy nie może być null");
    }

    public void przesun(int minuty) {
        if (minuty < 0) {
            throw new IllegalArgumentException("Skok czasu nie może być ujemny");
        }
        this.aktualnyCzas = this.aktualnyCzas.plusMinutes(minuty);
    }

    public LocalTime getAktualnyCzas() {
        return aktualnyCzas;
    }

    @Override
    public String toString() {
        return aktualnyCzas.format(FORMAT);
    }
}