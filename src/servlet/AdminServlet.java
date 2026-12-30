package servlet;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import model.Konser;
import model.PromoEarlyBird;
import model.PromoPotonganTetap;
import model.Promosi;
import model.Tiket;
import model.TiketFestival;
import model.TiketVIP;
import service.KelolaKonser;
import service.KelolaPembayaran;
import service.KelolaPesanan;
import service.KelolaPromo;
import service.KelolaTiket;
import util.JsonUtil;

/**
 * Servlet Admin Command Center: CRUD Konser, CRUD/Restock Tiket, CRUD Promo, dan Gate QR Check-In.
 */
@WebServlet(name = "AdminServlet", urlPatterns = {
    "/api/admin/concerts",
    "/api/admin/tickets",
    "/api/admin/promos",
    "/api/admin/checkin"
})
public class AdminServlet extends HttpServlet {

    private final KelolaKonser kelolaKonser = new KelolaKonser();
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
        if ("/api/admin/promos".equals(req.getServletPath())) {
            handleGetPromos(resp);
        } else {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_METHOD_NOT_ALLOWED, "{\"ok\":false,\"message\":\"Method not allowed\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        dispatchWrite(req, resp, "POST");
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        dispatchWrite(req, resp, "PUT");
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        dispatchWrite(req, resp, "DELETE");
    }

