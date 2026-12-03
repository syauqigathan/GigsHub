package model;

public class Pembeli extends Pengguna {
    private String kotaDomisili;
    private double latitude;
    private double longitude;

    public Pembeli(String id, String nama, String email, String pwd, String kota, double lat, double lon) {
        super(id, nama, email, pwd);
        this.kotaDomisili = kota;
        this.latitude = lat;
        this.longitude = lon;
    }

    @Override
    public String getRole() {
        return "PEMBELI";
    }

    @Override
    public void tampilkanDashboard() {
        System.out.println("=== DASHBOARD PEMBELI ===");
        System.out.println("Halo, " + nama + " (" + kotaDomisili + ")");
        System.out.println("Menu: Cari Konser Terdekat | Pesan Tiket | Riwayat Pesanan | Pembayaran");
    }

    public String getKotaDomisili() {
        return kotaDomisili;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }
}