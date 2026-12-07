@echo off
rem Chay ban dong goi, choi trong cung mang Wi-Fi
chcp 65001 >nul
set "JAR=%~dp0BE\target\dao-duc-game.jar"
if not exist "%JAR%" (
  echo Chưa có file jar. Chạy build-all.bat trước.
  pause
  exit /b 1
)
set "JAVA=java"
if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"

echo.
echo Mở màn chiếu trên laptop này: http://localhost:8090
echo Tắt game: bấm Ctrl+C
echo.
"%JAVA%" -Dstdout.encoding=UTF-8 -jar "%JAR%"
pause
