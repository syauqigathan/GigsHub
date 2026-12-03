package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * Web Server ringan berbasis JDK HttpServer yang menghubungkan Frontend Web
 * dengan seluruh 6 kelas service/ (Kelola*) dan database MySQL gigshub_db.
 */
public class GigsHubWebServer {

    private static final int PORT = 8080;
    private static final Path WEB_ROOT = Paths.get("web");

    private static final KelolaAkun kelolaAkun = new KelolaAkun();
    private static final KelolaKonser kelolaKonser = new KelolaKonser();
    private static final KelolaTiket kelolaTiket = new KelolaTiket();
    private static final KelolaPesanan kelolaPesanan = new KelolaPesanan();
    private static final KelolaPromo kelolaPromo = new KelolaPromo();
    private static final KelolaPembayaran kelolaPembayaran = new KelolaPembayaran(kelolaPesanan, kelolaPromo);

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // API Endpoints
        server.createContext("/api/concerts", GigsHubWebServer::handleConcerts);
        server.createContext("/api/login", GigsHubWebServer::handleLogin);
        server.createContext("/api/register", GigsHubWebServer::handleRegister);
        server.createContext("/api/promo/validate", GigsHubWebServer::handleValidatePromo);
        server.createContext("/api/checkout", GigsHubWebServer::handleCheckout);
        server.createContext("/api/orders", GigsHubWebServer::handleOrders);
        server.createContext("/api/admin/concerts", GigsHubWebServer::handleAdminAddConcert);
        server.createContext("/api/admin/tickets", GigsHubWebServer::handleAdminAddTicket);
        server.createContext("/api/admin/checkin", GigsHubWebServer::handleAdminCheckIn);

        // Static Frontend Files (web/)
        server.createContext("/", GigsHubWebServer::handleStatic);

