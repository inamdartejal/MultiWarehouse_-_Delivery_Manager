package model;

public class Task {
    public int id, orderId, workerId;
    public String type, status;

    public Task(int id, int orderId, int workerId, String type, String status) {
        this.id = id;
        this.orderId = orderId;
        this.workerId = workerId;
        this.type = type;
        this.status = status;
    }

    public String toCSV() {
        return id + "," + orderId + "," + workerId + "," + type + "," + status;
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"orderId\":" + orderId + ",\"workerId\":" + workerId
            + ",\"type\":\"" + escape(type) + "\",\"status\":\"" + escape(status) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
