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
        int managerId = BaseHandler.extractInt(body, "managerId", user.id);

        if (name.isEmpty() || location.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Name and location are required\"}");
            return;
        }

        Warehouse w = new Warehouse(DataStore.nextWarehouseId++, name, location, managerId);
        DataStore.warehouses.add(w);
        DataStore.warehouseMap.put(w.id, w);
        DataStore.saveWarehouses();

        BaseHandler.sendResponse(ex, 201, w.toJSON());
    }
}
