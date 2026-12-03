package model;

public class TiketVIP extends Tiket {
    private boolean aksesBackstage;
    private String nomorKursi;

    public TiketVIP(String idTiket, Konser konser, double harga, int kuotaMaksimal, boolean aksesBackstage,
            String nomorKursi) {
        super(idTiket, konser, harga, kuotaMaksimal);
        this.aksesBackstage = aksesBackstage;
        this.nomorKursi = nomorKursi;
    }

    @Override
    public double hitungTotalHarga(int jumlah) {
        if (jumlah > 0) {
            return jumlah * this.harga;
        }
        return 0;
    }

    @Override
    public String getFasilitasKhusus() {
        if (this.aksesBackstage) {
            return "Kursi VIP: " + nomorKursi + " | Akses Backstage";
        }
        return "Kursi VIP: " + nomorKursi + " | Tanpa Akses Backstage";
    }

    public boolean isAksesBackstage() {
        return aksesBackstage;
    }

    public String getNomorKursi() {
        return nomorKursi;
    }

}
