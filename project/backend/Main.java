import com.sun.net.httpserver.*;
import java.net.InetSocketAddress;
import java.io.IOException;
import data.DataStore;

public class Main {
    public static void main(String[] args) throws IOException {
        // 1. Load all data from files into memory
        DataStore.loadAll();
        System.out.println("Data loaded. Users: " + DataStore.users.size() + ", Products: " + DataStore.products.size());

        // 2. Create HTTP server on port 8080
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // 3. Register route handlers
        server.createContext("/api/login",      new handler.AuthHandler());
        server.createContext("/api/logout",     new handler.AuthHandler());
        server.createContext("/api/me",         new handler.AuthHandler());
        server.createContext("/api/products",   new handler.ProductHandler());
        server.createContext("/api/warehouses", new handler.WarehouseHandler());
        server.createContext("/api/orders",     new handler.OrderHandler());
        server.createContext("/api/tasks",      new handler.TaskHandler());
        server.createContext("/api/deliveries", new handler.DeliveryHandler());
        server.createContext("/api/users",      new handler.AdminHandler());

        // 4. Start the server
        server.setExecutor(null);
        server.start();
        System.out.println("Server running at http://localhost:8080");
        System.out.println("Open frontend/index.html in your browser.");
    }
}
