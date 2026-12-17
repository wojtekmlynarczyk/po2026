package agh.po.symulator;

public class Pozycja {
    private double x;
    private double y;

    public Pozycja(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void przemiesc(double dt, double v, Pozycja cel) {
        if (cel == null || v <= 0) {
            return;
        }
        double odleglosc = Math.sqrt(Math.pow(cel.x - this.x, 2) + Math.pow(cel.y - this.y, 2));
        if (odleglosc == 0) {
            return;
        }

        double krok = v * dt;
        if (krok >= odleglosc) {
            this.x = cel.x;
            this.y = cel.y;
        } else {
            double dx = krok * (cel.x - this.x) / odleglosc;
            double dy = krok * (cel.y - this.y) / odleglosc;
            this.x += dx;
            this.y += dy;
        }
    }

    public boolean rowna(Pozycja inna) {
        if (inna == null) {
            return false;
        }
        double eps = 1e-3;
        return Math.abs(this.x - inna.x) < eps && Math.abs(this.y - inna.y) < eps;
    }

    public String getPozycja() {
        return "(" + x + ", " + y + ")";
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}
