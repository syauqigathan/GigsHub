package app;

import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;
import model.Admin;
import model.Konser;
import model.MetodePembayaran;
import model.Pembayaran;
import model.PembayaranQRIS;
import model.PembayaranVA;
import model.Pembeli;
import model.Pengguna;
import model.Pesanan;
import model.PromoEarlyBird;
import model.PromoPotonganTetap;
import model.PromoTanpaDiskon;
import model.Promosi;
import model.Tiket;
import model.TiketFestival;
import model.TiketVIP;
import service.KelolaAkun;
import service.KelolaKonser;
import service.KelolaPembayaran;
import service.KelolaPesanan;
import service.KelolaPromo;
import service.KelolaTiket;

/**
 * Kelas utama (CLI Driver) untuk menjalankan dan menguji seluruh alur GigsHub.
 */
public class GigsHubApp {

    private static final Scanner input = new Scanner(System.in);
    private static final KelolaAkun kelolaAkun = new KelolaAkun();
    private static final KelolaKonser kelolaKonser = new KelolaKonser();
    private static final KelolaTiket kelolaTiket = new KelolaTiket();
    private static final KelolaPesanan kelolaPesanan = new KelolaPesanan();
    private static final KelolaPromo kelolaPromo = new KelolaPromo();
    private static final KelolaPembayaran kelolaPembayaran = new KelolaPembayaran(kelolaPesanan, kelolaPromo);

    public static void main(String[] args) {
        while (true) {
            System.out.println("\n==========================================");
            System.out.println("         SELAMAT DATANG DI GIGSHUB        ");
            System.out.println("==========================================");
            System.out.println("1. Login");
            System.out.println("2. Register Pembeli");
            System.out.println("3. Register Admin");
            System.out.println("0. Keluar");

            int pilih = bacaInt("Pilih menu: ");
            switch (pilih) {
                case 1:
                    prosesLogin();
                    break;
                case 2:
                    prosesRegisterPembeli();
                    break;
                case 3:
                    prosesRegisterAdmin();
                    break;
                case 0:
                    System.out.println("Terima kasih telah menggunakan GigsHub!");
                    return;
                default:
                    System.out.println("Pilihan tidak valid.");
                    break;
            }
        }
    }

    // ==================== AUTH ====================

    private static void prosesLogin() {
        System.out.println("\n--- LOGIN ---");
        String email = bacaTeks("Email    : ");
        String password = bacaTeks("Password : ");

        Pengguna user = kelolaAkun.login(email, password);
        if (user == null) {
            System.out.println("Login gagal! Email atau password salah.");
            return;
        }

        System.out.println();
        user.tampilkanDashboard(); // Polimorfisme dashboard Admin / Pembeli

        if (user instanceof Admin) {
            menuAdmin((Admin) user);
        } else if (user instanceof Pembeli) {
            menuPembeli((Pembeli) user);
        }
    }

    private static void prosesRegisterPembeli() {
        System.out.println("\n--- REGISTER PEMBELI ---");
        String id = buatIdSingkat("USR");
        String nama = bacaTeks("Nama Lengkap  : ");
        String email = bacaTeks("Email         : ");
        String pwd = bacaTeks("Password      : ");
        String kota = bacaTeks("Kota Domisili : ");
        double lat = bacaDouble("Latitude      : ");
        double lon = bacaDouble("Longitude     : ");

        Pembeli pembeli = new Pembeli(id, nama, email, pwd, kota, lat, lon);
        if (kelolaAkun.tambah(pembeli)) {
            System.out.println("Registrasi berhasil! ID Anda: " + id + ". Silakan login.");
        } else {
            System.out.println("Registrasi gagal. Cek apakah email sudah terdaftar.");
        }
    }

    private static void prosesRegisterAdmin() {
        System.out.println("\n--- REGISTER ADMIN ---");
        String id = buatIdSingkat("ADM");
        String nama = bacaTeks("Nama Admin  : ");
        String email = bacaTeks("Email       : ");
        String pwd = bacaTeks("Password    : ");
        String kode = bacaTeks("Kode Akses  : ");

        Admin admin = new Admin(id, nama, email, pwd, kode);
        if (kelolaAkun.tambah(admin)) {
            System.out.println("Registrasi Admin berhasil! ID Anda: " + id + ". Silakan login.");
        } else {
            System.out.println("Registrasi Admin gagal.");
        }
    }

