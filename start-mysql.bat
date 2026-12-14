@echo off
rem ============================================================
rem  Khoi dong MySQL / MariaDB (mac dinh lay tu XAMPP)
rem  Sua MYSQL_BIN neu ban cai XAMPP o dia khac.
rem ============================================================
setlocal
set MYSQL_BIN=D:\xampp\mysql\bin
set DATA=%USERPROFILE%\Documents\mariadata

if not exist "%MYSQL_BIN%\mysqld.exe" (
    echo [LOI] Khong thay %MYSQL_BIN%\mysqld.exe
    echo Sua bien MYSQL_BIN trong file start-mysql.bat cho dung duong dan XAMPP.
    pause
    exit /b 1
)

if exist "%DATA%\my.ini" (
    echo Khoi dong MySQL voi data dir rieng: %DATA%
    start "MySQL (Quiz Arena)" "%MYSQL_BIN%\mysqld.exe" --defaults-file="%DATA%\my.ini" --standalone
) else (
    echo Khoi dong MySQL voi cau hinh XAMPP mac dinh
    start "MySQL (Quiz Arena)" "%MYSQL_BIN%\mysqld.exe" --defaults-file="%MYSQL_BIN%\my.ini" --standalone
)

echo Doi server khoi dong ...
timeout /t 8 >nul
"%MYSQL_BIN%\mysqladmin.exe" -u root --protocol=tcp -h 127.0.0.1 ping
pause
