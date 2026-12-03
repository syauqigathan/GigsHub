package model;

import java.time.LocalDateTime;

public class Pesanan {
    private String idPesanan;
    private Pembeli pembeli;
    private Tiket jenisTiket;
    private int jumlahBeli;
    private String statusPesanan;
    private LocalDateTime waktuPesan;
    private LocalDateTime batasBayar;

    public Pesanan(String idPesanan, Pembeli pembeli, Tiket tiket, int jumlahBeli) {
        this.idPesanan = idPesanan;
        this.pembeli = pembeli;
        this.jenisTiket = tiket;
        this.jumlahBeli = jumlahBeli;
        this.statusPesanan = "PENDING";
        this.waktuPesan = LocalDateTime.now();
        this.batasBayar = this.waktuPesan.plusHours(1);
    }

    public double hitungSubtotal() {
        return jenisTiket.hitungTotalHarga(jumlahBeli);
    }

    public void konfirmasiLunas() {
        this.statusPesanan = "LUNAS";
    }

    public void batalkanPesanan() {
        if (!"DIBATALKAN".equals(this.statusPesanan)) {
            this.statusPesanan = "DIBATALKAN";
            if (this.jenisTiket != null) {
                this.jenisTiket.kembalikanKuota(this.jumlahBeli);
            }
        }
    }

    public boolean cekSudahKadaluarsa() {
        return "PENDING".equals(this.statusPesanan) && LocalDateTime.now().isAfter(this.batasBayar);
    }

    public String getStatusPesanan() {
        return statusPesanan;
    }

    // Getter & setter pendukung untuk kebutuhan service (KelolaPesanan)
    public String getIdPesanan() {
        return idPesanan;
    }

    public Pembeli getPembeli() {
        return pembeli;
    }

    public Tiket getJenisTiket() {
        return jenisTiket;
    }

    public int getJumlahBeli() {
        return jumlahBeli;
    }

    public LocalDateTime getWaktuPesan() {
        return waktuPesan;
    }

    public LocalDateTime getBatasBayar() {
        return batasBayar;
    }

    public void setStatusPesanan(String statusPesanan) {
        this.statusPesanan = statusPesanan;
    }

    public void setWaktuPesan(LocalDateTime waktuPesan) {
        this.waktuPesan = waktuPesan;
    }

    public void setBatasBayar(LocalDateTime batasBayar) {
        this.batasBayar = batasBayar;
    }
}