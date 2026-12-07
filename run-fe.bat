@echo off
rem Chay frontend o cong 5180
cd /d "%~dp0FE"
if not exist node_modules call npm install
call npm run dev
