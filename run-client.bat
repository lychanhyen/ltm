@echo off
rem ============================================================
rem  Chay MOT MAY KHACH (giao dien Swing)
rem ============================================================
cd /d "%~dp0"

call env.bat
if errorlevel 1 (
    pause
    exit /b 1
)

if not exist "bin\quizgame\client\ClientMain.class" (
    echo Chua bien dich, dang chay build.bat ...
    call build.bat
    if errorlevel 1 exit /b 1
)

"%JAVA%" -Dfile.encoding=UTF-8 -cp "%CP%" quizgame.client.ClientMain
pause
