#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

if ! command -v java >/dev/null 2>&1; then
  echo "Java 17 or newer is required."
  exit 1
fi
if ! command -v node >/dev/null 2>&1; then
  echo "Node.js is required for the game interface."
  exit 1
fi

mkdir -p data
if [[ ! -d frontend/node_modules ]]; then
  echo "Installing frontend dependencies..."
  (cd frontend && npm install)
fi

export MAVEN_OPTS="${MAVEN_OPTS:-} --enable-native-access=ALL-UNNAMED"
./mvnw -q -DskipTests spring-boot:run &
BACKEND=$!
cleanup() {
  kill "$BACKEND" >/dev/null 2>&1 || true
}
trap cleanup EXIT INT TERM

echo "Waiting for the Java backend..."
ready=0
for _ in $(seq 1 90); do
  if curl -sf http://localhost:8080/api/health >/dev/null; then
    ready=1
    break
  fi
  sleep 1
done
if [[ "$ready" -ne 1 ]]; then
  echo "Backend did not become healthy on http://localhost:8080"
  exit 1
fi

echo ""
echo "Backend   http://localhost:8080"
echo "Play      http://localhost:5173"
echo ""
cd frontend
npm run dev -- --host 127.0.0.1 --port 5173
