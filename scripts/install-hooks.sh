#!/bin/sh
# Installs EduCloud's version-controlled Git pre-commit secret-scanning hook locally.
set -eu

REPO_ROOT="$(git rev-parse --show-toplevel)"
SRC="$REPO_ROOT/scripts/hooks/pre-commit"
DST="$REPO_ROOT/.git/hooks/pre-commit"

cp "$SRC" "$DST"
chmod +x "$DST"
echo "Installed pre-commit hook to $DST"

if ! command -v gitleaks >/dev/null 2>&1; then
  echo "Tip: Install Gitleaks for full secret scanning: https://github.com/gitleaks/gitleaks"
fi
