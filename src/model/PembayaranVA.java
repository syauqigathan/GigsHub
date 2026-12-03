
package model;

import java.util.UUID;

public class PembayaranVA implements MetodePembayaran {

    private String namaBank;
    private String nomorVA;
    private String statusValidasi = "BELUM_DIPROSES";

    public PembayaranVA(String namaBank) {
        this.namaBank = namaBank;
    }

    @Override
    public String prosesPembayaran(String idTrx, double tagihan) {

        if (namaBank == null || namaBank.trim().isEmpty()
                || idTrx == null || idTrx.trim().isEmpty()
                || tagihan <= 0) {
            statusValidasi = "GAGAL";
            throw new IllegalArgumentException(
                "Nama bank, ID transaksi, atau tagihan tidak valid"
            );
        }

        // Membuat nomor Virtual Account simulasi
        String angkaUnik = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 10)
                .toUpperCase();

        nomorVA = "88" + angkaUnik;

        // Simulasi pembayaran berhasil
        statusValidasi = "BERHASIL";

        return "VA-" + namaBank + "-" + nomorVA;
    }

    @Override
    public String getStatusValidasi() {
        return statusValidasi;
    }

    public String getNamaBank() {
        return namaBank;
    }

    public String getNomorVA() {
        return nomorVA;
    }

    public void setNomorVA(String nomorVA) {
        this.nomorVA = nomorVA;
    }

    public void setStatusValidasi(String statusValidasi) {
        this.statusValidasi = statusValidasi;
    }
}
