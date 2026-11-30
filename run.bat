@echo off
REM Compiles and runs Workout Log from the command line (without VS Code).
REM The JDBC driver .jar must be in the lib folder.
cd /d "%~dp0"
if not exist bin mkdir bin
javac -encoding UTF-8 -d bin src\WorkoutLog.java
if errorlevel 1 goto error
java -cp "bin;lib\*" WorkoutLog
goto :eof
:error
echo Compilation failed.
pause
