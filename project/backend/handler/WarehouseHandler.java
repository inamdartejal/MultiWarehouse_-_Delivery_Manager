package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.User;
import model.Warehouse;
import java.io.IOException;

public class WarehouseHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (BaseHandler.handleOptions(ex)) return;

        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod().toUpperCase();
        String token = BaseHandler.getToken(ex);
        User user = DataStore.getUserFromToken(token);

        if (user == null) {
            BaseHandler.sendResponse(ex, 401, "{\"error\":\"Unauthorized\"}");
            return;
        }

        try {
            if (method.equals("GET")) {
                handleGetWarehouses(ex);
            } else if (method.equals("POST")) {
                handleCreateWarehouse(ex, user);
            } else if (method.equals("DELETE")) {
                handleDeleteWarehouse(ex, user, path);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private void handleGetWarehouses(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < DataStore.warehouses.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(DataStore.warehouses.get(i).toJSON());
        }
        sb.append("]");
        BaseHandler.sendResponse(ex, 200, sb.toString());
    }

    private void handleCreateWarehouse(HttpExchange ex, User user) throws IOException {
        if (!"admin".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Admin only\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        String name = BaseHandler.extract(body, "name").trim();
        String location = BaseHandler.extract(body, "location").trim();
        int managerId = BaseHandler.extractInt(body, "managerId", 0);

        if (name.isEmpty() || location.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Name and location are required\"}");
            return;
        }

        User assignedManager = null;
        if (managerId > 0) {
            assignedManager = DataStore.userMap.get(managerId);
            if (assignedManager == null || !"manager".equalsIgnoreCase(assignedManager.role)) {
                BaseHandler.sendResponse(ex, 400, "{\"error\":\"Selected user is not a valid Manager\"}");
                return;
            }
            // Enforce 1-to-1 constraint: manager can only be assigned to one warehouse
            boolean managerBusy = (assignedManager.warehouseId > 0 && DataStore.warehouseMap.containsKey(assignedManager.warehouseId));
            if (!managerBusy) {
                for (Warehouse existing : DataStore.warehouses) {
                    if (existing.managerId == managerId) {
                        managerBusy = true;
                        break;
                    }
                }
            }
            if (managerBusy) {
                BaseHandler.sendResponse(ex, 400, "{\"error\":\"Selected manager is already assigned to another warehouse (1 warehouse per manager)\"}");
                return;
            }
        } else {
            managerId = 0; // Unassigned warehouse
        }

        Warehouse w = new Warehouse(DataStore.nextWarehouseId++, name, location, managerId);
        DataStore.warehouses.add(w);
        DataStore.warehouseMap.put(w.id, w);
        DataStore.saveWarehouses();

        if (assignedManager != null) {
            assignedManager.warehouseId = w.id;
            DataStore.saveUsers();
        }

        BaseHandler.sendResponse(ex, 201, w.toJSON());
    }

    private void handleDeleteWarehouse(HttpExchange ex, User user, String path) throws IOException {
        if (!"admin".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Admin only\"}");
            return;
        }

        int id = BaseHandler.extractId(path);
        Warehouse w = DataStore.warehouseMap.get(id);
        if (w == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Warehouse not found\"}");
            return;
        }

        for (model.Product p : DataStore.products) {
            if (p.warehouseId == id) {
                BaseHandler.sendResponse(ex, 400,
                    "{\"error\":\"Cannot delete warehouse while products are still assigned to it. Delete or move its products first.\"}");
                return;
            }
        }

        boolean usersChanged = false;
        for (User u : DataStore.users) {
            if (u.warehouseId == id) {
                u.warehouseId = 0;
                usersChanged = true;
            }
        }
        if (usersChanged) DataStore.saveUsers();

        DataStore.warehouses.removeIf(wh -> wh.id == id);
        DataStore.warehouseMap.remove(id);
        DataStore.saveWarehouses();

        BaseHandler.sendResponse(ex, 200, "{\"message\":\"Warehouse deleted successfully\"}");
    }
}
