@echo off
rem ============================================================
rem  Import lai database quiz_game (tao bang + 14 cau hoi mau)
rem  CANH BAO: script se DROP database quiz_game cu.
rem ============================================================
setlocal
set MYSQL_BIN=D:\xampp\mysql\bin
cd /d "%~dp0"

if not exist sql\quiz_game.sql (
    echo [LOI] Khong thay sql\quiz_game.sql
    pause
    exit /b 1
)

echo Dang import sql\quiz_game.sql ...
"%MYSQL_BIN%\mysql.exe" -u root --protocol=tcp -h 127.0.0.1 --default-character-set=utf8mb4 < sql\quiz_game.sql
if errorlevel 1 (
    echo [LOI] Import that bai. Kiem tra MySQL da chay va mat khau root.
) else (
    echo [OK] Da tao database quiz_game.
)
pause
