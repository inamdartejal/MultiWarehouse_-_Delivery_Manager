package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.User;
import java.io.IOException;

public class AdminHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (BaseHandler.handleOptions(ex)) return;

        String method = ex.getRequestMethod().toUpperCase();
        String token = BaseHandler.getToken(ex);
        User user = DataStore.getUserFromToken(token);

        if (user == null) {
            BaseHandler.sendResponse(ex, 401, "{\"error\":\"Unauthorized\"}");
            return;
        }

        try {
            if (method.equals("GET")) {
                handleGetUsers(ex, user);
            } else if (method.equals("POST")) {
                handleCreateUser(ex, user);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private void handleGetUsers(HttpExchange ex, User user) throws IOException {
        // Admin or Manager can view users list (needed by Manager to assign tasks/deliveries/review workers)
        if (!"admin".equalsIgnoreCase(user.role) && !"manager".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Admin or Manager only\"}");
            return;
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < DataStore.users.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(DataStore.users.get(i).toJSON());
        }
        sb.append("]");
        BaseHandler.sendResponse(ex, 200, sb.toString());
    }

    private void handleCreateUser(HttpExchange ex, User user) throws IOException {
        String body = BaseHandler.readBody(ex);
        String name = BaseHandler.extract(body, "name").trim();
        String email = BaseHandler.extract(body, "email").trim();
        String password = BaseHandler.extract(body, "password").trim();
        String role = BaseHandler.extract(body, "role").trim().toLowerCase();
        int warehouseId = BaseHandler.extractInt(body, "warehouseId", 1);

        // Permissions: Admin can create any user; Manager can register worker users
        boolean isAdmin = "admin".equalsIgnoreCase(user.role);
        boolean isManagerCreatingWorker = "manager".equalsIgnoreCase(user.role) && "worker".equalsIgnoreCase(role);

        if (!isAdmin && !isManagerCreatingWorker) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Admin only, or Manager registering workers\"}");
            return;
        }

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || role.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"All fields (name, email, password, role) are required\"}");
            return;
        }

        if ("customer".equals(role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Customers must register directly on the website\"}");
            return;
        }

        // Validate staff role
        if (!role.equals("admin") && !role.equals("manager") && !role.equals("worker") &&
            !role.equals("delivery")) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Invalid role. Must be admin, manager, worker, or delivery\"}");
            return;
        }

        // Email uniqueness check
        for (User u : DataStore.users) {
            if (u.email.equalsIgnoreCase(email)) {
                BaseHandler.sendResponse(ex, 400, "{\"error\":\"Email already exists\"}");
                return;
            }
        }

        User newUser = new User(DataStore.nextUserId++, name, email, password, role, warehouseId);
        DataStore.users.add(newUser);
        DataStore.userMap.put(newUser.id, newUser);
        DataStore.saveUsers();

        BaseHandler.sendResponse(ex, 201, newUser.toJSON());
    }
}