        server.setExecutor(null);
        server.start();
        System.out.println("====================================================");
        System.out.println(" GigsHub Web Server aktif di http://localhost:" + PORT);
        System.out.println(" Pastikan MySQL di Laragon dalam keadaan menyala.");
        System.out.println("====================================================");
    }

    // ==================== API HANDLERS ====================

    private static void handleConcerts(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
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
            if (i > 0) sb.append(",");
            double jarak = k.hitungJarakDari(userLat, userLon);
            List<Tiket> tiketList = kelolaTiket.lihatByKonser(k.getIdKonser());

            sb.append("{")
              .append("\"id\":\"").append(esc(k.getIdKonser())).append("\",")
              .append("\"nama\":\"").append(esc(k.getNamaKonser())).append("\",")
              .append("\"artis\":\"").append(esc(k.getArtis())).append("\",")
              .append("\"tanggal\":\"").append(k.getTanggalKonser() != null ? k.getTanggalKonser().toString() : "").append("\",")
              .append("\"kota\":\"").append(esc(k.getKota())).append("\",")
              .append("\"venue\":\"").append(esc(k.getAlamatVenue())).append("\",")
              .append("\"latitude\":").append(k.getLatitude()).append(",")
              .append("\"longitude\":").append(k.getLongitude()).append(",")
              .append("\"jarakKm\":").append(Math.round(jarak * 10.0) / 10.0).append(",")
              .append("\"tickets\":[");

            for (int j = 0; j < tiketList.size(); j++) {
                Tiket t = tiketList.get(j);
                if (j > 0) sb.append(",");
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
        if (handleCorsPreflight(ex)) return;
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
        if (handleCorsPreflight(ex)) return;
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
            String id = "ADM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            String kodeAkses = body.getOrDefault("kodeAkses", "ADM-001");
            baru = new Admin(id, nama, email, password, kodeAkses);
        } else {
            String id = "USR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            String kota = body.getOrDefault("kota", "Bandung");
            double lat = parseDoubleSafe(body.get("latitude"), -6.9175);
            double lon = parseDoubleSafe(body.get("longitude"), 107.6191);
            baru = new Pembeli(id, nama, email, password, kota, lat, lon);
        }

        if (kelolaAkun.tambah(baru)) {
            sendJson(ex, 201, "{\"ok\":true,\"id\":\"" + esc(baru.getIdUser()) + "\",\"message\":\"Registrasi berhasil! Silakan login.\"}");
        } else {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"Registrasi gagal. Email mungkin sudah terdaftar.\"}");
        }
    }

    private static void handleValidatePromo(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        Map<String, String> body = parseFlatJson(readBody(ex));
        String kode = body.getOrDefault("kode", "").trim().toUpperCase();
        String idKonser = body.getOrDefault("idKonser", "");
        int qty = parseIntSafe(body.get("qty"), 1);
        double subtotal = parseDoubleSafe(body.get("subtotal"), 0);

        Promosi promo = kelolaPromo.validasiPromo(kode, idKonser, qty);
        if (promo instanceof PromoTanpaDiskon) {
            sendJson(ex, 200, "{\"valid\":false,\"diskon\":0,\"message\":\"Kode promo tidak valid atau tidak berlaku untuk konser ini.\"}");
            return;
        }
        double diskon = promo.hitungDiskon(subtotal);
        sendJson(ex, 200, "{\"valid\":true,\"kode\":\"" + esc(promo.getKodePromo())
                + "\",\"deskripsi\":\"" + esc(promo.getDeskripsi())
                + "\",\"diskon\":" + diskon + "}");
    }

    private static void handleCheckout(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        Map<String, String> body = parseFlatJson(readBody(ex));
        String userId = body.getOrDefault("userId", "");
        String ticketId = body.getOrDefault("ticketId", "");
        int qty = parseIntSafe(body.get("qty"), 1);
        String kodePromo = body.getOrDefault("kodePromo", "").trim().toUpperCase();
        String metodeStr = body.getOrDefault("metode", "QRIS").toUpperCase();
        String bank = body.getOrDefault("bank", "BCA").toUpperCase();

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

        MetodePembayaran metode = "VA_ATM".equals(metodeStr)
                ? new PembayaranVA(bank)
                : new PembayaranQRIS("GIGSHUB-QRIS");

        pembayaran.eksekusiBayar(metode);

        if (kelolaPembayaran.tambah(pembayaran)) {
            kelolaPesanan.ubah(pesanan);
            if (pembayaran.getPromoDipakai() != null) {
                kelolaPromo.ubah(pembayaran.getPromoDipakai());
            }
            sendJson(ex, 200, "{"
                    + "\"ok\":true,"
                    + "\"idPesanan\":\"" + esc(pesanan.getIdPesanan()) + "\","
                    + "\"idPembayaran\":\"" + esc(pembayaran.getIdPembayaran()) + "\","
                    + "\"referensi\":\"" + esc(pembayaran.getReferensiGateway()) + "\","
                    + "\"kodeEticket\":\"" + esc(pembayaran.getKodeEticket()) + "\","
                    + "\"totalAkhir\":" + pembayaran.getTotalAkhir() + ","
                    + "\"fasilitas\":\"" + esc(tiket.getFasilitasKhusus()) + "\","
                    + "\"konser\":\"" + esc(tiket.getKonser().getNamaKonser()) + "\""
                    + "}");
        } else {
            sendJson(ex, 500, "{\"ok\":false,\"message\":\"Gagal menyimpan transaksi pembayaran ke database.\"}");
        }
    }

    private static void handleOrders(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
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
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"idPesanan\":\"").append(esc(p.getIdPesanan())).append("\",")
              .append("\"konser\":\"").append(esc(p.getJenisTiket().getKonser().getNamaKonser())).append("\",")
              .append("\"tiketId\":\"").append(esc(p.getJenisTiket().getIdTiket())).append("\",")
              .append("\"fasilitas\":\"").append(esc(p.getJenisTiket().getFasilitasKhusus())).append("\",")
              .append("\"jumlah\":").append(p.getJumlahBeli()).append(",")
              .append("\"status\":\"").append(esc(p.getStatusPesanan())).append("\",")
              .append("\"totalAkhir\":").append(pb != null ? pb.getTotalAkhir() : p.hitungSubtotal()).append(",")
              .append("\"kodeEticket\":\"").append(pb != null && pb.getKodeEticket() != null ? esc(pb.getKodeEticket()) : "").append("\",")
              .append("\"sudahCheckin\":").append(pb != null && pb.isSudahCheckin())
              .append("}");
        }
        sb.append("]");
        sendJson(ex, 200, sb.toString());
    }

    private static void handleAdminAddConcert(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        Map<String, String> b = parseFlatJson(readBody(ex));
        try {
            String id = b.getOrDefault("id", "KSR-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
            Konser k = new Konser(
                    id,
                    b.getOrDefault("nama", ""),
                    b.getOrDefault("artis", ""),
                    LocalDate.parse(b.getOrDefault("tanggal", "2026-12-31")),
                    b.getOrDefault("kota", ""),
                    b.getOrDefault("venue", ""),
                    parseDoubleSafe(b.get("latitude"), -6.9175),
                    parseDoubleSafe(b.get("longitude"), 107.6191)
            );
            boolean ok = kelolaKonser.tambah(k);
            sendJson(ex, ok ? 201 : 400, "{\"ok\":" + ok + ",\"id\":\"" + esc(id) + "\"}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"message\":\"" + esc(e.getMessage()) + "\"}");
        }
    }

    private static void handleAdminAddTicket(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        Map<String, String> b = parseFlatJson(readBody(ex));
        Konser k = kelolaKonser.cariById(b.getOrDefault("idKonser", ""));
        if (k == null) {
            sendJson(ex, 404, "{\"ok\":false,\"message\":\"Konser tidak ditemukan.\"}");
            return;
        }
        String idTiket = b.getOrDefault("idTiket", "TKT-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        double harga = parseDoubleSafe(b.get("harga"), 500000);
        int kuota = parseIntSafe(b.get("kuota"), 100);
        String kategori = b.getOrDefault("kategori", "FESTIVAL").toUpperCase();

        Tiket t = "VIP".equals(kategori)
                ? new TiketVIP(idTiket, k, harga, kuota, "true".equalsIgnoreCase(b.get("backstage")), b.getOrDefault("kursi", "Blok VIP"))
                : new TiketFestival(idTiket, k, harga, kuota, b.getOrDefault("gate", "Gate 1"));

        boolean ok = kelolaTiket.tambah(t);
        sendJson(ex, ok ? 201 : 400, "{\"ok\":" + ok + ",\"id\":\"" + esc(idTiket) + "\"}");
    }

    private static void handleAdminCheckIn(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        Map<String, String> b = parseFlatJson(readBody(ex));
        String kode = b.getOrDefault("kodeEticket", "").trim();
        boolean valid = kelolaPembayaran.validasiCheckIn(kode);
        sendJson(ex, 200, "{\"ok\":" + valid + ",\"message\":\""
                + (valid ? "Check-in BERHASIL! Tiket valid." : "Check-in DITOLAK (tidak ditemukan / sudah check-in).") + "\"}");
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
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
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
        if (raw == null || raw.isEmpty()) return map;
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
        if (json == null) return map;
        String trimmed = json.trim();
        if (trimmed.startsWith("{")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("}")) trimmed = trimmed.substring(0, trimmed.length() - 1);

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
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    private static double parseDoubleSafe(String s, double fallback) {
        try { return (s == null || s.isBlank()) ? fallback : Double.parseDouble(s); }
        catch (NumberFormatException e) { return fallback; }
    }

    private static int parseIntSafe(String s, int fallback) {
        try { return (s == null || s.isBlank()) ? fallback : Integer.parseInt(s); }
        catch (NumberFormatException e) { return fallback; }
    }

    private static String guessContentType(String filename) {
        if (filename.endsWith(".html")) return "text/html; charset=UTF-8";
        if (filename.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (filename.endsWith(".css")) return "text/css; charset=UTF-8";
        if (filename.endsWith(".svg")) return "image/svg+xml";
        if (filename.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }
}
