@echo off
REM Starts the API without Maven forking a second java.exe.
REM Use this if: ./mvnw.cmd spring-boot:run  -> CreateProcess error=5 Access is denied
cd /d "%~dp0"

echo Building...
call mvnw.cmd -DskipTests package
if errorlevel 1 exit /b 1

echo Starting campus-erp-backend...
java -jar target\campus-erp-backend-0.1.0.jar
