package service;

import config.KoneksiDB;
import interfaces.Crud;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import model.MetodePembayaran;
import model.Pembayaran;
import model.PembayaranQRIS;
import model.PembayaranVA;
import model.Pesanan;
import model.Promosi;

public class KelolaPembayaran implements Crud<Pembayaran, String> {

    private final KelolaPesanan kelolaPesanan;
    private final KelolaPromo kelolaPromo;

    public KelolaPembayaran() {
        this(new KelolaPesanan(), new KelolaPromo());
    }

    public KelolaPembayaran(KelolaPesanan kelolaPesanan, KelolaPromo kelolaPromo) {
        this.kelolaPesanan = kelolaPesanan;
        this.kelolaPromo = kelolaPromo;
    }

    @Override
    public boolean tambah(Pembayaran data) {
        if (!isDataValidUntukSimpan(data)) {
            return false;
        }

        String sql = "INSERT INTO pembayaran ("
                + "id_pembayaran, id_pesanan, kode_promo, metode_pembayaran, "
                + "detail_bank_atau_merchant, total_akhir, referensi_gateway, "
                + "status_gateway, kode_eticket, sudah_checkin"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, data.getIdPembayaran());
            bindMutableColumns(ps, data, 2);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Gagal menambah pembayaran: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Pembayaran> lihatSemua() {
        List<Pembayaran> daftar = new ArrayList<>();
        String sql = "SELECT * FROM pembayaran";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Pembayaran p = mapResultSetToPembayaran(rs);
                if (p != null) {
                    daftar.add(p);
                }
            }
        } catch (SQLException e) {
            System.err.println("Gagal mengambil data pembayaran: " + e.getMessage());
        }

        return daftar;
    }

    @Override
    public Pembayaran cariById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT * FROM pembayaran WHERE id_pembayaran = ?";
        return cariSatuDenganQuery(sql, id);
    }

    @Override
    public boolean ubah(Pembayaran data) {
        if (!isDataValidUntukSimpan(data)) {
            return false;
        }

        String sql = "UPDATE pembayaran SET "
                + "id_pesanan = ?, kode_promo = ?, metode_pembayaran = ?, "
                + "detail_bank_atau_merchant = ?, total_akhir = ?, referensi_gateway = ?, "
                + "status_gateway = ?, kode_eticket = ?, sudah_checkin = ? "
                + "WHERE id_pembayaran = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int nextIdx = bindMutableColumns(ps, data, 1);
            ps.setString(nextIdx, data.getIdPembayaran());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Gagal mengubah pembayaran: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean hapus(String id) {
        if (id == null || id.trim().isEmpty()) {
            return false;
        }

        String sql = "DELETE FROM pembayaran WHERE id_pembayaran = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Gagal menghapus pembayaran: " + e.getMessage());
            return false;
        }
    }

    /**
     * Memvalidasi check-in e-ticket di gate konser: memeriksa status pembayaran
     * melalui domain model lalu memperbarui status check-in di database.
     */
    public boolean validasiCheckIn(String kodeEticket) {
        if (kodeEticket == null || kodeEticket.trim().isEmpty()) {
            return false;
        }

        String selectSql = "SELECT * FROM pembayaran WHERE kode_eticket = ?";
        Pembayaran pembayaran = cariSatuDenganQuery(selectSql, kodeEticket.trim());

        if (pembayaran == null || !pembayaran.prosesCheckInGate()) {
            return false;
        }

        String updateSql = "UPDATE pembayaran SET sudah_checkin = TRUE "
                + "WHERE id_pembayaran = ? AND sudah_checkin = FALSE";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(updateSql)) {

            ps.setString(1, pembayaran.getIdPembayaran());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Gagal memvalidasi check-in: " + e.getMessage());
            return false;
        }
    }

    private Pembayaran cariSatuDenganQuery(String sql, String param) {
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPembayaran(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Gagal mencari pembayaran: " + e.getMessage());
        }

        return null;
    }

    private boolean isDataValidUntukSimpan(Pembayaran data) {
        return data != null
                && data.getIdPembayaran() != null
                && !data.getIdPembayaran().trim().isEmpty()
                && data.getPesanan() != null
                && data.getMetode() != null;
    }

    private int bindMutableColumns(PreparedStatement ps, Pembayaran data, int startIndex)
            throws SQLException {

        MetodePembayaran metode = data.getMetode();
        String jenisMetode = resolveJenisMetode(metode);
        String detailMetode = resolveDetailMetode(metode);
        String statusGateway = toDbStatusGateway(metode.getStatusValidasi());

        ps.setString(startIndex++, data.getPesanan().getIdPesanan());

        if (data.getPromoDipakai() != null) {
            ps.setString(startIndex++, data.getPromoDipakai().getKodePromo());
        } else {
            ps.setNull(startIndex++, Types.VARCHAR);
        }

        ps.setString(startIndex++, jenisMetode);
        setNullableString(ps, startIndex++, detailMetode);
        ps.setDouble(startIndex++, data.getTotalAkhir());
        setNullableString(ps, startIndex++, data.getReferensiGateway());
        ps.setString(startIndex++, statusGateway);
        setNullableString(ps, startIndex++, data.getKodeEticket());
        ps.setBoolean(startIndex++, data.isSudahCheckin());

        return startIndex;
    }

    private void setNullableString(PreparedStatement ps, int index, String value)
            throws SQLException {
        if (value == null || value.trim().isEmpty()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private Pembayaran mapResultSetToPembayaran(ResultSet rs) throws SQLException {
        String idPembayaran = rs.getString("id_pembayaran");
        String idPesanan = rs.getString("id_pesanan");

        Pesanan pesanan = kelolaPesanan.cariById(idPesanan);
        if (pesanan == null) {
            return null;
        }

        Pembayaran pembayaran = new Pembayaran(idPembayaran, pesanan);

        String kodePromo = rs.getString("kode_promo");
        if (kodePromo != null && !kodePromo.trim().isEmpty()) {
            Promosi promo = kelolaPromo.cariById(kodePromo);
            pembayaran.setPromoDipakai(promo);
        }

        String jenisMetode = rs.getString("metode_pembayaran");
        String detailMetode = rs.getString("detail_bank_atau_merchant");
        String referensiGateway = rs.getString("referensi_gateway");
        String statusGateway = rs.getString("status_gateway");

        MetodePembayaran metode = buildMetodePembayaran(
                jenisMetode,
                detailMetode,
                referensiGateway,
                statusGateway
        );

        pembayaran.setMetode(metode);
        pembayaran.setTotalAkhir(rs.getDouble("total_akhir"));
        pembayaran.setReferensiGateway(referensiGateway);
        pembayaran.setKodeEticket(rs.getString("kode_eticket"));
        pembayaran.setSudahCheckin(rs.getBoolean("sudah_checkin"));

        return pembayaran;
    }

    private MetodePembayaran buildMetodePembayaran(
            String jenisMetode,
            String detailMetode,
            String referensiGateway,
            String statusGateway) {

        String statusModel = toModelStatusValidasi(statusGateway);

        if ("QRIS".equalsIgnoreCase(jenisMetode)) {
            PembayaranQRIS qris = new PembayaranQRIS(detailMetode);
            qris.setStatusValidasi(statusModel);
            return qris;
        }

        if ("VA_ATM".equalsIgnoreCase(jenisMetode)) {
            PembayaranVA va = new PembayaranVA(detailMetode);
            if (referensiGateway != null) {
                int lastDash = referensiGateway.lastIndexOf('-');
                if (lastDash >= 0 && lastDash + 1 < referensiGateway.length()) {
                    va.setNomorVA(referensiGateway.substring(lastDash + 1));
                }
            }
            va.setStatusValidasi(statusModel);
            return va;
        }

        return null;
    }

    private String resolveJenisMetode(MetodePembayaran metode) {
        if (metode instanceof PembayaranQRIS) {
            return "QRIS";
        }
        if (metode instanceof PembayaranVA) {
            return "VA_ATM";
        }
        throw new IllegalArgumentException(
                "Tipe MetodePembayaran tidak dikenali: " + metode.getClass().getSimpleName()
        );
    }

    private String resolveDetailMetode(MetodePembayaran metode) {
        if (metode instanceof PembayaranQRIS) {
            return ((PembayaranQRIS) metode).getMerchantId();
        }
        if (metode instanceof PembayaranVA) {
            return ((PembayaranVA) metode).getNamaBank();
        }
        return null;
    }

    private String toDbStatusGateway(String statusValidasi) {
        if ("BERHASIL".equalsIgnoreCase(statusValidasi)) {
            return "SETTLEMENT";
        }
        if ("GAGAL".equalsIgnoreCase(statusValidasi)) {
            return "EXPIRED";
        }
        return "PENDING";
    }

    private String toModelStatusValidasi(String statusGateway) {
        if ("SETTLEMENT".equalsIgnoreCase(statusGateway)) {
            return "BERHASIL";
        }
        if ("EXPIRED".equalsIgnoreCase(statusGateway)) {
            return "GAGAL";
        }
        return "BELUM_DIPROSES";
    }
}
