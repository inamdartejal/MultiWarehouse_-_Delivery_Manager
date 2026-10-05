package model;

public class Delivery {
    public int id, orderId, partnerId;
    public String status;

    public Delivery(int id, int orderId, int partnerId, String status) {
        this.id = id;
        this.orderId = orderId;
        this.partnerId = partnerId;
        this.status = status;
    }

    public String toCSV() {
        return id + "," + orderId + "," + partnerId + "," + status;
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"orderId\":" + orderId + ",\"partnerId\":" + partnerId
            + ",\"status\":\"" + escape(status) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
