package servlet;

import config.KoneksiDB;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import model.Admin;
import model.Pembeli;
import model.Pengguna;
import service.KelolaAkun;
import util.EnvConfig;
import util.JsonUtil;
import util.PasswordUtil;

/**
 * Servlet autentikasi & manajemen sesi (HttpSession):
 * Login, Register, Logout, dan Forgot Password (OTP via Brevo API).
 */
@WebServlet(name = "AuthServlet", urlPatterns = {
    "/api/login",
    "/api/register",
    "/api/logout",
    "/api/forgot-password/request",
    "/api/forgot-password/reset"
})
public class AuthServlet extends HttpServlet {

    private static final Map<String, String[]> RESET_OTPS = new ConcurrentHashMap<>();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final KelolaAkun kelolaAkun = new KelolaAkun();

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonUtil.setCors(resp);
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getServletPath();
        switch (path) {
            case "/api/login":
                handleLogin(req, resp);
                break;
            case "/api/register":
                handleRegister(req, resp);
                break;
            case "/api/logout":
                handleLogout(req, resp);
                break;
            case "/api/forgot-password/request":
                handleForgotRequest(req, resp);
                break;
            case "/api/forgot-password/reset":
                handleForgotReset(req, resp);
                break;
            default:
                JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"ok\":false,\"message\":\"Endpoint tidak ditemukan.\"}");
                break;
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        String email = body.getOrDefault("email", "");
        String password = body.getOrDefault("password", "");

