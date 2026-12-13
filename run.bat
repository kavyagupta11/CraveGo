@echo off
rem ==============================================================================
rem CraveGo - Windows Execution Script (No Maven)
rem Member Responsibility: # Member 1 (Build and Runtime Architecture)
rem ==============================================================================

if not exist bin\com\cravego\CraveGoApp.class (
    echo Classes not found in bin\. Compiling first...
    call compile.bat
)

rem Windows uses semicolon for classpath
java -cp "bin;lib/*" com.cravego.CraveGoApp
pause
