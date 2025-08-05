@echo off
echo Building Tank Wars Game...

:: Create directories if they don't exist
if not exist "build" mkdir build

:: Compile the main file
echo Compiling Java files...
javac -d build src/TankWarsGame.java

if %ERRORLEVEL% EQU 0 (
    echo Compilation successful!
    echo.
    echo To run the game, use: java -cp build TankWarsGame
    echo Or run: run.bat
) else (
    echo Compilation failed!
)

pause