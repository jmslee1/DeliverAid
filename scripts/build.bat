@echo off
rem ======================================================================
rem DeliverAid build: compiles the sources, makes three runnable JARs
rem (console, driver app, server), generates the Javadoc site, and makes
rem a jpackage app image of the console.
rem
rem Run from anywhere:  scripts\build.bat
rem Output:             build\jars, build\javadoc, build\image\DeliverAid
rem ======================================================================
setlocal EnableDelayedExpansion

rem ---- Edit these paths if yours differ ----------------------------------
set "FX_LIB=C:\javafx-sdk-27.0.1.1\lib"
set "FX_JMODS=C:\javafx-jmods-27.0.1.1"
set "SQLITE_JAR=lib\sqlite-jdbc-3.54.1.0.jar"
set "VERSION=1.0.0"
rem -----------------------------------------------------------------------

cd /d "%~dp0.."
set "FX_MODULES=javafx.controls,javafx.fxml"
for %%F in ("%SQLITE_JAR%") do set "SQLITE_NAME=%%~nxF"

if not exist "%FX_LIB%\javafx.controls.jar" (
    echo JavaFX SDK not found at %FX_LIB%. Edit FX_LIB at the top of this script.
    exit /b 1
)
if not exist "%SQLITE_JAR%" (
    echo SQLite driver not found at %SQLITE_JAR%. Edit SQLITE_JAR at the top of this script.
    exit /b 1
)

echo [1/5] Cleaning build folder
if exist build rmdir /s /q build
mkdir build\classes build\jars build\package

echo [2/5] Compiling
dir /s /b src\*.java > build\sources.txt
javac -encoding UTF-8 -Xlint:all ^
    --module-path "%FX_LIB%" --add-modules %FX_MODULES% ^
    -cp "%SQLITE_JAR%" -d build\classes @build\sources.txt
if errorlevel 1 (
    echo Compilation failed.
    exit /b 1
)
xcopy /e /q /y resources\* build\classes\ > nul

echo [3/5] Making runnable JARs
copy /y "%SQLITE_JAR%" build\jars\ > nul
> build\manifest-db.txt (
    echo Class-Path: %SQLITE_NAME%
    echo Enable-Native-Access: ALL-UNNAMED
)
jar --create --file build\jars\deliveraid-console.jar --main-class deliveraid.app.Launcher ^
    --manifest build\manifest-db.txt -C build\classes .
jar --create --file build\jars\deliveraid-server.jar --main-class deliveraid.server.ServerMain ^
    --manifest build\manifest-db.txt -C build\classes .
jar --create --file build\jars\deliveraid-driver.jar --main-class deliveraid.client.DriverClientFrame ^
    -C build\classes .
if errorlevel 1 (
    echo JAR creation failed.
    exit /b 1
)

> build\jars\run-console.bat (
    echo @echo off
    echo cd /d "%%~dp0"
    echo java --module-path "%FX_LIB%" --add-modules %FX_MODULES% --enable-native-access=javafx.graphics,ALL-UNNAMED -jar deliveraid-console.jar
)
> build\jars\run-server.bat (
    echo @echo off
    echo cd /d "%%~dp0"
    echo java -jar deliveraid-server.jar
)
> build\jars\run-driver.bat (
    echo @echo off
    echo cd /d "%%~dp0"
    echo start "" javaw -jar deliveraid-driver.jar
)

echo [4/5] Generating Javadoc
javadoc -quiet -encoding UTF-8 -docencoding UTF-8 -charset UTF-8 ^
    -d build\javadoc -windowtitle "DeliverAid %VERSION%" -doctitle "DeliverAid %VERSION% API" ^
    -author -Xdoclint:all ^
    --module-path "%FX_LIB%" --add-modules %FX_MODULES% -cp "%SQLITE_JAR%" ^
    -sourcepath src -subpackages deliveraid
if errorlevel 1 (
    echo Javadoc failed.
    exit /b 1
)

echo [5/5] Making the console app image with jpackage
if not exist "%FX_JMODS%\javafx.controls.jmod" (
    echo Skipped: JavaFX jmods not found at %FX_JMODS%.
    echo Download the JavaFX jmods for Windows from https://gluonhq.com/products/javafx/
    echo and set FX_JMODS at the top of this script.
    goto done
)
copy /y build\jars\deliveraid-console.jar build\package\ > nul
copy /y "%SQLITE_JAR%" build\package\ > nul
set "DEPS=java.base,java.desktop,java.sql,javafx.controls,javafx.fxml"
for /f "delims=" %%M in ('jdeps --print-module-deps --ignore-missing-deps --multi-release 26 --module-path "%FX_LIB%" -cp "%SQLITE_JAR%" build\jars\deliveraid-console.jar 2^>nul') do set "DEPS=%%M"
echo Modules: !DEPS!,jdk.localedata
jpackage --type app-image --dest build\image --name DeliverAid --app-version %VERSION% ^
    --vendor "James Lee" --description "Courier dispatch console" ^
    --input build\package --main-jar deliveraid-console.jar --main-class deliveraid.app.Launcher ^
    --module-path "%FX_JMODS%" --add-modules !DEPS!,jdk.localedata ^
    --java-options "--enable-native-access=javafx.graphics,ALL-UNNAMED"
if errorlevel 1 (
    echo jpackage failed.
    exit /b 1
)

:done
echo.
echo Done.
echo   JARs:      build\jars   (run-console.bat, run-driver.bat, run-server.bat)
echo   Javadoc:   build\javadoc\index.html
if exist build\image\DeliverAid echo   App image: build\image\DeliverAid\DeliverAid.exe
endlocal
