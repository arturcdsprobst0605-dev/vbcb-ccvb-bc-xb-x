#!/bin/sh
# Requer JDK 25 e Gradle instalados. Gera o jar em build/libs/
set -e
[ -f gradlew ] || gradle wrapper --gradle-version 9.6.0
./gradlew build
echo "Pronto: veja a pasta build/libs (use o .jar que NAO termina em -sources)"
