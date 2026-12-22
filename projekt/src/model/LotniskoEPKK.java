package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class LotniskoEPKK {
    private final PasStartowy pasStartowy;
    private final List<Lot> aktywneLoty = new ArrayList<>();
    private final List<Lot> kolejkaOdlotow = new ArrayList<>();
    private final List<Lot> zakonczoneLoty = new ArrayList<>();
    private final List<Lot> przekierowaneLoty = new ArrayList<>();
    private final List<Lot> zdarzeniaAwaryjne = new ArrayList<>();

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
        if (znajdzLot(numer) != null) {
            return;
        }

        if (lot.getKierunek() == RodzajOperacji.ODLOT) {
            kolejkaOdlotow.add(lot);
        } else {
            aktywneLoty.add(lot);
        }
    }

    public void archiwizujLot(Lot lot) {
        if (lot == null) {
            return;
        }
        aktywneLoty.remove(lot);
        kolejkaOdlotow.remove(lot);
        if (!zakonczoneLoty.contains(lot)) {
            zakonczoneLoty.add(lot);
        }
    }

    public void przekieruj(Lot lot) {
        if (lot == null) {
            return;
        }
        aktywneLoty.remove(lot);
        kolejkaOdlotow.remove(lot);
        lot.zmienStatus(StatusLotu.PRZEKIEROWANY);
        if (!przekierowaneLoty.contains(lot)) {
            przekierowaneLoty.add(lot);
        }
    }

    public void zarejestrujWypadek(Lot lot) {
        if (lot == null) {
            return;
        }
        aktywneLoty.remove(lot);
        kolejkaOdlotow.remove(lot);
        lot.zmienStatus(StatusLotu.ROZBITY);
        if (!zdarzeniaAwaryjne.contains(lot)) {
            zdarzeniaAwaryjne.add(lot);
        }
    }

    public Lot znajdzLot(String numerLotu) {
        if (numerLotu == null || numerLotu.isBlank()) {
            return null;
        }
        for (Lot lot : aktywneLoty) {
            if (numerLotu.equalsIgnoreCase(lot.getNumerLotu())) {
                return lot;
            }
        }
        for (Lot lot : kolejkaOdlotow) {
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

    public List<Lot> getKolejkaOdlotow() {
        return Collections.unmodifiableList(kolejkaOdlotow);
    }

    public List<Lot> getZakonczoneLoty() {
        return Collections.unmodifiableList(zakonczoneLoty);
    }

    public List<Lot> getPrzekierowaneLoty() {
        return Collections.unmodifiableList(przekierowaneLoty);
    }

    public List<Lot> getZdarzeniaAwaryjne() {
        return Collections.unmodifiableList(zdarzeniaAwaryjne);
    }
}