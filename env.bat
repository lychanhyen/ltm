@echo off
rem ============================================================
rem  env.bat - Tim JDK va khai bao bien dung chung
rem  Duoc goi bang: call env.bat   (khong dung setlocal o day)
rem  Thu tu tim: .\jdk17  ->  %JAVA_HOME%  ->  %USERPROFILE%\Documents\jdk17\jdk-*
rem              ->  thu muc cai dat pho bien  ->  javac trong PATH
rem ============================================================

set "JAVA_HOME_LOCAL="

if exist "%~dp0jdk17\bin\javac.exe" set "JAVA_HOME_LOCAL=%~dp0jdk17"

if not defined JAVA_HOME_LOCAL if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JAVA_HOME_LOCAL=%JAVA_HOME%"

if not defined JAVA_HOME_LOCAL for /d %%D in ("%USERPROFILE%\Documents\jdk17\*") do if exist "%%D\bin\javac.exe" set "JAVA_HOME_LOCAL=%%D"
if not defined JAVA_HOME_LOCAL for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-*") do if exist "%%D\bin\javac.exe" set "JAVA_HOME_LOCAL=%%D"
if not defined JAVA_HOME_LOCAL for /d %%D in ("%ProgramFiles%\Java\jdk-*") do if exist "%%D\bin\javac.exe" set "JAVA_HOME_LOCAL=%%D"
if not defined JAVA_HOME_LOCAL for /d %%D in ("%ProgramFiles%\Amazon Corretto\jdk*") do if exist "%%D\bin\javac.exe" set "JAVA_HOME_LOCAL=%%D"
if not defined JAVA_HOME_LOCAL for /d %%D in ("%ProgramFiles%\Microsoft\jdk-*") do if exist "%%D\bin\javac.exe" set "JAVA_HOME_LOCAL=%%D"

if defined JAVA_HOME_LOCAL (
    set "JAVA=%JAVA_HOME_LOCAL%\bin\java.exe"
    set "JAVAC=%JAVA_HOME_LOCAL%\bin\javac.exe"
) else (
    set "JAVA=java"
    set "JAVAC=javac"
)

set "CP=bin;lib\gson-2.10.1.jar;lib\mysql-connector-j-8.4.0.jar"

"%JAVAC%" -version >nul 2>nul
if errorlevel 1 (
    echo [LOI] Khong tim thay JDK 17 tren may nay.
    echo        Cach xu ly ^(chon 1^):
    echo          1. Cai JDK 17 va them vao PATH
    echo          2. Chep thu muc JDK vao project:  jdk17\bin\javac.exe
    echo          3. Dat bien moi truong JAVA_HOME tro toi thu muc JDK
    exit /b 1
)

exit /b 0
