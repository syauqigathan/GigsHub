package service;

import config.KoneksiDB;
import interfaces.Crud;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.Konser;
import model.Tiket;
import model.TiketFestival;
import model.TiketVIP;

public class KelolaTiket implements Crud<Tiket, String> {

    private static final String BASE_SELECT_SQL =
            "SELECT t.id_tiket, t.kategori, t.harga, t.kuota_maksimal, t.sisa_kuota, "
          + "t.akses_backstage, t.nomor_kursi, t.gate_masuk, "
          + "k.id_konser, k.nama_konser, k.artis, k.tanggal_konser, k.kota, k.alamat_venue, k.latitude, k.longitude "
          + "FROM tiket t "
          + "JOIN konser k ON t.id_konser = k.id_konser ";

    // method tambah tiket
    @Override
    public boolean tambah(Tiket t) {
        String sql = "INSERT INTO tiket (id_tiket, id_konser, harga, kuota_maksimal, sisa_kuota, "
                   + "kategori, akses_backstage, nomor_kursi, gate_masuk) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, t.getIdTiket());
            ps.setString(2, t.getKonser().getIdKonser());
            ps.setDouble(3, t.getHarga());
            ps.setInt(4, t.getKuotaMaksimal());
            ps.setInt(5, t.getSisaKuota());
            isiParameterSubclass(ps, t, 6);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menambah tiket: " + e.getMessage());
            return false;
        }
    }

    // method lihat semua tiket
    @Override
    public List<Tiket> lihatSemua() {
        List<Tiket> daftarTiket = new ArrayList<>();
        String sql = BASE_SELECT_SQL + "ORDER BY t.id_tiket ASC";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftarTiket.add(mapRowToTiket(rs));
            }
        } catch (SQLException e) {
            System.out.println("Gagal mengambil daftar tiket: " + e.getMessage());
        }
        return daftarTiket;
    }

    // method cari tiket berdasarkan id
    @Override
    public Tiket cariById(String id) {
        String sql = BASE_SELECT_SQL + "WHERE t.id_tiket = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToTiket(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal mencari tiket: " + e.getMessage());
        }
        return null;
    }

    // method ubah data tiket
    @Override
    public boolean ubah(Tiket t) {
        String sql = "UPDATE tiket SET id_konser = ?, harga = ?, kuota_maksimal = ?, sisa_kuota = ?, "
                   + "kategori = ?, akses_backstage = ?, nomor_kursi = ?, gate_masuk = ? "
                   + "WHERE id_tiket = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, t.getKonser().getIdKonser());
            ps.setDouble(2, t.getHarga());
            ps.setInt(3, t.getKuotaMaksimal());
            ps.setInt(4, t.getSisaKuota());
            isiParameterSubclass(ps, t, 5);
            ps.setString(9, t.getIdTiket());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal mengubah tiket: " + e.getMessage());
            return false;
        }
    }

    // method hapus data tiket
    @Override
    public boolean hapus(String id) {
        String sql = "DELETE FROM tiket WHERE id_tiket = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menghapus tiket: " + e.getMessage());
            return false;
        }
    }

    // method lihat semua tiket berdasarkan id konser
    public List<Tiket> lihatByKonser(String idKonser) {
        List<Tiket> daftarTiket = new ArrayList<>();
        String sql = BASE_SELECT_SQL + "WHERE t.id_konser = ? ORDER BY t.harga ASC";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idKonser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftarTiket.add(mapRowToTiket(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal mengambil tiket konser: " + e.getMessage());
        }
        return daftarTiket;
    }

    // method helper untuk mengisi parameter subclass
    private void isiParameterSubclass(PreparedStatement ps, Tiket t, int startIndex) throws SQLException {
        if (t instanceof TiketVIP) {
            TiketVIP vip = (TiketVIP) t;
            ps.setString(startIndex, "VIP");
            ps.setBoolean(startIndex + 1, vip.isAksesBackstage());
            ps.setString(startIndex + 2, vip.getNomorKursi());
            ps.setNull(startIndex + 3, Types.VARCHAR);
        } else if (t instanceof TiketFestival) {
            TiketFestival fest = (TiketFestival) t;
            ps.setString(startIndex, "FESTIVAL");
            ps.setNull(startIndex + 1, Types.BOOLEAN);
            ps.setNull(startIndex + 2, Types.VARCHAR);
            ps.setString(startIndex + 3, fest.getGateMasuk());
        } else {
            throw new SQLException("Kategori tiket tidak dikenal.");
        }
    }

    // method untuk memetakan hasil query ke objek Tiket
    private Tiket mapRowToTiket(ResultSet rs) throws SQLException {
        Date sqlDate = rs.getDate("tanggal_konser");
        LocalDate tanggal = (sqlDate != null) ? sqlDate.toLocalDate() : null;

        Konser konser = new Konser(
                rs.getString("id_konser"),
                rs.getString("nama_konser"),
                rs.getString("artis"),
                tanggal,
                rs.getString("kota"),
                rs.getString("alamat_venue"),
                rs.getDouble("latitude"),
                rs.getDouble("longitude")
        );

        String idTiket = rs.getString("id_tiket");
        String kategori = rs.getString("kategori");
        double harga = rs.getDouble("harga");
        int kuotaMaksimal = rs.getInt("kuota_maksimal");
        int sisaKuota = rs.getInt("sisa_kuota");

        Tiket tiket;
        if ("VIP".equalsIgnoreCase(kategori)) {
            boolean aksesBackstage = rs.getBoolean("akses_backstage");
            String nomorKursi = rs.getString("nomor_kursi");
            tiket = new TiketVIP(idTiket, konser, harga, kuotaMaksimal, aksesBackstage, nomorKursi);
        } else {
            String gateMasuk = rs.getString("gate_masuk");
            tiket = new TiketFestival(idTiket, konser, harga, kuotaMaksimal, gateMasuk);
        }

        tiket.setSisaKuota(sisaKuota);
        return tiket;
    }
}
