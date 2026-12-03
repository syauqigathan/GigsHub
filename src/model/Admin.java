package model;

public class Admin extends Pengguna {
    private String kodeAksesAdmin;

    public Admin(String id, String nama, String email, String pwd, String kodeAkses) {
        super(id, nama, email, pwd);
        this.kodeAksesAdmin = kodeAkses;
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public void tampilkanDashboard() {
        System.out.println("=== DASHBOARD ADMIN ===");
        System.out.println("Halo Admin, " + nama + " (Kode Akses: " + kodeAksesAdmin + ")");
        System.out.println("Menu: Kelola Konser | Kelola Tiket | Kelola Promo | Validasi Check-In");
    }

    public String getKodeAksesAdmin() {
        return kodeAksesAdmin;
    }
}