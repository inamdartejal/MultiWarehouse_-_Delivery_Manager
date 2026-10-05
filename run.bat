@echo off
cd project\backend
if not exist out mkdir out
echo Compiling Java backend...
javac -d out Main.java DataStore.java model\User.java model\Warehouse.java model\Product.java model\Order.java model\Task.java model\Delivery.java handler\BaseHandler.java handler\AuthHandler.java handler\ProductHandler.java handler\WarehouseHandler.java handler\OrderHandler.java handler\TaskHandler.java handler\DeliveryHandler.java handler\AdminHandler.java
if %errorlevel% neq 0 (
    echo Compilation failed!
    pause
    exit /b %errorlevel%
)
echo Starting server on http://localhost:8080...
java -cp out Main
pause
