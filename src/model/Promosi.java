package model;

import java.time.LocalDate;

public abstract class Promosi {
    protected String kodePromo;
    protected String deskripsi;
    protected String idKonserTarget;
    protected int maxTiketPromo;
    protected int tiketTerpakai;
    protected LocalDate tanggalMulai;
    protected LocalDate tanggalSelesai;

    public Promosi(String kode, String desc, String idKonser, int maxTiket, LocalDate tglMulai, LocalDate tglSelesai) {
        this.kodePromo = kode;
        this.deskripsi = desc;
        this.idKonserTarget = idKonser;
        this.maxTiketPromo = maxTiket;
        this.tiketTerpakai = 0;
        this.tanggalMulai = tglMulai;
        this.tanggalSelesai = tglSelesai;
    }

    public boolean cekValid(String idKonser, int jumlahBeli) {
        if (jumlahBeli <= 0) {
            return false;
        }

        // 1. Cek apakah hari ini berada di dalam periode promo
        LocalDate hariIni = LocalDate.now();
        if (tanggalMulai != null && hariIni.isBefore(tanggalMulai)) {
            return false;
        }
        if (tanggalSelesai != null && hariIni.isAfter(tanggalSelesai)) {
            return false;
        }

        // 2. Cek apakah promo khusus konser tertentu (jika null = berlaku untuk semua
        // konser)
        if (idKonserTarget != null && !idKonserTarget.equals(idKonser)) {
            return false;
        }

        // 3. Cek apakah sisa kuota promo masih mencukupi
        return (tiketTerpakai + jumlahBeli) <= maxTiketPromo;
    }

    public boolean gunakanKuotaPromo(int jumlahBeli) {
        if (jumlahBeli > 0 && (tiketTerpakai + jumlahBeli) <= maxTiketPromo) {
            this.tiketTerpakai += jumlahBeli;
            return true;
        }
        return false;
    }

    public abstract double hitungDiskon(double totalHarga);

    public String getKodePromo() {
        return kodePromo;
    }

    // Getter & setter pendukung untuk kebutuhan service (KelolaPromo)
    public String getDeskripsi() {
        return deskripsi;
    }

    public String getIdKonserTarget() {
        return idKonserTarget;
    }

    public int getMaxTiketPromo() {
        return maxTiketPromo;
    }

    public int getTiketTerpakai() {
        return tiketTerpakai;
    }

    public void setTiketTerpakai(int tiketTerpakai) {
        this.tiketTerpakai = tiketTerpakai;
    }

    public LocalDate getTanggalMulai() {
        return tanggalMulai;
    }

    public LocalDate getTanggalSelesai() {
        return tanggalSelesai;
    }
}