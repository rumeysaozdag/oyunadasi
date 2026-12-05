@echo off
chcp 65001 >nul
echo OyunAdasi sunuculari durduruluyor...

taskkill /f /im cloudflared.exe >nul 2>&1
powershell -NoProfile -Command "Get-NetTCPConnection -LocalPort 8080,5173 -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }"

echo OyunAdasi durduruldu.
timeout /t 2 /nobreak >nul
