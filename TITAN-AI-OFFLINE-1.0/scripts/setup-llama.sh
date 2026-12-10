#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$ROOT/third_party"
REPO="$ROOT/third_party/llama.cpp"
COMMIT="60caf03"
if [ ! -d "$REPO/.git" ]; then git clone --filter=blob:none https://github.com/ggml-org/llama.cpp.git "$REPO"; fi
git -C "$REPO" fetch origin "$COMMIT"
git -C "$REPO" checkout --detach "$COMMIT"
echo "llama.cpp pinned to $COMMIT"
