# 잔화: 마지막 종례 (Last Class)
Minecraft Java Edition 26.4.x / Fabric story-horror mod.

A story-driven exploration mod about an abandoned school, distorted memories, and a forgotten fire. The project replaces the former Android app in this repository.

## Current gameplay
- Use the **낡은 출석부** to summon the abandoned school.
- Explore the classroom, staff room, archive and burned annex.
- Avoid the 빈자리 and 종례 선생님.
- Collect four memory clues: class photo, teacher's note, fire report and old keyring.
- Use the keyring near the annex iron gate, then collect the final records.
- The school map reports how many clues have been recorded. Progress is stored on the player.

## Build
The source tree is in `LastClass_Fabric_26.4_Source.tar.xz`. GitHub Actions extracts it and builds the mod with Java 25 and Gradle 9.9.

1. Open **Actions**.
2. Select **Build Last Class Fabric Mod**.
3. Download the `lastclass-fabric-26.4` artifact from a successful run.
4. Put the built mod JAR in the Minecraft `mods` folder together with Fabric Loader and the matching Fabric API.

## Requirements
- Minecraft Java 26.4.1
- Fabric Loader 0.20.1+
- Fabric API 0.170.1+26.4.1
- Java 25 for development/building

## Local build
```bash
mkdir mod
tar -xJf LastClass_Fabric_26.4_Source.tar.xz -C mod
cd mod
gradle --no-daemon clean build
```

The playable campaign is an early release and is still being expanded. Back up worlds before testing. This mod is for Minecraft Java Edition; it is not an Android APK.
