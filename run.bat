@echo off
setlocal

cd /d "%~dp0project\backend"

:: Check if javac is in PATH
where javac >nul 2>&1
if %errorlevel% equ 0 goto COMPILE

:: Check JAVA_HOME
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "PATH=%JAVA_HOME%\bin;%PATH%"
        goto COMPILE
    )
)

:: Check standard Java installation directories
if exist "C:\Program Files\Java\jdk-21.0.12.1\bin\javac.exe" (
    set "PATH=C:\Program Files\Java\jdk-21.0.12.1\bin;%PATH%"
    goto COMPILE
)

for /d %%D in ("C:\Program Files\Java\jdk*") do (
    if exist "%%D\bin\javac.exe" (
        set "PATH=%%D\bin;%PATH%"
    )
)

where javac >nul 2>&1
if %errorlevel% equ 0 goto COMPILE

echo [ERROR] javac was not found!
echo Please ensure JDK 21 is installed and added to PATH.
pause
exit /b 1

:COMPILE
if not exist out mkdir out
echo Compiling Java backend with JDK 21...
javac -d out Main.java DataStore.java model\User.java model\Warehouse.java model\Product.java model\Order.java model\Task.java model\Delivery.java model\DeliveryProfile.java handler\BaseHandler.java handler\AuthHandler.java handler\ProductHandler.java handler\WarehouseHandler.java handler\OrderHandler.java handler\TaskHandler.java handler\DeliveryHandler.java handler\AdminHandler.java handler\ProfileHandler.java
if %errorlevel% neq 0 (
    echo Compilation failed!
    pause
    exit /b %errorlevel%
)
echo Starting server on http://localhost:8080...
java -cp out Main
pause
