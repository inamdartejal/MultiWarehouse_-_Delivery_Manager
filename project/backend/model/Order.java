package model;

public class Order {
    public int id, customerId, productId, quantity, warehouseId;
    public String status, deliveryAddress, createdAt, nearAddress, paymentMode, contactPhone;

    public Order(int id, int customerId, int productId, int quantity, String status, String deliveryAddress, String createdAt) {
        this(id, customerId, productId, quantity, status, deliveryAddress, createdAt, "", "Cash on Delivery", "", 0);
    }

    public Order(int id, int customerId, int productId, int quantity, String status,
                 String deliveryAddress, String createdAt, String nearAddress, String paymentMode, String contactPhone) {
        this(id, customerId, productId, quantity, status, deliveryAddress, createdAt, nearAddress, paymentMode, contactPhone, 0);
    }

    public Order(int id, int customerId, int productId, int quantity, String status,
                 String deliveryAddress, String createdAt, String nearAddress, String paymentMode, String contactPhone, int warehouseId) {
        this.id = id;
        this.customerId = customerId;
        this.productId = productId;
        this.quantity = quantity;
        this.status = status;
        this.deliveryAddress = (deliveryAddress != null) ? deliveryAddress : "";
        this.createdAt = (createdAt != null) ? createdAt : "";
        this.nearAddress = (nearAddress != null) ? nearAddress : "";
        this.paymentMode = (paymentMode != null && !paymentMode.trim().isEmpty()) ? paymentMode.trim() : "Cash on Delivery";
        this.contactPhone = (contactPhone != null) ? contactPhone.trim() : "";
        this.warehouseId = warehouseId;
    }

    public String toCSV() {
        return id + "," + customerId + "," + productId + "," + quantity + "," + status
            + "," + escapeCSV(deliveryAddress) + "," + escapeCSV(createdAt)
            + "," + escapeCSV(nearAddress) + "," + escapeCSV(paymentMode)
            + "," + escapeCSV(contactPhone) + "," + warehouseId;
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"customerId\":" + customerId + ",\"productId\":" + productId
            + ",\"quantity\":" + quantity + ",\"warehouseId\":" + warehouseId
            + ",\"status\":\"" + escape(status)
            + "\",\"deliveryAddress\":\"" + escape(deliveryAddress)
            + "\",\"createdAt\":\"" + escape(createdAt)
            + "\",\"nearAddress\":\"" + escape(nearAddress)
            + "\",\"paymentMode\":\"" + escape(paymentMode)
            + "\",\"contactPhone\":\"" + escape(contactPhone) + "\"}";
    }

    private static String escapeCSV(String s) {
        if (s == null) return "";
        return s.replace("\n", " ").replace("\r", " ").replace(",", "__COMMA__");
    }

    private static String unescapeCSV(String s) {
        if (s == null) return "";
        return s.replace("__COMMA__", ",");
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    public static Order fromCSV(String line) {
        String[] p = line.split(",", -1);
        if (p.length < 7) return null;
        try {
            int id = Integer.parseInt(p[0].trim());
            int customerId = Integer.parseInt(p[1].trim());
            int productId = Integer.parseInt(p[2].trim());
            int quantity = Integer.parseInt(p[3].trim());
            String status = p[4].trim();
            String deliveryAddress = unescapeCSV(p[5].trim());
            String createdAt = unescapeCSV(p[6].trim());
            String nearAddress = "";
            String paymentMode = "Cash on Delivery";
            String contactPhone = "";
            int warehouseId = -1; // -1 sentinel marks legacy rows without explicit warehouseId column

            if (p.length >= 9) {
                nearAddress = unescapeCSV(p[7].trim());
                String pm = unescapeCSV(p[8].trim());
                if (!pm.isEmpty()) paymentMode = pm;
                if (p.length >= 10) {
                    contactPhone = unescapeCSV(p[9].trim());
                }
                if (p.length >= 11 && !p[10].trim().isEmpty()) {
                    try { warehouseId = Integer.parseInt(p[10].trim()); } catch (Exception ignored) {}
                }
            } else if (!createdAt.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
                if (!createdAt.isEmpty()) {
                    deliveryAddress = deliveryAddress + ", " + createdAt;
                }
                createdAt = "";
            }

            return new Order(id, customerId, productId, quantity, status, deliveryAddress, createdAt, nearAddress, paymentMode, contactPhone, warehouseId);
        } catch (Exception e) {
            return null;
        }
    }
}
