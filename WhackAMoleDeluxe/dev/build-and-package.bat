@echo off
setlocal
rem ============================================================
rem  Whack-a-Mole Deluxe - dev build & packaging script
rem  Produces:
rem    release\whackamole-deluxe.jar         (portable, needs Java)
rem    release\Whack-a-Mole Deluxe\          (native .exe app image,
rem                                           bundles its own runtime)
rem ============================================================
cd /d "%~dp0"

if not exist out        mkdir out
if not exist dist       mkdir dist
if not exist icon       mkdir icon
if not exist ..\release mkdir ..\release

echo [1/4] Compiling sources...
javac -encoding UTF-8 -d out src\WhackAMoleDeluxe.java || goto :err

echo [2/4] Generating icon (if missing)...
if not exist icon\icon.ico (
    javac -d out tools\IconGen.java || goto :err
    java -cp out IconGen icon\icon.ico || goto :err
)

echo [3/4] Building portable jar...
jar --create --file dist\whackamole-deluxe.jar --main-class WhackAMoleDeluxe -C out WhackAMoleDeluxe.class WhackAMoleDeluxe$Mole.class WhackAMoleDeluxe$Particle.class WhackAMoleDeluxe$FloatText.class WhackAMoleDeluxe$MenuButton.class WhackAMoleDeluxe$GamePanel.class || goto :err
copy /y dist\whackamole-deluxe.jar ..\release\ >nul

echo [4/4] Packaging native app image (.exe)...
if exist "..\release\Whack-a-Mole Deluxe" rmdir /s /q "..\release\Whack-a-Mole Deluxe"
jpackage --type app-image --name "Whack-a-Mole Deluxe" --input dist --main-jar whackamole-deluxe.jar --icon icon\icon.ico --app-version 1.0 --vendor "Meadow Games" --dest ..\release --add-modules java.base,java.desktop || goto :err

echo.
echo BUILD OK
echo   Portable jar : release\whackamole-deluxe.jar
echo   Player build : release\Whack-a-Mole Deluxe\Whack-a-Mole Deluxe.exe
exit /b 0

:err
echo BUILD FAILED
exit /b 1
