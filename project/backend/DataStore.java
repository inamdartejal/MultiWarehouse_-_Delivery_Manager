package data;

import model.*;
import java.util.*;
import java.io.*;

public class DataStore {

    // Primary Collections
    public static ArrayList<User>      users      = new ArrayList<>();
    public static ArrayList<Warehouse> warehouses = new ArrayList<>();
    public static ArrayList<Product>   products   = new ArrayList<>();
    public static ArrayList<Order>     orders     = new ArrayList<>();
    public static ArrayList<Task>      tasks      = new ArrayList<>();
    public static ArrayList<Delivery>  deliveries = new ArrayList<>();
    public static ArrayList<DeliveryProfile> deliveryProfiles = new ArrayList<>();

    // HashMaps for O(1) fast lookup
    public static HashMap<Integer, User>      userMap      = new HashMap<>();
    public static HashMap<Integer, Warehouse> warehouseMap = new HashMap<>();
    public static HashMap<Integer, Product>   productMap   = new HashMap<>();
    public static HashMap<Integer, Order>     orderMap     = new HashMap<>();
    public static HashMap<Integer, Task>      taskMap      = new HashMap<>();
    public static HashMap<Integer, Delivery>  deliveryMap  = new HashMap<>();
    public static HashMap<Integer, DeliveryProfile> deliveryProfileMap = new HashMap<>();

    // FIFO Task Queue
    public static Queue<Integer> pendingTaskQueue = new LinkedList<>();

    // Sessions: token -> userId
    public static HashMap<String, Integer> sessions = new HashMap<>();

    public static int nextUserId      = 6;
    public static int nextWarehouseId = 3;
    public static int nextProductId   = 6;
    public static int nextOrderId     = 1;
    public static int nextTaskId      = 1;
    public static int nextDeliveryId  = 1;

    public static String DATA_DIR = "data";

    static {
        if (new File("data").isDirectory()) {
            DATA_DIR = "data";
        } else if (new File("backend/data").isDirectory()) {
            DATA_DIR = "backend/data";
        } else if (new File("project/backend/data").isDirectory()) {
            DATA_DIR = "project/backend/data";
        }
    }

    public static File getFile(String filename) {
        File f1 = new File("data", filename);
        if (f1.exists()) return f1;
        File f2 = new File("backend/data", filename);
        if (f2.exists()) return f2;
        File f3 = new File("project/backend/data", filename);
        if (f3.exists()) return f3;
        return new File(DATA_DIR, filename);
    }

