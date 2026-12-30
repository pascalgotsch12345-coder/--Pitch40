@echo off
setlocal
where java >nul 2>nul || (echo Java 21 oder neuer wird benoetigt.& exit /b 1)
where gradle >nul 2>nul || (echo Gradle 8.12 oder neuer wird benoetigt.& echo Installiere Gradle oder nutze GitHub Actions wie in README.md beschrieben.& exit /b 1)
gradle --version
if errorlevel 1 exit /b 1
gradle clean build
if errorlevel 1 exit /b 1
echo.
echo Fertige JAR-Datei(en) befinden sich in build\libs\
endlocal
