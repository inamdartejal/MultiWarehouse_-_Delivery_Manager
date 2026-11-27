package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.Delivery;
import model.Order;
import model.User;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DeliveryHandler implements HttpHandler {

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
                handleGetDeliveries(ex, user);
            } else if (method.equals("POST")) {
                handleCreateDelivery(ex, user);
            } else if (method.equals("PUT")) {
                handleUpdateDeliveryStatus(ex, user, path);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private void handleGetDeliveries(HttpExchange ex, User user) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;

        if ("delivery".equalsIgnoreCase(user.role)) {
            for (Delivery d : DataStore.deliveries) {
                if (d.partnerId == user.id) {
                    if (!first) sb.append(",");
                    sb.append(d.toJSON());
                    first = false;
                }
            }
        } else {
            // Manager or admin sees all
            for (Delivery d : DataStore.deliveries) {
                if (!first) sb.append(",");
                sb.append(d.toJSON());
                first = false;
            }
        }

        sb.append("]");
        BaseHandler.sendResponse(ex, 200, sb.toString());
    }

    private void handleCreateDelivery(HttpExchange ex, User user) throws IOException {
        if (!"manager".equalsIgnoreCase(user.role) && !"admin".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Managers only\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        int orderId = BaseHandler.extractInt(body, "orderId", -1);
        int partnerId = BaseHandler.extractInt(body, "partnerId", -1);

        if (orderId <= 0 || partnerId <= 0) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Valid orderId and partnerId are required\"}");
            return;
        }

        String assignedAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        Delivery d = new Delivery(DataStore.nextDeliveryId++, orderId, partnerId, "REQUESTED", assignedAt, "");
        DataStore.deliveries.add(d);
        DataStore.deliveryMap.put(d.id, d);

        Order o = DataStore.orderMap.get(orderId);
        if (o != null) {
            o.status = "DELIVERY_REQUESTED";
            DataStore.saveOrders();
        }

        DataStore.saveDeliveries();
        BaseHandler.sendResponse(ex, 201, d.toJSON());
    }

    private void handleUpdateDeliveryStatus(HttpExchange ex, User user, String path) throws IOException {
        int id = BaseHandler.extractId(path);
        Delivery d = DataStore.deliveryMap.get(id);
        if (d == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Delivery not found\"}");
            return;
        }

        if (!"manager".equalsIgnoreCase(user.role) && !"admin".equalsIgnoreCase(user.role) && d.partnerId != user.id) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Not assigned to this delivery\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        String newStatus = BaseHandler.extract(body, "status").trim().toUpperCase();
        String paymentMode = BaseHandler.extract(body, "paymentMode").trim();

        if (newStatus.isEmpty() && paymentMode.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Status or paymentMode is required\"}");
            return;
        }

        Order ord = DataStore.orderMap.get(d.orderId);

        if (!paymentMode.isEmpty() && ord != null) {
            ord.paymentMode = paymentMode;
            DataStore.saveOrders();
        }

        if (!newStatus.isEmpty()) {
            d.status = newStatus;
            if (ord != null) {
                if ("DELIVERED".equalsIgnoreCase(newStatus)) {
                    d.deliveredAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                    ord.status = "DELIVERED";
                } else if ("REJECTED".equalsIgnoreCase(newStatus)) {
                    ord.status = "DISPATCHED";
                } else {
                    // ACCEPTED, ASSIGNED, IN_TRANSIT
                    ord.status = "OUT_FOR_DELIVERY";
                }
                DataStore.saveOrders();
            }
            DataStore.saveDeliveries();
        }

        BaseHandler.sendResponse(ex, 200, d.toJSON());
    }
}
