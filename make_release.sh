#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
bash prepare_publish.sh
mkdir -p release
cp publish/mcfriend-fabric-1.21.1-publish.zip release/mcfriend-fabric-1.21.1.zip
