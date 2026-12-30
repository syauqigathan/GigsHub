package util;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Konfigurasi terpusat GigsHub yang membaca Environment Variables dan file .env lokal.
 * Dipakai bersama oleh seluruh Servlet dan JSP.
 */
public class EnvConfig {

    private static final Map<String, String> ENV = new HashMap<>();
    static {
        loadFromPath(Paths.get(".env"));
    }
    public static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public static synchronized void loadFromPath(Path envFile) {
        if (envFile == null || !Files.exists(envFile)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq > 0) {
                    String k = trimmed.substring(0, eq).trim();
                    String v = trimmed.substring(eq + 1).trim();
                    if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                        v = v.substring(1, v.length() - 1);
                    }
                    ENV.put(k, v);
                }
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca .env: " + e.getMessage());
        }
    }

    public static String get(String key, String fallback) {
        String sys = System.getenv(key);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String fileVal = ENV.get(key);
        if (fileVal != null && !fileVal.isBlank()) {
            return fileVal.trim();
        }
        return fallback;
    }

    public static int getPort() {
        return JsonUtil.parseIntSafe(get("PORT", "8080"), 8080);
    }

    public static String getAdminSecretCode() {
        return get("ADMIN_SECRET_CODE", "ADM-999");
    }

    public static boolean isMidtransProduction() {
        return "true".equalsIgnoreCase(get("MIDTRANS_IS_PRODUCTION", "false"));
    }

    public static String getMidtransServerKey() {
        return get("MIDTRANS_SERVER_KEY", "");
    }

    public static String getMidtransClientKey() {
        return get("MIDTRANS_CLIENT_KEY", "");
    }

    public static String getMidtransSignatureKey() {
        return get("MIDTRANS_SIGNATURE_KEY", "");
    }

    public static String getMidtransSnapApi() {
        return isMidtransProduction()
                ? "https://app.midtrans.com/snap/v1/transactions"
                : "https://app.sandbox.midtrans.com/snap/v1/transactions";
    }

    public static String getMidtransSnapJs() {
        return isMidtransProduction()
                ? "https://app.midtrans.com/snap/snap.js"
                : "https://app.sandbox.midtrans.com/snap/snap.js";
    }

    public static String getMidtransCoreApi() {
        return isMidtransProduction()
                ? "https://api.midtrans.com/v2"
                : "https://api.sandbox.midtrans.com/v2";
    }

    public static boolean isMidtransConfigured() {
        String sk = getMidtransServerKey();
        String ck = getMidtransClientKey();
        return !sk.isBlank() && !sk.contains("ISI_SERVER_KEY")
                && !ck.isBlank() && !ck.contains("ISI_CLIENT_KEY");
    }

    public static String midtransAuthHeader() {
        String raw = getMidtransServerKey() + ":";
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static String getBrevoApiKey() {
        return get("BREVO_API_KEY", "");
    }

    public static String getBrevoSenderEmail() {
        return get("BREVO_SENDER_EMAIL", "");
    }

    public static String getBrevoSenderName() {
        return get("BREVO_SENDER_NAME", "GigsHub");
    }

    public static boolean isBrevoConfigured() {
        return !getBrevoApiKey().isBlank() && !getBrevoSenderEmail().isBlank();
    }

    public static String sha512Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-512");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
