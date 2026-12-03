package service;

import config.KoneksiDB;
import interfaces.Crud;
import model.Konser;
import model.Pembeli;
import model.Pesanan;
import model.Tiket;
import model.TiketFestival;
import model.TiketVIP;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class KelolaPesanan implements Crud<Pesanan, String> {

    private static final String SELECT_JOIN_SQL = "SELECT p.id_pesanan, p.jumlah_beli, p.status_pesanan, p.waktu_pesan, p.batas_bayar, "
            + "u.id_user, u.nama, u.email, u.password, u.kota_domisili, u.latitude AS u_lat, u.longitude AS u_lon, "
            + "t.id_tiket, t.kategori, t.harga, t.kuota_maksimal, t.sisa_kuota, t.akses_backstage, t.nomor_kursi, t.gate_masuk, "
            + "k.id_konser, k.nama_konser, k.artis, k.tanggal_konser, k.kota, k.alamat_venue, k.latitude AS k_lat, k.longitude AS k_lon "
            + "FROM pesanan p "
            + "JOIN pengguna u ON p.id_pembeli = u.id_user "
            + "JOIN tiket t ON p.id_tiket = t.id_tiket "
            + "JOIN konser k ON t.id_konser = k.id_konser";

    @Override
    public boolean tambah(Pesanan p) {
        String sqlKurangiKuota = "UPDATE tiket SET sisa_kuota = sisa_kuota - ? WHERE id_tiket = ? AND sisa_kuota >= ?";
        String sqlInsertPesanan = "INSERT INTO pesanan (id_pesanan, id_pembeli, id_tiket, jumlah_beli, status_pesanan, waktu_pesan, batas_bayar) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psKuota = conn.prepareStatement(sqlKurangiKuota);
                    PreparedStatement psInsert = conn.prepareStatement(sqlInsertPesanan)) {

                // 1. Kurangi kuota tiket di database (gagal jika sisa_kuota tidak cukup)
                psKuota.setInt(1, p.getJumlahBeli());
                psKuota.setString(2, p.getJenisTiket().getIdTiket());
                psKuota.setInt(3, p.getJumlahBeli());
                if (psKuota.executeUpdate() == 0) {
                    conn.rollback();
                    System.out.println("Kuota tiket tidak mencukupi.");
                    return false;
                }

                // 2. Simpan pesanan
                psInsert.setString(1, p.getIdPesanan());
                psInsert.setString(2, p.getPembeli().getIdUser());
                psInsert.setString(3, p.getJenisTiket().getIdTiket());
                psInsert.setInt(4, p.getJumlahBeli());
                psInsert.setString(5, p.getStatusPesanan());
                psInsert.setTimestamp(6, Timestamp.valueOf(p.getWaktuPesan()));
                psInsert.setTimestamp(7, Timestamp.valueOf(p.getBatasBayar()));
                psInsert.executeUpdate();

                conn.commit();
                p.getJenisTiket().kurangiKuota(p.getJumlahBeli());
                return true;
            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal membuat pesanan: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            System.out.println("Koneksi gagal: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Pesanan> lihatSemua() {
        List<Pesanan> daftar = new ArrayList<>();
        String sql = SELECT_JOIN_SQL + " ORDER BY p.waktu_pesan DESC";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(mapResultSetToPesanan(rs));
            }
        } catch (SQLException e) {
            System.out.println("Gagal mengambil daftar pesanan: " + e.getMessage());
        }
        return daftar;
    }

    @Override
    public Pesanan cariById(String id) {
        String sql = SELECT_JOIN_SQL + " WHERE p.id_pesanan = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPesanan(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal mencari pesanan: " + e.getMessage());
        }
        return null;
    }

    @Override
    public boolean ubah(Pesanan p) {
        String sql = "UPDATE pesanan SET id_pembeli = ?, id_tiket = ?, jumlah_beli = ?, "
                + "status_pesanan = ?, waktu_pesan = ?, batas_bayar = ? WHERE id_pesanan = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getPembeli().getIdUser());
            ps.setString(2, p.getJenisTiket().getIdTiket());
            ps.setInt(3, p.getJumlahBeli());
            ps.setString(4, p.getStatusPesanan());
            ps.setTimestamp(5, Timestamp.valueOf(p.getWaktuPesan()));
            ps.setTimestamp(6, Timestamp.valueOf(p.getBatasBayar()));
            ps.setString(7, p.getIdPesanan());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal mengubah pesanan: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean hapus(String id) {
        String sql = "DELETE FROM pesanan WHERE id_pesanan = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menghapus pesanan: " + e.getMessage());
            return false;
        }
    }

    public List<Pesanan> lihatPesananPembeli(String idPembeli) {
        List<Pesanan> daftar = new ArrayList<>();
        String sql = SELECT_JOIN_SQL + " WHERE p.id_pembeli = ? ORDER BY p.waktu_pesan DESC";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idPembeli);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(mapResultSetToPesanan(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal mengambil pesanan pembeli: " + e.getMessage());
        }
        return daftar;
    }

    public int batalkanOtomatisKadaluarsa() {
        String sqlSelect = "SELECT id_pesanan, id_tiket, jumlah_beli FROM pesanan "
                + "WHERE status_pesanan = 'PENDING' AND batas_bayar < NOW()";
        String sqlBatal = "UPDATE pesanan SET status_pesanan = 'DIBATALKAN' WHERE id_pesanan = ?";
        String sqlKembalikanKuota = "UPDATE tiket SET sisa_kuota = LEAST(kuota_maksimal, sisa_kuota + ?) WHERE id_tiket = ?";

        int jumlahDibatalkan = 0;

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psSelect = conn.prepareStatement(sqlSelect);
                    PreparedStatement psBatal = conn.prepareStatement(sqlBatal);
                    PreparedStatement psKuota = conn.prepareStatement(sqlKembalikanKuota);
                    ResultSet rs = psSelect.executeQuery()) {

                while (rs.next()) {
                    String idPesanan = rs.getString("id_pesanan");
                    String idTiket = rs.getString("id_tiket");
                    int qty = rs.getInt("jumlah_beli");

                    psBatal.setString(1, idPesanan);
                    psBatal.executeUpdate();

                    psKuota.setInt(1, qty);
                    psKuota.setString(2, idTiket);
                    psKuota.executeUpdate();

                    jumlahDibatalkan++;
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal membatalkan pesanan kadaluarsa: " + e.getMessage());
                return 0;
            }
        } catch (SQLException e) {
            System.out.println("Koneksi gagal: " + e.getMessage());
        }
        return jumlahDibatalkan;
    }

    private Pesanan mapResultSetToPesanan(ResultSet rs) throws SQLException {
        Pembeli pembeli = new Pembeli(
                rs.getString("id_user"),
                rs.getString("nama"),
                rs.getString("email"),
                rs.getString("password"),
                rs.getString("kota_domisili"),
                rs.getDouble("u_lat"),
                rs.getDouble("u_lon"));

        LocalDate tglKonser = rs.getDate("tanggal_konser").toLocalDate();
        Konser konser = new Konser(
                rs.getString("id_konser"),
                rs.getString("nama_konser"),
                rs.getString("artis"),
                tglKonser,
                rs.getString("kota"),
                rs.getString("alamat_venue"),
                rs.getDouble("k_lat"),
                rs.getDouble("k_lon"));

        Tiket tiket;
        String kategori = rs.getString("kategori");
        if ("VIP".equalsIgnoreCase(kategori)) {
            tiket = new TiketVIP(
                    rs.getString("id_tiket"),
                    konser,
                    rs.getDouble("harga"),
                    rs.getInt("kuota_maksimal"),
                    rs.getBoolean("akses_backstage"),
                    rs.getString("nomor_kursi"));
        } else {
            tiket = new TiketFestival(
                    rs.getString("id_tiket"),
                    konser,
                    rs.getDouble("harga"),
                    rs.getInt("kuota_maksimal"),
                    rs.getString("gate_masuk"));
        }
        tiket.setSisaKuota(rs.getInt("sisa_kuota"));

        Pesanan pesanan = new Pesanan(
                rs.getString("id_pesanan"),
                pembeli,
                tiket,
                rs.getInt("jumlah_beli"));
        pesanan.setStatusPesanan(rs.getString("status_pesanan"));
        pesanan.setWaktuPesan(rs.getTimestamp("waktu_pesan").toLocalDateTime());
        pesanan.setBatasBayar(rs.getTimestamp("batas_bayar").toLocalDateTime());

        return pesanan;
    }
}