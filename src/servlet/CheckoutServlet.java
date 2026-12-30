package servlet;

import config.KoneksiDB;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import model.MetodePembayaran;
import model.Pembayaran;
import model.PembayaranQRIS;
import model.PembayaranVA;
import model.Pembeli;
import model.Pengguna;
import model.Pesanan;
import model.PromoTanpaDiskon;
import model.Promosi;
import model.Tiket;
import model.TiketVIP;
import service.KelolaAkun;
import service.KelolaPembayaran;
import service.KelolaPesanan;
import service.KelolaPromo;
import service.KelolaTiket;
import util.EnvConfig;
import util.JsonUtil;

/**
 * Servlet transaksi checkout, integrasi Midtrans Snap Sandbox, verifikasi status, webhook, dan riwayat pesanan.
 */
@WebServlet(name = "CheckoutServlet", urlPatterns = {
    "/api/config",
    "/api/checkout",
    "/api/payment/verify",
    "/api/payment/webhook",
    "/api/orders"
})
public class CheckoutServlet extends HttpServlet {

    private final KelolaAkun kelolaAkun = new KelolaAkun();
    private final KelolaTiket kelolaTiket = new KelolaTiket();
    private final KelolaPesanan kelolaPesanan = new KelolaPesanan();
    private final KelolaPromo kelolaPromo = new KelolaPromo();
    private final KelolaPembayaran kelolaPembayaran = new KelolaPembayaran(kelolaPesanan, kelolaPromo);

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonUtil.setCors(resp);
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getServletPath();
        switch (path) {
            case "/api/config":
                handleConfig(resp);
                break;
            case "/api/payment/verify":
                handlePaymentVerify(req, resp);
                break;
            case "/api/orders":
                handleOrders(req, resp);
                break;
            default:
                JsonUtil.sendJson(resp, HttpServletResponse.SC_METHOD_NOT_ALLOWED, "{\"ok\":false,\"message\":\"Method not allowed\"}");
                break;
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getServletPath();
        switch (path) {
            case "/api/checkout":
                handleCheckout(req, resp);
                break;
            case "/api/payment/verify":
                handlePaymentVerify(req, resp);
                break;
            case "/api/payment/webhook":
                handlePaymentWebhook(req, resp);
                break;
            default:
                JsonUtil.sendJson(resp, HttpServletResponse.SC_METHOD_NOT_ALLOWED, "{\"ok\":false,\"message\":\"Method not allowed\"}");
                break;
        }
    }

    private void handleConfig(HttpServletResponse resp) throws IOException {
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{"
                + "\"midtransEnabled\":" + EnvConfig.isMidtransConfigured() + ","
                + "\"midtransClientKey\":\"" + JsonUtil.esc(EnvConfig.getMidtransClientKey()) + "\","
                + "\"midtransSnapUrl\":\"" + JsonUtil.esc(EnvConfig.getMidtransSnapJs()) + "\","
                + "\"midtransMode\":\"" + (EnvConfig.isMidtransProduction() ? "PRODUCTION" : "SANDBOX") + "\""
                + "}");
    }

    private void handleCheckout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        String userId = body.getOrDefault("userId", "");
        String ticketId = body.getOrDefault("ticketId", "");
        int qty = JsonUtil.parseIntSafe(body.get("qty"), 1);
        String kodePromo = body.getOrDefault("kodePromo", "").trim().toUpperCase();

