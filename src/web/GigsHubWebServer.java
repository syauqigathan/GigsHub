package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import config.KoneksiDB;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
 * Web Server ringan berbasis JDK HttpServer yang menghubungkan Frontend Web
 * dengan seluruh 6 kelas service/ (Kelola*) dan database MySQL gigshub_db.
 */
public class GigsHubWebServer {

    private static final Map<String, String> ENV = loadDotEnv();
    private static final int PORT = parseIntSafe(getEnv("PORT", "8080"), 8080);
    private static final Path WEB_ROOT = Paths.get("web");
    private static final String ADMIN_SECRET_CODE = getEnv("ADMIN_SECRET_CODE", "ADM-999");

    private static final boolean MIDTRANS_IS_PRODUCTION = "true".equalsIgnoreCase(getEnv("MIDTRANS_IS_PRODUCTION", "false"));
    private static final String MIDTRANS_SERVER_KEY = getEnv("MIDTRANS_SERVER_KEY", "");
    private static final String MIDTRANS_CLIENT_KEY = getEnv("MIDTRANS_CLIENT_KEY", "");
    private static final String MIDTRANS_SIGNATURE_KEY = getEnv("MIDTRANS_SIGNATURE_KEY", "");
    private static final String MIDTRANS_SNAP_API = MIDTRANS_IS_PRODUCTION
            ? "https://app.midtrans.com/snap/v1/transactions"
            : "https://app.sandbox.midtrans.com/snap/v1/transactions";
    private static final String MIDTRANS_SNAP_JS = MIDTRANS_IS_PRODUCTION
            ? "https://app.midtrans.com/snap/snap.js"
            : "https://app.sandbox.midtrans.com/snap/snap.js";
    private static final String MIDTRANS_CORE_API = MIDTRANS_IS_PRODUCTION
            ? "https://api.midtrans.com/v2"
            : "https://api.sandbox.midtrans.com/v2";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private static final KelolaAkun kelolaAkun = new KelolaAkun();
    private static final KelolaKonser kelolaKonser = new KelolaKonser();
    private static final KelolaTiket kelolaTiket = new KelolaTiket();
    private static final KelolaPesanan kelolaPesanan = new KelolaPesanan();
    private static final KelolaPromo kelolaPromo = new KelolaPromo();
    private static final KelolaPembayaran kelolaPembayaran = new KelolaPembayaran(kelolaPesanan, kelolaPromo);

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // API Endpoints
        server.createContext("/api/config", GigsHubWebServer::handleConfig);
        server.createContext("/api/concerts", GigsHubWebServer::handleConcerts);
        server.createContext("/api/login", GigsHubWebServer::handleLogin);
        server.createContext("/api/register", GigsHubWebServer::handleRegister);
        server.createContext("/api/promo/validate", GigsHubWebServer::handleValidatePromo);
        server.createContext("/api/checkout", GigsHubWebServer::handleCheckout);
        server.createContext("/api/payment/verify", GigsHubWebServer::handlePaymentVerify);
        server.createContext("/api/payment/webhook", GigsHubWebServer::handlePaymentWebhook);
        server.createContext("/api/orders", GigsHubWebServer::handleOrders);
        server.createContext("/api/admin/concerts", GigsHubWebServer::handleAdminConcerts);
        server.createContext("/api/admin/tickets", GigsHubWebServer::handleAdminTickets);
        server.createContext("/api/admin/promos", GigsHubWebServer::handleAdminPromos);
        server.createContext("/api/admin/checkin", GigsHubWebServer::handleAdminCheckIn);

        // Static Frontend Files (web/)
        server.createContext("/", GigsHubWebServer::handleStatic);

