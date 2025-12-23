#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
OUT_FILE="${OUT_FILE:-docs/openapi.runtime.yaml}"

curl -fsS "${BASE_URL}/v3/api-docs.yaml" -o "${OUT_FILE}"
echo "exported: ${OUT_FILE}"
