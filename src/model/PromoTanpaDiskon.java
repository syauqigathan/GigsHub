package model;

import java.time.LocalDate;

public class PromoTanpaDiskon extends Promosi {

    public PromoTanpaDiskon() {
        super("NONE", "Tanpa Diskon", null, Integer.MAX_VALUE, LocalDate.of(2000, 1, 1), LocalDate.of(2099, 12, 31));
    }

    @Override
    public double hitungDiskon(double totalHarga) {
        return 0;
    }
}