package model;

public class DeliveryProfile {
    public int userId;
    public String name, email, contact, address, photo, vehicleType, vehicleNumber, joiningDate;

    public DeliveryProfile(int userId, String name, String email, String contact, String address,
                           String photo, String vehicleType, String vehicleNumber, String joiningDate) {
        this.userId = userId;
        this.name = safe(name);
        this.email = safe(email);
        this.contact = safe(contact);
        this.address = safe(address);
        this.photo = safe(photo);
        this.vehicleType = safe(vehicleType);
        this.vehicleNumber = safe(vehicleNumber);
        this.joiningDate = safe(joiningDate);
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }

    private static String escapeCSV(String s) {
        if (s == null) return "";
        return s.replace("\n", " ").replace("\r", " ").replace(",", "__COMMA__");
    }

    private static String unescapeCSV(String s) {
        if (s == null) return "";
        return s.replace("__COMMA__", ",");
    }

    private static String escapeJSON(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    public String toCSV() {
        return userId + "," + escapeCSV(name) + "," + escapeCSV(email) + "," + escapeCSV(contact)
            + "," + escapeCSV(address) + "," + escapeCSV(photo) + "," + escapeCSV(vehicleType)
            + "," + escapeCSV(vehicleNumber) + "," + escapeCSV(joiningDate);
    }

    public String toJSON() {
        return "{\"userId\":" + userId
            + ",\"name\":\"" + escapeJSON(name) + "\""
            + ",\"email\":\"" + escapeJSON(email) + "\""
            + ",\"contact\":\"" + escapeJSON(contact) + "\""
            + ",\"address\":\"" + escapeJSON(address) + "\""
            + ",\"photo\":\"" + escapeJSON(photo) + "\""
            + ",\"vehicleType\":\"" + escapeJSON(vehicleType) + "\""
            + ",\"vehicleNumber\":\"" + escapeJSON(vehicleNumber) + "\""
            + ",\"joiningDate\":\"" + escapeJSON(joiningDate) + "\"}";
    }

    public static DeliveryProfile fromCSV(String line) {
        String[] p = line.split(",", -1);
        if (p.length < 3) return null;
        try {
            int userId = Integer.parseInt(p[0].trim());
            String name = unescapeCSV(p[1].trim());
            String email = unescapeCSV(p[2].trim());
            String contact = (p.length > 3) ? unescapeCSV(p[3].trim()) : "";
            String address = (p.length > 4) ? unescapeCSV(p[4].trim()) : "";
            String photo = (p.length > 5) ? unescapeCSV(p[5].trim()) : "";
            String vehicleType = (p.length > 6) ? unescapeCSV(p[6].trim()) : "";
            String vehicleNumber = (p.length > 7) ? unescapeCSV(p[7].trim()) : "";
            String joiningDate = (p.length > 8) ? unescapeCSV(p[8].trim()) : "";
            return new DeliveryProfile(userId, name, email, contact, address, photo, vehicleType, vehicleNumber, joiningDate);
        } catch (Exception e) {
            return null;
        }
    }
}
