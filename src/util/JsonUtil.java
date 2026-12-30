package util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper JSON, request body, HTML escape, dan response untuk seluruh HttpServlet & JSP.
 */
public class JsonUtil {

    public static void setCors(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    public static void sendJson(HttpServletResponse resp, int status, String json) throws IOException {
        setCors(resp);
        resp.setStatus(status);
        resp.setContentType("application/json; charset=UTF-8");
        resp.getOutputStream().write(json.getBytes(StandardCharsets.UTF_8));
    }

    public static String readBody(HttpServletRequest req) throws IOException {
        try (InputStream is = req.getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static Map<String, String> parseFlatJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null) {
            return map;
        }
        String trimmed = json.trim();
        if (trimmed.startsWith("{")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.endsWith("}")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }

        boolean inQuotes = false;
        StringBuilder token = new StringBuilder();
        for (int i = 0; i <= trimmed.length(); i++) {
            char c = (i < trimmed.length()) ? trimmed.charAt(i) : ',';
            if (c == '"' && (i == 0 || trimmed.charAt(i - 1) != '\\')) {
                inQuotes = !inQuotes;
                token.append(c);
            } else if (c == ',' && !inQuotes) {
                String entry = token.toString().trim();
                int colon = entry.indexOf(':');
                if (colon > 0) {
                    String k = stripQuotes(entry.substring(0, colon).trim());
                    String v = stripQuotes(entry.substring(colon + 1).trim());
                    map.put(k, v);
                }
                token.setLength(0);
            } else {
                token.append(c);
            }
        }
        return map;
    }

    private static String stripQuotes(String s) {
        if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
            return s.substring(1, s.length() - 1).replace("\\\"", "\"");
        }
        return "null".equals(s) ? "" : s;
    }

    public static String extractJsonString(String json, String key) {
        if (json == null || json.isEmpty()) {
            return "";
        }
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1).replace("\\\"", "\"").replace("\\/", "/");
        }
        return "";
    }

    public static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    public static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public static double parseDoubleSafe(String s, double fallback) {
        try {
            return (s == null || s.isBlank()) ? fallback : Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static int parseIntSafe(String s, int fallback) {
        try {
            return (s == null || s.isBlank()) ? fallback : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