        server.setExecutor(null);
        server.start();
        System.out.println("====================================================");
        System.out.println(" GigsHub Web Server aktif di http://localhost:" + PORT);
        System.out.println(" Midtrans Mode : " + (MIDTRANS_IS_PRODUCTION ? "PRODUCTION" : "SANDBOX")
                + (isMidtransConfigured() ? " (AKTIF)" : " (KEY BELUM DIISI di .env)"));
        System.out.println(" Pastikan MySQL di Laragon dalam keadaan menyala.");
        System.out.println("====================================================");
    }

    // ==================== API HANDLERS ====================

    private static void handleConfig(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        sendJson(ex, 200, "{"
                + "\"midtransEnabled\":" + isMidtransConfigured() + ","
                + "\"midtransClientKey\":\"" + esc(MIDTRANS_CLIENT_KEY) + "\","
                + "\"midtransSnapUrl\":\"" + esc(MIDTRANS_SNAP_JS) + "\","
                + "\"midtransMode\":\"" + (MIDTRANS_IS_PRODUCTION ? "PRODUCTION" : "SANDBOX") + "\""
                + "}");
    }

    private static void handleConcerts(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());
        boolean hasCoords = query.containsKey("lat") && query.containsKey("lon");
        double userLat = hasCoords ? parseDoubleSafe(query.get("lat"), -6.9175) : -6.9175;
        double userLon = hasCoords ? parseDoubleSafe(query.get("lon"), 107.6191) : 107.6191;

        List<Konser> konserList = hasCoords
                ? kelolaKonser.cariKonserTerdekat(userLat, userLon)
                : kelolaKonser.lihatSemua();

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < konserList.size(); i++) {
            Konser k = konserList.get(i);
            if (i > 0)
                sb.append(",");
            double jarak = k.hitungJarakDari(userLat, userLon);
            List<Tiket> tiketList = kelolaTiket.lihatByKonser(k.getIdKonser());

            sb.append("{")
                    .append("\"id\":\"").append(esc(k.getIdKonser())).append("\",")
                    .append("\"nama\":\"").append(esc(k.getNamaKonser())).append("\",")
                    .append("\"artis\":\"").append(esc(k.getArtis())).append("\",")
                    .append("\"tanggal\":\"")
                    .append(k.getTanggalKonser() != null ? k.getTanggalKonser().toString() : "").append("\",")
                    .append("\"kota\":\"").append(esc(k.getKota())).append("\",")
                    .append("\"venue\":\"").append(esc(k.getAlamatVenue())).append("\",")
                    .append("\"latitude\":").append(k.getLatitude()).append(",")
                    .append("\"longitude\":").append(k.getLongitude()).append(",")
                    .append("\"jarakKm\":").append(Math.round(jarak * 10.0) / 10.0).append(",")
                    .append("\"tickets\":[");

            for (int j = 0; j < tiketList.size(); j++) {
                Tiket t = tiketList.get(j);
                if (j > 0)
                    sb.append(",");
                String kategori = (t instanceof TiketVIP) ? "VIP" : "FESTIVAL";
                sb.append("{")
                        .append("\"id\":\"").append(esc(t.getIdTiket())).append("\",")
                        .append("\"kategori\":\"").append(kategori).append("\",")
                        .append("\"harga\":").append(t.getHarga()).append(",")
                        .append("\"kuotaMaksimal\":").append(t.getKuotaMaksimal()).append(",")
                        .append("\"sisaKuota\":").append(t.getSisaKuota()).append(",")
                        .append("\"fasilitas\":\"").append(esc(t.getFasilitasKhusus())).append("\"")
                        .append("}");
            }
            sb.append("]}");
        }
        sb.append("]");
        sendJson(ex, 200, sb.toString());
    }

    private static void handleLogin(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        Map<String, String> body = parseFlatJson(readBody(ex));
        String email = body.getOrDefault("email", "");
        String password = body.getOrDefault("password", "");

        Pengguna user = kelolaAkun.login(email, password);
        if (user == null) {
            sendJson(ex, 401, "{\"ok\":false,\"message\":\"Email atau password salah.\"}");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"ok\":true,\"user\":{")
                .append("\"id\":\"").append(esc(user.getIdUser())).append("\",")
                .append("\"nama\":\"").append(esc(user.getNama())).append("\",")
                .append("\"email\":\"").append(esc(user.getEmail())).append("\",")
                .append("\"role\":\"").append(esc(user.getRole())).append("\"");

        if (user instanceof Pembeli) {
            Pembeli p = (Pembeli) user;
            sb.append(",\"kota\":\"").append(esc(p.getKotaDomisili())).append("\"")
                    .append(",\"latitude\":").append(p.getLatitude())
                    .append(",\"longitude\":").append(p.getLongitude());
        } else if (user instanceof Admin) {
            Admin a = (Admin) user;
            sb.append(",\"kodeAkses\":\"").append(esc(a.getKodeAksesAdmin())).append("\"");
        }
        sb.append("}}");
        sendJson(ex, 200, sb.toString());
    }

    private static void handleRegister(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        Map<String, String> body = parseFlatJson(readBody(ex));
        String role = body.getOrDefault("role", "PEMBELI").toUpperCase();
        String nama = body.getOrDefault("nama", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String password = body.getOrDefault("password", "");

        if (nama.isEmpty() || email.isEmpty() || password.isEmpty()) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"Nama, email, dan password wajib diisi.\"}");
            return;
        }

        Pengguna baru;
        if ("ADMIN".equals(role)) {
            String kodeAkses = body.getOrDefault("kodeAkses", "").trim();
            if (!ADMIN_SECRET_CODE.equals(kodeAkses)) {
                sendJson(ex, 403, "{\"ok\":false,\"message\":\"Kode akses admin tidak valid! Pendaftaran admin ditolak.\"}");
                return;
            }
            String id = "ADM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            baru = new Admin(id, nama, email, password, kodeAkses);
        } else {
            String id = "USR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            String kota = body.getOrDefault("kota", "Bandung");
            double lat = parseDoubleSafe(body.get("latitude"), -6.9175);
            double lon = parseDoubleSafe(body.get("longitude"), 107.6191);
            baru = new Pembeli(id, nama, email, password, kota, lat, lon);
        }

        if (kelolaAkun.tambah(baru)) {
            sendJson(ex, 201, "{\"ok\":true,\"id\":\"" + esc(baru.getIdUser())
                    + "\",\"message\":\"Registrasi berhasil! Silakan login.\"}");
        } else {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"Registrasi gagal. Email mungkin sudah terdaftar.\"}");
        }
    }

    private static void handleValidatePromo(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        Map<String, String> body = parseFlatJson(readBody(ex));
        String kode = body.getOrDefault("kode", "").trim().toUpperCase();
        String idKonser = body.getOrDefault("idKonser", "");
        int qty = parseIntSafe(body.get("qty"), 1);
        double subtotal = parseDoubleSafe(body.get("subtotal"), 0);

        Promosi promo = kelolaPromo.validasiPromo(kode, idKonser, qty);
        if (promo instanceof PromoTanpaDiskon) {
            sendJson(ex, 200,
                    "{\"valid\":false,\"diskon\":0,\"message\":\"Kode promo tidak valid atau tidak berlaku untuk konser ini.\"}");
            return;
        }
        double diskon = promo.hitungDiskon(subtotal);
        sendJson(ex, 200, "{\"valid\":true,\"kode\":\"" + esc(promo.getKodePromo())
                + "\",\"deskripsi\":\"" + esc(promo.getDeskripsi())
                + "\",\"diskon\":" + diskon + "}");
    }

    private static void handleCheckout(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        Map<String, String> body = parseFlatJson(readBody(ex));
        String userId = body.getOrDefault("userId", "");
        String ticketId = body.getOrDefault("ticketId", "");
        int qty = parseIntSafe(body.get("qty"), 1);
        String kodePromo = body.getOrDefault("kodePromo", "").trim().toUpperCase();

        Pengguna user = kelolaAkun.cariById(userId);
        if (!(user instanceof Pembeli)) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"Silakan login sebagai Pembeli terlebih dahulu.\"}");
            return;
        }
        Tiket tiket = kelolaTiket.cariById(ticketId);
        if (tiket == null) {
            sendJson(ex, 404, "{\"ok\":false,\"message\":\"Tiket tidak ditemukan.\"}");
            return;
        }

        String idPesanan = "PSN-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Pesanan pesanan = new Pesanan(idPesanan, (Pembeli) user, tiket, qty);

        if (!kelolaPesanan.tambah(pesanan)) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"Kuota tiket tidak mencukupi.\"}");
            return;
        }

        String idPembayaran = "PAY-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Pembayaran pembayaran = new Pembayaran(idPembayaran, pesanan);

        if (!kodePromo.isEmpty()) {
            Promosi promo = kelolaPromo.validasiPromo(kodePromo, tiket.getKonser().getIdKonser(), qty);
            if (!(promo instanceof PromoTanpaDiskon)) {
                pembayaran.pasangPromo(promo);
            }
        }

        long grossAmount = Math.round(pembayaran.getTotalAkhir());

        // Jika total Rp 0 (misal promo 100%), langsung lunasi tanpa Midtrans
        if (grossAmount <= 0) {
            MetodePembayaran metodeGratis = new PembayaranQRIS("GIGSHUB-FREE");
            pembayaran.eksekusiBayar(metodeGratis);
            if (kelolaPembayaran.tambah(pembayaran)) {
                kelolaPesanan.ubah(pesanan);
                if (pembayaran.getPromoDipakai() != null) {
                    kelolaPromo.ubah(pembayaran.getPromoDipakai());
                }
                sendJson(ex, 200, "{"
                        + "\"ok\":true,\"status\":\"LUNAS\","
                        + "\"idPesanan\":\"" + esc(pesanan.getIdPesanan()) + "\","
                        + "\"idPembayaran\":\"" + esc(pembayaran.getIdPembayaran()) + "\","
                        + "\"referensi\":\"" + esc(pembayaran.getReferensiGateway()) + "\","
                        + "\"kodeEticket\":\"" + esc(pembayaran.getKodeEticket()) + "\","
                        + "\"totalAkhir\":" + pembayaran.getTotalAkhir() + ","
                        + "\"fasilitas\":\"" + esc(tiket.getFasilitasKhusus()) + "\","
                        + "\"konser\":\"" + esc(tiket.getKonser().getNamaKonser()) + "\""
                        + "}");
            } else {
                batalkanPesananDanKembalikanKuota(pesanan);
                sendJson(ex, 500, "{\"ok\":false,\"message\":\"Gagal menyimpan transaksi pembayaran ke database.\"}");
            }
            return;
        }

        if (!isMidtransConfigured()) {
            batalkanPesananDanKembalikanKuota(pesanan);
            sendJson(ex, 500, "{\"ok\":false,\"message\":\"MIDTRANS_SERVER_KEY belum dikonfigurasi di file .env.\"}");
            return;
        }

        try {
            String kategori = (tiket instanceof TiketVIP) ? "VIP" : "FESTIVAL";
            String itemName = tiket.getKonser().getNamaKonser() + " (" + qty + "x " + kategori + ")";
            if (itemName.length() > 50) {
                itemName = itemName.substring(0, 47) + "...";
            }

            String snapPayload = "{"
                    + "\"transaction_details\":{"
                    + "\"order_id\":\"" + esc(idPesanan) + "\","
                    + "\"gross_amount\":" + grossAmount
                    + "},"
                    + "\"customer_details\":{"
                    + "\"first_name\":\"" + esc(user.getNama()) + "\","
                    + "\"email\":\"" + esc(user.getEmail()) + "\""
                    + "},"
                    + "\"item_details\":[{"
                    + "\"id\":\"" + esc(tiket.getIdTiket()) + "\","
                    + "\"price\":" + grossAmount + ","
                    + "\"quantity\":1,"
                    + "\"name\":\"" + esc(itemName) + "\""
                    + "}]"
                    + "}";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(MIDTRANS_SNAP_API))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", midtransAuthHeader())
                    .POST(HttpRequest.BodyPublishers.ofString(snapPayload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String respBody = resp.body();

            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                batalkanPesananDanKembalikanKuota(pesanan);
                System.err.println("Midtrans Snap error (" + resp.statusCode() + "): " + respBody);
                sendJson(ex, 502, "{\"ok\":false,\"message\":\"Midtrans Snap gagal membuat transaksi (HTTP "
                        + resp.statusCode() + "). Cek Server Key & koneksi internet.\"}");
                return;
            }

            String snapToken = extractJsonString(respBody, "token");
            String redirectUrl = extractJsonString(respBody, "redirect_url");
            if (snapToken.isEmpty()) {
                batalkanPesananDanKembalikanKuota(pesanan);
                sendJson(ex, 502, "{\"ok\":false,\"message\":\"Midtrans tidak mengembalikan Snap Token.\"}");
                return;
            }

            // Simpan pembayaran awal berstatus PENDING (kode_eticket masih NULL)
            PembayaranQRIS metodePending = new PembayaranQRIS("MIDTRANS-SNAP");
            metodePending.setStatusValidasi("BELUM_DIPROSES");
            pembayaran.setMetode(metodePending);
            pembayaran.setReferensiGateway(snapToken);
            pembayaran.setKodeEticket(null);

            if (!kelolaPembayaran.tambah(pembayaran)) {
                batalkanPesananDanKembalikanKuota(pesanan);
                sendJson(ex, 500, "{\"ok\":false,\"message\":\"Gagal menyimpan transaksi pending ke database.\"}");
                return;
            }

            sendJson(ex, 200, "{"
                    + "\"ok\":true,"
                    + "\"status\":\"PENDING\","
                    + "\"idPesanan\":\"" + esc(pesanan.getIdPesanan()) + "\","
                    + "\"idPembayaran\":\"" + esc(pembayaran.getIdPembayaran()) + "\","
                    + "\"snapToken\":\"" + esc(snapToken) + "\","
                    + "\"redirectUrl\":\"" + esc(redirectUrl) + "\","
                    + "\"totalAkhir\":" + pembayaran.getTotalAkhir() + ","
                    + "\"fasilitas\":\"" + esc(tiket.getFasilitasKhusus()) + "\","
                    + "\"konser\":\"" + esc(tiket.getKonser().getNamaKonser()) + "\""
                    + "}");
        } catch (Exception e) {
            batalkanPesananDanKembalikanKuota(pesanan);
            System.err.println("Error saat menghubungi Midtrans: " + e.getMessage());
            sendJson(ex, 500, "{\"ok\":false,\"message\":\"Gagal menghubungi server Midtrans: " + esc(e.getMessage()) + "\"}");
        }
    }

    private static void handlePaymentVerify(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());
        String orderId = query.getOrDefault("orderId", "").trim();
        if (orderId.isEmpty()) {
            Map<String, String> body = parseFlatJson(readBody(ex));
            orderId = body.getOrDefault("orderId", "").trim();
        }
        if (orderId.isEmpty()) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"orderId wajib diisi.\"}");
            return;
        }

        Pesanan pesanan = kelolaPesanan.cariById(orderId);
        if (pesanan == null) {
            sendJson(ex, 404, "{\"ok\":false,\"message\":\"Pesanan tidak ditemukan.\"}");
            return;
        }
        Pembayaran pb = cariPembayaranByOrderId(orderId);
        if (pb == null) {
            sendJson(ex, 404, "{\"ok\":false,\"message\":\"Data pembayaran tidak ditemukan.\"}");
            return;
        }

        // Jika sudah LUNAS di DB, langsung kembalikan E-Ticket tanpa perlu nembak Midtrans lagi
        if ("LUNAS".equalsIgnoreCase(pesanan.getStatusPesanan())
                && pb.getKodeEticket() != null && !pb.getKodeEticket().isEmpty()) {
            sendJson(ex, 200, buildLunasJson(pesanan, pb, "settlement"));
            return;
        }

        if (!isMidtransConfigured()) {
            sendJson(ex, 500, "{\"ok\":false,\"message\":\"MIDTRANS_SERVER_KEY belum dikonfigurasi.\"}");
            return;
        }

        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(MIDTRANS_CORE_API + "/" + orderId + "/status"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .header("Authorization", midtransAuthHeader())
                    .GET()
                    .build();

            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String respBody = resp.body();

            if (resp.statusCode() == 404 || "404".equals(extractJsonString(respBody, "status_code"))) {
                sendJson(ex, 200, "{"
                        + "\"ok\":true,\"status\":\"PENDING\",\"transactionStatus\":\"unpaid\","
                        + "\"message\":\"Belum memilih metode pembayaran di Midtrans. Klik Lanjutkan Bayar.\""
                        + "}");
                return;
            }

            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                sendJson(ex, 502, "{\"ok\":false,\"message\":\"Gagal mengecek status Midtrans (HTTP " + resp.statusCode() + ").\"}");
                return;
            }

            String txStatus = extractJsonString(respBody, "transaction_status");
            String paymentType = extractJsonString(respBody, "payment_type");
            String txId = extractJsonString(respBody, "transaction_id");
            String bank = extractJsonString(respBody, "bank");

            String jsonOut = applyMidtransStatusUpdate(pesanan, pb, txStatus, paymentType, txId, bank);
            sendJson(ex, 200, jsonOut);
        } catch (Exception e) {
            sendJson(ex, 500, "{\"ok\":false,\"message\":\"Error verifikasi Midtrans: " + esc(e.getMessage()) + "\"}");
        }
    }

    private static void handlePaymentWebhook(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
            return;
        }
        String raw = readBody(ex);
        String orderId = extractJsonString(raw, "order_id");
        String statusCode = extractJsonString(raw, "status_code");
        String grossAmount = extractJsonString(raw, "gross_amount");
        String signatureKey = extractJsonString(raw, "signature_key");
        String txStatus = extractJsonString(raw, "transaction_status");
        String paymentType = extractJsonString(raw, "payment_type");
        String txId = extractJsonString(raw, "transaction_id");
        String bank = extractJsonString(raw, "bank");

        if (orderId.isEmpty() || signatureKey.isEmpty()) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"Payload webhook tidak lengkap.\"}");
            return;
        }

        // Validasi SHA-512 signature dengan Server Key atau Signature Secret Key
        String expected1 = sha512Hex(orderId + statusCode + grossAmount + MIDTRANS_SERVER_KEY);
        String expected2 = MIDTRANS_SIGNATURE_KEY.isEmpty() ? ""
                : sha512Hex(orderId + statusCode + grossAmount + MIDTRANS_SIGNATURE_KEY);
        if (!signatureKey.equalsIgnoreCase(expected1) && !signatureKey.equalsIgnoreCase(expected2)) {
            sendJson(ex, 403, "{\"ok\":false,\"message\":\"Invalid Midtrans signature.\"}");
            return;
        }

        Pesanan pesanan = kelolaPesanan.cariById(orderId);
        Pembayaran pb = cariPembayaranByOrderId(orderId);
        if (pesanan == null || pb == null) {
            sendJson(ex, 404, "{\"ok\":false,\"message\":\"Order tidak ditemukan.\"}");
            return;
        }

        String jsonOut = applyMidtransStatusUpdate(pesanan, pb, txStatus, paymentType, txId, bank);
        sendJson(ex, 200, jsonOut);
    }

    private static synchronized String applyMidtransStatusUpdate(
            Pesanan pesanan, Pembayaran pb, String txStatus, String paymentType, String txId, String bank) {

        String st = txStatus == null ? "" : txStatus.toLowerCase();
        if ("settlement".equals(st) || "capture".equals(st)) {
            if (!"LUNAS".equalsIgnoreCase(pesanan.getStatusPesanan())
                    || pb.getKodeEticket() == null || pb.getKodeEticket().isEmpty()) {
                boolean isVa = paymentType.contains("bank_transfer") || paymentType.contains("echannel")
                        || paymentType.contains("permata") || paymentType.contains("cstore");
                if (isVa) {
                    PembayaranVA va = new PembayaranVA(bank.isEmpty() ? "MIDTRANS-VA" : bank.toUpperCase());
                    va.setStatusValidasi("BERHASIL");
                    pb.setMetode(va);
                } else {
                    String merchant = paymentType.isEmpty() ? "MIDTRANS-QRIS" : "MIDTRANS-" + paymentType.toUpperCase();
                    PembayaranQRIS qris = new PembayaranQRIS(merchant);
                    qris.setStatusValidasi("BERHASIL");
                    pb.setMetode(qris);
                }
                pb.setReferensiGateway(txId != null && !txId.isEmpty() ? txId : pesanan.getIdPesanan());
                pb.setKodeEticket("ETK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                pesanan.konfirmasiLunas();

                kelolaPembayaran.ubah(pb);
                kelolaPesanan.ubah(pesanan);
                if (pb.getPromoDipakai() != null) {
                    pb.getPromoDipakai().gunakanKuotaPromo(pesanan.getJumlahBeli());
                    kelolaPromo.ubah(pb.getPromoDipakai());
                }
            }
            return buildLunasJson(pesanan, pb, st);
        }

        if ("expire".equals(st) || "cancel".equals(st) || "deny".equals(st) || "failure".equals(st)) {
            if ("PENDING".equalsIgnoreCase(pesanan.getStatusPesanan())) {
                batalkanPesananDanKembalikanKuota(pesanan);
                if (pb.getMetode() instanceof PembayaranQRIS) {
                    ((PembayaranQRIS) pb.getMetode()).setStatusValidasi("GAGAL");
                    kelolaPembayaran.ubah(pb);
                } else if (pb.getMetode() instanceof PembayaranVA) {
                    ((PembayaranVA) pb.getMetode()).setStatusValidasi("GAGAL");
                    kelolaPembayaran.ubah(pb);
                }
            }
            return "{\"ok\":true,\"status\":\"DIBATALKAN\",\"transactionStatus\":\"" + esc(st)
                    + "\",\"message\":\"Pembayaran dibatalkan/kedaluwarsa di Midtrans. Kuota tiket dikembalikan.\"}";
        }

        return "{\"ok\":true,\"status\":\"PENDING\",\"transactionStatus\":\"" + esc(st.isEmpty() ? "pending" : st)
                + "\",\"message\":\"Status di Midtrans masih PENDING. Selesaikan pembayaran di Simulator Midtrans lalu cek lagi.\"}";
    }

    private static String buildLunasJson(Pesanan pesanan, Pembayaran pb, String txStatus) {
        return "{"
                + "\"ok\":true,"
                + "\"status\":\"LUNAS\","
                + "\"transactionStatus\":\"" + esc(txStatus) + "\","
                + "\"idPesanan\":\"" + esc(pesanan.getIdPesanan()) + "\","
                + "\"idPembayaran\":\"" + esc(pb.getIdPembayaran()) + "\","
                + "\"referensi\":\"" + esc(pb.getReferensiGateway()) + "\","
                + "\"kodeEticket\":\"" + esc(pb.getKodeEticket()) + "\","
                + "\"totalAkhir\":" + pb.getTotalAkhir() + ","
                + "\"fasilitas\":\"" + esc(pesanan.getJenisTiket().getFasilitasKhusus()) + "\","
                + "\"konser\":\"" + esc(pesanan.getJenisTiket().getKonser().getNamaKonser()) + "\""
                + "}";
    }

    private static Pembayaran cariPembayaranByOrderId(String orderId) {
        for (Pembayaran pb : kelolaPembayaran.lihatSemua()) {
            if (pb.getPesanan() != null && orderId.equals(pb.getPesanan().getIdPesanan())) {
                return pb;
            }
        }
        return null;
    }

    private static void batalkanPesananDanKembalikanKuota(Pesanan pesanan) {
        pesanan.setStatusPesanan("DIBATALKAN");
        kelolaPesanan.ubah(pesanan);
        String sql = "UPDATE tiket SET sisa_kuota = LEAST(kuota_maksimal, sisa_kuota + ?) WHERE id_tiket = ?";
        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pesanan.getJumlahBeli());
            ps.setString(2, pesanan.getJenisTiket().getIdTiket());
            ps.executeUpdate();
        } catch (Exception e) {
            System.err.println("Gagal mengembalikan kuota tiket: " + e.getMessage());
        }
    }

    private static void handleOrders(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());
        String userId = query.getOrDefault("userId", "");
        if (userId.isEmpty()) {
            sendJson(ex, 200, "[]");
            return;
        }

        List<Pesanan> pesananList = kelolaPesanan.lihatPesananPembeli(userId);
        List<Pembayaran> semuaBayar = kelolaPembayaran.lihatSemua();
        Map<String, Pembayaran> bayarByPesanan = new HashMap<>();
        for (Pembayaran pb : semuaBayar) {
            if (pb.getPesanan() != null) {
                bayarByPesanan.put(pb.getPesanan().getIdPesanan(), pb);
            }
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < pesananList.size(); i++) {
            Pesanan p = pesananList.get(i);
            Pembayaran pb = bayarByPesanan.get(p.getIdPesanan());
            if (i > 0)
                sb.append(",");
            String snapToken = ("PENDING".equalsIgnoreCase(p.getStatusPesanan()) && pb != null && pb.getReferensiGateway() != null)
                    ? pb.getReferensiGateway() : "";
            sb.append("{")
                    .append("\"idPesanan\":\"").append(esc(p.getIdPesanan())).append("\",")
                    .append("\"konser\":\"").append(esc(p.getJenisTiket().getKonser().getNamaKonser())).append("\",")
                    .append("\"tiketId\":\"").append(esc(p.getJenisTiket().getIdTiket())).append("\",")
                    .append("\"fasilitas\":\"").append(esc(p.getJenisTiket().getFasilitasKhusus())).append("\",")
                    .append("\"jumlah\":").append(p.getJumlahBeli()).append(",")
                    .append("\"status\":\"").append(esc(p.getStatusPesanan())).append("\",")
                    .append("\"totalAkhir\":").append(pb != null ? pb.getTotalAkhir() : p.hitungSubtotal()).append(",")
                    .append("\"snapToken\":\"").append(esc(snapToken)).append("\",")
                    .append("\"kodeEticket\":\"")
                    .append(pb != null && pb.getKodeEticket() != null ? esc(pb.getKodeEticket()) : "").append("\",")
                    .append("\"sudahCheckin\":").append(pb != null && pb.isSudahCheckin())
                    .append("}");
        }
        sb.append("]");
        sendJson(ex, 200, sb.toString());
    }

    private static void handleAdminConcerts(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        String method = ex.getRequestMethod().toUpperCase();
        Map<String, String> b = parseFlatJson(readBody(ex));

        try {
            if ("DELETE".equals(method)) {
                Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
                String id = q.getOrDefault("id", b.getOrDefault("id", ""));
                boolean ok = kelolaKonser.hapus(id);
                sendJson(ex, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
                        + (ok ? "Konser berhasil dihapus." : "Gagal menghapus konser (mungkin masih ada pesanan terkait).") + "\"}");
                return;
            }

            String id = b.getOrDefault("id", "").trim();
            boolean isUpdate = "PUT".equals(method) && !id.isEmpty();
            if (!isUpdate && id.isEmpty()) {
                id = generateNextConcertId();
            }

            Konser k = new Konser(
                    id,
                    b.getOrDefault("nama", "").trim(),
                    b.getOrDefault("artis", "").trim(),
                    LocalDate.parse(b.getOrDefault("tanggal", "2026-12-31")),
                    b.getOrDefault("kota", "").trim(),
                    b.getOrDefault("venue", "").trim(),
                    parseDoubleSafe(b.get("latitude"), -6.9175),
                    parseDoubleSafe(b.get("longitude"), 107.6191));
            boolean ok = isUpdate ? kelolaKonser.ubah(k) : kelolaKonser.tambah(k);
            sendJson(ex, ok ? 200 : 400, "{\"ok\":" + ok + ",\"id\":\"" + esc(id) + "\",\"message\":\""
                    + (ok ? (isUpdate ? "Konser berhasil diperbarui." : "Konser berhasil ditambahkan (" + id + ").") : "Gagal menyimpan konser.") + "\"}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"" + esc(e.getMessage()) + "\"}");
        }
    }

    private static void handleAdminTickets(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        String method = ex.getRequestMethod().toUpperCase();
        Map<String, String> b = parseFlatJson(readBody(ex));

        if ("DELETE".equals(method)) {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            String id = q.getOrDefault("id", b.getOrDefault("id", ""));
            boolean ok = kelolaTiket.hapus(id);
            sendJson(ex, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
                    + (ok ? "Tiket berhasil dihapus." : "Gagal menghapus tiket (mungkin sudah dipakai di pesanan).") + "\"}");
            return;
        }

        Konser k = kelolaKonser.cariById(b.getOrDefault("idKonser", ""));
        if (k == null) {
            sendJson(ex, 404, "{\"ok\":false,\"message\":\"Konser tidak ditemukan.\"}");
            return;
        }

        String kategori = b.getOrDefault("kategori", "FESTIVAL").toUpperCase();
        String idTiket = b.getOrDefault("idTiket", "").trim();
        boolean isUpdate = "PUT".equals(method) && !idTiket.isEmpty();
        if (!isUpdate && idTiket.isEmpty()) {
            idTiket = generateNextTicketId(kategori);
        }

        double harga = parseDoubleSafe(b.get("harga"), 500000);
        int kuota = parseIntSafe(b.get("kuota"), 100);
        int sisa = b.containsKey("sisaKuota") ? parseIntSafe(b.get("sisaKuota"), kuota) : kuota;

        Tiket t = "VIP".equals(kategori)
                ? new TiketVIP(idTiket, k, harga, kuota, "true".equalsIgnoreCase(b.get("backstage")),
                        b.getOrDefault("kursi", "Blok VIP"))
                : new TiketFestival(idTiket, k, harga, kuota, b.getOrDefault("gate", "Gate 1"));
        t.setSisaKuota(sisa);

        boolean ok = isUpdate ? kelolaTiket.ubah(t) : kelolaTiket.tambah(t);
        sendJson(ex, ok ? 200 : 400, "{\"ok\":" + ok + ",\"id\":\"" + esc(idTiket) + "\",\"message\":\""
                + (ok ? (isUpdate ? "Tiket berhasil diperbarui." : "Tiket berhasil ditambahkan (" + idTiket + ").") : "Gagal menyimpan tiket.") + "\"}");
    }

    private static void handleAdminPromos(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        String method = ex.getRequestMethod().toUpperCase();

        if ("GET".equals(method)) {
            List<Promosi> list = kelolaPromo.lihatSemua();
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                Promosi p = list.get(i);
                if (i > 0) sb.append(",");
                String jenis = (p instanceof PromoEarlyBird) ? "EARLY_BIRD"
                        : (p instanceof PromoPotonganTetap) ? "POTONGAN_TETAP" : "TANPA_DISKON";
                double nilai = (p instanceof PromoEarlyBird) ? ((PromoEarlyBird) p).getPersentaseDiskon()
                        : (p instanceof PromoPotonganTetap) ? ((PromoPotonganTetap) p).getNominalPotongan() : 0;
                sb.append("{")
                  .append("\"kode\":\"").append(esc(p.getKodePromo())).append("\",")
                  .append("\"deskripsi\":\"").append(esc(p.getDeskripsi())).append("\",")
                  .append("\"idKonser\":\"").append(p.getIdKonserTarget() != null ? esc(p.getIdKonserTarget()) : "").append("\",")
                  .append("\"jenis\":\"").append(jenis).append("\",")
                  .append("\"nilai\":").append(nilai).append(",")
                  .append("\"maxTiket\":").append(p.getMaxTiketPromo()).append(",")
                  .append("\"terpakai\":").append(p.getTiketTerpakai()).append(",")
                  .append("\"mulai\":\"").append(p.getTanggalMulai() != null ? p.getTanggalMulai().toString() : "").append("\",")
                  .append("\"selesai\":\"").append(p.getTanggalSelesai() != null ? p.getTanggalSelesai().toString() : "").append("\"")
                  .append("}");
            }
            sb.append("]");
            sendJson(ex, 200, sb.toString());
            return;
        }

        if ("DELETE".equals(method)) {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            String kode = q.getOrDefault("kode", "");
            boolean ok = kelolaPromo.hapus(kode);
            sendJson(ex, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
                    + (ok ? "Promo berhasil dihapus." : "Gagal menghapus promo (mungkin sudah dipakai di transaksi).") + "\"}");
            return;
        }

        Map<String, String> b = parseFlatJson(readBody(ex));
        try {
            String kode = b.getOrDefault("kode", "").trim().toUpperCase();
            String deskripsi = b.getOrDefault("deskripsi", "").trim();
            String idKonser = b.getOrDefault("idKonser", "").trim();
            if (idKonser.isEmpty()) idKonser = null;
            String jenis = b.getOrDefault("jenis", "POTONGAN_TETAP").toUpperCase();
            double nilai = parseDoubleSafe(b.get("nilai"), 0);
            int maxTiket = parseIntSafe(b.get("maxTiket"), 50);
            LocalDate mulai = LocalDate.parse(b.getOrDefault("mulai", LocalDate.now().toString()));
            LocalDate selesai = LocalDate.parse(b.getOrDefault("selesai", LocalDate.now().plusMonths(1).toString()));

            Promosi promo = "EARLY_BIRD".equals(jenis)
                    ? new PromoEarlyBird(kode, deskripsi, idKonser, maxTiket, mulai, selesai, nilai)
                    : new PromoPotonganTetap(kode, deskripsi, idKonser, maxTiket, mulai, selesai, nilai);

            boolean ok = "PUT".equals(method) ? kelolaPromo.ubah(promo) : kelolaPromo.tambah(promo);
            sendJson(ex, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
                    + (ok ? "Promo berhasil disimpan." : "Gagal menyimpan promo (cek apakah kode sudah ada).") + "\"}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"" + esc(e.getMessage()) + "\"}");
        }
    }

    private static String generateNextConcertId() {
        int maxNum = 0;
        for (Konser k : kelolaKonser.lihatSemua()) {
            String id = k.getIdKonser();
            if (id != null && id.startsWith("KSR-")) {
                try { maxNum = Math.max(maxNum, Integer.parseInt(id.substring(4))); } catch (NumberFormatException ignored) {}
            }
        }
        return String.format("KSR-%03d", maxNum + 1);
    }

    private static String generateNextTicketId(String kategori) {
        String prefix = "VIP".equalsIgnoreCase(kategori) ? "VIP-" : "FES-";
        int maxNum = 0;
        for (Tiket t : kelolaTiket.lihatSemua()) {
            String id = t.getIdTiket();
            if (id != null && id.startsWith(prefix)) {
                try { maxNum = Math.max(maxNum, Integer.parseInt(id.substring(4))); } catch (NumberFormatException ignored) {}
            }
        }
        return String.format("%s%03d", prefix, maxNum + 1);
    }

    private static void handleAdminCheckIn(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex))
            return;
        Map<String, String> b = parseFlatJson(readBody(ex));
        String kode = b.getOrDefault("kodeEticket", "").trim();
        boolean valid = kelolaPembayaran.validasiCheckIn(kode);
        sendJson(ex, 200, "{\"ok\":" + valid + ",\"message\":\""
                + (valid ? "Check-in BERHASIL! Tiket valid." : "Check-in DITOLAK (tidak ditemukan / sudah check-in).")
                + "\"}");
    }

    // ==================== STATIC FILE SERVER ====================

    private static void handleStatic(HttpExchange ex) throws IOException {
        String reqPath = ex.getRequestURI().getPath();
        if ("/".equals(reqPath) || reqPath.isEmpty()) {
            reqPath = "/index.html";
        }
        Path file = WEB_ROOT.resolve(reqPath.substring(1)).normalize();
        if (!file.startsWith(WEB_ROOT) || !Files.exists(file) || Files.isDirectory(file)) {
            sendText(ex, 404, "404 Not Found", "text/plain");
            return;
        }

        byte[] bytes = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", guessContentType(file.toString()));
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    // ==================== UTIL HELPERS ====================

    private static boolean handleCorsPreflight(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        sendText(ex, status, json, "application/json; charset=UTF-8");
    }

    private static void sendText(HttpExchange ex, int status, String text, String contentType) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty())
            return map;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
        }
        return map;
    }

    /**
     * Parser JSON flat sederhana tanpa library eksternal untuk payload request API.
     */
    private static Map<String, String> parseFlatJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null)
            return map;
        String trimmed = json.trim();
        if (trimmed.startsWith("{"))
            trimmed = trimmed.substring(1);
        if (trimmed.endsWith("}"))
            trimmed = trimmed.substring(0, trimmed.length() - 1);

        boolean inQuotes = false;
        StringBuilder token = new StringBuilder();
        for (int i = 0; i <= trimmed.length(); i++) {
            char c = (i < trimmed.length()) ? trimmed.charAt(i) : ',';
            if (c == '"' && (i == 0 || trimmed.charAt(i - 1) != '\\')) {
                inQuotes = !inQuotes;
                token.append(c);
            } else if (c == ',' && !inQuotes) {
                String entry = token.toString().trim();
                int colon = entry.indexOf(':');
                if (colon > 0) {
                    String k = stripQuotes(entry.substring(0, colon).trim());
                    String v = stripQuotes(entry.substring(colon + 1).trim());
                    map.put(k, v);
                }
                token.setLength(0);
            } else {
                token.append(c);
            }
        }
        return map;
    }

    private static String stripQuotes(String s) {
        if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
            return s.substring(1, s.length() - 1).replace("\\\"", "\"");
        }
        return "null".equals(s) ? "" : s;
    }

    private static String esc(String s) {
        if (s == null)
            return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    private static double parseDoubleSafe(String s, double fallback) {
        try {
            return (s == null || s.isBlank()) ? fallback : Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parseIntSafe(String s, int fallback) {
        try {
            return (s == null || s.isBlank()) ? fallback : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String guessContentType(String filename) {
        if (filename.endsWith(".html"))
            return "text/html; charset=UTF-8";
        if (filename.endsWith(".js"))
            return "application/javascript; charset=UTF-8";
        if (filename.endsWith(".css"))
            return "text/css; charset=UTF-8";
        if (filename.endsWith(".svg"))
            return "image/svg+xml";
        if (filename.endsWith(".png"))
            return "image/png";
        return "application/octet-stream";
    }

    // ==================== ENV & MIDTRANS HELPERS ====================

    private static Map<String, String> loadDotEnv() {
        Map<String, String> map = new HashMap<>();
        Path envFile = Paths.get(".env");
        if (!Files.exists(envFile)) {
            return map;
        }
        try {
            for (String line : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#"))
                    continue;
                int eq = trimmed.indexOf('=');
                if (eq > 0) {
                    String k = trimmed.substring(0, eq).trim();
                    String v = trimmed.substring(eq + 1).trim();
                    if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                        v = v.substring(1, v.length() - 1);
                    }
                    map.put(k, v);
                }
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca .env: " + e.getMessage());
        }
        return map;
    }

    private static String getEnv(String key, String fallback) {
        String sys = System.getenv(key);
        if (sys != null && !sys.isBlank())
            return sys.trim();
        String fileVal = ENV.get(key);
        if (fileVal != null && !fileVal.isBlank())
            return fileVal.trim();
        return fallback;
    }

    private static boolean isMidtransConfigured() {
        return !MIDTRANS_SERVER_KEY.isBlank()
                && !MIDTRANS_SERVER_KEY.contains("ISI_SERVER_KEY")
                && !MIDTRANS_CLIENT_KEY.isBlank()
                && !MIDTRANS_CLIENT_KEY.contains("ISI_CLIENT_KEY");
    }

    private static String midtransAuthHeader() {
        String raw = MIDTRANS_SERVER_KEY + ":";
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    private static String extractJsonString(String json, String key) {
        if (json == null || json.isEmpty())
            return "";
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1).replace("\\\"", "\"").replace("\\/", "/");
        }
        return "";
    }

    private static String sha512Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-512");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
