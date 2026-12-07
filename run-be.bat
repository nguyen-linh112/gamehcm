@echo off
rem Chay backend o cong 8090
rem JAVA_HOME tro sai thi bo qua, dung java co trong PATH
if not exist "%JAVA_HOME%\bin\java.exe" set "JAVA_HOME="
cd /d "%~dp0BE"
call "%~dp0BE\mvnw.cmd" spring-boot:run
