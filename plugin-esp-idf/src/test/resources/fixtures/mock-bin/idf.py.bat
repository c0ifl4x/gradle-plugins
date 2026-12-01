@echo off
echo MOCK_IDF_CALLED_WITH: %*
if not exist build mkdir build
type nul > build\test-fw.bin
