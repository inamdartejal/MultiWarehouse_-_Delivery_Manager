package model;

public class Delivery {
    public int id, orderId, partnerId;
    public String status, assignedAt, deliveredAt;

    public Delivery(int id, int orderId, int partnerId, String status) {
        this(id, orderId, partnerId, status, "", "");
    }

    public Delivery(int id, int orderId, int partnerId, String status, String assignedAt, String deliveredAt) {
        this.id = id;
        this.orderId = orderId;
        this.partnerId = partnerId;
        this.status = status;
        this.assignedAt = (assignedAt != null) ? assignedAt : "";
        this.deliveredAt = (deliveredAt != null) ? deliveredAt : "";
    }

    public String toCSV() {
        return id + "," + orderId + "," + partnerId + "," + status
            + "," + escape(assignedAt) + "," + escape(deliveredAt);
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"orderId\":" + orderId + ",\"partnerId\":" + partnerId
            + ",\"status\":\"" + escape(status)
            + "\",\"assignedAt\":\"" + escape(assignedAt)
            + "\",\"deliveredAt\":\"" + escape(deliveredAt) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace(",", " ");
    }

    public static Delivery fromCSV(String line) {
        String[] p = line.split(",", -1);
        if (p.length < 4) return null;
        try {
            int id = Integer.parseInt(p[0].trim());
            int orderId = Integer.parseInt(p[1].trim());
            int partnerId = Integer.parseInt(p[2].trim());
            String status = p[3].trim();
            String assignedAt = (p.length > 4) ? p[4].trim() : "";
            String deliveredAt = (p.length > 5) ? p[5].trim() : "";
            return new Delivery(id, orderId, partnerId, status, assignedAt, deliveredAt);
        } catch (Exception e) {
            return null;
        }
    }
}
