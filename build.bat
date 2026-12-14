@echo off
rem ============================================================
rem  Bien dich toan bo project
rem ============================================================
setlocal
cd /d "%~dp0"

call env.bat
if errorlevel 1 (
    pause
    exit /b 1
)

if not exist bin mkdir bin

echo Dang bien dich bang: %JAVAC%
dir /s /b src\*.java > sources.txt
"%JAVAC%" -encoding UTF-8 -d bin -cp "lib\gson-2.10.1.jar;lib\mysql-connector-j-8.4.0.jar" @sources.txt
set RESULT=%errorlevel%
del sources.txt >nul 2>nul

if not "%RESULT%"=="0" (
    echo [LOI] Bien dich that bai. Xem thong bao phia tren.
    pause
    exit /b 1
)

echo [OK] Bien dich thanh cong. Class files trong thu muc bin\
