@echo off
:: run.bat (Version 4 - Fix Quotes in sources.txt)

echo --- 1. Dang don dep tien trinh Java cu ---
taskkill /F /IM java.exe 2>nul

set CP=".;swing_app;lib/*"

echo --- 2. Dang bien dich ma nguon ---
:: Dung PowerShell de tao danh sach file CO DAU NGOAC KEP va dung dau /
powershell -Command "Get-ChildItem -Recurse -Filter *.java | ForEach-Object { '\"' + $_.FullName.Replace('\', '/') + '\"' } | Out-File -FilePath sources.txt -Encoding ASCII"

javac -encoding utf8 -cp %CP% @sources.txt

if %errorlevel% neq 0 (
    echo [LOI] Bien dich that bai!
    if exist sources.txt del sources.txt
    pause
    exit /b
)
if exist sources.txt del sources.txt

echo --- 3. Dang khoi dong Server ---
start "SecureChatServer" java -cp %CP% backend.server.ChatServer

echo --- 4. Cho Server khoi dong (2 giay) ---
timeout /t 2 /nobreak > nul

echo --- 5. Dang khoi dong Client Application ---
java -Xmx1024m -cp %CP% core.MainApplication

pause
