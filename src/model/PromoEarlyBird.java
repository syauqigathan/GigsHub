package model;

import java.time.LocalDate;

public class PromoEarlyBird extends Promosi {
    private double persentaseDiskon;

    public PromoEarlyBird(String kode, String desc, String idKonser, int max, LocalDate mulai, LocalDate selesai,
            double persentaseDiskon) {
        super(kode, desc, idKonser, max, mulai, selesai);
        this.persentaseDiskon = persentaseDiskon;
    }

    @Override
    public double hitungDiskon(double totalHarga) {
        return totalHarga * persentaseDiskon;
    }

    public double getPersentaseDiskon() {
        return persentaseDiskon;
    }
}