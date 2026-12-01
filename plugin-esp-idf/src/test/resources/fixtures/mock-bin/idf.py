#!/usr/bin/env bash

echo "MOCK_IDF_CALLED_WITH: $*"
mkdir -p build
touch build/test-fw.bin
