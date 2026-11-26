import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class TestKoneksi {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/gigshub_db?useSSL=false&serverTimezone=Asia/Jakarta";
        String user = "root";
        String password = "";

        try (
            Connection conn = DriverManager.getConnection(url, user, password);
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT id_konser, nama_konser, kota FROM konser")
        ) {
            System.out.println("Koneksi ke gigshub_db berhasil!");
            
            while (rs.next()) {
                System.out.println("- [" + rs.getString("id_konser") + "] " 
                    + rs.getString("nama_konser") + " (" + rs.getString("kota") + ")");
            }

        } catch (SQLException e) {
            System.out.println("Gagal terhubung ke database!");
            e.printStackTrace();
        }
    }
}