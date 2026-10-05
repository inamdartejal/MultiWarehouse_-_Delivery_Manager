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

        if ("worker".equalsIgnoreCase(user.role)) {
            for (Task t : DataStore.tasks) {
                if (t.workerId == user.id) {
                    if (!first) sb.append(",");
                    sb.append(t.toJSON());
                    first = false;
                }
            }
        } else {
            // Manager or admin sees all tasks
            for (Task t : DataStore.tasks) {
                if (!first) sb.append(",");
                sb.append(t.toJSON());
                first = false;
            }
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
        String type = BaseHandler.extract(body, "type").trim().toUpperCase();

        if (orderId <= 0 || workerId <= 0 || type.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Valid orderId, workerId, and type (PICK, PACK, SHIP) are required\"}");
            return;
        }

        Task task = new Task(DataStore.nextTaskId++, orderId, workerId, type, "PENDING");
        DataStore.tasks.add(task);
        DataStore.taskMap.put(task.id, task);
        DataStore.pendingTaskQueue.offer(task.id);

        // If order was PENDING, change to ASSIGNED
        Order order = DataStore.orderMap.get(orderId);
        if (order != null && "PENDING".equalsIgnoreCase(order.status)) {
            order.status = "ASSIGNED";
            DataStore.saveOrders();
        }

        DataStore.saveTasks();
        BaseHandler.sendResponse(ex, 201, task.toJSON());
    }

    private void handleUpdateTaskStatus(HttpExchange ex, User user, String path) throws IOException {
        int id = BaseHandler.extractId(path);
        Task task = DataStore.taskMap.get(id);
        if (task == null) {
            BaseHandler.sendResponse(ex, 404, "{\"error\":\"Task not found\"}");
            return;
        }

        // Must be assigned worker or manager/admin
        if (!"manager".equalsIgnoreCase(user.role) && !"admin".equalsIgnoreCase(user.role) && task.workerId != user.id) {
            BaseHandler.sendResponse(ex, 403, "{\"error\":\"Forbidden: Not assigned to this task\"}");
            return;
        }

        String body = BaseHandler.readBody(ex);
        String newStatus = BaseHandler.extract(body, "status").trim().toUpperCase();
        if (newStatus.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Status is required\"}");
            return;
        }

        task.status = newStatus;

        if ("DONE".equalsIgnoreCase(newStatus)) {
            Order order = DataStore.orderMap.get(task.orderId);
            if ("PACK".equalsIgnoreCase(task.type)) {
                if (order != null) order.status = "PACKED";
            } else if ("SHIP".equalsIgnoreCase(task.type)) {
                if (order != null) order.status = "DISPATCHED";
            }
            DataStore.pendingTaskQueue.remove(task.id);
            if (order != null) DataStore.saveOrders();
        }

        DataStore.saveTasks();
        BaseHandler.sendResponse(ex, 200, task.toJSON());
    }
}
