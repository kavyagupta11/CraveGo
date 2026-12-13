#!/bin/bash
# ==============================================================================
# CraveGo - Run Script (No Maven)
# Member Responsibility: # Member 1 (Build and Runtime Architecture)
# ==============================================================================

if [ ! -d "bin" ] || [ ! -f "bin/com/cravego/CraveGoApp.class" ]; then
    echo "Classes not found in bin/. Compiling first..."
    ./compile.sh
    if [ $? -ne 0 ]; then
        exit 1
    fi
fi

# Build classpath (bin directory + any jar in lib)
CP="bin"
if [ -d "lib" ] && [ "$(ls -A lib 2>/dev/null)" ]; then
    CP="bin:lib/*"
fi

java -cp "$CP" com.cravego.CraveGoApp
