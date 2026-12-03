package model;

public class TiketFestival extends Tiket {

    private String gateMasuk;

    public TiketFestival(String idTiket, Konser konser, double harga, int kuotaMaksimal, String gateMasuk) {
        super(idTiket, konser, harga, kuotaMaksimal);
        this.gateMasuk = gateMasuk;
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
        return "Gate Masuk: " + this.gateMasuk;
    }

    public String getGateMasuk() {
        return gateMasuk;
    }

}
