@echo off
:: run.bat
:: Script tu dong Bien dich va Chay toan bo he thong SecureMultiChat

echo --- 1. Dang don dep tien trinh Java cu ---
taskkill /F /IM java.exe 2>nul

set CP=.;swing_app;flatlaf.jar;gson-2.10.1.jar;mysql-connector-j-8.0.33.jar;jfreechart.jar

echo --- 2. Dang bien dich ma nguon ---
dir /s /b *.java > sources.txt
javac -encoding utf8 -cp "%CP%" @sources.txt

if %errorlevel% neq 0 (
    echo [LOI] Bien dich that bai!
    del sources.txt
    pause
    exit /b
)
del sources.txt

echo --- 3. Dang khoi dong Server (Cua so moi) ---
start "SecureChatServer" java -cp "%CP%" backend.server.ChatServer

echo --- 4. Cho Server khoi dong (2 giay) ---
timeout /t 2 /nobreak > nul

echo --- 5. Dang khoi dong Client Application ---
java -Xmx1024m -cp "%CP%" core.MainApplication

pause
