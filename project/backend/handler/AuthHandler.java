package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.User;
import java.io.IOException;
import java.util.UUID;

public class AuthHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (BaseHandler.handleOptions(ex)) return;

        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod().toUpperCase();

        try {
            if (path.endsWith("/login") && method.equals("POST")) {
                handleLogin(ex);
            } else if (path.endsWith("/register") && method.equals("POST")) {
                handleRegister(ex);
            } else if (path.endsWith("/logout") && method.equals("POST")) {
                handleLogout(ex);
            } else if (path.endsWith("/me") && method.equals("GET")) {
                handleMe(ex);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private void handleLogin(HttpExchange ex) throws IOException {
        String body = BaseHandler.readBody(ex);
        String email = BaseHandler.extract(body, "email").trim();
        String password = BaseHandler.extract(body, "password").trim();

        User matched = null;
        for (User u : DataStore.users) {
            if (u.email.equalsIgnoreCase(email) && u.password.equals(password)) {
                matched = u;
                break;
            }
        }

        if (matched != null) {
            String token = UUID.randomUUID().toString();
            DataStore.sessions.put(token, matched.id);
            DataStore.saveSessions();
            String json = buildAuthJSON(token, matched);
            BaseHandler.sendResponse(ex, 200, json);
        } else {
            BaseHandler.sendResponse(ex, 401, "{\"error\":\"Invalid email or password\"}");
        }
    }

    private void handleRegister(HttpExchange ex) throws IOException {
        String body = BaseHandler.readBody(ex);
        String name = BaseHandler.extract(body, "name").trim();
        String email = BaseHandler.extract(body, "email").trim();
        String password = BaseHandler.extract(body, "password").trim();
        String phone = BaseHandler.extract(body, "phone").trim();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || phone.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Name, email, mobile number, and password are required\"}");
            return;
        }
        if (name.contains(",") || email.contains(",") || password.contains(",") || phone.contains(",")) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Commas are not allowed in registration fields\"}");
            return;
        }
        if (!email.contains("@") || !email.contains(".")) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Please provide a valid email address\"}");
            return;
        }
        String digitsOnly = phone.replaceAll("[^0-9]", "");
        if (digitsOnly.length() < 10) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Please provide a valid mobile number (at least 10 digits)\"}");
            return;
        }
        if (password.length() < 4) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Password must be at least 4 characters\"}");
            return;
        }

        for (User u : DataStore.users) {
            if (u.email.equalsIgnoreCase(email)) {
                BaseHandler.sendResponse(ex, 400, "{\"error\":\"An account with this email already exists\"}");
                return;
            }
        }

        // Public self-registration always creates a customer account
        User newUser = new User(DataStore.nextUserId++, name, email, password, "customer", 1, phone);
        DataStore.users.add(newUser);
        DataStore.userMap.put(newUser.id, newUser);
        DataStore.saveUsers();

        String token = UUID.randomUUID().toString();
        DataStore.sessions.put(token, newUser.id);
        DataStore.saveSessions();
        BaseHandler.sendResponse(ex, 201, buildAuthJSON(token, newUser));
    }

    private static String buildAuthJSON(String token, User u) {
        return "{\"token\":\"" + escape(token) + "\",\"userId\":" + u.id
            + ",\"name\":\"" + escape(u.name) + "\",\"email\":\"" + escape(u.email)
            + "\",\"role\":\"" + escape(u.role) + "\",\"warehouseId\":" + u.warehouseId
            + ",\"phone\":\"" + escape(u.phone) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private void handleLogout(HttpExchange ex) throws IOException {
        String token = BaseHandler.getToken(ex);
        if (token != null) {
            DataStore.sessions.remove(token);
            DataStore.saveSessions();
        }
        BaseHandler.sendResponse(ex, 200, "{\"message\":\"Logged out\"}");
    }

    private void handleMe(HttpExchange ex) throws IOException {
        String token = BaseHandler.getToken(ex);
        User user = DataStore.getUserFromToken(token);
        if (user == null) {
            BaseHandler.sendResponse(ex, 401, "{\"error\":\"Unauthorized\"}");
            return;
        }
        BaseHandler.sendResponse(ex, 200, user.toJSON());
    }
}
