package agh.po.symulatorgui;

import agh.po.symulator.Komponent;
import agh.po.symulator.Pozycja;
import agh.po.symulator.Samochod;
import agh.po.symulator.SamochodListener;
import agh.po.symulator.Silnik;
import agh.po.symulator.SkrzyniaBiegow;
import agh.po.symulator.Sprzeglo;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

import java.io.IOException;

public class SamochodController implements SamochodListener {

    private final ObservableList<Samochod> samochody = FXCollections.observableArrayList();
    private Samochod samochod;

    // Górny pasek
    @FXML private ComboBox<Samochod> carComboBox;
    @FXML private Button addCarButton;
    @FXML private Button deleteCarButton;

    // Samochód
    @FXML private TextField modelTextField;
    @FXML private TextField plateTextField;
    @FXML private TextField weightTextField;
    @FXML private TextField speedTextField;
    @FXML private TextField maxSpeedTextField;
    @FXML private TextField carStateTextField;
    @FXML private Button startButton;
    @FXML private Button stopButton;

    // Silnik
    @FXML private TextField engineNameTextField;
    @FXML private TextField enginePriceTextField;
    @FXML private TextField rpmTextField;
    @FXML private Label maxRpmLabel;
    @FXML private ProgressBar rpmProgressBar;
    @FXML private Button gasUpButton;
    @FXML private Button gasDownButton;

    // Skrzynia biegów
    @FXML private TextField gearboxNameTextField;
    @FXML private TextField gearboxPriceTextField;
    @FXML private TextField gearTextField;
    @FXML private TextField ratioTextField;
    @FXML private Button gearUpButton;
    @FXML private Button gearDownButton;

    // Sprzęgło
    @FXML private TextField clutchNameTextField;
    @FXML private TextField clutchPriceTextField;
    @FXML private TextField clutchStateTextField;
    @FXML private Button clutchPressButton;
    @FXML private Button clutchReleaseButton;

    // Mapa
    @FXML private Button driveButton;
    @FXML private Pane mapPane;
    @FXML private Pane carIconPane;
    @FXML private Label posXLabel;
    @FXML private Label posYLabel;

    @FXML
    public void initialize() {
        Sprzeglo s1 = new Sprzeglo("Sachs", "Standard", 450.0);
        SkrzyniaBiegow sk1 = new SkrzyniaBiegow("VW", "Manual 5", 1800.0, 5, s1);
        Silnik sil1 = new Silnik("VW", "1.0 MPI", 6500.0, 6000);
        samochody.add(new Samochod("Škoda Fabia", "KR 12345", 1100.0, 170.0, sil1, sk1, new Pozycja(80, 100)));

        Sprzeglo s2 = new Sprzeglo("Sachs", "Sport", 1200.0);
        SkrzyniaBiegow sk2 = new SkrzyniaBiegow("ZF", "Manual 6", 4500.0, 6, s2);
        Silnik sil2 = new Silnik("BMW", "V8 4.0", 25000.0, 7500);
        samochody.add(new Samochod("BMW M3", "KR 67890", 1580.0, 250.0, sil2, sk2, new Pozycja(200, 180)));

        Sprzeglo s3 = new Sprzeglo("Porsche", "GT Ceramic", 3200.0);
        SkrzyniaBiegow sk3 = new SkrzyniaBiegow("Porsche", "GT Sport 6", 12000.0, 6, s3);
        Silnik sil3 = new Silnik("Porsche", "4.0 Boxer", 85000.0, 9000);
        samochody.add(new Samochod("Porsche 911 GT3", "KR 91100", 1435.0, 320.0, sil3, sk3, new Pozycja(140, 260)));

        carComboBox.setItems(samochody);
        carComboBox.setOnAction(event ->
                ustawAktywny(carComboBox.getSelectionModel().getSelectedItem()));

        carComboBox.getSelectionModel().selectFirst();
        ustawAktywny(carComboBox.getSelectionModel().getSelectedItem());

        mapPane.setOnMouseClicked(event -> {
            if (samochod != null) {
                Pozycja cel = new Pozycja(event.getX(), event.getY());
                samochod.jedzDo(cel);
            }
        });
    }

    private void ustawAktywny(Samochod nowy) {
        if (samochod != null) {
            samochod.removeListener(this);
        }
        samochod = nowy;
        if (samochod != null) {
            samochod.addListener(this);
        }
        refresh();
    }

    @Override
    public void update() {
        Platform.runLater(this::refresh);
    }

    @FXML
    private void onStartButton() {
        if (samochod == null) return;
        samochod.wlacz();
    }

    @FXML
    private void onStopButton() {
        if (samochod == null) return;
        samochod.wylacz();
    }

    @FXML
    private void onGasUpButton() {
        if (samochod == null) return;
        samochod.zwiekszObroty();
    }

    @FXML
    private void onGasDownButton() {
        if (samochod == null) return;
        samochod.zmniejszObroty();
    }

    @FXML
    private void onGearUpButton() {
        if (samochod == null) return;
        try {
            samochod.zwiekszBieg();
        } catch (IllegalStateException e) {
            pokazBlad(e.getMessage());
        }
    }

    @FXML
    private void onGearDownButton() {
        if (samochod == null) return;
        try {
            samochod.zmniejszBieg();
        } catch (IllegalStateException e) {
            pokazBlad(e.getMessage());
        }
    }

