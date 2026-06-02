@echo off
REM Compile and launch Pac-Man.
setlocal
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\pacman\*.java || exit /b 1
java -cp out pacman.Main
