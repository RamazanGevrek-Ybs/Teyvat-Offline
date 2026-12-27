#!/bin/sh
# Builds src/main/resources/gcg/rules.js. Usage: ./build.sh [work folder]
set -e
here=$(cd "$(dirname "$0")" && pwd)
work=${1:-$(mktemp -d)}
out="$here/../../src/main/resources/gcg"
mkdir -p "$work" "$out"
if [ ! -d "$work/node_modules" ]; then
    python3 -I "$here/npmget.py" "$work" @gi-tcg/data@0.23.0 @gi-tcg/core@0.23.0 \
        fast-text-encoding@1.0.6 core-js@3.52.0 @esbuild/linux-x64@0.28.2 > "$work/list.txt"
fi
grep -v esbuild "$work/list.txt" | sort > "$out/VERSIONS.txt"
chmod +x "$work/node_modules/@esbuild/linux-x64/bin/esbuild"
NODE_PATH="$work/node_modules" "$work/node_modules/@esbuild/linux-x64/bin/esbuild" "$here/main.js" \
    "--alias:card-registry=$work/node_modules/@gi-tcg/data/dist/begin.js" \
    --bundle --format=iife --platform=neutral --main-fields=module,main --conditions=import \
    --target=es2023 --minify-whitespace --minify-syntax --legal-comments=eof '--external:node:*' \
    '--define:process.env.NODE_ENV="production"' --outfile="$out/rules.js"
# The engine in the server has no Unicode tables, so it does not know the name "ASCII".
sed -i 's#/\\P{ASCII}/u#/[^\\x00-\\x7F]/u#g' "$out/rules.js"
if grep -q '\\[pP]{' "$out/rules.js"; then
    echo "rules.js still has a pattern the engine in the server does not know" >&2
    exit 1
fi