    // ==================== MENU ADMIN ====================

    private static void menuAdmin(Admin admin) {
        while (true) {
            System.out.println("\n--- MENU ADMIN (" + admin.getNama() + ") ---");
            System.out.println("1. Kelola Konser");
            System.out.println("2. Kelola Tiket");
            System.out.println("3. Kelola Promo");
            System.out.println("4. Validasi Check-In E-Ticket");
            System.out.println("5. Batalkan Pesanan Kadaluarsa");
            System.out.println("0. Logout");

            int pilih = bacaInt("Pilih menu: ");
            switch (pilih) {
                case 1:
                    menuKelolaKonser();
                    break;
                case 2:
                    menuKelolaTiket();
                    break;
                case 3:
                    menuKelolaPromo();
                    break;
                case 4:
                    prosesCheckInGate();
                    break;
                case 5: {
                    int total = kelolaPesanan.batalkanOtomatisKadaluarsa();
                    System.out.println("Pesanan kadaluarsa yang dibatalkan: " + total);
                    break;
                }
                case 0:
                    System.out.println("Logout berhasil.");
                    return;
                default:
                    System.out.println("Pilihan tidak valid.");
                    break;
            }
        }
    }

    private static void menuKelolaKonser() {
        while (true) {
            System.out.println("\n--- KELOLA KONSER ---");
            System.out.println("1. Lihat Semua Konser");
            System.out.println("2. Tambah Konser");
            System.out.println("3. Ubah Konser");
            System.out.println("4. Hapus Konser");
            System.out.println("0. Kembali");

            int pilih = bacaInt("Pilih: ");
            switch (pilih) {
                case 1:
                    tampilkanSemuaKonser();
                    break;
                case 2: {
                    String id = bacaTeks("ID Konser (mis. KSR-003) : ");
                    String nama = bacaTeks("Nama Konser              : ");
                    String artis = bacaTeks("Artis                    : ");
                    LocalDate tgl = LocalDate.parse(bacaTeks("Tanggal (YYYY-MM-DD)     : "));
                    String kota = bacaTeks("Kota                     : ");
                    String alamat = bacaTeks("Alamat Venue             : ");
                    double lat = bacaDouble("Latitude                 : ");
                    double lon = bacaDouble("Longitude                : ");
                    boolean ok = kelolaKonser.tambah(new Konser(id, nama, artis, tgl, kota, alamat, lat, lon));
                    System.out.println(ok ? "Konser berhasil ditambahkan." : "Gagal menambah konser.");
                    break;
                }
                case 3: {
                    String id = bacaTeks("ID Konser yang diubah    : ");
                    if (kelolaKonser.cariById(id) == null) {
                        System.out.println("Konser tidak ditemukan.");
                        break;
                    }
                    String nama = bacaTeks("Nama Konser baru         : ");
                    String artis = bacaTeks("Artis baru               : ");
                    LocalDate tgl = LocalDate.parse(bacaTeks("Tanggal baru (YYYY-MM-DD): "));
                    String kota = bacaTeks("Kota baru                : ");
                    String alamat = bacaTeks("Alamat Venue baru        : ");
                    double lat = bacaDouble("Latitude baru            : ");
                    double lon = bacaDouble("Longitude baru           : ");
                    boolean ok = kelolaKonser.ubah(new Konser(id, nama, artis, tgl, kota, alamat, lat, lon));
                    System.out.println(ok ? "Konser berhasil diubah." : "Gagal mengubah konser.");
                    break;
                }
                case 4: {
                    String id = bacaTeks("ID Konser yang dihapus: ");
                    System.out.println(kelolaKonser.hapus(id) ? "Konser dihapus." : "Gagal menghapus konser.");
                    break;
                }
                case 0:
                    return;
                default:
                    System.out.println("Pilihan tidak valid.");
                    break;
            }
        }
    }