    private static void initSeedFiles() {
        new File(DATA_DIR).mkdirs();
        File usersFile = new File(DATA_DIR, "users.txt");
        if (!usersFile.exists()) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(usersFile))) {
                bw.write("id,name,email,password,role,warehouseId\n" +
                         "1,Admin User,admin@warehouse.com,admin123,admin,1\n" +
                         "2,Ravi Kumar,ravi@warehouse.com,manager123,manager,1\n" +
                         "3,Priya Sharma,priya@warehouse.com,worker123,worker,1\n" +
                         "4,Anita Desai,anita@example.com,customer123,customer,1\n" +
                         "5,Mohan Rao,mohan@delivery.com,delivery123,delivery,1\n");
            } catch (Exception ignored) {}
        }

        File whFile = new File(DATA_DIR, "warehouses.txt");
        if (!whFile.exists()) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(whFile))) {
                bw.write("id,name,location,managerId\n" +
                         "1,Warehouse Alpha,Mumbai,2\n" +
                         "2,Warehouse Beta,Pune,2\n");
            } catch (Exception ignored) {}
        }

        File prodFile = new File(DATA_DIR, "products.txt");
        if (!prodFile.exists()) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(prodFile))) {
                bw.write("id,name,price,stockQty,warehouseId,category\n" +
                         "1,Bluetooth Headphones,2499.0,50,1,Electronics\n" +
                         "2,Wireless Mouse,1200.0,80,1,Electronics\n" +
                         "3,USB Docking Station,3500.0,30,2,Electronics\n" +
                         "4,Mechanical Keyboard,4500.0,20,2,Electronics\n" +
                         "5,Power Bank 20000mAh,1800.0,60,1,Electronics\n");
            } catch (Exception ignored) {}
        }

        File ordFile = new File(DATA_DIR, "orders.txt");
        if (!ordFile.exists()) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(ordFile))) {
                bw.write("id,customerId,productId,quantity,status,deliveryAddress,createdAt,nearAddress,paymentMode\n");
            } catch (Exception ignored) {}
        }

        File taskFile = new File(DATA_DIR, "tasks.txt");
        if (!taskFile.exists()) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(taskFile))) {
                bw.write("id,orderId,workerId,status,notes\n");
            } catch (Exception ignored) {}
        }

        File delFile = new File(DATA_DIR, "deliveries.txt");
        if (!delFile.exists()) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(delFile))) {
                bw.write("id,orderId,partnerId,status,assignedAt,deliveredAt\n");
            } catch (Exception ignored) {}
        }

        File profFile = new File(DATA_DIR, "delivery_profiles.txt");
        if (!profFile.exists()) {
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(profFile))) {
                bw.write("userId,name,email,contact,address,photo,vehicleType,vehicleNumber,joiningDate\n" +
                         "5,Mohan Rao,mohan@delivery.com,+91 9876543210,12 Delivery Hub Road__COMMA__ Mumbai,,Bike,MH-01-DL-4052,2025-01-15\n");
            } catch (Exception ignored) {}
        }
    }

    public static void loadAll() {
        initSeedFiles();
        loadUsers();
        loadWarehouses();
        loadProducts();
        loadOrders();
        loadTasks();
        loadDeliveries();
        loadDeliveryProfiles();
    }

    public static void loadUsers() {
        users.clear(); userMap.clear();
        File f = getFile("users.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                User u = User.fromCSV(line);
                if (u != null) {
                    users.add(u);
                    userMap.put(u.id, u);
                    if (u.id >= nextUserId) nextUserId = u.id + 1;
                }
            }
        } catch (Exception ignored) {}
    }

    public static void loadProducts() {
        products.clear(); productMap.clear();
        File f = getFile("products.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split(",", -1);
                Product pr = new Product(Integer.parseInt(p[0].trim()), p[1].trim(),
                    Double.parseDouble(p[2].trim()), Integer.parseInt(p[3].trim()),
                    Integer.parseInt(p[4].trim()), p[5].trim());
                products.add(pr);
                productMap.put(pr.id, pr);
                if (pr.id >= nextProductId) nextProductId = pr.id + 1;
            }
        } catch (Exception ignored) {}
    }

    public static void loadWarehouses() {
        warehouses.clear(); warehouseMap.clear();
        File f = getFile("warehouses.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split(",", -1);
                Warehouse w = new Warehouse(Integer.parseInt(p[0].trim()), p[1].trim(), p[2].trim(), Integer.parseInt(p[3].trim()));
                warehouses.add(w);
                warehouseMap.put(w.id, w);
                if (w.id >= nextWarehouseId) nextWarehouseId = w.id + 1;
            }
        } catch (Exception ignored) {}
    }

    public static void loadOrders() {
        orders.clear(); orderMap.clear();
        File f = getFile("orders.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                Order o = Order.fromCSV(line);
                if (o != null) {
                    orders.add(o);
                    orderMap.put(o.id, o);
                    if (o.id >= nextOrderId) nextOrderId = o.id + 1;
                }
            }
        } catch (Exception ignored) {}
    }

    public static void loadTasks() {
        tasks.clear(); taskMap.clear(); pendingTaskQueue.clear();
        File f = getFile("tasks.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                Task t = Task.fromCSV(line);
                if (t != null) {
                    tasks.add(t);
                    taskMap.put(t.id, t);
                    if ("PENDING".equalsIgnoreCase(t.status)) pendingTaskQueue.offer(t.id);
                    if (t.id >= nextTaskId) nextTaskId = t.id + 1;
                }
            }
        } catch (Exception ignored) {}
    }

    public static void loadDeliveries() {
        deliveries.clear(); deliveryMap.clear();
        File f = getFile("deliveries.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                Delivery d = Delivery.fromCSV(line);
                if (d != null) {
                    deliveries.add(d);
                    deliveryMap.put(d.id, d);
                    if (d.id >= nextDeliveryId) nextDeliveryId = d.id + 1;
                }
            }
        } catch (Exception ignored) {}
    }

    public static void loadDeliveryProfiles() {
        deliveryProfiles.clear(); deliveryProfileMap.clear();
        File f = getFile("delivery_profiles.txt");
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                DeliveryProfile dp = DeliveryProfile.fromCSV(line);
                if (dp != null) {
                    deliveryProfiles.add(dp);
                    deliveryProfileMap.put(dp.userId, dp);
                }
            }
        } catch (Exception ignored) {}
    }

    public static DeliveryProfile getOrCreateDeliveryProfile(User u) {
        DeliveryProfile dp = deliveryProfileMap.get(u.id);
        if (dp == null) {
            String today = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
            dp = new DeliveryProfile(u.id, u.name, u.email, "", "", "", "Bike", "", today);
            deliveryProfiles.add(dp);
            deliveryProfileMap.put(u.id, dp);
            saveDeliveryProfiles();
        }
        return dp;
    }

    public static void saveUsers() {
        File f = getFile("users.txt");
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("id,name,email,password,role,warehouseId\n");
            for (User u : users) { bw.write(u.toCSV()); bw.newLine(); }
        } catch (Exception ignored) {}
    }

    public static void saveProducts() {
        File f = getFile("products.txt");
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("id,name,price,stockQty,warehouseId,category\n");
            for (Product p : products) { bw.write(p.toCSV()); bw.newLine(); }
        } catch (Exception ignored) {}
    }

    public static void saveWarehouses() {
        File f = getFile("warehouses.txt");
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("id,name,location,managerId\n");
            for (Warehouse w : warehouses) { bw.write(w.toCSV()); bw.newLine(); }
        } catch (Exception ignored) {}
    }

    public static void saveOrders() {
        File f = getFile("orders.txt");
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("id,customerId,productId,quantity,status,deliveryAddress,createdAt,nearAddress,paymentMode\n");
            for (Order o : orders) { bw.write(o.toCSV()); bw.newLine(); }
        } catch (Exception ignored) {}
    }

    public static void saveTasks() {
        File f = getFile("tasks.txt");
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("id,orderId,workerId,status,notes\n");
            for (Task t : tasks) { bw.write(t.toCSV()); bw.newLine(); }
        } catch (Exception ignored) {}
    }

    public static void saveDeliveries() {
        File f = getFile("deliveries.txt");
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("id,orderId,partnerId,status,assignedAt,deliveredAt\n");
            for (Delivery d : deliveries) { bw.write(d.toCSV()); bw.newLine(); }
        } catch (Exception ignored) {}
    }

    public static void saveDeliveryProfiles() {
        File f = getFile("delivery_profiles.txt");
        f.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("userId,name,email,contact,address,photo,vehicleType,vehicleNumber,joiningDate\n");
            for (DeliveryProfile dp : deliveryProfiles) { bw.write(dp.toCSV()); bw.newLine(); }
        } catch (Exception ignored) {}
    }

    public static User getUserFromToken(String token) {
        if (token == null || token.isEmpty()) return null;
        Integer userId = sessions.get(token);
        return (userId != null) ? userMap.get(userId) : null;
    }
}
