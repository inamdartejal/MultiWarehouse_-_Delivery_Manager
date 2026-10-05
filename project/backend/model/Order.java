package model;

public class Order {
    public int id, customerId, productId, quantity;
    public String status, deliveryAddress, createdAt;

    public Order(int id, int customerId, int productId, int quantity, String status, String deliveryAddress, String createdAt) {
        this.id = id;
        this.customerId = customerId;
        this.productId = productId;
        this.quantity = quantity;
        this.status = status;
        this.deliveryAddress = deliveryAddress;
        this.createdAt = createdAt;
    }

    public String toCSV() {
        return id + "," + customerId + "," + productId + "," + quantity + "," + status + "," + deliveryAddress + "," + createdAt;
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"customerId\":" + customerId + ",\"productId\":" + productId
            + ",\"quantity\":" + quantity + ",\"status\":\"" + escape(status)
            + "\",\"deliveryAddress\":\"" + escape(deliveryAddress) + "\",\"createdAt\":\"" + escape(createdAt) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
