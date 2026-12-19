package model;

public class Samolot {
    private final String znakWywolawczy;
    private final String model;

    public Samolot(String znakWywolawczy, String model) {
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