    private static void menuKelolaTiket() {
        while (true) {
            System.out.println("\n--- KELOLA TIKET ---");
            System.out.println("1. Lihat Semua Tiket");
            System.out.println("2. Tambah Tiket");
            System.out.println("3. Hapus Tiket");
            System.out.println("0. Kembali");

            int pilih = bacaInt("Pilih: ");
            switch (pilih) {
                case 1: {
                    List<Tiket> daftar = kelolaTiket.lihatSemua();
                    if (daftar.isEmpty()) {
                        System.out.println("Belum ada data tiket.");
                    } else {
                        for (Tiket t : daftar) {
                            System.out.printf("[%s] %s | Rp%.0f | Sisa: %d/%d | %s%n",
                                    t.getIdTiket(), t.getKonser().getNamaKonser(),
                                    t.getHarga(), t.getSisaKuota(), t.getKuotaMaksimal(),
                                    t.getFasilitasKhusus());
                        }
                    }
                    break;
                }
                case 2: {
                    tampilkanSemuaKonser();
                    String idKonser = bacaTeks("ID Konser       : ");
                    Konser k = kelolaKonser.cariById(idKonser);
                    if (k == null) {
                        System.out.println("Konser tidak ditemukan.");
                        break;
                    }
                    String idTiket = bacaTeks("ID Tiket        : ");
                    double harga = bacaDouble("Harga           : ");
                    int kuota = bacaInt("Kuota Maksimal  : ");
                    int jenis = bacaInt("Jenis (1. VIP, 2. Festival): ");

                    Tiket tiket;
                    if (jenis == 1) {
                        boolean backstage = bacaTeks("Akses Backstage (y/n): ").equalsIgnoreCase("y");
                        String kursi = bacaTeks("Blok/Nomor Kursi     : ");
                        tiket = new TiketVIP(idTiket, k, harga, kuota, backstage, kursi);
                    } else {
                        String gate = bacaTeks("Gate Masuk           : ");
                        tiket = new TiketFestival(idTiket, k, harga, kuota, gate);
                    }
                    System.out.println(kelolaTiket.tambah(tiket) ? "Tiket ditambahkan." : "Gagal menambah tiket.");
                    break;
                }
                case 3: {
                    String id = bacaTeks("ID Tiket yang dihapus: ");
                    System.out.println(kelolaTiket.hapus(id) ? "Tiket dihapus." : "Gagal menghapus tiket.");
                    break;
                }
                case 0:
                    return;
                default:
                    System.out.println("Pilihan tidak valid.");
                    break;
            }
        }
    }

    private static void menuKelolaPromo() {
        while (true) {
            System.out.println("\n--- KELOLA PROMO ---");
            System.out.println("1. Lihat Semua Promo");
            System.out.println("2. Tambah Promo");
            System.out.println("3. Hapus Promo");
            System.out.println("0. Kembali");

            int pilih = bacaInt("Pilih: ");
            switch (pilih) {
                case 1: {
                    for (Promosi p : kelolaPromo.lihatSemua()) {
                        System.out.printf("[%s] %s | Terpakai: %d/%d%n",
                                p.getKodePromo(), p.getDeskripsi(), p.getTiketTerpakai(), p.getMaxTiketPromo());
                    }
                    break;
                }
                case 2: {
                    String kode = bacaTeks("Kode Promo                 : ").toUpperCase();
                    String desc = bacaTeks("Deskripsi                  : ");
                    String idKonser = bacaTeks("ID Konser (kosong = semua) : ");
                    if (idKonser.isBlank()) {
                        idKonser = null;
                    }
                    int max = bacaInt("Kuota Maksimal Tiket Promo : ");
                    LocalDate mulai = LocalDate.parse(bacaTeks("Tanggal Mulai (YYYY-MM-DD) : "));
                    LocalDate selesai = LocalDate.parse(bacaTeks("Tanggal Selesai(YYYY-MM-DD): "));
                    int jenis = bacaInt("Jenis (1. Persentase, 2. Potongan Tetap): ");

                    Promosi promo;
                    if (jenis == 1) {
                        double persen = bacaDouble("Persentase (mis. 0.20 untuk 20%): ");
                        promo = new PromoEarlyBird(kode, desc, idKonser, max, mulai, selesai, persen);
                    } else {
                        double nominal = bacaDouble("Nominal Potongan (Rp)          : ");
                        promo = new PromoPotonganTetap(kode, desc, idKonser, max, mulai, selesai, nominal);
                    }
                    System.out.println(kelolaPromo.tambah(promo) ? "Promo ditambahkan." : "Gagal menambah promo.");
                    break;
                }
                case 3: {
                    String kode = bacaTeks("Kode Promo yang dihapus: ");
                    System.out.println(kelolaPromo.hapus(kode) ? "Promo dihapus." : "Gagal menghapus promo.");
                    break;
                }
                case 0:
                    return;
                default:
                    System.out.println("Pilihan tidak valid.");
                    break;
            }
        }
    }

