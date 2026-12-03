package service;

import config.KoneksiDB;
import interfaces.Crud;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.Konser;


public class KelolaKonser implements Crud<Konser, String> {

    // Menambah data konser ke database
    @Override
    public boolean tambah(Konser k) {
        String sql = "INSERT INTO konser (id_konser, nama_konser, artis, tanggal_konser, kota, alamat_venue, latitude, longitude) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, k.getIdKonser());
            ps.setString(2, k.getNamaKonser());
            ps.setString(3, k.getArtis());
            ps.setDate(4, Date.valueOf(k.getTanggalKonser()));
            ps.setString(5, k.getKota());
            ps.setString(6, k.getAlamatVenue());
            ps.setDouble(7, k.getLatitude());
            ps.setDouble(8, k.getLongitude());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menambah konser: " + e.getMessage());
            return false;
        }
    }

    // Melihat semua data konser
    @Override
    public List<Konser> lihatSemua() {
        List<Konser> daftarKonser = new ArrayList<>();
        String sql = "SELECT id_konser, nama_konser, artis, tanggal_konser, kota, alamat_venue, latitude, longitude "
                   + "FROM konser ORDER BY tanggal_konser ASC";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftarKonser.add(mapRowToKonser(rs));
            }
        } catch (SQLException e) {
            System.out.println("Gagal mengambil daftar konser: " + e.getMessage());
        }
        return daftarKonser;
    }

    // Mencari data konser
    @Override
    public Konser cariById(String id) {
        String sql = "SELECT id_konser, nama_konser, artis, tanggal_konser, kota, alamat_venue, latitude, longitude "
                   + "FROM konser WHERE id_konser = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToKonser(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal mencari konser: " + e.getMessage());
        }
        return null;
    }

    // Mengubah data konser
    @Override
    public boolean ubah(Konser k) {
        String sql = "UPDATE konser SET nama_konser = ?, artis = ?, tanggal_konser = ?, kota = ?, "
                   + "alamat_venue = ?, latitude = ?, longitude = ? WHERE id_konser = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, k.getNamaKonser());
            ps.setString(2, k.getArtis());
            ps.setDate(3, Date.valueOf(k.getTanggalKonser()));
            ps.setString(4, k.getKota());
            ps.setString(5, k.getAlamatVenue());
            ps.setDouble(6, k.getLatitude());
            ps.setDouble(7, k.getLongitude());
            ps.setString(8, k.getIdKonser());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal mengubah konser: " + e.getMessage());
            return false;
        }
    }

    // Menghapus data konser
    @Override
    public boolean hapus(String id) {
        String sql = "DELETE FROM konser WHERE id_konser = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menghapus konser: " + e.getMessage());
            return false;
        }
    }

    
// Mengembalikan daftar konser yang diurutkan dari jarak terdekat terhadap koordinat user.
    public List<Konser> cariKonserTerdekat(double latUser, double lonUser) {
        List<Konser> daftarKonser = lihatSemua();
        daftarKonser.sort(Comparator.comparingDouble(k -> k.hitungJarakDari(latUser, lonUser)));
        return daftarKonser;
    }

    private Konser mapRowToKonser(ResultSet rs) throws SQLException {
        Date sqlDate = rs.getDate("tanggal_konser");
        LocalDate tanggal;
        if (sqlDate != null) {
            tanggal = sqlDate.toLocalDate();
        } else {
            tanggal = null;
        }

        return new Konser(
                rs.getString("id_konser"),
                rs.getString("nama_konser"),
                rs.getString("artis"),
                tanggal,
                rs.getString("kota"),
                rs.getString("alamat_venue"),
                rs.getDouble("latitude"),
                rs.getDouble("longitude")
        );
    }
}
