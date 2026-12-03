package service;

import config.KoneksiDB;
import interfaces.Crud;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import model.Konser;

public class KelolaKonser implements Crud<Konser, String> {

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
}