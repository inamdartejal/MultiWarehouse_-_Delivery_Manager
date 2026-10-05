# Multi-Warehouse and Delivery Manager
A College Mini Project in **Data Structures + Java + HTML/CSS/JavaScript**

---

## 1. Project Overview
This is a **Multi-Warehouse and Delivery Management System** built completely from scratch using **pure Java Standard Library (JDK)** for the backend and **vanilla HTML/CSS/JavaScript** for the frontend.

The system manages inventory across multiple warehouses, allows customers to order products, enables warehouse managers to assign picking, packing, and shipping tasks to warehouse workers, and coordinates dispatches with delivery partners to deliver items directly to customers.

---

## 2. Technical Stack & Strict Constraints (No External Dependencies)
- **Backend:** 100% Plain Java Standard Library (JDK). **No Spring Boot, No Maven, No Gradle, No Hibernate, No external JARs.**
- **HTTP Server:** Built-in JDK `com.sun.net.httpserver.HttpServer`.
- **Frontend:** Plain HTML, CSS, JavaScript. **No React, No Angular, No Vue, No Bootstrap, No Tailwind, No CDNs.**
- **Database:** None. Replaced by Java In-Memory Data Structures + Flat CSV `.txt` file persistence.
- **Styling:** Clean Vanilla CSS without animations or fancy gradients.
- **Build & Run:** Uses native `javac` and `java` commands.

---

## 3. The 5 User Roles & Demo Credentials

| Role | Email | Password | Permissions & Functions |
|---|---|---|---|
| **Admin** | `admin@warehouse.com` | `admin123` | Full system control. Can add products, warehouses, and create accounts for all roles. |
| **Warehouse Manager** | `ravi@warehouse.com` | `manager123` | Supervises warehouse stock, monitors customer orders, assigns PICK/PACK/SHIP tasks to workers, and assigns dispatches to delivery partners. |
| **Warehouse Worker** | `priya@warehouse.com` | `worker123` | Views assigned tasks, starts tasks (`IN_PROGRESS`), and marks tasks completed (`DONE`). |
| **Customer** | `anita@example.com` | `customer123` | Browses products, places orders with delivery address, and tracks order status in real time. |
| **Delivery Partner** | `mohan@delivery.com` | `delivery123` | Views assigned shipments, marks orders as `IN_TRANSIT`, and marks them `DELIVERED`. |

---

## 4. The 6 Data Entities

1. **User** — `id, name, email, password, role`
2. **Warehouse** — `id, name, location, managerId`
3. **Product** — `id, name, price, stockQty, warehouseId, category`
4. **Order** — `id, customerId, productId, quantity, status, deliveryAddress, createdAt`
   - *Status Flow:* `PENDING` → `ASSIGNED` → `PACKED` → `DISPATCHED` → `DELIVERED`
5. **Task** — `id, orderId, workerId, type, status`
   - *Task Types:* `PICK`, `PACK`, `SHIP`
   - *Task Status:* `PENDING`, `IN_PROGRESS`, `DONE`
6. **Delivery** — `id, orderId, partnerId, status`
   - *Delivery Status:* `ASSIGNED`, `IN_TRANSIT`, `DELIVERED`

---

## 5. Core Data Structures Used (`DataStore.java`)

```java
// ── PRIMARY STORAGE (Dynamic Array: ArrayList) ──
public static ArrayList<User>      users      = new ArrayList<>();
public static ArrayList<Warehouse> warehouses = new ArrayList<>();
public static ArrayList<Product>   products   = new ArrayList<>();
public static ArrayList<Order>     orders     = new ArrayList<>();
public static ArrayList<Task>      tasks      = new ArrayList<>();
public static ArrayList<Delivery>  deliveries = new ArrayList<>();

// ── FAST LOOKUP (Hash Table: HashMap) ──
public static HashMap<Integer, User>      userMap      = new HashMap<>();
public static HashMap<Integer, Warehouse> warehouseMap = new HashMap<>();
public static HashMap<Integer, Product>   productMap   = new HashMap<>();
public static HashMap<Integer, Order>     orderMap     = new HashMap<>();
public static HashMap<Integer, Task>      taskMap      = new HashMap<>();
public static HashMap<Integer, Delivery>  deliveryMap  = new HashMap<>();

// ── TASK QUEUE (FIFO Queue: LinkedList) ──
public static Queue<Integer> pendingTaskQueue = new LinkedList<>();

// ── SESSION MANAGEMENT (Hash Table: HashMap) ──
public static HashMap<String, Integer> sessions = new HashMap<>();
```

