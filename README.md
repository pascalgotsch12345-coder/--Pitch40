# Pitch40

Fabric-Client-Mod fuer Minecraft 1.21.4. Das Projekt verwendet Java 21,
Fabric Loom 1.9.2, Yarn 1.21.4+build.8 und Fabric API 0.119.2+1.21.4.

## Lokal bauen

Voraussetzungen:
- JDK 21
- Gradle 8.12 oder kompatible Version
- Internetzugang beim ersten Build, damit Gradle die Minecraft-/Fabric-Abhaengigkeiten laden kann

Windows: `build.bat`
Linux/macOS: `./build.sh`

Alternativ direkt im Projektordner: `gradle clean build`

Die fertige Mod-JAR liegt danach in `build/libs/`.

## Build ohne lokal installiertes Gradle

Das GitHub-Actions-Workflow unter `.github/workflows/build.yml` richtet Java 21
und Gradle 8.12 ein und baut das Projekt bei Push oder manuellem Start
(`workflow_dispatch`). Das Ergebnis wird als Artifact `jar` hochgeladen.

## Installation

Die gebaute JAR in den `mods`-Ordner einer Minecraft-Installation mit
Fabric Loader fuer Minecraft 1.21.4 legen. Fabric API muss ebenfalls installiert sein.
