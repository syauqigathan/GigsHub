package model;

import java.time.LocalDate;

public class PromoPotonganTetap extends Promosi {
    private double nominalPotongan;

    public PromoPotonganTetap(String kode, String desc, String idKonser, int max, LocalDate mulai, LocalDate selesai,
            double nominalPotongan) {
        super(kode, desc, idKonser, max, mulai, selesai);
        this.nominalPotongan = nominalPotongan;
    }

    @Override
    public double hitungDiskon(double totalHarga) {
        // Diskon tidak boleh melebihi total harga agar total bayar tidak minus
        return Math.min(nominalPotongan, totalHarga);
    }

    public double getNominalPotongan() {
        return nominalPotongan;
    }
}