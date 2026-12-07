@echo off
rem Chay game va mo link cong khai (Cloudflare Tunnel). Dien thoai dung 4G cung vao duoc.
chcp 65001 >nul
powershell -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\run-online.ps1"
pause
