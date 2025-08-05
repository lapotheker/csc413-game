@echo off
echo Running Tank Wars Game...

:: Check if compiled classes exist
if not exist "build\TankWarsGame.class" (
    echo Game not compiled! Run build.bat first.
    pause
    exit /b 1
)

:: Run the game
java -cp build TankWarsGame

pause