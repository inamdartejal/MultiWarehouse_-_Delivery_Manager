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
            String json = "{\"token\":\"" + token + "\",\"userId\":" + matched.id
                + ",\"name\":\"" + matched.name + "\",\"email\":\"" + matched.email
                + "\",\"role\":\"" + matched.role + "\",\"warehouseId\":" + matched.warehouseId + "}";
            BaseHandler.sendResponse(ex, 200, json);
        } else {
            BaseHandler.sendResponse(ex, 401, "{\"error\":\"Invalid email or password\"}");
        }
    }

    private void handleLogout(HttpExchange ex) throws IOException {
        String token = BaseHandler.getToken(ex);
        if (token != null) {
            DataStore.sessions.remove(token);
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