        Pengguna user = kelolaAkun.cariById(userId);
        if (!(user instanceof Pembeli)) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Silakan login sebagai Pembeli terlebih dahulu.\"}");
            return;
        }
        Tiket tiket = kelolaTiket.cariById(ticketId);
        if (tiket == null) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    "{\"ok\":false,\"message\":\"Tiket tidak ditemukan.\"}");
            return;
        }

        String idPesanan = "PSN-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Pesanan pesanan = new Pesanan(idPesanan, (Pembeli) user, tiket, qty);
        pesanan.setBatasBayar(pesanan.getWaktuPesan().plusMinutes(10));

        if (!kelolaPesanan.tambah(pesanan)) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Kuota tiket tidak mencukupi.\"}");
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
                JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{"
                        + "\"ok\":true,\"status\":\"LUNAS\","
                        + "\"idPesanan\":\"" + JsonUtil.esc(pesanan.getIdPesanan()) + "\","
                        + "\"idPembayaran\":\"" + JsonUtil.esc(pembayaran.getIdPembayaran()) + "\","
                        + "\"referensi\":\"" + JsonUtil.esc(pembayaran.getReferensiGateway()) + "\","
                        + "\"kodeEticket\":\"" + JsonUtil.esc(pembayaran.getKodeEticket()) + "\","
                        + "\"totalAkhir\":" + pembayaran.getTotalAkhir() + ","
                        + "\"fasilitas\":\"" + JsonUtil.esc(tiket.getFasilitasKhusus()) + "\","
                        + "\"konser\":\"" + JsonUtil.esc(tiket.getKonser().getNamaKonser()) + "\""
                        + "}");
            } else {
                batalkanPesananDanKembalikanKuota(pesanan);
                JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "{\"ok\":false,\"message\":\"Gagal menyimpan transaksi pembayaran ke database.\"}");
            }
            return;
        }

        if (!EnvConfig.isMidtransConfigured()) {
            batalkanPesananDanKembalikanKuota(pesanan);
            JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"ok\":false,\"message\":\"MIDTRANS_SERVER_KEY belum dikonfigurasi di file .env.\"}");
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
                    + "\"order_id\":\"" + JsonUtil.esc(idPesanan) + "\","
                    + "\"gross_amount\":" + grossAmount
                    + "},"
                    + "\"expiry\":{"
                    + "\"unit\":\"minutes\","
                    + "\"duration\":10"
                    + "},"
                    + "\"customer_details\":{"
                    + "\"first_name\":\"" + JsonUtil.esc(user.getNama()) + "\","
                    + "\"email\":\"" + JsonUtil.esc(user.getEmail()) + "\""
                    + "},"
                    + "\"item_details\":[{"
                    + "\"id\":\"" + JsonUtil.esc(tiket.getIdTiket()) + "\","
                    + "\"price\":" + grossAmount + ","
                    + "\"quantity\":1,"
                    + "\"name\":\"" + JsonUtil.esc(itemName) + "\""
                    + "}]"
                    + "}";

            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create(EnvConfig.getMidtransSnapApi()))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", EnvConfig.midtransAuthHeader())
                    .POST(HttpRequest.BodyPublishers.ofString(snapPayload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> httpResp = EnvConfig.HTTP_CLIENT.send(httpReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String respBody = httpResp.body();

            if (httpResp.statusCode() < 200 || httpResp.statusCode() >= 300) {
                batalkanPesananDanKembalikanKuota(pesanan);
                System.err.println("Midtrans Snap error (" + httpResp.statusCode() + "): " + respBody);
                JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_GATEWAY,
                        "{\"ok\":false,\"message\":\"Midtrans Snap gagal membuat transaksi (HTTP "
                        + httpResp.statusCode() + "). Cek Server Key & koneksi internet.\"}");
                return;
            }

            String snapToken = JsonUtil.extractJsonString(respBody, "token");
            String redirectUrl = JsonUtil.extractJsonString(respBody, "redirect_url");
            if (snapToken.isEmpty()) {
                batalkanPesananDanKembalikanKuota(pesanan);
                JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_GATEWAY,
                        "{\"ok\":false,\"message\":\"Midtrans tidak mengembalikan Snap Token.\"}");
                return;
            }

            PembayaranQRIS metodePending = new PembayaranQRIS("MIDTRANS-SNAP");
            metodePending.setStatusValidasi("BELUM_DIPROSES");
            pembayaran.setMetode(metodePending);
            pembayaran.setReferensiGateway(snapToken);
            pembayaran.setKodeEticket(null);

            if (!kelolaPembayaran.tambah(pembayaran)) {
                batalkanPesananDanKembalikanKuota(pesanan);
                JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "{\"ok\":false,\"message\":\"Gagal menyimpan transaksi pending ke database.\"}");
                return;
            }

            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{"
                    + "\"ok\":true,"
                    + "\"status\":\"PENDING\","
                    + "\"idPesanan\":\"" + JsonUtil.esc(pesanan.getIdPesanan()) + "\","
                    + "\"idPembayaran\":\"" + JsonUtil.esc(pembayaran.getIdPembayaran()) + "\","
                    + "\"snapToken\":\"" + JsonUtil.esc(snapToken) + "\","
                    + "\"redirectUrl\":\"" + JsonUtil.esc(redirectUrl) + "\","
                    + "\"totalAkhir\":" + pembayaran.getTotalAkhir() + ","
                    + "\"fasilitas\":\"" + JsonUtil.esc(tiket.getFasilitasKhusus()) + "\","
                    + "\"konser\":\"" + JsonUtil.esc(tiket.getKonser().getNamaKonser()) + "\""
                    + "}");
        } catch (Exception e) {
            batalkanPesananDanKembalikanKuota(pesanan);
            System.err.println("Error saat menghubungi Midtrans: " + e.getMessage());
            JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"ok\":false,\"message\":\"Gagal menghubungi server Midtrans: " + JsonUtil.esc(e.getMessage()) + "\"}");
        }
    }

    private void handlePaymentVerify(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String orderId = req.getParameter("orderId");
        if (orderId == null || orderId.isBlank()) {
            Map<String, String> body = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
            orderId = body.getOrDefault("orderId", "").trim();
        } else {
            orderId = orderId.trim();
        }
        if (orderId.isEmpty()) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST, "{\"ok\":false,\"message\":\"orderId wajib diisi.\"}");
            return;
        }

        Pesanan pesanan = kelolaPesanan.cariById(orderId);
        if (pesanan == null) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"ok\":false,\"message\":\"Pesanan tidak ditemukan.\"}");
            return;
        }
        Pembayaran pb = cariPembayaranByOrderId(orderId);
        if (pb == null) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"ok\":false,\"message\":\"Data pembayaran tidak ditemukan.\"}");
            return;
        }

        if ("LUNAS".equalsIgnoreCase(pesanan.getStatusPesanan())
                && pb.getKodeEticket() != null && !pb.getKodeEticket().isEmpty()) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, buildLunasJson(pesanan, pb, "settlement"));
            return;
        }

        if (!EnvConfig.isMidtransConfigured()) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"ok\":false,\"message\":\"MIDTRANS_SERVER_KEY belum dikonfigurasi.\"}");
            return;
        }

        try {
            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create(EnvConfig.getMidtransCoreApi() + "/" + orderId + "/status"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .header("Authorization", EnvConfig.midtransAuthHeader())
                    .GET()
                    .build();

            HttpResponse<String> httpResp = EnvConfig.HTTP_CLIENT.send(httpReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String respBody = httpResp.body();

            if (httpResp.statusCode() == 404 || "404".equals(JsonUtil.extractJsonString(respBody, "status_code"))) {
                JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{"
                        + "\"ok\":true,\"status\":\"PENDING\",\"transactionStatus\":\"unpaid\","
                        + "\"message\":\"Belum memilih metode pembayaran di Midtrans. Klik Lanjutkan Bayar.\""
                        + "}");
                return;
            }

            if (httpResp.statusCode() < 200 || httpResp.statusCode() >= 300) {
                JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_GATEWAY,
                        "{\"ok\":false,\"message\":\"Gagal mengecek status Midtrans (HTTP " + httpResp.statusCode() + ").\"}");
                return;
            }

            String txStatus = JsonUtil.extractJsonString(respBody, "transaction_status");
            String paymentType = JsonUtil.extractJsonString(respBody, "payment_type");
            String txId = JsonUtil.extractJsonString(respBody, "transaction_id");
            String bank = JsonUtil.extractJsonString(respBody, "bank");

            String jsonOut = applyMidtransStatusUpdate(pesanan, pb, txStatus, paymentType, txId, bank);
            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, jsonOut);
        } catch (Exception e) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"ok\":false,\"message\":\"Error verifikasi Midtrans: " + JsonUtil.esc(e.getMessage()) + "\"}");
        }
    }

    private void handlePaymentWebhook(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String raw = JsonUtil.readBody(req);
        String orderId = JsonUtil.extractJsonString(raw, "order_id");
        String statusCode = JsonUtil.extractJsonString(raw, "status_code");
        String grossAmount = JsonUtil.extractJsonString(raw, "gross_amount");
        String signatureKey = JsonUtil.extractJsonString(raw, "signature_key");
        String txStatus = JsonUtil.extractJsonString(raw, "transaction_status");
        String paymentType = JsonUtil.extractJsonString(raw, "payment_type");
        String txId = JsonUtil.extractJsonString(raw, "transaction_id");
        String bank = JsonUtil.extractJsonString(raw, "bank");

        if (orderId.isEmpty() || signatureKey.isEmpty()) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Payload webhook tidak lengkap.\"}");
            return;
        }

        String expected1 = EnvConfig.sha512Hex(orderId + statusCode + grossAmount + EnvConfig.getMidtransServerKey());
        String sigKey = EnvConfig.getMidtransSignatureKey();
        String expected2 = sigKey.isEmpty() ? "" : EnvConfig.sha512Hex(orderId + statusCode + grossAmount + sigKey);
        if (!signatureKey.equalsIgnoreCase(expected1) && !signatureKey.equalsIgnoreCase(expected2)) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_FORBIDDEN, "{\"ok\":false,\"message\":\"Invalid Midtrans signature.\"}");
            return;
        }

        Pesanan pesanan = kelolaPesanan.cariById(orderId);
        Pembayaran pb = cariPembayaranByOrderId(orderId);
        if (pesanan == null || pb == null) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"ok\":false,\"message\":\"Order tidak ditemukan.\"}");
            return;
        }

        String jsonOut = applyMidtransStatusUpdate(pesanan, pb, txStatus, paymentType, txId, bank);
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, jsonOut);
    }

    private void handleOrders(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String userId = req.getParameter("userId");
        if (userId == null || userId.isBlank()) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "[]");
            return;
        }
        kelolaPesanan.batalkanOtomatisKadaluarsa();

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
            if (i > 0) {
                sb.append(",");
            }
            String snapToken = ("PENDING".equalsIgnoreCase(p.getStatusPesanan()) && pb != null && pb.getReferensiGateway() != null)
                    ? pb.getReferensiGateway() : "";
            sb.append("{")
                    .append("\"idPesanan\":\"").append(JsonUtil.esc(p.getIdPesanan())).append("\",")
                    .append("\"konser\":\"").append(JsonUtil.esc(p.getJenisTiket().getKonser().getNamaKonser())).append("\",")
                    .append("\"tiketId\":\"").append(JsonUtil.esc(p.getJenisTiket().getIdTiket())).append("\",")
                    .append("\"fasilitas\":\"").append(JsonUtil.esc(p.getJenisTiket().getFasilitasKhusus())).append("\",")
                    .append("\"jumlah\":").append(p.getJumlahBeli()).append(",")
                    .append("\"status\":\"").append(JsonUtil.esc(p.getStatusPesanan())).append("\",")
                    .append("\"totalAkhir\":").append(pb != null ? pb.getTotalAkhir() : p.hitungSubtotal()).append(",")
                    .append("\"snapToken\":\"").append(JsonUtil.esc(snapToken)).append("\",")
                    .append("\"kodeEticket\":\"")
                    .append(pb != null && pb.getKodeEticket() != null ? JsonUtil.esc(pb.getKodeEticket()) : "").append("\",")
                    .append("\"sudahCheckin\":").append(pb != null && pb.isSudahCheckin())
                    .append("}");
        }
        sb.append("]");
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, sb.toString());
    }

    private synchronized String applyMidtransStatusUpdate(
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
            return "{\"ok\":true,\"status\":\"DIBATALKAN\",\"transactionStatus\":\"" + JsonUtil.esc(st)
                    + "\",\"message\":\"Pembayaran dibatalkan/kedaluwarsa di Midtrans. Kuota tiket dikembalikan.\"}";
        }

        return "{\"ok\":true,\"status\":\"PENDING\",\"transactionStatus\":\"" + JsonUtil.esc(st.isEmpty() ? "pending" : st)
                + "\",\"message\":\"Status di Midtrans masih PENDING. Selesaikan pembayaran terlebih dahulu.\"}";
    }

    private String buildLunasJson(Pesanan pesanan, Pembayaran pb, String txStatus) {
        return "{"
                + "\"ok\":true,"
                + "\"status\":\"LUNAS\","
                + "\"transactionStatus\":\"" + JsonUtil.esc(txStatus) + "\","
                + "\"idPesanan\":\"" + JsonUtil.esc(pesanan.getIdPesanan()) + "\","
                + "\"idPembayaran\":\"" + JsonUtil.esc(pb.getIdPembayaran()) + "\","
                + "\"referensi\":\"" + JsonUtil.esc(pb.getReferensiGateway()) + "\","
                + "\"kodeEticket\":\"" + JsonUtil.esc(pb.getKodeEticket()) + "\","
                + "\"totalAkhir\":" + pb.getTotalAkhir() + ","
                + "\"fasilitas\":\"" + JsonUtil.esc(pesanan.getJenisTiket().getFasilitasKhusus()) + "\","
                + "\"konser\":\"" + JsonUtil.esc(pesanan.getJenisTiket().getKonser().getNamaKonser()) + "\""
                + "}";
    }

    private Pembayaran cariPembayaranByOrderId(String orderId) {
        for (Pembayaran pb : kelolaPembayaran.lihatSemua()) {
            if (pb.getPesanan() != null && orderId.equals(pb.getPesanan().getIdPesanan())) {
                return pb;
            }
        }
        return null;
    }

    private void batalkanPesananDanKembalikanKuota(Pesanan pesanan) {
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
}
