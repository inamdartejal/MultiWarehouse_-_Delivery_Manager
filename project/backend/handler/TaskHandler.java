package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.Order;
import model.Task;
import model.User;
import java.io.IOException;

public class TaskHandler implements HttpHandler {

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
                handleGetTasks(ex, user);
            } else if (method.equals("POST")) {
                handleCreateTask(ex, user);
            } else if (method.equals("PUT")) {
                handleUpdateTaskStatus(ex, user, path);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private void handleGetTasks(HttpExchange ex, User user) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;

        for (Task t : DataStore.tasks) {
            if ("worker".equalsIgnoreCase(user.role) && t.workerId != user.id) {
                continue;
            }
            if (!first) sb.append(",");
            sb.append(t.toJSON());
            first = false;
        }

        sb.append("]");
        BaseHandler.sendResponse(ex, 200, sb.toString());
    }

    private void handleCreateTask(HttpExchange ex, User user) throws IOException {
        if (!"manager".equalsIgnoreCase(user.role) && !"admin".equalsIgnoreCase(user.role)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Managers only\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        int orderId = BaseHandler.extractInt(body, "orderId", -1);
        int workerId = BaseHandler.extractInt(body, "workerId", -1);
        String notes = BaseHandler.extract(body, "notes").trim();

        if (orderId <= 0 || workerId <= 0) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Valid orderId and workerId are required\"}");
            return;
        }

        User worker = DataStore.userMap.get(workerId);
        if (worker == null || !"worker".equalsIgnoreCase(worker.role)) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Selected user is not a valid worker\"}");
            return;
        }
        if ("manager".equalsIgnoreCase(user.role) && (user.warehouseId <= 0 || worker.warehouseId != user.warehouseId)) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: You can only assign tasks to workers in your assigned warehouse\"}");
            return;
        }

        synchronized (DataStore.orders) {
            Order order = DataStore.orderMap.get(orderId);
            if (order == null) {
                BaseHandler.sendResponse(ex, 404, "{\"error\":\"Order not found\"}");
                return;
            }
            if (!"PENDING".equalsIgnoreCase(order.status)) {
                BaseHandler.sendResponse(ex, 409, "{\"error\":\"Order has already been accepted or is no longer pending\"}");
                return;
            }

            if ("manager".equalsIgnoreCase(user.role)) {
                if (user.warehouseId <= 0) {
                    BaseHandler.sendResponse(ex, 400, "{\"error\":\"You must be assigned to a warehouse to accept orders\"}");
                    return;
                }
                if (order.warehouseId == 0) {
                    // Open multi-warehouse order: first manager to accept claims it and deducts stock from their warehouse
                    model.Product orderedProd = DataStore.productMap.get(order.productId);
                    if (orderedProd == null) {
                        BaseHandler.sendResponse(ex, 404, "{\"error\":\"Ordered product not found\"}");
                        return;
                    }
                    model.Product whProd = null;
                    for (model.Product p : DataStore.products) {
                        if (p.warehouseId == user.warehouseId
                            && p.name.trim().equalsIgnoreCase(orderedProd.name.trim())
                            && p.stockQty >= order.quantity) {
                            whProd = p;
                            break;
                        }
                    }
                    if (whProd == null) {
                        BaseHandler.sendResponse(ex, 400, "{\"error\":\"Your warehouse does not have enough stock to accept this order\"}");
                        return;
                    }
                    whProd.stockQty -= order.quantity;
                    order.productId = whProd.id;
                    order.warehouseId = user.warehouseId;
                    DataStore.saveProducts();
                } else if (order.warehouseId != user.warehouseId) {
                    BaseHandler.sendResponse(ex, 403, "{\"error\":\"This order belongs to another warehouse or was already accepted\"}");
                    return;
                }
            } else if ("admin".equalsIgnoreCase(user.role) && order.warehouseId == 0) {
                model.Product orderedProd = DataStore.productMap.get(order.productId);
                if (orderedProd == null || orderedProd.stockQty < order.quantity) {
                    BaseHandler.sendResponse(ex, 400, "{\"error\":\"Insufficient stock to assign order\"}");
                    return;
                }
                orderedProd.stockQty -= order.quantity;
                order.warehouseId = orderedProd.warehouseId;
                DataStore.saveProducts();
            }

            Task task = new Task(DataStore.nextTaskId++, orderId, workerId, "PENDING", notes);
            DataStore.tasks.add(task);
            DataStore.taskMap.put(task.id, task);
            DataStore.pendingTaskQueue.offer(task.id);

            order.status = "ASSIGNED";
            DataStore.saveOrders();
            DataStore.saveTasks();
            BaseHandler.sendResponse(ex, 201, task.toJSON());
        }
    }

    private void handleUpdateTaskStatus(HttpExchange ex, User user, String path) throws IOException {
        int id = BaseHandler.extractId(path);
        Task task = DataStore.taskMap.get(id);
        if (task == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Task not found\"}");
            return;
        }

        if (!"manager".equalsIgnoreCase(user.role) && !"admin".equalsIgnoreCase(user.role) && task.workerId != user.id) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Not assigned to this task\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        String newStatus = BaseHandler.extract(body, "status").trim().toUpperCase();
        String notes = BaseHandler.extract(body, "notes").trim();

        if (!newStatus.isEmpty()) task.status = newStatus;
        if (!notes.isEmpty()) task.notes = notes;

        Order order = DataStore.orderMap.get(task.orderId);
        if ("DONE".equalsIgnoreCase(task.status)) {
            if (order != null) {
                order.status = "DISPATCHED"; // Order is completed by worker and now ready for delivery
                DataStore.saveOrders();
            }
            DataStore.pendingTaskQueue.remove(task.id);
        } else if ("REJECTED".equalsIgnoreCase(task.status)) {
            if (order != null) {
                order.status = "PENDING"; // Returns order to PENDING so it appears in assign task dropdown again!
                DataStore.saveOrders();
            }
            DataStore.pendingTaskQueue.remove(task.id);
        }

        DataStore.saveTasks();
        BaseHandler.sendResponse(ex, 200, task.toJSON());
    }
}
