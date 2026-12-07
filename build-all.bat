@echo off
rem Dong goi ca game thanh MOT file: BE\target\dao-duc-game.jar
chcp 65001 >nul
setlocal
rem JAVA_HOME tro sai thi bo qua, dung java co trong PATH
if not exist "%JAVA_HOME%\bin\java.exe" set "JAVA_HOME="

echo [1/3] Build giao diện...
cd /d "%~dp0FE"
call npm install --no-audit --no-fund
if errorlevel 1 goto :fail
call npm run build
if errorlevel 1 goto :fail

echo [2/3] Chép giao diện vào backend...
if exist "%~dp0BE\src\main\resources\static" rmdir /s /q "%~dp0BE\src\main\resources\static"
xcopy /e /i /q /y dist "%~dp0BE\src\main\resources\static" >nul
if errorlevel 1 goto :fail

echo [3/3] Test và đóng gói backend...
cd /d "%~dp0BE"
call "%~dp0BE\mvnw.cmd" -B -q clean package
if errorlevel 1 goto :fail

echo.
echo XONG: %~dp0BE\target\dao-duc-game.jar
exit /b 0

:fail
echo.
echo LỖI, xem thông báo phía trên. Nếu game đang chạy thì tắt đi rồi build lại.
exit /b 1
