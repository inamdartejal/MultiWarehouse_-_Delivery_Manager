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
            } else if (method.equals("DELETE")) {
                handleDeleteUser(ex, user);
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

        boolean isManager = "manager".equalsIgnoreCase(user.role);
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (User u : DataStore.users) {
            if (isManager) {
                boolean isOwnWorker = "worker".equalsIgnoreCase(u.role) && user.warehouseId > 0 && u.warehouseId == user.warehouseId;
                boolean isDelivery = "delivery".equalsIgnoreCase(u.role);
                if (!isOwnWorker && !isDelivery) continue;
            }
            if (!first) sb.append(",");
            sb.append(u.toJSON());
            first = false;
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
        String phone = BaseHandler.extract(body, "phone").trim();
        int warehouseId = BaseHandler.extractInt(body, "warehouseId", 0);

        // Permissions: Admin can create staff users; Manager can register worker users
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

        if ("manager".equals(role)) {
            if (warehouseId > 0) {
                model.Warehouse w = DataStore.warehouseMap.get(warehouseId);
                if (w == null) {
                    BaseHandler.sendResponse(ex, 400, "{\"error\":\"Selected warehouse does not exist\"}");
                    return;
                }
                boolean warehouseHasManager = (w.managerId > 0 && DataStore.userMap.get(w.managerId) != null);
                if (!warehouseHasManager) {
                    for (User existing : DataStore.users) {
                        if ("manager".equalsIgnoreCase(existing.role) && existing.warehouseId == warehouseId) {
                            warehouseHasManager = true;
                            break;
                        }
                    }
                }
                if (warehouseHasManager) {
                    BaseHandler.sendResponse(ex, 400, "{\"error\":\"Selected warehouse already has an assigned manager (1 manager per warehouse)\"}");
                    return;
                }
            } else {
                warehouseId = 0; // Unassigned manager
            }
        } else if ("worker".equals(role)) {
            if (isManagerCreatingWorker) {
                warehouseId = (user.warehouseId > 0) ? user.warehouseId : 1;
            } else if (warehouseId > 0 && DataStore.warehouseMap.get(warehouseId) == null) {
                BaseHandler.sendResponse(ex, 400, "{\"error\":\"Selected warehouse does not exist\"}");
                return;
            } else if (warehouseId <= 0) {
                warehouseId = 0;
            }
        } else {
            warehouseId = Math.max(0, warehouseId);
        }

        User newUser = new User(DataStore.nextUserId++, name, email, password, role, warehouseId, phone);
        DataStore.users.add(newUser);
        DataStore.userMap.put(newUser.id, newUser);
        DataStore.saveUsers();

        // Sync 1-to-1 manager assignment on Warehouse
        if ("manager".equals(role) && warehouseId > 0) {
            model.Warehouse w = DataStore.warehouseMap.get(warehouseId);
            if (w != null) {
                w.managerId = newUser.id;
                DataStore.saveWarehouses();
            }
        }

        BaseHandler.sendResponse(ex, 201, newUser.toJSON());
    }

    private void handleDeleteUser(HttpExchange ex, User user) throws IOException {
        int id = BaseHandler.extractId(ex.getRequestURI().getPath());
        User target = DataStore.userMap.get(id);
        if (target == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"User not found\"}");
            return;
        }

        boolean isAdmin = "admin".equalsIgnoreCase(user.role);
        boolean isManagerDeletingWorker = "manager".equalsIgnoreCase(user.role)
            && "worker".equalsIgnoreCase(target.role)
            && (user.warehouseId <= 0 || target.warehouseId == user.warehouseId);

        if (!isAdmin && !isManagerDeletingWorker) {
            BaseHandler.sendResponse(ex, 403,
                "{\"error\":\"Forbidden: Only Admin can delete users, or Manager can delete workers in their warehouse\"}");
            return;
        }

        if (target.id == user.id) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"You cannot delete your own active account\"}");
            return;
        }

        // Unassign warehouse if deleting a manager
        if ("manager".equalsIgnoreCase(target.role)) {
            boolean whChanged = false;
            for (model.Warehouse w : DataStore.warehouses) {
                if (w.managerId == target.id) {
                    w.managerId = 0;
                    whChanged = true;
                }
            }
            if (whChanged) DataStore.saveWarehouses();
        }

        DataStore.sessions.entrySet().removeIf(entry -> entry.getValue() == target.id);
        DataStore.saveSessions();
        DataStore.users.removeIf(u -> u.id == target.id);
        DataStore.userMap.remove(target.id);
        DataStore.saveUsers();

        BaseHandler.sendResponse(ex, 200, "{\"message\":\"User deleted successfully\"}");
    }
}
