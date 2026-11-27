import com.sun.net.httpserver.*;
import java.net.InetSocketAddress;
import java.io.IOException;
import data.DataStore;

public class Main {
    public static void main(String[] args) throws IOException {
        DataStore.loadAll();
        System.out.println("Data loaded. Users: " + DataStore.users.size() + ", Products: " + DataStore.products.size());

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/api/login",      new handler.AuthHandler());
        server.createContext("/api/register",   new handler.AuthHandler());
        server.createContext("/api/logout",     new handler.AuthHandler());
        server.createContext("/api/me",         new handler.AuthHandler());
        server.createContext("/api/products",       new handler.ProductHandler());
        server.createContext("/api/public/catalog", new handler.ProductHandler());
        server.createContext("/api/warehouses",     new handler.WarehouseHandler());
        server.createContext("/api/orders",     new handler.OrderHandler());
        server.createContext("/api/tasks",      new handler.TaskHandler());
        server.createContext("/api/deliveries", new handler.DeliveryHandler());
        server.createContext("/api/users",      new handler.AdminHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("Server running at http://localhost:8080");
        System.out.println("Open frontend/index.html in your browser.");
    }
}
