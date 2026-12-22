package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class LotniskoEPKK {
    private final PasStartowy pasStartowy;
    private final List<Lot> aktywneLoty = new ArrayList<>();
    private final List<Lot> zakonczoneLoty = new ArrayList<>();

    public LotniskoEPKK(PasStartowy pasStartowy) {
        this.pasStartowy = Objects.requireNonNull(pasStartowy, "Pas startowy nie może być null");
    }

    public void dodajLot(Lot lot) {
        if (lot == null) {
            return;
        }
        String numer = lot.getNumerLotu();
        if (numer == null || numer.isBlank()) {
            return;
        }
        if (znajdzLot(numer) == null) {
            aktywneLoty.add(lot);
        }
    }

    public void archiwizujLot(Lot lot) {
        if (lot == null) {
            return;
        }
        aktywneLoty.remove(lot);
        if (!zakonczoneLoty.contains(lot)) {
            zakonczoneLoty.add(lot);
        }
    }

    public Lot znajdzLot(String numerLotu) {
        if (numerLotu == null || numerLotu.isBlank()) {
            return null;
        }
        for (Lot lot : aktywneLoty) {
            String numer = lot.getNumerLotu();
            if (numer != null && numerLotu.equalsIgnoreCase(numer)) {
                return lot;
            }
        }
        return null;
    }

    public PasStartowy getPasStartowy() {
        return pasStartowy;
    }

    public List<Lot> getAktywneLoty() {
        return Collections.unmodifiableList(aktywneLoty);
    }

    public List<Lot> getZakonczoneLoty() {
        return Collections.unmodifiableList(zakonczoneLoty);
    }
}