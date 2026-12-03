package model;

public abstract class Tiket {
    protected String idTiket;
    protected Konser konser;
    protected double harga;
    protected int kuotaMaksimal;
    protected int sisaKuota;

    public Tiket(String idTiket, Konser konser, double harga, int kuotaMaksimal) {
        this.idTiket = idTiket;
        this.konser = konser;
        this.harga = harga;
        this.kuotaMaksimal = kuotaMaksimal;
        this.sisaKuota = kuotaMaksimal;
    }

    public boolean kurangiKuota(int jumlah) {
        if (jumlah > 0 && jumlah <= this.sisaKuota) {
            this.sisaKuota -= jumlah;
            return true;
        }
        return false;
    }

    public void kembalikanKuota(int jumlah) {
        if (jumlah > 0) {
            this.sisaKuota = Math.min(this.kuotaMaksimal, this.sisaKuota + jumlah);
        }
    }

    public abstract double hitungTotalHarga(int jumlah);

    public abstract String getFasilitasKhusus();

    public String getIdTiket() {
        return idTiket;
    }

    public Konser getKonser() {
        return konser;
    }

    public double getHarga() {
        return harga;
    }

    public int getKuotaMaksimal() {
        return kuotaMaksimal;
    }

    public int getSisaKuota() {
        return sisaKuota;
    }

    public void setSisaKuota(int sisaKuota) {
        this.sisaKuota = sisaKuota;
    }

}
