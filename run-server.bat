@echo off
rem ============================================================
rem  Chay MAY CHU (TCP 5050 + UDP 5051 + Multicast 5052 + HTTP 8080 + RMI 1099)
rem ============================================================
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

"%JAVA%" -Dfile.encoding=UTF-8 -cp "%CP%" quizgame.server.ServerMain
pause
