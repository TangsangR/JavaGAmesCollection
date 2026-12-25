@echo off
setlocal
cd /d "%~dp0"

if not exist out mkdir out

echo Compiling Bagh Chal Java source files...
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo Build failed. Make sure JDK 11+ is installed and javac is on PATH.
    del sources.txt
    pause
    exit /b 1
)
del sources.txt

echo Copying resources...
xcopy /E /I /Y resources\* out\ > nul

echo Packaging BaghChal.jar...
jar cfm BaghChal.jar manifest.txt -C out .

echo Launching Bagh Chal...
java -jar BaghChal.jar
endlocal
