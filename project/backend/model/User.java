package model;

public class User {
    public int id;
    public String name, email, password, role;
    public int warehouseId;

    public User(int id, String name, String email, String password, String role) {
        this(id, name, email, password, role, 1);
    }

    public User(int id, String name, String email, String password, String role, int warehouseId) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.warehouseId = (warehouseId <= 0) ? 1 : warehouseId;
    }

    public String toCSV() {
        return id + "," + name + "," + email + "," + password + "," + role + "," + warehouseId;
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"name\":\"" + escape(name) + "\",\"email\":\"" + escape(email)
            + "\",\"role\":\"" + escape(role) + "\",\"warehouseId\":" + warehouseId + "}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    public static User fromCSV(String line) {
        String[] p = line.split(",", -1);
        int whId = 1;
        if (p.length > 5 && !p[5].trim().isEmpty()) {
            try { whId = Integer.parseInt(p[5].trim()); } catch (Exception ignored) {}
        }
        return new User(Integer.parseInt(p[0].trim()), p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim(), whId);
    }
}