    private static void prosesCheckInGate() {
        String kode = bacaTeks("Masukkan Kode E-Ticket: ");
        boolean valid = kelolaPembayaran.validasiCheckIn(kode);
        System.out.println(valid ? "Check-in BERHASIL! Silakan masuk." : "Check-in DITOLAK (kode tidak valid / sudah check-in).");
    }

    // ==================== MENU PEMBELI ====================

    private static void menuPembeli(Pembeli pembeli) {
        while (true) {
            System.out.println("\n--- MENU PEMBELI (" + pembeli.getNama() + ") ---");
            System.out.println("1. Lihat Semua Konser & Tiket");
            System.out.println("2. Cari Konser Terdekat");
            System.out.println("3. Pesan Tiket");
            System.out.println("4. Bayar Pesanan");
            System.out.println("5. Riwayat Pesanan Saya");
            System.out.println("0. Logout");

            int pilih = bacaInt("Pilih menu: ");
            switch (pilih) {
                case 1:
                    tampilkanKonserDanTiket();
                    break;
                case 2: {
                    List<Konser> terdekat = kelolaKonser.cariKonserTerdekat(pembeli.getLatitude(), pembeli.getLongitude());
                    System.out.println("\n--- KONSER TERDEKAT DARI " + pembeli.getKotaDomisili().toUpperCase() + " ---");
                    for (Konser k : terdekat) {
                        double jarak = k.hitungJarakDari(pembeli.getLatitude(), pembeli.getLongitude());
                        System.out.printf("[%s] %s (%s) - %.1f km%n",
                                k.getIdKonser(), k.getNamaKonser(), k.getKota(), jarak);
                    }
                    break;
                }
                case 3:
                    prosesPesanTiket(pembeli);
                    break;
                case 4:
                    prosesBayarPesanan(pembeli);
                    break;
                case 5:
                    tampilkanPesananPembeli(pembeli);
                    break;
                case 0:
                    System.out.println("Logout berhasil.");
                    return;
                default:
                    System.out.println("Pilihan tidak valid.");
                    break;
            }
        }
    }

    private static void tampilkanSemuaKonser() {
        List<Konser> daftar = kelolaKonser.lihatSemua();
        if (daftar.isEmpty()) {
            System.out.println("Belum ada konser tersedia.");
            return;
        }
        System.out.println("\n--- DAFTAR KONSER ---");
        for (Konser k : daftar) {
            System.out.printf("[%s] %s - %s | %s (%s)%n",
                    k.getIdKonser(), k.getNamaKonser(), k.getArtis(), k.getTanggalKonser(), k.getKota());
        }
    }

    private static void tampilkanKonserDanTiket() {
        List<Konser> daftarKonser = kelolaKonser.lihatSemua();
        for (Konser k : daftarKonser) {
            System.out.printf("%n[%s] %s - %s (%s, %s)%n",
                    k.getIdKonser(), k.getNamaKonser(), k.getArtis(), k.getTanggalKonser(), k.getKota());
            List<Tiket> tiketKonser = kelolaTiket.lihatByKonser(k.getIdKonser());
            for (Tiket t : tiketKonser) {
                System.out.printf("   - [%s] Rp%.0f | Sisa: %d | %s%n",
                        t.getIdTiket(), t.getHarga(), t.getSisaKuota(), t.getFasilitasKhusus());
            }
        }
    }

    private static void prosesPesanTiket(Pembeli pembeli) {
        tampilkanKonserDanTiket();
        String idTiket = bacaTeks("\nMasukkan ID Tiket yang ingin dibeli: ");
        Tiket tiket = kelolaTiket.cariById(idTiket);
        if (tiket == null) {
            System.out.println("Tiket tidak ditemukan.");
            return;
        }

        int jumlah = bacaInt("Jumlah beli: ");
        String idPesanan = buatIdSingkat("PSN");
        Pesanan pesanan = new Pesanan(idPesanan, pembeli, tiket, jumlah);

        if (kelolaPesanan.tambah(pesanan)) {
            System.out.printf("Pesanan berhasil dibuat! ID: %s | Subtotal: Rp%.0f | Status: %s%n",
                    pesanan.getIdPesanan(), pesanan.hitungSubtotal(), pesanan.getStatusPesanan());
        } else {
            System.out.println("Gagal membuat pesanan.");
        }
    }