    private void dispatchWrite(HttpServletRequest req, HttpServletResponse resp, String method) throws IOException {
        switch (req.getServletPath()) {
            case "/api/admin/concerts":
                handleAdminConcerts(req, resp, method);
                break;
            case "/api/admin/tickets":
                handleAdminTickets(req, resp, method);
                break;
            case "/api/admin/promos":
                handleAdminPromos(req, resp, method);
                break;
            case "/api/admin/checkin":
                handleAdminCheckIn(req, resp);
                break;
            default:
                JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"ok\":false,\"message\":\"Endpoint admin tidak ditemukan.\"}");
                break;
        }
    }

    private void handleAdminConcerts(HttpServletRequest req, HttpServletResponse resp, String method) throws IOException {
        Map<String, String> b = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        try {
            if ("DELETE".equals(method)) {
                String id = req.getParameter("id");
                if (id == null || id.isBlank()) {
                    id = b.getOrDefault("id", "");
                }
                boolean ok = kelolaKonser.hapus(id);
                JsonUtil.sendJson(resp, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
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
                    JsonUtil.parseDoubleSafe(b.get("latitude"), -6.9175),
                    JsonUtil.parseDoubleSafe(b.get("longitude"), 107.6191));
            boolean ok = isUpdate ? kelolaKonser.ubah(k) : kelolaKonser.tambah(k);
            JsonUtil.sendJson(resp, ok ? 200 : 400, "{\"ok\":" + ok + ",\"id\":\"" + JsonUtil.esc(id) + "\",\"message\":\""
                    + (ok ? (isUpdate ? "Konser berhasil diperbarui." : "Konser berhasil ditambahkan (" + id + ").") : "Gagal menyimpan konser.") + "\"}");
        } catch (Exception e) {
            JsonUtil.sendJson(resp, 400, "{\"ok\":false,\"message\":\"" + JsonUtil.esc(e.getMessage()) + "\"}");
        }
    }

    private void handleAdminTickets(HttpServletRequest req, HttpServletResponse resp, String method) throws IOException {
        Map<String, String> b = JsonUtil.parseFlatJson(JsonUtil.readBody(req));

        if ("DELETE".equals(method)) {
            String id = req.getParameter("id");
            if (id == null || id.isBlank()) {
                id = b.getOrDefault("id", "");
            }
            boolean ok = kelolaTiket.hapus(id);
            JsonUtil.sendJson(resp, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
                    + (ok ? "Tiket berhasil dihapus." : "Gagal menghapus tiket (mungkin sudah dipakai di pesanan).") + "\"}");
            return;
        }

        Konser k = kelolaKonser.cariById(b.getOrDefault("idKonser", ""));
        if (k == null) {
            JsonUtil.sendJson(resp, 404, "{\"ok\":false,\"message\":\"Konser tidak ditemukan.\"}");
            return;
        }

        String kategori = b.getOrDefault("kategori", "FESTIVAL").toUpperCase();
        String idTiket = b.getOrDefault("idTiket", "").trim();
        boolean isUpdate = "PUT".equals(method) && !idTiket.isEmpty();
        if (!isUpdate && idTiket.isEmpty()) {
            idTiket = generateNextTicketId(kategori);
        }

        double harga = JsonUtil.parseDoubleSafe(b.get("harga"), 500000);
        int kuota = JsonUtil.parseIntSafe(b.get("kuota"), 100);
        int sisa = kuota;
        if (b.containsKey("sisaKuota") && !b.get("sisaKuota").isBlank()) {
            sisa = JsonUtil.parseIntSafe(b.get("sisaKuota"), kuota);
        } else if (isUpdate) {
            Tiket lama = kelolaTiket.cariById(idTiket);
            if (lama != null) {
                int delta = kuota - lama.getKuotaMaksimal();
                sisa = Math.max(0, Math.min(kuota, lama.getSisaKuota() + delta));
            }
        }

        Tiket t = "VIP".equals(kategori)
                ? new TiketVIP(idTiket, k, harga, kuota, "true".equalsIgnoreCase(b.get("backstage")),
                        b.getOrDefault("kursi", "Blok VIP"))
                : new TiketFestival(idTiket, k, harga, kuota, b.getOrDefault("gate", "Gate 1"));
        t.setSisaKuota(sisa);

        boolean ok = isUpdate ? kelolaTiket.ubah(t) : kelolaTiket.tambah(t);
        JsonUtil.sendJson(resp, ok ? 200 : 400, "{\"ok\":" + ok + ",\"id\":\"" + JsonUtil.esc(idTiket) + "\",\"message\":\""
                + (ok ? (isUpdate ? "Tiket berhasil diperbarui." : "Tiket berhasil ditambahkan (" + idTiket + ").") : "Gagal menyimpan tiket.") + "\"}");
    }

    private void handleGetPromos(HttpServletResponse resp) throws IOException {
        List<Promosi> list = kelolaPromo.lihatSemua();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Promosi p = list.get(i);
            if (i > 0) {
                sb.append(",");
            }
            String jenis = (p instanceof PromoEarlyBird) ? "EARLY_BIRD"
                    : (p instanceof PromoPotonganTetap) ? "POTONGAN_TETAP" : "TANPA_DISKON";
            double nilai = (p instanceof PromoEarlyBird) ? ((PromoEarlyBird) p).getPersentaseDiskon()
                    : (p instanceof PromoPotonganTetap) ? ((PromoPotonganTetap) p).getNominalPotongan() : 0;
            sb.append("{")
                    .append("\"kode\":\"").append(JsonUtil.esc(p.getKodePromo())).append("\",")
                    .append("\"deskripsi\":\"").append(JsonUtil.esc(p.getDeskripsi())).append("\",")
                    .append("\"idKonser\":\"").append(p.getIdKonserTarget() != null ? JsonUtil.esc(p.getIdKonserTarget()) : "").append("\",")
                    .append("\"jenis\":\"").append(jenis).append("\",")
                    .append("\"nilai\":").append(nilai).append(",")
                    .append("\"maxTiket\":").append(p.getMaxTiketPromo()).append(",")
                    .append("\"terpakai\":").append(p.getTiketTerpakai()).append(",")
                    .append("\"mulai\":\"").append(p.getTanggalMulai() != null ? p.getTanggalMulai().toString() : "").append("\",")
                    .append("\"selesai\":\"").append(p.getTanggalSelesai() != null ? p.getTanggalSelesai().toString() : "").append("\"")
                    .append("}");
        }
        sb.append("]");
        JsonUtil.sendJson(resp, 200, sb.toString());
    }

    private void handleAdminPromos(HttpServletRequest req, HttpServletResponse resp, String method) throws IOException {
        if ("DELETE".equals(method)) {
            String kode = req.getParameter("kode");
            if (kode == null) {
                kode = "";
            }
            boolean ok = kelolaPromo.hapus(kode);
            JsonUtil.sendJson(resp, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
                    + (ok ? "Promo berhasil dihapus." : "Gagal menghapus promo (mungkin sudah dipakai di transaksi).") + "\"}");
            return;
        }

        Map<String, String> b = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        try {
            String kode = b.getOrDefault("kode", "").trim().toUpperCase();
            String deskripsi = b.getOrDefault("deskripsi", "").trim();
            String idKonser = b.getOrDefault("idKonser", "").trim();
            if (idKonser.isEmpty()) {
                idKonser = null;
            }
            String jenis = b.getOrDefault("jenis", "POTONGAN_TETAP").toUpperCase();
            double nilai = JsonUtil.parseDoubleSafe(b.get("nilai"), 0);
            int maxTiket = JsonUtil.parseIntSafe(b.get("maxTiket"), 50);
            LocalDate mulai = LocalDate.parse(b.getOrDefault("mulai", LocalDate.now().toString()));
            LocalDate selesai = LocalDate.parse(b.getOrDefault("selesai", LocalDate.now().plusMonths(1).toString()));

            Promosi promo = "EARLY_BIRD".equals(jenis)
                    ? new PromoEarlyBird(kode, deskripsi, idKonser, maxTiket, mulai, selesai, nilai)
                    : new PromoPotonganTetap(kode, deskripsi, idKonser, maxTiket, mulai, selesai, nilai);

            if ("PUT".equals(method)) {
                Promosi lama = kelolaPromo.cariById(kode);
                if (lama != null) {
                    promo.setTiketTerpakai(lama.getTiketTerpakai());
                }
            }

            boolean ok = "PUT".equals(method) ? kelolaPromo.ubah(promo) : kelolaPromo.tambah(promo);
            JsonUtil.sendJson(resp, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\""
                    + (ok ? "Promo berhasil disimpan." : "Gagal menyimpan promo (cek apakah kode sudah ada).") + "\"}");
        } catch (Exception e) {
            JsonUtil.sendJson(resp, 400, "{\"ok\":false,\"message\":\"" + JsonUtil.esc(e.getMessage()) + "\"}");
        }
    }

    private void handleAdminCheckIn(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> b = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        String kode = b.getOrDefault("kodeEticket", "").trim();
        boolean valid = kelolaPembayaran.validasiCheckIn(kode);
        JsonUtil.sendJson(resp, 200, "{\"ok\":" + valid + ",\"message\":\""
                + (valid ? "Check-in BERHASIL! Tiket valid." : "Check-in DITOLAK (tidak ditemukan / sudah check-in).")
                + "\"}");
    }

    private String generateNextConcertId() {
        int maxNum = 0;
        for (Konser k : kelolaKonser.lihatSemua()) {
            String id = k.getIdKonser();
            if (id != null && id.startsWith("KSR-")) {
                try {
                    maxNum = Math.max(maxNum, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return String.format("KSR-%03d", maxNum + 1);
    }

    private String generateNextTicketId(String kategori) {
        String prefix = "VIP".equalsIgnoreCase(kategori) ? "VIP-" : "FES-";
        int maxNum = 0;
        for (Tiket t : kelolaTiket.lihatSemua()) {
            String id = t.getIdTiket();
            if (id != null && id.startsWith(prefix)) {
                try {
                    maxNum = Math.max(maxNum, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return String.format("%s%03d", prefix, maxNum + 1);
    }
}