### Why These Data Structures?
- **`ArrayList` (Dynamic Array):** Used as the primary collection for iterating through lists of records (e.g. all products or filtered orders). Provides $O(1)$ amortized insertion and sequential traversal.
- **`HashMap` (Hash Table):** Provides instant $O(1)$ lookup by entity ID (e.g., retrieving `orderMap.get(orderId)` or checking stock `productMap.get(productId)`) without iterating through entire arrays ($O(n)$).
- **`Queue` (FIFO Queue via `LinkedList`):** Implements First-In-First-Out task scheduling. When tasks are created, their IDs are enqueued into `pendingTaskQueue`. As workers complete tasks, they are dequeued.
- **`HashMap` for Sessions:** Maps random UUID tokens to `userId` for lightweight, secure token authentication without third-party JWT libraries.
- **File I/O (`BufferedReader` / `BufferedWriter`):** On startup, records are parsed from `.txt` CSV files into RAM data structures. Any mutation (add, edit, status change) writes back to disk.

---

## 6. Project Directory Structure

```
project/
├── backend/
│   ├── Main.java                          # Server entry point & route registration
│   ├── DataStore.java                     # Memory data structures & file I/O
│   ├── model/
│   │   ├── User.java                      # User entity
│   │   ├── Warehouse.java                 # Warehouse entity
│   │   ├── Product.java                   # Product entity
│   │   ├── Order.java                     # Customer purchase order
│   │   ├── Task.java                      # Warehouse worker task
│   │   └── Delivery.java                  # Shipment tracking entity
│   ├── handler/
│   │   ├── BaseHandler.java               # CORS, JSON, & HTTP helpers
│   │   ├── AuthHandler.java               # /api/login, /api/logout, /api/me
│   │   ├── ProductHandler.java            # /api/products (GET, POST, PUT)
│   │   ├── WarehouseHandler.java          # /api/warehouses (GET, POST)
│   │   ├── OrderHandler.java              # /api/orders (GET, POST, PUT status)
│   │   ├── TaskHandler.java               # /api/tasks (GET, POST, PUT status)
│   │   ├── DeliveryHandler.java           # /api/deliveries (GET, POST, PUT status)
│   │   └── AdminHandler.java              # /api/users (GET, POST)
│   └── data/
│       ├── users.txt                      # User records (CSV)
│       ├── warehouses.txt                 # Warehouse buildings (CSV)
│       ├── products.txt                   # Inventory items (CSV)
│       ├── orders.txt                     # Orders log (CSV)
│       ├── tasks.txt                      # Warehouse tasks (CSV)
│       └── deliveries.txt                 # Delivery shipments (CSV)
│
└── frontend/
    ├── index.html                         # Home page
    ├── css/
    │   └── style.css                      # Clean, responsive CSS stylesheet
    └── pages/
        ├── login.html                     # Unified login with role router
        ├── customer-panel.html            # Browse & order products, view history
        ├── manager-panel.html             # Stock management & task/delivery assignment
        ├── worker-panel.html              # Pick/Pack/Ship workflow
        ├── delivery-panel.html            # In-transit & delivery confirmation
        └── admin-panel.html               # Product, warehouse & user management
```

---

## 7. How to Compile and Run

### Option A: Using the Automated Batch Script (Windows)
Double-click `run.bat` in the root folder, or run:
```cmd
.\run.bat
```

### Option B: Manual Command-Line Execution

