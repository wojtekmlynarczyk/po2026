package model;

import java.util.Objects;

public class Samolot {
    private final String znakWywolawczy;
    private final String model;

    public Samolot(String znakWywolawczy, String model) {
        Objects.requireNonNull(znakWywolawczy, "Znak wywoławczy nie może być null");
        if (znakWywolawczy.isBlank()) {
            throw new IllegalArgumentException("Znak wywoławczy nie może być pusty");
        }
        Objects.requireNonNull(model, "Model samolotu nie może być null");
        if (model.isBlank()) {
            throw new IllegalArgumentException("Model samolotu nie może być pusty");
        }
        this.znakWywolawczy = znakWywolawczy;
        this.model = model;
    }

    public String getZnakWywolawczy() {
        return znakWywolawczy;
    }

    public String getModel() {
        return model;
    }

    @Override
    public String toString() {
        return znakWywolawczy + " (" + model + ")";
    }
}