    private static void prosesBayarPesanan(Pembeli pembeli) {
        tampilkanPesananPembeli(pembeli);
        String idPesanan = bacaTeks("\nMasukkan ID Pesanan yang akan dibayar: ");
        Pesanan pesanan = kelolaPesanan.cariById(idPesanan);
        if (pesanan == null || !pesanan.getPembeli().getIdUser().equals(pembeli.getIdUser())) {
            System.out.println("Pesanan tidak ditemukan.");
            return;
        }
        if (!"PENDING".equalsIgnoreCase(pesanan.getStatusPesanan())) {
            System.out.println("Pesanan tidak berstatus PENDING (Status: " + pesanan.getStatusPesanan() + ").");
            return;
        }

        Pembayaran pembayaran = new Pembayaran(buatIdSingkat("PAY"), pesanan);

        String kodePromo = bacaTeks("Kode Promo (kosongkan jika tidak ada): ");
        if (!kodePromo.isBlank()) {
            String idKonser = pesanan.getJenisTiket().getKonser().getIdKonser();
            Promosi promo = kelolaPromo.validasiPromo(kodePromo, idKonser, pesanan.getJumlahBeli());
            if (!(promo instanceof PromoTanpaDiskon) && pembayaran.pasangPromo(promo)) {
                System.out.println("Promo berhasil dipasang: " + promo.getDeskripsi());
            } else {
                System.out.println("Kode promo tidak valid / tidak memenuhi syarat.");
            }
        }

        System.out.printf("Total yang harus dibayar: Rp%.0f%n", pembayaran.getTotalAkhir());
        int pilihMetode = bacaInt("Pilih metode (1. QRIS, 2. Virtual Account ATM): ");

        MetodePembayaran metode;
        if (pilihMetode == 1) {
            metode = new PembayaranQRIS("GIGSHUB-QRIS");
        } else {
            String bank = bacaTeks("Nama Bank (BCA/BNI/BRI/MANDIRI): ").toUpperCase();
            metode = new PembayaranVA(bank);
        }

        pembayaran.eksekusiBayar(metode);

        if (kelolaPembayaran.tambah(pembayaran)) {
            kelolaPesanan.ubah(pesanan);
            if (pembayaran.getPromoDipakai() != null) {
                kelolaPromo.ubah(pembayaran.getPromoDipakai());
            }
            System.out.println("\n=== PEMBAYARAN BERHASIL ===");
            System.out.println("Ref Gateway  : " + pembayaran.getReferensiGateway());
            System.out.println("Kode E-Ticket: " + pembayaran.getKodeEticket());
            System.out.println("Fasilitas    : " + pesanan.getJenisTiket().getFasilitasKhusus());
        } else {
            System.out.println("Gagal menyimpan data pembayaran ke database.");
        }
    }

    private static void tampilkanPesananPembeli(Pembeli pembeli) {
        List<Pesanan> daftar = kelolaPesanan.lihatPesananPembeli(pembeli.getIdUser());
        if (daftar.isEmpty()) {
            System.out.println("Belum ada pesanan.");
            return;
        }
        System.out.println("\n--- RIWAYAT PESANAN SAYA ---");
        for (Pesanan p : daftar) {
            System.out.printf("[%s] %s (%s) x%d | Total: Rp%.0f | Status: %s%n",
                    p.getIdPesanan(),
                    p.getJenisTiket().getKonser().getNamaKonser(),
                    p.getJenisTiket().getIdTiket(),
                    p.getJumlahBeli(),
                    p.hitungSubtotal(),
                    p.getStatusPesanan());
        }
    }

    // ==================== HELPER INPUT ====================

    private static String buatIdSingkat(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private static String bacaTeks(String prompt) {
        System.out.print(prompt);
        return input.nextLine().trim();
    }

    private static int bacaInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(input.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Masukkan angka bulat yang valid.");
            }
        }
    }

    private static double bacaDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Double.parseDouble(input.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Masukkan angka desimal yang valid.");
            }
        }
    }
}
