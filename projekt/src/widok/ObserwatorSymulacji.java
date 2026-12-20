package widok;

import model.LotniskoEPKK;

public interface ObserwatorSymulacji {
    void aktualizuj(LotniskoEPKK lotnisko);
    void zglosAlert(String komunikat);
}
