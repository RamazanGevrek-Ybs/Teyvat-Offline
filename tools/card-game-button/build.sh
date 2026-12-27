#!/bin/sh
# usage: build.sh LUAC : LUAC is a luac 5.3 that writes the client's format (see README.md)
cd "$(dirname "$0")" && t=$(mktemp) && "$1" -s -o "$t" button.lua &&
    python3 renumber.py "$t" ../../src/main/resources/lua/card_autoplay.luac; rm -f "$t"
