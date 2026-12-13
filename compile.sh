#!/bin/bash
# ==============================================================================
# CraveGo - Compilation Script (No Maven)
# Member Responsibility: # Member 1 (Build and Runtime Architecture)
# ==============================================================================

echo "=================================================="
echo "    Compiling CraveGo Food Ordering System...    "
echo "=================================================="

# Create bin directory if not exists
mkdir -p bin

# Check if external JARs exist in lib
CP="src"
if [ -d "lib" ] && [ "$(ls -A lib 2>/dev/null)" ]; then
    CP="src:lib/*"
fi

# Compile all source files into bin
javac -d bin -cp "$CP" $(find src -name "*.java")

if [ $? -eq 0 ]; then
    echo " [SUCCESS] Compilation complete! Output classes are in bin/"
    echo " Run './run.sh' or 'java -cp \"bin:lib/*\" com.cravego.CraveGoApp' to start."
else
    echo " [ERROR] Compilation failed. Please check errors above."
    exit 1
fi
