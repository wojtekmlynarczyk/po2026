package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LotniskoEPKK {
    private final PasStartowy pasStartowy;
    private final List<Lot> aktywneLoty = new ArrayList<>(); //Nie można usunąć całej listy, ale dodać i usunąć rzeczy z niej można

    public LotniskoEPKK(PasStartowy pasStartowy) {
        this.pasStartowy = pasStartowy;
    }

    public void dodajLot(Lot lot) {
        if (lot == null) {
            return;
        }
        if (znajdzLot(lot.getNumerLotu()) == null) {
            aktywneLoty.add(lot);
        }
    }

    public Lot znajdzLot(String numerLotu) {
        if (numerLotu == null) {
            return null;
        }
        for (Lot lot : aktywneLoty) {
            if (numerLotu.equalsIgnoreCase(lot.getNumerLotu())) {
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
}