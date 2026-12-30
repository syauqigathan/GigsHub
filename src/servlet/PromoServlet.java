package servlet;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Konser;
import model.PromoEarlyBird;
import model.PromoPotonganTetap;
import model.PromoTanpaDiskon;
import model.Promosi;
import service.KelolaKonser;
import service.KelolaPromo;
import util.JsonUtil;

/**
 * Servlet untuk menampilkan promo aktif publik (/api/promos) dan validasi kode promo (/api/promo/validate).
 */
@WebServlet(name = "PromoServlet", urlPatterns = {"/api/promos", "/api/promo/validate"})
public class PromoServlet extends HttpServlet {

    private final KelolaPromo kelolaPromo = new KelolaPromo();
    private final KelolaKonser kelolaKonser = new KelolaKonser();

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonUtil.setCors(resp);
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        LocalDate today = LocalDate.now();
        List<Promosi> list = kelolaPromo.lihatSemua();
        Map<String, String> konserNames = new HashMap<>();
        for (Konser k : kelolaKonser.lihatSemua()) {
            konserNames.put(k.getIdKonser(), k.getNamaKonser());
        }

        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (Promosi p : list) {
            if (p instanceof PromoTanpaDiskon) {
                continue;
            }
            int sisa = p.getMaxTiketPromo() - p.getTiketTerpakai();
            if (sisa <= 0) {
                continue;
            }
            if (p.getTanggalSelesai() != null && today.isAfter(p.getTanggalSelesai())) {
                continue;
            }

            if (count++ > 0) {
                sb.append(",");
            }
            String jenis = (p instanceof PromoEarlyBird) ? "EARLY_BIRD" : "POTONGAN_TETAP";
            double nilai = (p instanceof PromoEarlyBird) ? ((PromoEarlyBird) p).getPersentaseDiskon()
                    : (p instanceof PromoPotonganTetap) ? ((PromoPotonganTetap) p).getNominalPotongan() : 0;
            String idKonser = p.getIdKonserTarget() != null ? p.getIdKonserTarget() : "";
            String targetNama = idKonser.isEmpty() ? "Semua Konser"
                    : konserNames.getOrDefault(idKonser, idKonser);

            sb.append("{")
                    .append("\"kode\":\"").append(JsonUtil.esc(p.getKodePromo())).append("\",")
                    .append("\"deskripsi\":\"").append(JsonUtil.esc(p.getDeskripsi())).append("\",")
                    .append("\"idKonser\":\"").append(JsonUtil.esc(idKonser)).append("\",")
                    .append("\"targetKonser\":\"").append(JsonUtil.esc(targetNama)).append("\",")
                    .append("\"jenis\":\"").append(jenis).append("\",")
                    .append("\"nilai\":").append(nilai).append(",")
                    .append("\"sisaKuota\":").append(sisa).append(",")
                    .append("\"maxTiket\":").append(p.getMaxTiketPromo()).append(",")
                    .append("\"selesai\":\"")
                    .append(p.getTanggalSelesai() != null ? p.getTanggalSelesai().toString() : "").append("\"")
                    .append("}");
        }
        sb.append("]");
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, sb.toString());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        String kode = body.getOrDefault("kode", "").trim().toUpperCase();
        String idKonser = body.getOrDefault("idKonser", "");
        int qty = JsonUtil.parseIntSafe(body.get("qty"), 1);
        double subtotal = JsonUtil.parseDoubleSafe(body.get("subtotal"), 0);

        Promosi promo = kelolaPromo.validasiPromo(kode, idKonser, qty);
        if (promo instanceof PromoTanpaDiskon) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK,
                    "{\"valid\":false,\"diskon\":0,\"message\":\"Kode promo tidak valid atau tidak berlaku untuk konser ini.\"}");
            return;
        }
        double diskon = promo.hitungDiskon(subtotal);
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{\"valid\":true,\"kode\":\"" + JsonUtil.esc(promo.getKodePromo())
                + "\",\"deskripsi\":\"" + JsonUtil.esc(promo.getDeskripsi())
                + "\",\"diskon\":" + diskon + "}");
    }
}
