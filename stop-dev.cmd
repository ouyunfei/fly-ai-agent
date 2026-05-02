@echo off

REM =======================================================================
REM Fly AI Agent - stop dev environment
REM -----------------------------------------------------------------------
REM Kills:
REM   - processes on ports 8123 / 8127 / 3000
REM   - any java.exe / mvn.cmd / cmd.exe running spring-boot or fly-ai-agent
REM =======================================================================

echo.
echo ===========================================================
echo   Fly AI Agent -- Stopping dev environment
echo ===========================================================

echo [1/2] Killing Spring Boot / Maven processes...
powershell -NoProfile -Command ^
  "Get-CimInstance Win32_Process -Filter \"Name='java.exe' OR Name='mvn.cmd' OR Name='cmd.exe'\" | Where-Object { $_.CommandLine -like '*spring-boot*' -or $_.CommandLine -like '*fly-ai-agent*' -or $_.CommandLine -like '*yu-image-search-mcp-server*' } | ForEach-Object { Write-Host ('Killing PID {0}' -f $_.ProcessId); Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }"

echo [2/2] Killing processes holding ports 8123 / 8127 / 3000 ...
for %%P in (8123 8127 3000) do (
  for /f "tokens=5" %%A in ('netstat -ano ^| findstr :%%P ^| findstr LISTENING') do (
    echo   Port %%P held by PID %%A, killing...
    taskkill /F /PID %%A > nul 2>&1
  )
)

echo.
echo ===========================================================
echo   Done. You can safely run start-dev.cmd again.
echo ===========================================================
timeout /t 3 > nul
