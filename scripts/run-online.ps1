# Chạy game và mở link công khai bằng Cloudflare Tunnel, để điện thoại dùng 4G cũng vào được.
# Gọi bằng run-online.bat. Tắt bằng Ctrl+C: link công khai đóng theo.
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$root = Split-Path $PSScriptRoot -Parent
$jar = Join-Path $root 'BE\target\dao-duc-game.jar'
$tool = Join-Path $root 'tools\cloudflared.exe'
$toolUrl = 'https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-windows-amd64.exe'
$port = 8090

if (-not (Test-Path $jar)) {
    Write-Host 'Chưa có file jar. Chạy build-all.bat trước.'
    exit 1
}
if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) {
    Write-Host "Cổng $port đang bận. Tắt cửa sổ game đang chạy rồi thử lại."
    exit 1
}

# Lần đầu: tải cloudflared (chương trình chính thức của Cloudflare)
if (-not (Test-Path $tool)) {
    Write-Host 'Cần tải cloudflared (khoảng 55 MB) từ:'
    Write-Host "  $toolUrl"
    if ((Read-Host 'Tải ngay? (y/n)') -ne 'y') { exit 1 }
    New-Item -ItemType Directory -Force (Split-Path $tool) | Out-Null
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    $ProgressPreference = 'SilentlyContinue'
    Invoke-WebRequest -Uri $toolUrl -OutFile "$tool.part" -UseBasicParsing
    Move-Item "$tool.part" $tool
}
# Chỉ chạy file có chữ ký số hợp lệ của Cloudflare
$signature = Get-AuthenticodeSignature $tool
if ($signature.Status -ne 'Valid' -or $signature.SignerCertificate.Subject -notmatch 'O="Cloudflare, Inc\."') {
    Write-Host "File $tool không có chữ ký hợp lệ của Cloudflare. Xóa file đó rồi chạy lại để tải mới."
    exit 1
}

$java = 'java'
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    $java = Join-Path $env:JAVA_HOME 'bin\java.exe'
}

$log = Join-Path $env:TEMP 'daoduc-tunnel.log'
$tunnel = Start-Process -FilePath $tool -NoNewWindow -PassThru `
    -ArgumentList 'tunnel', '--no-autoupdate', '--url', "http://localhost:$port" `
    -RedirectStandardError $log -RedirectStandardOutput "$log.out"

try {
    Write-Host 'Đang xin link công khai...'
    $publicUrl = $null
    for ($i = 0; $i -lt 60 -and -not $publicUrl -and -not $tunnel.HasExited; $i++) {
        Start-Sleep -Seconds 1
        # bỏ qua api.trycloudflare.com, địa chỉ đó chỉ xuất hiện trong thông báo lỗi
        $found = Select-String -Path $log -Pattern 'https://(?!api\.)[a-z0-9-]+\.trycloudflare\.com' | Select-Object -First 1
        if ($found) { $publicUrl = $found.Matches[0].Value }
    }
    if (-not $publicUrl) {
        Write-Host 'Không mở được link công khai. Kiểm tra mạng của laptop. Chi tiết:'
        Get-Content $log -Tail 8
        Write-Host 'Vẫn chơi được trong cùng Wi-Fi bằng run-game.bat.'
        exit 1
    }

    Write-Host ''
    Write-Host "Link công khai: $publicUrl"
    Write-Host "Mở màn chiếu trên laptop này: http://localhost:$port  (mã QR sẽ dùng link công khai)"
    Write-Host 'Link mới có thể cần khoảng 1 phút mới vào được. Tắt game: bấm Ctrl+C.'
    Write-Host ''
    & $java '-Dstdout.encoding=UTF-8' -jar $jar "--game.public-url=$publicUrl"
}
finally {
    if (-not $tunnel.HasExited) { Stop-Process -Id $tunnel.Id -Force }
}
