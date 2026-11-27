package model;

public class Product {
    public int id, stockQty, warehouseId;
    public String name, category, imageUrl, description;
    public double price;

    public Product(int id, String name, double price, int stockQty, int warehouseId, String category) {
        this(id, name, price, stockQty, warehouseId, category, "", "");
    }

    public Product(int id, String name, double price, int stockQty, int warehouseId, String category,
                   String imageUrl, String description) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.stockQty = stockQty;
        this.warehouseId = warehouseId;
        this.category = category;
        this.imageUrl = (imageUrl != null) ? imageUrl : "";
        this.description = (description != null) ? description : "";
    }

    public String toCSV() {
        return id + "," + escapeCSV(name) + "," + price + "," + stockQty + "," + warehouseId
            + "," + escapeCSV(category) + "," + escapeCSV(imageUrl) + "," + escapeCSV(description);
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"name\":\"" + escape(name) + "\",\"price\":" + price
            + ",\"stockQty\":" + stockQty + ",\"warehouseId\":" + warehouseId
            + ",\"category\":\"" + escape(category)
            + "\",\"imageUrl\":\"" + escape(imageUrl)
            + "\",\"description\":\"" + escape(description) + "\"}";
    }

    public static Product fromCSV(String line) {
        String[] p = line.split(",", -1);
        if (p.length < 6) return null;
        try {
            int id = Integer.parseInt(p[0].trim());
            String name = unescapeCSV(p[1].trim());
            double price = Double.parseDouble(p[2].trim());
            int stockQty = Integer.parseInt(p[3].trim());
            int warehouseId = Integer.parseInt(p[4].trim());
            String category = unescapeCSV(p[5].trim());
            String imageUrl = (p.length >= 7) ? unescapeCSV(p[6].trim()) : "";
            String description = (p.length >= 8) ? unescapeCSV(p[7].trim()) : "";
            return new Product(id, name, price, stockQty, warehouseId, category, imageUrl, description);
        } catch (Exception e) {
            return null;
        }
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
}
