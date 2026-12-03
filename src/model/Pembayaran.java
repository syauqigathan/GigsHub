
package model;

import java.util.UUID;

public class Pembayaran {

    private String idPembayaran;
    private Pesanan pesanan;
    private MetodePembayaran metode;
    private Promosi promoDipakai;
    private double totalAkhir;
    private String referensiGateway;
    private String kodeEticket;
    private boolean sudahCheckin;

    // Constructor
    public Pembayaran(String idPembayaran, Pesanan pesanan) {

        if (idPembayaran == null || idPembayaran.trim().isEmpty()) {
            throw new IllegalArgumentException(
                "ID pembayaran tidak boleh kosong"
            );
        }

        if (pesanan == null) {
            throw new IllegalArgumentException(
                "Pesanan tidak boleh kosong"
            );
        }

        this.idPembayaran = idPembayaran;
        this.pesanan = pesanan;
        this.totalAkhir = pesanan.hitungSubtotal();
        this.sudahCheckin = false;
    }

    // Memasang promo
    public boolean pasangPromo(Promosi promo) {

        if (kodeEticket != null && !kodeEticket.isEmpty()) {
            return false;
        }

        if (promo == null
                || pesanan.getJenisTiket() == null
                || pesanan.getJenisTiket().getKonser() == null) {
            return false;
        }

        String idKonser = pesanan.getJenisTiket()
                .getKonser()
                .getIdKonser();

        int jumlahBeli = pesanan.getJumlahBeli();

        if (!promo.cekValid(idKonser, jumlahBeli)) {
            return false;
        }

        double subtotal = pesanan.hitungSubtotal();
        double diskon = promo.hitungDiskon(subtotal);

        this.promoDipakai = promo;
        this.totalAkhir = Math.max(0, subtotal - diskon);

        return true;
    }

    // Menjalankan pembayaran
    public void eksekusiBayar(MetodePembayaran metode) {

        if (metode == null) {
            throw new IllegalArgumentException(
                "Metode pembayaran tidak boleh kosong"
            );
        }

        if (kodeEticket != null && !kodeEticket.isEmpty()) {
            throw new IllegalStateException(
                "Pembayaran sudah diselesaikan"
            );
        }

        if ("DIBATALKAN".equalsIgnoreCase(pesanan.getStatusPesanan())) {
            throw new IllegalStateException(
                "Pesanan sudah dibatalkan"
            );
        }

        if (pesanan.cekSudahKadaluarsa()) {
            throw new IllegalStateException(
                "Pesanan sudah kedaluwarsa"
            );
        }

        this.metode = metode;

        this.referensiGateway = metode.prosesPembayaran(
            idPembayaran,
            totalAkhir
        );

        // Membuat e-ticket dan melunasi pesanan setelah pembayaran berhasil
        if ("BERHASIL".equalsIgnoreCase(
                metode.getStatusValidasi())) {

            generateKodeEticket();
            pesanan.konfirmasiLunas();

            if (promoDipakai != null) {
                promoDipakai.gunakanKuotaPromo(pesanan.getJumlahBeli());
            }
        }
    }

    // Membuat kode e-ticket
    private String generateKodeEticket() {

        if (kodeEticket == null || kodeEticket.isEmpty()) {

            kodeEticket = "ETK-" +
                    UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase();
        }

        return kodeEticket;
    }

    // Memproses check-in di gate konser
    public boolean prosesCheckInGate() {

        if (sudahCheckin) {
            return false;
        }

        if (metode == null ||
                !"BERHASIL".equalsIgnoreCase(
                    metode.getStatusValidasi())) {
            return false;
        }

        if (kodeEticket == null || kodeEticket.isEmpty()) {
            return false;
        }

        sudahCheckin = true;

        return true;
    }

    // Getter dan Setter

    public String getIdPembayaran() {
        return idPembayaran;
    }

    public Pesanan getPesanan() {
        return pesanan;
    }

    public MetodePembayaran getMetode() {
        return metode;
    }

    public void setMetode(MetodePembayaran metode) {
        this.metode = metode;
    }

    public Promosi getPromoDipakai() {
        return promoDipakai;
    }

    public void setPromoDipakai(Promosi promoDipakai) {
        this.promoDipakai = promoDipakai;
    }

    public double getTotalAkhir() {
        return totalAkhir;
    }

    public void setTotalAkhir(double totalAkhir) {
        if (totalAkhir < 0) {
            throw new IllegalArgumentException(
                "Total akhir tidak boleh negatif"
            );
        }
        this.totalAkhir = totalAkhir;
    }

    public String getReferensiGateway() {
        return referensiGateway;
    }

    public void setReferensiGateway(String referensiGateway) {
        this.referensiGateway = referensiGateway;
    }

    public String getKodeEticket() {
        return kodeEticket;
    }

    public void setKodeEticket(String kodeEticket) {
        this.kodeEticket = kodeEticket;
    }

    public boolean isSudahCheckin() {
        return sudahCheckin;
    }

    public void setSudahCheckin(boolean sudahCheckin) {
        this.sudahCheckin = sudahCheckin;
    }
}