#### 1. Compile Backend
```cmd
cd project/backend
javac -d out Main.java DataStore.java model/User.java model/Warehouse.java model/Product.java model/Order.java model/Task.java model/Delivery.java handler/BaseHandler.java handler/AuthHandler.java handler/ProductHandler.java handler/WarehouseHandler.java handler/OrderHandler.java handler/TaskHandler.java handler/DeliveryHandler.java handler/AdminHandler.java
```

#### 2. Run Java Server
```cmd
java -cp out Main
```
*Output will display:*
```
Data loaded. Users: 5, Products: 5
Server running at http://localhost:8080
Open frontend/index.html in your browser.
```

#### 3. Open Frontend
Open `project/frontend/index.html` directly in any web browser, or host via Python:
```cmd
cd project/frontend
python -m http.server 3000
```
Then visit `http://localhost:3000`.

---

## 8. College Demo Walkthrough (Step-by-Step)

1. **Customer Order:**
   - Go to `pages/login.html` and log in as Customer: `anita@example.com` / `customer123`.
   - In "Browse Products", click **Order** on "Bluetooth Headphones", enter Qty: `2`, Address: `123 MG Road, Mumbai`, and click **Confirm Order**.
   - Switch to "My Orders" tab: order appears with status `PENDING`.
   - Click **Logout**.

2. **Manager Task Assignment:**
   - Log in as Manager: `ravi@warehouse.com` / `manager123`.
   - Go to "Assign Orders" tab.
   - Select the pending order from dropdown, select worker `Priya Sharma`, enter optional instructions/notes, and click **Assign Order to Worker**.
   - Notice Order status moves from `PENDING` to `ASSIGNED` and no longer appears in the pending assign dropdown.
   - (Optional: In "Inventory" tab, test **Add New Product** or **Edit** any product fields: name, category, price, stock, warehouse).
   - Click **Logout**.

3. **Worker Order Execution:**
   - Log in as Worker: `priya@warehouse.com` / `worker123`.
   - Assigned order is displayed directly in "My Assigned Orders".
   - Click **Start Order** (status becomes `IN_PROGRESS`). Workers can also add notes.
   - If worker clicks **Reject**, the order reverts back to `PENDING` and returns to the Manager's assign dropdown.
   - When order is ready, click **Complete Order (Dispatch)** (`DONE`). Order status updates to `DISPATCHED`.
   - Click **Logout**.

4. **Manager Delivery Assignment:**
   - Log in as Manager: `ravi@warehouse.com` / `manager123`.
   - Go to "Assign Delivery" tab.
   - The dispatched order is now displayed in the list.
   - Select the order, choose Delivery Partner `Mohan Rao`, and click **Assign Delivery**.
   - Click **Logout**.

5. **Delivery Partner Delivery:**
   - Log in as Delivery Partner: `mohan@delivery.com` / `delivery123`.
   - Find the assigned order.
   - Click **Mark In Transit** (status becomes `IN_TRANSIT`).
   - Click **Mark Delivered** (status becomes `DELIVERED`). Order status updates to `DELIVERED`.
   - Click **Logout**.

6. **Customer Verification:**
   - Log in as Customer: `anita@example.com` / `customer123`.
   - View "My Orders" tab: Order status is now verified as `DELIVERED`!

7. **Admin Management & Data Structures Demo:**
   - Log in as Admin: `admin@warehouse.com` / `admin123`.
   - Demonstrate CRUD operations across Products, Warehouses, and Users tabs.
   - Show changes reflected directly in `project/backend/data/*.txt` files.

---

## 9. Key Technical Points to Explain to Faculty / Examiner

- **Why `ArrayList`?** Dynamic array that grows as records arrive; optimal for looping over collections to render tables.
- **Why `HashMap`?** Provides constant time $O(1)$ lookup by ID. Instead of iterating through all orders to find order #5, we access `orderMap.get(5)`.
- **Why `Queue` (`LinkedList`)?** Enforces FIFO (First-In, First-Out) order for warehouse task distribution.
- **Why Flat Files?** Employs standard `BufferedReader` and `BufferedWriter` to demonstrate foundational file serialization without external database dependencies.
- **Zero Third-Party Libraries:** Implements standard JDK `HttpServer`, custom JSON extraction, and pure CSS.
