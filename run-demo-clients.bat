@echo off
rem ============================================================
rem  Mo 3 cua so client cung luc (demo tren 1 may)
rem  Dang nhap 3 nickname khac nhau: An / Binh / Chi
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

start "Quiz Client - An"   "%JAVA%" -Dfile.encoding=UTF-8 -cp "%CP%" quizgame.client.ClientMain
start "Quiz Client - Binh" "%JAVA%" -Dfile.encoding=UTF-8 -cp "%CP%" quizgame.client.ClientMain
start "Quiz Client - Chi"  "%JAVA%" -Dfile.encoding=UTF-8 -cp "%CP%" quizgame.client.ClientMain
