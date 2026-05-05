# run.ps1
# Script to compile and run SecureMultiChat

Write-Host "--- Cleaning old processes ---" -ForegroundColor Yellow
taskkill /F /IM java.exe 2>$null

$CP = ".;swing_app;flatlaf.jar;flatlaf-extras.jar;gson-2.10.1.jar;mysql-connector-j-8.0.33.jar;jfreechart.jar"

Write-Host "--- Compiling source code ---" -ForegroundColor Cyan
$SOURCES = (Get-ChildItem -Recurse -Filter *.java).FullName
javac -encoding utf8 -cp $CP $SOURCES

if ($LASTEXITCODE -ne 0) {
    Write-Host "!!! Compilation Error !!!" -ForegroundColor Red
    exit
}

Write-Host "--- Starting ChatServer ---" -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-Command", "java -cp '$CP' backend.server.ChatServer"

Write-Host "Waiting for server (2s)..."
Start-Sleep -Seconds 2

Write-Host "--- Starting Client Application ---" -ForegroundColor Green
java -Xmx1024m "-Dfile.encoding=UTF-8" -cp $CP core.MainApplication
