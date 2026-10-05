package model;

public class Warehouse {
    public int id, managerId;
    public String name, location;

    public Warehouse(int id, String name, String location, int managerId) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.managerId = managerId;
    }

    public String toCSV() {
        return id + "," + name + "," + location + "," + managerId;
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"name\":\"" + escape(name) + "\",\"location\":\"" + escape(location)
            + "\",\"managerId\":" + managerId + "}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
