package service;

import config.KoneksiDB;
import interfaces.Crud;
import model.Admin;
import model.Pembeli;
import model.Pengguna;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class KelolaAkun implements Crud<Pengguna, String> {

    @Override
    public boolean tambah(Pengguna u) {
        String sql = "INSERT INTO pengguna (id_user, nama, email, password, role, kode_akses_admin, kota_domisili, latitude, longitude) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, u.getIdUser());
            ps.setString(2, u.getNama());
            ps.setString(3, u.getEmail());
            ps.setString(4, PasswordUtil.hashPassword(u.getPassword()));
            ps.setString(5, u.getRole());

            if (u instanceof Admin) {
                Admin admin = (Admin) u;
                ps.setString(6, admin.getKodeAksesAdmin());
                ps.setNull(7, Types.VARCHAR);
                ps.setNull(8, Types.DOUBLE);
                ps.setNull(9, Types.DOUBLE);
            } else if (u instanceof Pembeli) {
                Pembeli pembeli = (Pembeli) u;
                ps.setNull(6, Types.VARCHAR);
                ps.setString(7, pembeli.getKotaDomisili());
                ps.setDouble(8, pembeli.getLatitude());
                ps.setDouble(9, pembeli.getLongitude());
            }

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menambah akun: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Pengguna> lihatSemua() {
        List<Pengguna> daftar = new ArrayList<>();
        String sql = "SELECT * FROM pengguna";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(mapResultSetToPengguna(rs));
            }
        } catch (SQLException e) {
            System.out.println("Gagal mengambil daftar akun: " + e.getMessage());
        }
        return daftar;
    }

    @Override
    public Pengguna cariById(String id) {
        String sql = "SELECT * FROM pengguna WHERE id_user = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPengguna(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal mencari akun: " + e.getMessage());
        }
        return null;
    }

    @Override
    public boolean ubah(Pengguna u) {
        String sql = "UPDATE pengguna SET nama = ?, email = ?, password = ?, role = ?, "
                + "kode_akses_admin = ?, kota_domisili = ?, latitude = ?, longitude = ? "
                + "WHERE id_user = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            String pwd = u.getPassword();
            // Hindari double-hash jika password sudah berupa hash (format salt:hash)
            String passwordSimpan = pwd.contains(":") ? pwd : PasswordUtil.hashPassword(pwd);

            ps.setString(1, u.getNama());
            ps.setString(2, u.getEmail());
            ps.setString(3, passwordSimpan);
            ps.setString(4, u.getRole());

            if (u instanceof Admin) {
                Admin admin = (Admin) u;
                ps.setString(5, admin.getKodeAksesAdmin());
                ps.setNull(6, Types.VARCHAR);
                ps.setNull(7, Types.DOUBLE);
                ps.setNull(8, Types.DOUBLE);
            } else if (u instanceof Pembeli) {
                Pembeli pembeli = (Pembeli) u;
                ps.setNull(5, Types.VARCHAR);
                ps.setString(6, pembeli.getKotaDomisili());
                ps.setDouble(7, pembeli.getLatitude());
                ps.setDouble(8, pembeli.getLongitude());
            }

            ps.setString(9, u.getIdUser());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal mengubah akun: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean hapus(String id) {
        String sql = "DELETE FROM pengguna WHERE id_user = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Gagal menghapus akun: " + e.getMessage());
            return false;
        }
    }

    public Pengguna login(String email, String password) {
        String sql = "SELECT * FROM pengguna WHERE email = ?";

        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedPassword = rs.getString("password");
                    if (PasswordUtil.verifyPassword(password, storedPassword)) {
                        return mapResultSetToPengguna(rs);
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal proses login: " + e.getMessage());
        }
        return null;
    }

    // Helper private agar tidak menulis ulang konversi ResultSet -> Admin/Pembeli
    // di 3 method
    private Pengguna mapResultSetToPengguna(ResultSet rs) throws SQLException {
        String id = rs.getString("id_user");
        String nama = rs.getString("nama");
        String email = rs.getString("email");
        String password = rs.getString("password");
        String role = rs.getString("role");

        if ("ADMIN".equalsIgnoreCase(role)) {
            return new Admin(id, nama, email, password, rs.getString("kode_akses_admin"));
        }
        return new Pembeli(
                id,
                nama,
                email,
                password,
                rs.getString("kota_domisili"),
                rs.getDouble("latitude"),
                rs.getDouble("longitude"));
    }
}