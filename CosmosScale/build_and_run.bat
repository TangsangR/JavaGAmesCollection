@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out

echo Compiling Cosmos Scale...
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo Build failed. Ensure JDK 11+ is installed and javac is on PATH.
    del sources.txt
    pause
    exit /b 1
)
del sources.txt

echo Copying resources...
xcopy /E /I /Y resources\* out\ > nul

echo Packaging CosmosScale.jar...
jar cfm CosmosScale.jar manifest.txt -C out .

echo Launching Cosmos Scale...
java -jar CosmosScale.jar
endlocal
