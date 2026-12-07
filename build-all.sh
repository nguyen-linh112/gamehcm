#!/usr/bin/env sh
# Đóng gói cả game thành một file: BE/target/dao-duc-game.jar (cho macOS / Linux)
set -e
cd "$(dirname "$0")"

echo "[1/3] Build giao diện..."
(cd FE && npm install --no-audit --no-fund && npm run build)

echo "[2/3] Chép giao diện vào backend..."
rm -rf BE/src/main/resources/static
cp -r FE/dist BE/src/main/resources/static

echo "[3/3] Test và đóng gói backend..."
(cd BE && sh ./mvnw -B -q clean package)

echo "XONG: BE/target/dao-duc-game.jar"
