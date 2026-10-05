# Multi-Warehouse and Delivery Manager
A College Mini Project in **Data Structures + Java + HTML/CSS/JavaScript**

Please refer to the main [README.md](../README.md) in the parent directory for full documentation, faculty Q&A, and demo walkthrough.

### Quick Start
To compile and run backend:
```cmd
cd backend
javac -d out Main.java DataStore.java model/User.java model/Warehouse.java model/Product.java model/Order.java model/Task.java model/Delivery.java handler/BaseHandler.java handler/AuthHandler.java handler/ProductHandler.java handler/WarehouseHandler.java handler/OrderHandler.java handler/TaskHandler.java handler/DeliveryHandler.java handler/AdminHandler.java
java -cp out Main
```

To run frontend:
```cmd
cd frontend
python -m http.server 3000
```
Open `http://localhost:3000` or double-click `frontend/index.html`.
