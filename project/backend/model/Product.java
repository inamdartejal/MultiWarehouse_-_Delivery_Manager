package model;

public class Product {
    public int id, stockQty, warehouseId;
    public String name, category;
    public double price;

    public Product(int id, String name, double price, int stockQty, int warehouseId, String category) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.stockQty = stockQty;
        this.warehouseId = warehouseId;
        this.category = category;
    }

    public String toCSV() {
        return id + "," + name + "," + price + "," + stockQty + "," + warehouseId + "," + category;
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"name\":\"" + escape(name) + "\",\"price\":" + price
            + ",\"stockQty\":" + stockQty + ",\"warehouseId\":" + warehouseId
            + ",\"category\":\"" + escape(category) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