        Pengguna user = kelolaAkun.login(email, password);
        if (user == null) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"ok\":false,\"message\":\"Email atau password salah.\"}");
            return;
        }

        // Simpan objek Pengguna ke HttpSession Servlet agar tersedia di JSP & Servlet lain
        HttpSession session = req.getSession(true);
        session.setAttribute("user", user);
        session.setAttribute("role", user.getRole());

        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{\"ok\":true,\"user\":" + userToJson(user) + "}");
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{\"ok\":true,\"message\":\"Berhasil logout.\"}");
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        String role = body.getOrDefault("role", "PEMBELI").toUpperCase();
        String nama = body.getOrDefault("nama", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String password = body.getOrDefault("password", "");

        if (nama.isEmpty() || email.isEmpty() || password.isEmpty()) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Nama, email, dan password wajib diisi.\"}");
            return;
        }

        Pengguna baru;
        if ("ADMIN".equals(role)) {
            String kodeAkses = body.getOrDefault("kodeAkses", "").trim();
            if (!EnvConfig.getAdminSecretCode().equals(kodeAkses)) {
                JsonUtil.sendJson(resp, HttpServletResponse.SC_FORBIDDEN,
                        "{\"ok\":false,\"message\":\"Kode akses admin tidak valid! Pendaftaran admin ditolak.\"}");
                return;
            }
            String id = "ADM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            baru = new Admin(id, nama, email, password, kodeAkses);
        } else {
            String id = "USR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            String kota = body.getOrDefault("kota", "Bandung");
            double lat = JsonUtil.parseDoubleSafe(body.get("latitude"), -6.9175);
            double lon = JsonUtil.parseDoubleSafe(body.get("longitude"), 107.6191);
            baru = new Pembeli(id, nama, email, password, kota, lat, lon);
        }

        if (kelolaAkun.tambah(baru)) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_CREATED, "{\"ok\":true,\"id\":\"" + JsonUtil.esc(baru.getIdUser())
                    + "\",\"message\":\"Registrasi berhasil! Silakan login.\"}");
        } else {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Registrasi gagal. Email mungkin sudah terdaftar.\"}");
        }
    }

    private void handleForgotRequest(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        String email = body.getOrDefault("email", "").trim().toLowerCase();

        if (email.isEmpty() || !email.contains("@")) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Masukkan alamat email yang valid.\"}");
            return;
        }

        String namaUser = null;
        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT nama FROM pengguna WHERE LOWER(email) = ?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    namaUser = rs.getString("nama");
                }
            }
        } catch (Exception e) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"ok\":false,\"message\":\"Gagal memeriksa email ke database.\"}");
            return;
        }

        if (namaUser == null) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"ok\":false,\"notRegistered\":true,"
                    + "\"message\":\"Email belum terdaftar di GigsHub. Silakan daftar akun baru terlebih dahulu.\"}");
            return;
        }

        String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        long expiresAt = System.currentTimeMillis() + (10 * 60 * 1000L);
        RESET_OTPS.put(email, new String[]{otp, String.valueOf(expiresAt)});
        System.out.println("[GigsHub Reset Password] Email: " + email + " | Kode OTP: " + otp + " (berlaku 10 menit)");

        if (EnvConfig.isBrevoConfigured()) {
            boolean sent = sendOtpEmailBrevo(email, namaUser, otp);
            if (!sent) {
                JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_GATEWAY,
                        "{\"ok\":false,\"message\":\"Gagal mengirim email OTP lewat Brevo. Cek BREVO_API_KEY & BREVO_SENDER_EMAIL di .env.\"}");
                return;
            }
            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{"
                    + "\"ok\":true,"
                    + "\"emailSent\":true,"
                    + "\"nama\":\"" + JsonUtil.esc(namaUser) + "\","
                    + "\"message\":\"Kode OTP 6 digit sudah dikirim ke email kamu. Cek Inbox atau folder Spam (berlaku 10 menit).\""
                    + "}");
            return;
        }

        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{"
                + "\"ok\":true,"
                + "\"emailSent\":false,"
                + "\"nama\":\"" + JsonUtil.esc(namaUser) + "\","
                + "\"demoOtp\":\"" + otp + "\","
                + "\"message\":\"Akun ditemukan (" + JsonUtil.esc(namaUser) + "). Masukkan kode OTP 6 digit dan password baru kamu.\""
                + "}");
    }

    private void handleForgotReset(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatJson(JsonUtil.readBody(req));
        String email = body.getOrDefault("email", "").trim().toLowerCase();
        String otp = body.getOrDefault("otp", "").trim();
        String newPass = body.getOrDefault("newPassword", "");

        if (email.isEmpty() || otp.isEmpty() || newPass.length() < 6) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Email, kode OTP, dan password baru (min. 6 karakter) wajib diisi.\"}");
            return;
        }

        String[] stored = RESET_OTPS.get(email);
        if (stored == null) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Kode OTP belum diminta atau sudah kedaluwarsa. Minta kode baru.\"}");
            return;
        }
        long exp = Long.parseLong(stored[1]);
        if (System.currentTimeMillis() > exp) {
            RESET_OTPS.remove(email);
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Kode OTP sudah kedaluwarsa (lewat 10 menit). Silakan minta kode baru.\"}");
            return;
        }
        if (!stored[0].equals(otp)) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"ok\":false,\"message\":\"Kode OTP salah. Cek kembali kode 6 digit kamu.\"}");
            return;
        }

        String hashed = PasswordUtil.hashPassword(newPass);
        try (Connection conn = KoneksiDB.getConnection();
                PreparedStatement ps = conn.prepareStatement("UPDATE pengguna SET password = ? WHERE LOWER(email) = ?")) {
            ps.setString(1, hashed);
            ps.setString(2, email);
            int updated = ps.executeUpdate();
            if (updated > 0) {
                RESET_OTPS.remove(email);
                JsonUtil.sendJson(resp, HttpServletResponse.SC_OK,
                        "{\"ok\":true,\"message\":\"Password berhasil diubah! Silakan Sign In dengan password baru kamu.\"}");
            } else {
                JsonUtil.sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"ok\":false,\"message\":\"Akun tidak ditemukan.\"}");
            }
        } catch (Exception e) {
            JsonUtil.sendJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"ok\":false,\"message\":\"Gagal memperbarui password: " + JsonUtil.esc(e.getMessage()) + "\"}");
        }
    }

    public static String userToJson(Pengguna user) {
        if (user == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{")
                .append("\"id\":\"").append(JsonUtil.esc(user.getIdUser())).append("\",")
                .append("\"nama\":\"").append(JsonUtil.esc(user.getNama())).append("\",")
                .append("\"email\":\"").append(JsonUtil.esc(user.getEmail())).append("\",")
                .append("\"role\":\"").append(JsonUtil.esc(user.getRole())).append("\"");

        if (user instanceof Pembeli) {
            Pembeli p = (Pembeli) user;
            sb.append(",\"kota\":\"").append(JsonUtil.esc(p.getKotaDomisili())).append("\"")
                    .append(",\"latitude\":").append(p.getLatitude())
                    .append(",\"longitude\":").append(p.getLongitude());
        } else if (user instanceof Admin) {
            Admin a = (Admin) user;
            sb.append(",\"kodeAkses\":\"").append(JsonUtil.esc(a.getKodeAksesAdmin())).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    private boolean sendOtpEmailBrevo(String toEmail, String toName, String otp) {
        try {
            String html = "<div style='font-family:Arial,sans-serif;background:#080808;color:#f5f3ee;padding:32px;max-width:480px;margin:0 auto;border:1px solid #232323;'>"
                    + "<div style='font-size:12px;letter-spacing:3px;color:#59bf83;margin-bottom:8px;'>GIGSHUB ACCESS PASS</div>"
                    + "<h2 style='margin:0 0 16px 0;font-size:24px;color:#f5f3ee;'>Reset Password</h2>"
                    + "<p style='font-size:14px;color:#a6a6a3;line-height:1.6;'>Halo <strong>" + JsonUtil.esc(toName) + "</strong>,<br/>Gunakan kode OTP 6 digit berikut untuk mengganti password akun GigsHub kamu:</p>"
                    + "<div style='background:#f5f3ee;color:#080808;font-size:32px;font-weight:900;letter-spacing:10px;text-align:center;padding:18px;margin:20px 0;font-family:monospace;'>" + otp + "</div>"
                    + "<p style='font-size:12px;color:#92928f;'>Kode ini berlaku selama <strong>10 menit</strong>. Abaikan email ini jika kamu tidak meminta reset password.</p>"
                    + "</div>";

            String payload = "{"
                    + "\"sender\":{\"name\":\"" + JsonUtil.esc(EnvConfig.getBrevoSenderName()) + "\",\"email\":\"" + JsonUtil.esc(EnvConfig.getBrevoSenderEmail()) + "\"},"
                    + "\"to\":[{\"email\":\"" + JsonUtil.esc(toEmail) + "\",\"name\":\"" + JsonUtil.esc(toName) + "\"}],"
                    + "\"subject\":\"Kode OTP Reset Password GigsHub: " + otp + "\","
                    + "\"htmlContent\":\"" + JsonUtil.esc(html) + "\""
                    + "}";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("api-key", EnvConfig.getBrevoApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = EnvConfig.HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return true;
            }
            System.err.println("Brevo API error (" + resp.statusCode() + "): " + resp.body());
            return false;
        } catch (Exception e) {
            System.err.println("Gagal kirim email via Brevo: " + e.getMessage());
            return false;
        }
    }
}
