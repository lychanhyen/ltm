@echo off
rem ============================================================
rem  Chay kich ban kiem thu tu dong (test/TestGame.java)
rem  - Khoi dong server trong cung JVM
rem  - 2 client TCP choi het 10 cau
rem  - Kiem tra UDP discovery, HTTP, RMI va ghi du lieu vao MySQL
rem  Luu y: can MySQL dang chay de test phan JDBC.
rem ============================================================
setlocal
cd /d "%~dp0"

call env.bat
if errorlevel 1 (
    pause
    exit /b 1
)

if not exist "bin\quizgame\server\ServerMain.class" (
    echo Chua bien dich, dang chay build.bat ...
    call build.bat
    if errorlevel 1 exit /b 1
)

echo Dang bien dich kich ban test ...
"%JAVAC%" -encoding UTF-8 -d test -cp "bin;lib\gson-2.10.1.jar;lib\mysql-connector-j-8.4.0.jar" test\TestGame.java
if errorlevel 1 (
    pause
    exit /b 1
)

echo Dang chay test ...
"%JAVA%" -Dfile.encoding=UTF-8 -cp "test;bin;lib\gson-2.10.1.jar;lib\mysql-connector-j-8.4.0.jar" TestGame
pause
