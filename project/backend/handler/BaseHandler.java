package handler;

import com.sun.net.httpserver.*;
import java.io.*;

public class BaseHandler {

    // Send a JSON response
    public static void sendResponse(HttpExchange ex, int code, String json) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        setCORSHeaders(ex);
        byte[] bytes = json.getBytes("UTF-8");
        ex.sendResponseHeaders(code, bytes.length);
        OutputStream os = ex.getResponseBody();
        os.write(bytes);
        os.close();
    }

    // Set CORS headers so browser does not block fetch() calls
    public static void setCORSHeaders(HttpExchange ex) {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    // Handle preflight OPTIONS request (browser sends this before every POST/PUT)
    public static boolean handleOptions(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            setCORSHeaders(ex);
            ex.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    // Read request body as a String
    public static String readBody(HttpExchange ex) throws IOException {
        InputStream is = ex.getRequestBody();
        return new String(is.readAllBytes(), "UTF-8");
    }

    // Get the Authorization token from the request header
    public static String getToken(HttpExchange ex) {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth == null)
            return null;
        return auth.replace("Bearer ", "").trim();
    }

    // Parse a JSON string value: extract(body, "email") from {"email":"a@b.com"}
    public static String extract(String json, String key) {
        if (json == null)
            return "";
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        while (idx != -1) {
            int afterKey = idx + search.length();
            while (afterKey < json.length() && Character.isWhitespace(json.charAt(afterKey))) {
                afterKey++;
            }
            if (afterKey < json.length() && json.charAt(afterKey) == ':') {
                String rest = json.substring(afterKey + 1).trim();
                if (rest.startsWith("\"")) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 1; i < rest.length(); i++) {
                        char c = rest.charAt(i);
                        if (c == '\\' && i + 1 < rest.length()) {
                            char next = rest.charAt(i + 1);
                            if (next == 'n') sb.append('\n');
                            else if (next == 'r') sb.append('\r');
                            else if (next == 't') sb.append('\t');
                            else sb.append(next);
                            i++;
                        } else if (c == '"') {
                            return sb.toString();
                        } else {
                            sb.append(c);
                        }
                    }
                    return "";
                } else {
                    int end = rest.length();
                    int commaIdx = rest.indexOf(",");
                    int braceIdx = rest.indexOf("}");
                    if (commaIdx != -1 && commaIdx < end)
                        end = commaIdx;
                    if (braceIdx != -1 && braceIdx < end)
                        end = braceIdx;
                    String val = rest.substring(0, end).trim();
                    return "null".equals(val) ? "" : val;
                }
            }
            idx = json.indexOf(search, idx + search.length());
        }
        return "";
    }

    public static int extractInt(String json, String key, int def) {
        try {
            String val = extract(json, key);
            return Integer.parseInt(val);
        } catch (Exception e) {
            return def;
        }
    }

    public static double extractDouble(String json, String key, double def) {
        try {
            String val = extract(json, key);
            return Double.parseDouble(val);
        } catch (Exception e) {
            return def;
        }
    }

    // Extract the last integer ID from path: /api/orders/5 → 5 or
    // /api/orders/5/status → 5
    public static int extractId(String path) {
        try {
            String[] parts = path.split("/");
            for (int i = parts.length - 1; i >= 0; i--) {
                if (!parts[i].isEmpty()) {
                    try {
                        return Integer.parseInt(parts[i]);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Exception e) {
        }
        return -1;
    }
}
