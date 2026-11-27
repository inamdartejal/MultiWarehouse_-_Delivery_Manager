package model;

public class User {
    public int id;
    public String name, email, password, role, phone;
    public int warehouseId;

    public User(int id, String name, String email, String password, String role) {
        this(id, name, email, password, role, 1, "");
    }

    public User(int id, String name, String email, String password, String role, int warehouseId) {
        this(id, name, email, password, role, warehouseId, "");
    }

    public User(int id, String name, String email, String password, String role, int warehouseId, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.warehouseId = Math.max(0, warehouseId);
        this.phone = (phone != null) ? phone.trim() : "";
    }

    public String toCSV() {
        return id + "," + escapeCSV(name) + "," + escapeCSV(email) + "," + escapeCSV(password)
            + "," + escapeCSV(role) + "," + warehouseId + "," + escapeCSV(phone);
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"name\":\"" + escape(name) + "\",\"email\":\"" + escape(email)
            + "\",\"role\":\"" + escape(role) + "\",\"warehouseId\":" + warehouseId
            + ",\"phone\":\"" + escape(phone) + "\"}";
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

    public static User fromCSV(String line) {
        String[] p = line.split(",", -1);
        if (p.length < 5) return null;
        int whId = 0;
        if (p.length > 5 && !p[5].trim().isEmpty()) {
            try { whId = Integer.parseInt(p[5].trim()); } catch (Exception ignored) {}
        }
        String phone = (p.length > 6) ? unescapeCSV(p[6].trim()) : "";
        return new User(
            Integer.parseInt(p[0].trim()),
            unescapeCSV(p[1].trim()),
            unescapeCSV(p[2].trim()),
            unescapeCSV(p[3].trim()),
            unescapeCSV(p[4].trim()),
            whId,
            phone
        );
    }
}
