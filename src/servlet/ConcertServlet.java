package servlet;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import model.Konser;
import model.Tiket;
import model.TiketVIP;
import service.KelolaKonser;
import service.KelolaPesanan;
import service.KelolaTiket;
import util.JsonUtil;

/**
 * Servlet untuk menampilkan daftar konser dan tiket (mendukung sortir jarak Haversine).
 */
@WebServlet(name = "ConcertServlet", urlPatterns = {"/api/concerts"})
public class ConcertServlet extends HttpServlet {

    private final KelolaKonser kelolaKonser = new KelolaKonser();
    private final KelolaTiket kelolaTiket = new KelolaTiket();
    private final KelolaPesanan kelolaPesanan = new KelolaPesanan();

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonUtil.setCors(resp);
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        kelolaPesanan.batalkanOtomatisKadaluarsa();

        String latParam = req.getParameter("lat");
        String lonParam = req.getParameter("lon");
        boolean hasCoords = latParam != null && lonParam != null && !latParam.isBlank() && !lonParam.isBlank();
        double userLat = hasCoords ? JsonUtil.parseDoubleSafe(latParam, -6.9175) : -6.9175;
        double userLon = hasCoords ? JsonUtil.parseDoubleSafe(lonParam, 107.6191) : 107.6191;

        List<Konser> konserList = hasCoords
                ? kelolaKonser.cariKonserTerdekat(userLat, userLon)
                : kelolaKonser.lihatSemua();

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < konserList.size(); i++) {
            Konser k = konserList.get(i);
            if (i > 0) {
                sb.append(",");
            }
            double jarak = k.hitungJarakDari(userLat, userLon);
            List<Tiket> tiketList = kelolaTiket.lihatByKonser(k.getIdKonser());

            sb.append("{")
                    .append("\"id\":\"").append(JsonUtil.esc(k.getIdKonser())).append("\",")
                    .append("\"nama\":\"").append(JsonUtil.esc(k.getNamaKonser())).append("\",")
                    .append("\"artis\":\"").append(JsonUtil.esc(k.getArtis())).append("\",")
                    .append("\"tanggal\":\"")
                    .append(k.getTanggalKonser() != null ? k.getTanggalKonser().toString() : "").append("\",")
                    .append("\"kota\":\"").append(JsonUtil.esc(k.getKota())).append("\",")
                    .append("\"venue\":\"").append(JsonUtil.esc(k.getAlamatVenue())).append("\",")
                    .append("\"latitude\":").append(k.getLatitude()).append(",")
                    .append("\"longitude\":").append(k.getLongitude()).append(",")
                    .append("\"jarakKm\":").append(Math.round(jarak * 10.0) / 10.0).append(",")
                    .append("\"tickets\":[");

            for (int j = 0; j < tiketList.size(); j++) {
                Tiket t = tiketList.get(j);
                if (j > 0) {
                    sb.append(",");
                }
                String kategori = (t instanceof TiketVIP) ? "VIP" : "FESTIVAL";
                sb.append("{")
                        .append("\"id\":\"").append(JsonUtil.esc(t.getIdTiket())).append("\",")
                        .append("\"kategori\":\"").append(kategori).append("\",")
                        .append("\"harga\":").append(t.getHarga()).append(",")
                        .append("\"kuotaMaksimal\":").append(t.getKuotaMaksimal()).append(",")
                        .append("\"sisaKuota\":").append(t.getSisaKuota()).append(",")
                        .append("\"fasilitas\":\"").append(JsonUtil.esc(t.getFasilitasKhusus())).append("\"")
                        .append("}");
            }
            sb.append("]}");
        }
        sb.append("]");
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, sb.toString());
    }
}