    @FXML
    private void onClutchPressButton() {
        if (samochod == null) return;
        samochod.wcisnijSprzeglo();
    }

    @FXML
    private void onClutchReleaseButton() {
        if (samochod == null) return;
        samochod.zwolnijSprzeglo();
    }

    @FXML
    private void onDriveButton() {
        if (samochod == null) return;
        if (samochod.getPredkosc() <= 0) {
            pokazBlad("Samochód stoi. Włącz silnik, wrzuć bieg (ze sprzęgłem), zwolnij sprzęgło i dodaj gazu.");
            return;
        }
        samochod.jedzDo(new Pozycja(550, 360));
    }

    @FXML
    private void onAddCarButton() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("dodaj-samochod-view.fxml"));
            Stage stage = new Stage();
            stage.setScene(new Scene(loader.load()));
            stage.setTitle("Dodaj nowy samochód");
            DodajSamochodController ctrl = loader.getController();
            ctrl.setMainController(this);
            stage.show();
        } catch (IOException e) {
            pokazBlad("Nie udało się otworzyć okna dodawania samochodu: " + e.getMessage());
        }
    }

    @FXML
    private void onDeleteCarButton() {
        if (samochod == null) return;
        Samochod doUsuniecia = samochod;
        doUsuniecia.interrupt();
        samochody.remove(doUsuniecia);
        if (!samochody.isEmpty()) {
            carComboBox.getSelectionModel().selectFirst();
            ustawAktywny(carComboBox.getSelectionModel().getSelectedItem());
        } else {
            carComboBox.getSelectionModel().clearSelection();
            ustawAktywny(null);
        }
    }

    public void dodajSamochod(Samochod nowy) {
        samochody.add(nowy);
        carComboBox.getSelectionModel().select(nowy);
        ustawAktywny(nowy);
    }

    public boolean czyIstniejeRejestracja(String nrRej) {
        for (Samochod s : samochody) {
            if (s.getNrRejestracyjny().equalsIgnoreCase(nrRej)) {
                return true;
            }
        }
        return false;
    }

    private void ustawKomponent(Komponent komponent, TextField nameField, TextField priceField) {
        nameField.setText(komponent.getMarka() + " " + komponent.getModel());
        priceField.setText(String.format("%.2f zł", komponent.getCena()));
    }

    private void refresh() {
        if (samochod == null) {
            modelTextField.clear();
            plateTextField.clear();
            weightTextField.clear();
            speedTextField.clear();
            maxSpeedTextField.clear();
            carStateTextField.setText("Brak pojazdu");
            engineNameTextField.clear();
            enginePriceTextField.clear();
            rpmTextField.clear();
            maxRpmLabel.setText("0 max");
            rpmProgressBar.setProgress(0.0);
            gearboxNameTextField.clear();
            gearboxPriceTextField.clear();
            gearTextField.clear();
            ratioTextField.clear();
            clutchNameTextField.clear();
            clutchPriceTextField.clear();
            clutchStateTextField.clear();
            posXLabel.setText("Pozycja X: -");
            posYLabel.setText("Y: -");
            carIconPane.setVisible(false);
            return;
        }

        modelTextField.setText(samochod.getModel());
        plateTextField.setText(samochod.getNrRejestracyjny());
        weightTextField.setText(String.format("%.0f kg", samochod.getWaga()));
        speedTextField.setText(String.format("%.1f km/h", samochod.getPredkosc()));
        maxSpeedTextField.setText(String.format("%.1f km/h", samochod.getPredkoscMax()));
        carStateTextField.setText(samochod.isWlaczony() ? "Włączony" : "Wyłączony");

        Silnik silnik = samochod.getSilnik();
        ustawKomponent(silnik, engineNameTextField, enginePriceTextField);
        rpmTextField.setText(silnik.getObroty() + " / " + silnik.getMaxObroty() + " RPM");
        maxRpmLabel.setText(silnik.getMaxObroty() + " max");
        rpmProgressBar.setProgress((double) silnik.getObroty() / silnik.getMaxObroty());

        SkrzyniaBiegow skrzynia = samochod.getSkrzynia();
        ustawKomponent(skrzynia, gearboxNameTextField, gearboxPriceTextField);
        gearTextField.setText(skrzynia.getAktBieg() + " / " + skrzynia.getIloscBiegow());
        ratioTextField.setText(String.format("%.2f", skrzynia.getAktPrzelozenie()));

        Sprzeglo sprzeglo = skrzynia.getSprzeglo();
        ustawKomponent(sprzeglo, clutchNameTextField, clutchPriceTextField);
        clutchStateTextField.setText(sprzeglo.isStanSprzegla() ? "WCIŚNIĘTE" : "ZWOLNIONE");

        Pozycja poz = samochod.getPozycja();
        posXLabel.setText(String.format("Pozycja X: %.1f", poz.getX()));
        posYLabel.setText(String.format("Y: %.1f", poz.getY()));
        carIconPane.setVisible(true);
        carIconPane.setTranslateX(poz.getX());
        carIconPane.setTranslateY(poz.getY());
    }

    private void pokazBlad(String wiadomosc) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Błąd");
        alert.setHeaderText(null);
        alert.setContentText(wiadomosc);
        alert.showAndWait();
    }
}
