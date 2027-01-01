#!/usr/bin/env bash
# Builds the Getting started project of a published version as a new user gets it: bash .github/getting-started.sh X.Y.Z

set -euo pipefail

VERSION=${1:?usage: bash .github/getting-started.sh X.Y.Z}
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd -P)
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

native() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else printf '%s' "$1"; fi; }

curl -fsSL --retry 3 -o "$WORK/archive.tar.gz" "https://static.kintsugi-engine.com/getting-started/$VERSION.tar.gz"
(cd "$WORK" && tar -xzf archive.tar.gz)
grep -q "\"com.fromcrackpot:kintsugi-game-engine:$VERSION\"" "$WORK/project/build.gradle.kts" \
  || { echo "the archive's project does not use kintsugi-game-engine $VERSION" >&2; exit 1; }

# The jar holds everything `run` needs, so this also downloads the runtime files `build` never asks for.
cd "$ROOT"
sh ./gradlew -p "$(native "$WORK/project")" build packageUberJarForCurrentOS --no-daemon --console=plain </dev/null
echo "Getting started $VERSION builds from the published files."
