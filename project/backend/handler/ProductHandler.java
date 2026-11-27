package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.Product;
import model.User;
import java.io.IOException;

public class ProductHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (BaseHandler.handleOptions(ex)) return;

        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod().toUpperCase();

        if (path.endsWith("/public/catalog") && method.equals("GET")) {
            handlePublicCatalog(ex);
            return;
        }

        String token = BaseHandler.getToken(ex);
        User user = DataStore.getUserFromToken(token);

        if (user == null) {
            BaseHandler.sendResponse(ex, 401, "{\"error\":\"Unauthorized\"}");
            return;
        }

        try {
            if (method.equals("GET")) {
                handleGetProducts(ex);
            } else if (method.equals("POST")) {
                handleCreateProduct(ex, user);
            } else if (method.equals("PUT")) {
                handleUpdateProduct(ex, user, path);
            } else if (method.equals("DELETE")) {
                handleDeleteProduct(ex, user, path);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private void handlePublicCatalog(HttpExchange ex) throws IOException {
        StringBuilder prodSb = new StringBuilder("[");
        for (int i = 0; i < DataStore.products.size(); i++) {
            if (i > 0) prodSb.append(",");
            prodSb.append(DataStore.products.get(i).toJSON());
        }
        prodSb.append("]");

        StringBuilder whSb = new StringBuilder("[");
        for (int i = 0; i < DataStore.warehouses.size(); i++) {
            model.Warehouse w = DataStore.warehouses.get(i);
            if (i > 0) whSb.append(",");
            whSb.append("{\"id\":").append(w.id)
                .append(",\"name\":\"").append(escapeJSON(w.name)).append("\"")
                .append(",\"location\":\"").append(escapeJSON(w.location)).append("\"}");
        }
        whSb.append("]");

        String json = "{\"products\":" + prodSb.toString() + ",\"warehouses\":" + whSb.toString() + "}";
        BaseHandler.sendResponse(ex, 200, json);
    }

    private static String escapeJSON(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private void handleGetProducts(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < DataStore.products.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(DataStore.products.get(i).toJSON());
        }
        sb.append("]");
        BaseHandler.sendResponse(ex, 200, sb.toString());
    }

    private void handleCreateProduct(HttpExchange ex, User user) throws IOException {
        if (!"admin".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Admin only\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        String name = BaseHandler.extract(body, "name").trim();
        double price = BaseHandler.extractDouble(body, "price", 0.0);
        int stockQty = 0; // New products start at 0 stock until warehouse manager receives inventory
        int warehouseId = BaseHandler.extractInt(body, "warehouseId", 1);
        String category = BaseHandler.extract(body, "category").trim();
        String imageUrl = BaseHandler.extract(body, "imageUrl").trim();
        String description = BaseHandler.extract(body, "description").trim();

        if (name.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Product name is required\"}");
            return;
        }

        Product p = new Product(DataStore.nextProductId++, name, price, stockQty, warehouseId, category, imageUrl, description);
        DataStore.products.add(p);
        DataStore.productMap.put(p.id, p);
        DataStore.saveProducts();

        BaseHandler.sendResponse(ex, 201, p.toJSON());
    }

    private void handleUpdateProduct(HttpExchange ex, User user, String path) throws IOException {
        boolean isAdmin = "admin".equalsIgnoreCase(user.role);
        boolean isManager = "manager".equalsIgnoreCase(user.role);
        if (!isAdmin && !isManager) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Admin or Manager only\"}");
            return;
        }

        int id = BaseHandler.extractId(path);
        Product p = DataStore.productMap.get(id);
        if (p == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Product not found\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);

        if (isManager) {
            if (p.warehouseId != user.warehouseId) {
                BaseHandler.sendResponse(ex, 403,
                    "{\"error\":\"Forbidden: You can only update stock for products in your assigned warehouse "
                    + user.warehouseId + "\"}");
                return;
            }

            String recStr = BaseHandler.extract(body, "receivedQty").trim();
            int receivedQty = 0;
            try {
                if (!recStr.isEmpty()) receivedQty = Integer.parseInt(recStr);
            } catch (Exception ignored) {}

            if (receivedQty <= 0) {
                BaseHandler.sendResponse(ex, 400,
                    "{\"error\":\"Valid positive receivedQty is required. Managers can only add received quantity; stock is reduced automatically by orders.\"}");
                return;
            }

            p.stockQty += receivedQty;
            DataStore.saveProducts();
            BaseHandler.sendResponse(ex, 200, p.toJSON());
            return;
        }

        // Admin retains full edit authority across all fields and warehouses
        String name = BaseHandler.extract(body, "name").trim();
        if (!name.isEmpty()) p.name = name;

        String category = BaseHandler.extract(body, "category").trim();
        if (!category.isEmpty()) p.category = category;

        String recStr = BaseHandler.extract(body, "receivedQty").trim();
        if (!recStr.isEmpty()) {
            try {
                int receivedQty = Integer.parseInt(recStr);
                if (receivedQty > 0) p.stockQty += receivedQty;
            } catch (Exception ignored) {}
        }

        String stockStr = BaseHandler.extract(body, "stockQty");
        if (!stockStr.isEmpty()) {
            try { p.stockQty = Integer.parseInt(stockStr); } catch (Exception ignored) {}
        }

        String priceStr = BaseHandler.extract(body, "price");
        if (!priceStr.isEmpty()) {
            try { p.price = Double.parseDouble(priceStr); } catch (Exception ignored) {}
        }

        String whStr = BaseHandler.extract(body, "warehouseId");
        if (!whStr.isEmpty()) {
            try { p.warehouseId = Integer.parseInt(whStr); } catch (Exception ignored) {}
        }

        if (body.contains("\"imageUrl\"")) {
            p.imageUrl = BaseHandler.extract(body, "imageUrl").trim();
        }
        if (body.contains("\"description\"")) {
            p.description = BaseHandler.extract(body, "description").trim();
        }

        DataStore.saveProducts();
        BaseHandler.sendResponse(ex, 200, p.toJSON());
    }

    private void handleDeleteProduct(HttpExchange ex, User user, String path) throws IOException {
        if (!"admin".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Admin only\"}");
            return;
        }

        int id = BaseHandler.extractId(path);
        Product p = DataStore.productMap.get(id);
        if (p == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Product not found\"}");
            return;
        }

        DataStore.products.removeIf(prod -> prod.id == id);
        DataStore.productMap.remove(id);
        DataStore.saveProducts();

        BaseHandler.sendResponse(ex, 200, "{\"message\":\"Product deleted successfully\"}");
    }
}
