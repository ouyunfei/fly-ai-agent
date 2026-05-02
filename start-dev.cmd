@echo off
setlocal

REM =======================================================================
REM Fly AI Agent - launch dev environment (backend + mcp + frontend)
REM -----------------------------------------------------------------------
REM Opens 3 windows:
REM   1. MCP Server      (yu-image-search-mcp-server, port 8127)
REM   2. Backend         (Spring Boot main app,       port 8123)
REM   3. Frontend        (Vite,                       port 3000)
REM =======================================================================

set "ROOT=%~dp0"
set "FRONTEND=%ROOT%fly-ai-agent-frontend"
set "MCP=%ROOT%yu-image-search-mcp-server"
set "MVN=C:\Users\F\.tools\maven\apache-maven-3.9.12\bin\mvn.cmd"

echo.
echo ===========================================================
echo   Fly AI Agent  --  Starting dev environment
echo ===========================================================
echo   ROOT    : %ROOT%
echo   MCP     : port 8127  [mvnw spring-boot:run]
echo   Backend : port 8123  [mvn  spring-boot:run]  ctx /api
echo   Frontend: port 3000  [npm  run dev]
echo ===========================================================
echo.

if not exist "%MVN%" (
  echo [X] Maven not found: %MVN%
  echo     Please edit this script and set MVN to your mvn.cmd path.
  pause
  exit /b 1
)

if not exist "%MCP%\pom.xml" (
  echo [X] MCP pom.xml missing: %MCP%
  pause
  exit /b 1
)

if not exist "%FRONTEND%\package.json" (
  echo [X] Frontend package.json missing: %FRONTEND%
  pause
  exit /b 1
)

echo [1/3] Launching MCP server (port 8127)...
start "Fly AI MCP       [ :8127 ]" cmd /k "cd /d "%MCP%" && echo [MCP] starting on :8127 ... && mvnw.cmd spring-boot:run"

timeout /t 2 /nobreak > nul

echo [2/3] Launching backend (port 8123)...
start "Fly AI Backend   [ :8123 ]" cmd /k "cd /d "%ROOT%" && echo [BACKEND] starting on :8123 ... && "%MVN%" spring-boot:run"

timeout /t 2 /nobreak > nul

echo [3/3] Launching frontend (port 3000)...
start "Fly AI Frontend  [ :3000 ]" cmd /k "cd /d "%FRONTEND%" && echo [FRONTEND] starting on :3000 ... && npm run dev"

echo.
echo ===========================================================
echo   All three services are starting in their own windows.
echo -----------------------------------------------------------
echo   MCP ready     when you see: Tomcat started on port 8127
echo   Backend ready when you see: Tomcat started on port 8123
echo   Frontend ready when you see: VITE v5.x ready in xxx ms
echo.
echo   Open in browser: http://localhost:3000
echo ===========================================================
echo.
echo (You can close THIS launcher window now.)
timeout /t 5 > nul
endlocal
