@echo off
REM Requer JDK 25 e Gradle instalados. Gera o jar em build\libs\
if not exist gradlew.bat call gradle wrapper --gradle-version 9.6.0
call gradlew.bat build
echo Pronto: veja a pasta build\libs (use o .jar que NAO termina em -sources)
pause
