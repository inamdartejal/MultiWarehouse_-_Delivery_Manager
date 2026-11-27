package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.Order;
import model.Product;
import model.Task;
import model.Delivery;
import model.User;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

public class OrderHandler implements HttpHandler {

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
                handleGetOrders(ex, user);
            } else if (method.equals("POST")) {
                handleCreateOrder(ex, user);
            } else if (method.equals("PUT")) {
                handleUpdateOrderStatus(ex, user, path);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private static String escapeJSON(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private String toEnrichedJSON(Order o) {
        User customer = DataStore.userMap.get(o.customerId);
        Product product = DataStore.productMap.get(o.productId);
        String customerName = (customer != null) ? customer.name : ("Customer " + o.customerId);
        String productName = (product != null) ? product.name : ("Product " + o.productId);
        double unitPrice = (product != null) ? product.price : 0.0;
        double totalAmount = unitPrice * o.quantity;
        String resolvedPhone = (o.contactPhone != null && !o.contactPhone.trim().isEmpty())
            ? o.contactPhone.trim()
            : ((customer != null && customer.phone != null) ? customer.phone.trim() : "");

        String base = o.toJSON();
        // Inject computed display fields before closing brace
        return base.substring(0, base.length() - 1)
            + ",\"customerName\":\"" + escapeJSON(customerName) + "\""
            + ",\"productName\":\"" + escapeJSON(productName) + "\""
            + ",\"unitPrice\":" + unitPrice
            + ",\"totalAmount\":" + totalAmount
            + ",\"resolvedPhone\":\"" + escapeJSON(resolvedPhone) + "\"}";
    }

    private void handleGetOrders(HttpExchange ex, User user) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;

        if ("customer".equalsIgnoreCase(user.role)) {
            for (Order o : DataStore.orders) {
                if (o.customerId == user.id) {
                    if (!first) sb.append(",");
                    sb.append(toEnrichedJSON(o));
                    first = false;
                }
            }
        } else if ("manager".equalsIgnoreCase(user.role) || "admin".equalsIgnoreCase(user.role)) {
            for (Order o : DataStore.orders) {
                if (!first) sb.append(",");
                sb.append(toEnrichedJSON(o));
                first = false;
            }
        } else if ("worker".equalsIgnoreCase(user.role)) {
            Set<Integer> assignedOrderIds = new HashSet<>();
            for (Task t : DataStore.tasks) {
                if (t.workerId == user.id) {
                    assignedOrderIds.add(t.orderId);
                }
            }
            for (Order o : DataStore.orders) {
                if (assignedOrderIds.contains(o.id)) {
                    if (!first) sb.append(",");
                    sb.append(toEnrichedJSON(o));
                    first = false;
                }
            }
        } else if ("delivery".equalsIgnoreCase(user.role)) {
            Set<Integer> assignedOrderIds = new HashSet<>();
            for (Delivery d : DataStore.deliveries) {
                if (d.partnerId == user.id) {
                    assignedOrderIds.add(d.orderId);
                }
            }
            for (Order o : DataStore.orders) {
                if (assignedOrderIds.contains(o.id)) {
                    if (!first) sb.append(",");
                    sb.append(toEnrichedJSON(o));
                    first = false;
                }
            }
        }

        sb.append("]");
        BaseHandler.sendResponse(ex, 200, sb.toString());
    }

    private void handleCreateOrder(HttpExchange ex, User user) throws IOException {
        if (!"customer".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Customers only\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        int productId = BaseHandler.extractInt(body, "productId", -1);
        int quantity = BaseHandler.extractInt(body, "quantity", 1);
        String deliveryAddress = BaseHandler.extract(body, "deliveryAddress").trim();
        String nearAddress = BaseHandler.extract(body, "nearAddress").trim();
        String paymentMode = BaseHandler.extract(body, "paymentMode").trim();
        String contactPhone = BaseHandler.extract(body, "contactPhone").trim();
        if (paymentMode.isEmpty()) paymentMode = "Cash on Delivery";
        if (contactPhone.isEmpty() && user.phone != null) contactPhone = user.phone.trim();

        if (productId <= 0 || quantity <= 0 || deliveryAddress.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Valid productId, quantity, and deliveryAddress are required\"}");
            return;
        }
        if (contactPhone.isEmpty() || contactPhone.replaceAll("[^0-9]", "").length() < 10) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Valid contact mobile number (at least 10 digits) is required\"}");
            return;
        }

        Product prod = DataStore.productMap.get(productId);
        if (prod == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Product not found\"}");
            return;
        }

        if (prod.stockQty < quantity) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Not enough stock\"}");
            return;
        }

        // Deduct stock
        prod.stockQty -= quantity;

        String createdAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        Order order = new Order(DataStore.nextOrderId++, user.id, productId, quantity, "PENDING",
            deliveryAddress, createdAt, nearAddress, paymentMode, contactPhone);

        DataStore.orders.add(order);
        DataStore.orderMap.put(order.id, order);

        DataStore.saveOrders();
        DataStore.saveProducts();

        BaseHandler.sendResponse(ex, 201, toEnrichedJSON(order));
    }

    private void handleUpdateOrderStatus(HttpExchange ex, User user, String path) throws IOException {
        int id = BaseHandler.extractId(path);
        Order o = DataStore.orderMap.get(id);
        if (o == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Order not found\"}");
            return;
        }

        boolean isManagerOrAdmin = "manager".equalsIgnoreCase(user.role) || "admin".equalsIgnoreCase(user.role);
        boolean isAssignedPartner = false;
        if ("delivery".equalsIgnoreCase(user.role)) {
            for (Delivery d : DataStore.deliveries) {
                if (d.orderId == o.id && d.partnerId == user.id) {
                    isAssignedPartner = true;
                    break;
                }
            }
        }

        if (!isManagerOrAdmin && !isAssignedPartner) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        String status = BaseHandler.extract(body, "status").trim();
        String paymentMode = BaseHandler.extract(body, "paymentMode").trim();

        if (status.isEmpty() && paymentMode.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Status or paymentMode is required\"}");
            return;
        }

        if (!status.isEmpty()) {
            if (!isManagerOrAdmin) {
                BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Manager or Admin only for order status\"}");
                return;
            }
            o.status = status;
        }

        if (!paymentMode.isEmpty()) {
            o.paymentMode = paymentMode;
        }

        DataStore.saveOrders();
        BaseHandler.sendResponse(ex, 200, toEnrichedJSON(o));
    }
}
