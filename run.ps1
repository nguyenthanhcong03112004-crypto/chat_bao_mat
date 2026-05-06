# run.ps1
# Script to compile and run SecureMultiChat (Fixed for paths with spaces)

Write-Host "--- Cleaning old processes ---" -ForegroundColor Yellow
taskkill /F /IM java.exe 2>$null

# Ensure Classpath is quoted
$CP = ".;swing_app;lib/*"

Write-Host "--- Compiling source code ---" -ForegroundColor Cyan
# Get all .java files and ensure they are passed as a quoted list
$SOURCES = Get-ChildItem -Recurse -Filter *.java | ForEach-Object { "$($_.FullName)" }

# Use -- to indicate end of options and start of files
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
