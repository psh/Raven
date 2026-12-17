#!/bin/sh
# PROTOTYPE: serve the three variants with Zensical (installs it in a venv on first run).
cd "$(dirname "$0")"
V="${VENV:-.venv}"
[ -x "$V/bin/zensical" ] || { python3 -m venv "$V" && "$V/bin/pip" -q install zensical==0.1.6; }
exec "$V/bin/zensical" serve
