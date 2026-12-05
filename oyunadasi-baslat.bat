@echo off
chcp 65001 >nul
cd /d "%~dp0"

echo ==================================================
echo   OyunAdasi Baslatiliyor...
echo ==================================================
echo.

set "JAVA_BIN=java"
if exist "C:\Program Files\Java\jdk-17\bin\java.exe" (
    set "JAVA_BIN=C:\Program Files\Java\jdk-17\bin\java.exe"
)

if not exist "backend\target\oyunadasi-backend-0.1.0-SNAPSHOT.jar" (
    echo [1/4] Backend JAR derleniyor...
    call mvn -f backend\pom.xml package -DskipTests
    if errorlevel 1 (
        echo Backend derlenirken hata olustu!
        pause
        exit /b 1
    )
)

if not exist "frontend\node_modules" (
    echo [2/4] Frontend bagimliliklari yukleniyor...
    pushd frontend
    call npm install
    popd
    if errorlevel 1 (
        echo Frontend kurulumunda hata olustu!
        pause
        exit /b 1
    )
)

if not exist "tools\cloudflared.exe" (
    echo [3/4] Cloudflare tunel araci indiriliyor...
    if not exist "tools" mkdir tools
    curl.exe -fsSL -L "https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-windows-amd64.exe" -o "tools\cloudflared.exe"
    if errorlevel 1 (
        echo cloudflared indirilemedi!
        pause
        exit /b 1
    )
)

echo [4/4] Backend ve Frontend sunuculari baslatiliyor...
start "OyunAdasi Backend" /min "%JAVA_BIN%" -jar "backend\target\oyunadasi-backend-0.1.0-SNAPSHOT.jar" --spring.profiles.active=local
start "OyunAdasi Frontend" /min /D "%~dp0frontend" cmd /c "npm run dev"

timeout /t 5 /nobreak >nul

echo.
echo Yerel Adres: http://localhost:5173
echo Asagida cikacak olan https://....trycloudflare.com linkini arkadasiniza gonderin.
echo Kapatmak icin bu pencereyi kapatin veya oyunadasi-durdur.bat calistirin.
echo.

"%~dp0tools\cloudflared.exe" tunnel --url http://127.0.0.1:5173 --no-autoupdate
pause
