package agh.po.symulatorgui;

import agh.po.symulator.Pozycja;
import agh.po.symulator.RodzajSilnika;
import agh.po.symulator.Samochod;
import agh.po.symulator.Silnik;
import agh.po.symulator.SkrzyniaBiegow;
import agh.po.symulator.Sprzeglo;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class DodajSamochodController {

    private SamochodController mainController;

    @FXML private TextField modelTextField;
    @FXML private TextField registrationTextField;
    @FXML private TextField weightTextField;
    @FXML private TextField maxSpeedTextField;
    @FXML private ComboBox<RodzajSilnika> engineComboBox;
    @FXML private ComboBox<Integer> gearsComboBox;
    @FXML private Button confirmButton;
    @FXML private Button cancelButton;

    @FXML
    public void initialize() {
        engineComboBox.getItems().addAll(RodzajSilnika.values());
        engineComboBox.getSelectionModel().selectFirst();

        gearsComboBox.getItems().addAll(5, 6);
        gearsComboBox.getSelectionModel().selectFirst();
    }

    public void setMainController(SamochodController mainController) {
        this.mainController = mainController;
    }

    @FXML
    private void onConfirmButton() {
        String model = modelTextField.getText().trim();
        String nrRej = registrationTextField.getText().trim();

        if (model.isEmpty()) {
            pokazBlad("Podaj model samochodu.");
            return;
        }
        if (nrRej.isEmpty()) {
            pokazBlad("Podaj numer rejestracyjny.");
            return;
        }
        if (mainController.czyIstniejeRejestracja(nrRej)) {
            pokazBlad("Samochód o numerze rejestracyjnym " + nrRej + " już istnieje na liście.");
            return;
        }

        double waga;
        double predkoscMax;
        try {
            waga = Double.parseDouble(weightTextField.getText().trim().replace(',', '.'));
            predkoscMax = Double.parseDouble(maxSpeedTextField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            pokazBlad("Waga i prędkość maksymalna muszą być liczbami.");
            return;
        }

        if (waga <= 0 || predkoscMax <= 0) {
            pokazBlad("Waga i prędkość maksymalna muszą być większe od zera.");
            return;
        }

        Silnik silnik = engineComboBox.getValue().utworz();
        int iloscBiegow = gearsComboBox.getValue();
        Sprzeglo sprzeglo = new Sprzeglo("Sachs", "Standard", 600.0);
        SkrzyniaBiegow skrzynia = new SkrzyniaBiegow("ZF", "Manual " + iloscBiegow, 2500.0, iloscBiegow, sprzeglo);

        Samochod nowy = new Samochod(model, nrRej, waga, predkoscMax, silnik, skrzynia, new Pozycja(60, 60));
        mainController.dodajSamochod(nowy);

        zamknijOkno();
    }

    @FXML
    private void onCancelButton() {
        zamknijOkno();
    }

    private void zamknijOkno() {
        ((Stage) cancelButton.getScene().getWindow()).close();
    }

    private void pokazBlad(String wiadomosc) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Błąd danych");
        alert.setHeaderText(null);
        alert.setContentText(wiadomosc);
        alert.showAndWait();
    }
}

