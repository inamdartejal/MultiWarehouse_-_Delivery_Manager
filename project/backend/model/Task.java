package model;

public class Task {
    public int id, orderId, workerId;
    public String status, notes;

    public Task(int id, int orderId, int workerId, String status, String notes) {
        this.id = id;
        this.orderId = orderId;
        this.workerId = workerId;
        this.status = (status != null && !status.isEmpty()) ? status : "PENDING";
        this.notes = (notes != null) ? notes : "";
    }

    public String toCSV() {
        return id + "," + orderId + "," + workerId + "," + status + "," + escape(notes);
    }

    public String toJSON() {
        return "{\"id\":" + id + ",\"orderId\":" + orderId + ",\"workerId\":" + workerId
            + ",\"status\":\"" + escape(status) + "\",\"notes\":\"" + escape(notes) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ").replace(",", ";");
    }

    public static Task fromCSV(String line) {
        String[] p = line.split(",", -1);
        if (p.length < 3) return null;
        try {
            int id = Integer.parseInt(p[0].trim());
            int orderId = Integer.parseInt(p[1].trim());
            int workerId = Integer.parseInt(p[2].trim());
            String status = "PENDING";
            String notes = "";
            if (p.length >= 5 && (p[3].equals("PICK") || p[3].equals("PACK") || p[3].equals("SHIP") || p[3].equals("PROCESS"))) {
                status = p[4].trim();
                notes = (p.length > 6) ? p[6].trim() : ((p.length > 5) ? p[5].trim() : "");
            } else if (p.length >= 4) {
                status = p[3].trim();
                notes = (p.length > 4) ? p[4].trim() : "";
            }
            return new Task(id, orderId, workerId, status, notes);
        } catch (Exception e) {
            return null;
        }
    }
}
