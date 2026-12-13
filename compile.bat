@echo off
rem ==============================================================================
rem CraveGo - Windows Compilation Script (No Maven)
rem Member Responsibility: # Member 1 (Build and Runtime Architecture)
rem ==============================================================================

echo ==================================================
echo     Compiling CraveGo Food Ordering System...    
echo ==================================================

if not exist bin mkdir bin

rem Compile all source files into bin (Windows uses semicolon for classpath)
javac -d bin -cp "src;lib/*" src/com/cravego/*.java src/com/cravego/common/*.java src/com/cravego/db/*.java src/com/cravego/models/*.java src/com/cravego/services/*.java src/com/cravego/ui/*.java

if %ERRORLEVEL% equ 0 (
    echo  [SUCCESS] Compilation complete! Output classes are in bin\
    echo  Run 'run.bat' to start the application.
) else (
    echo  [ERROR] Compilation failed. Please check errors above.
)
pause
