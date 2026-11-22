@echo off
setlocal enabledelayedexpansion
rem Compila tutti i mod e li copia nella cartella mods di Minecraft.
rem Basta fare doppio clic su questo file (Minecraft deve essere chiuso).

set "JAVA_HOME=C:\Program Files\Java\jdk-25.0.2"
set "MODS=%APPDATA%\.minecraft\mods"
set "RADICE=%~dp0"
set PROGETTI=. cubo-del-tempo persiane lastre-verticali asfalto nuvole arredamento

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo ERRORE: non trovo Java 25 in "%JAVA_HOME%".
    goto fine_errore
)
if not exist "%MODS%" (
    echo ERRORE: non trovo la cartella dei mod "%MODS%".
    goto fine_errore
)
tasklist /fi "imagename eq javaw.exe" 2>nul | find /i "javaw.exe" >nul
if not errorlevel 1 (
    echo ERRORE: Minecraft e' aperto. Chiudilo e rilancia questo file.
    goto fine_errore
)

for %%p in (%PROGETTI%) do (
    echo.
    echo ===== Compilo %%p =====
    pushd "%RADICE%%%p"
    call ".\gradlew.bat" build --console=plain
    if errorlevel 1 (
        popd
        echo.
        echo ERRORE: la compilazione di %%p non e' riuscita. Non ho installato niente di %%p.
        goto fine_errore
    )
    rem copia solo il jar del mod, non quello con i sorgenti (Minecraft lo caricherebbe due volte)
    for %%f in (build\libs\*.jar) do (
        set "NOME=%%~nf"
        if /i "!NOME:~-8!" neq "-sources" (
            copy /y "%%f" "%MODS%" >nul
            echo Installato %%~nxf
        )
    )
    popd
)

echo.
echo ===== Fatto. Mod nella cartella di Minecraft: =====
dir /b "%MODS%"
echo.
echo Apri il launcher, scegli il profilo fabric-loader-26.3 e gioca.
if /i not "%~1"=="nopause" pause
exit /b 0

:fine_errore
echo.
if /i not "%~1"=="nopause" pause
exit /b 1
