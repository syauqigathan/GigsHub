package service;

import config.KoneksiDB;
import interfaces.Crud;
import model.PromoEarlyBird;
import model.PromoPotonganTetap;
import model.PromoTanpaDiskon;
import model.Promosi;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class KelolaPromo implements Crud<Promosi, String> {

    @Override
    public boolean tambah(Promosi p) {
        String sql = "INSERT INTO promosi (kode_promo, deskripsi, id_konser, jenis_promo, nilai_diskon, "
                + "max_tiket_promo, tiket_terpakai, tanggal_mulai, tanggal_selesai) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getKodePromo());
            ps.setString(2, p.getDeskripsi());

            if (p.getIdKonserTarget() != null) {
                ps.setString(3, p.getIdKonserTarget());
            } else {
                ps.setNull(3, Types.VARCHAR);
            }

            if (p instanceof PromoEarlyBird) {
                PromoEarlyBird eb = (PromoEarlyBird) p;
                ps.setString(4, "EARLY_BIRD");
                ps.setDouble(5, eb.getPersentaseDiskon());
            } else if (p instanceof PromoPotonganTetap) {
                PromoPotonganTetap pt = (PromoPotonganTetap) p;
                ps.setString(4, "POTONGAN_TETAP");
                ps.setDouble(5, pt.getNominalPotongan());
            } else {
                ps.setString(4, "TANPA_DISKON");
                ps.setDouble(5, 0);
            }

            ps.setInt(6, p.getMaxTiketPromo());
            ps.setInt(7, p.getTiketTerpakai());
            ps.setDate(8, Date.valueOf(p.getTanggalMulai()));
            ps.setDate(9, Date.valueOf(p.getTanggalSelesai()));

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menambah promo: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Promosi> lihatSemua() {
        List<Promosi> daftar = new ArrayList<>();
        String sql = "SELECT * FROM promosi";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(mapResultSetToPromosi(rs));
            }
        } catch (SQLException e) {
            System.out.println("Gagal mengambil daftar promo: " + e.getMessage());
        }
        return daftar;
    }

    @Override
    public Promosi cariById(String kode) {
        String sql = "SELECT * FROM promosi WHERE kode_promo = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPromosi(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal mencari promo: " + e.getMessage());
        }
        return null;
    }

    @Override
    public boolean ubah(Promosi p) {
        String sql = "UPDATE promosi SET deskripsi = ?, id_konser = ?, jenis_promo = ?, nilai_diskon = ?, "
                + "max_tiket_promo = ?, tiket_terpakai = ?, tanggal_mulai = ?, tanggal_selesai = ? "
                + "WHERE kode_promo = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getDeskripsi());

            if (p.getIdKonserTarget() != null) {
                ps.setString(2, p.getIdKonserTarget());
            } else {
                ps.setNull(2, Types.VARCHAR);
            }

            if (p instanceof PromoEarlyBird) {
                PromoEarlyBird eb = (PromoEarlyBird) p;
                ps.setString(3, "EARLY_BIRD");
                ps.setDouble(4, eb.getPersentaseDiskon());
            } else if (p instanceof PromoPotonganTetap) {
                PromoPotonganTetap pt = (PromoPotonganTetap) p;
                ps.setString(3, "POTONGAN_TETAP");
                ps.setDouble(4, pt.getNominalPotongan());
            } else {
                ps.setString(3, "TANPA_DISKON");
                ps.setDouble(4, 0);
            }

            ps.setInt(5, p.getMaxTiketPromo());
            ps.setInt(6, p.getTiketTerpakai());
            ps.setDate(7, Date.valueOf(p.getTanggalMulai()));
            ps.setDate(8, Date.valueOf(p.getTanggalSelesai()));
            ps.setString(9, p.getKodePromo());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal mengubah promo: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean hapus(String kode) {
        String sql = "DELETE FROM promosi WHERE kode_promo = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kode);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menghapus promo: " + e.getMessage());
            return false;
        }
    }

    public Promosi validasiPromo(String kode, String idKonser, int qty) {
        if (kode == null || kode.isBlank()) {
            return new PromoTanpaDiskon();
        }

        Promosi promo = cariById(kode);
        if (promo != null && promo.cekValid(idKonser, qty)) {
            return promo;
        }

        return new PromoTanpaDiskon();
    }

    private Promosi mapResultSetToPromosi(ResultSet rs) throws SQLException {
        String kode = rs.getString("kode_promo");
        String deskripsi = rs.getString("deskripsi");
        String idKonser = rs.getString("id_konser"); // bisa null
        String jenis = rs.getString("jenis_promo");
        double nilai = rs.getDouble("nilai_diskon");
        int maxTiket = rs.getInt("max_tiket_promo");
        int tiketTerpakai = rs.getInt("tiket_terpakai");
        LocalDate tglMulai = rs.getDate("tanggal_mulai").toLocalDate();
        LocalDate tglSelesai = rs.getDate("tanggal_selesai").toLocalDate();

        Promosi promo;
        if ("EARLY_BIRD".equalsIgnoreCase(jenis)) {
            promo = new PromoEarlyBird(kode, deskripsi, idKonser, maxTiket, tglMulai, tglSelesai, nilai);
        } else if ("POTONGAN_TETAP".equalsIgnoreCase(jenis)) {
            promo = new PromoPotonganTetap(kode, deskripsi, idKonser, maxTiket, tglMulai, tglSelesai, nilai);
        } else {
            promo = new PromoTanpaDiskon();
        }

        promo.setTiketTerpakai(tiketTerpakai);
        return promo;
    }
}