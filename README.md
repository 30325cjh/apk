# 잔화: 마지막 종례 (Last Class)
Minecraft Java Edition 26.4.1 / Fabric story-horror mod.

A story-driven exploration mod about an abandoned school, distorted memories, and a forgotten fire. This repository replaces the former Android app project.

## Gameplay included in this source build
- Use the 낡은 출석부 to summon a ruined school set piece in the world.
- Explore a classroom, corridor, staff room, archive and burned annex.
- Encounter two custom hostile entities: 빈자리 and 종례 선생님.
- Collect story clues: class photo, teacher's note, fire report, bell fragment and old keyring.
- Use the keyring to open the annex gate; finding the clues advances the ending.
- Story progress is stored on the player.

## Build and install
1. Open **Actions** and select **Build Last Class Fabric Mod**.
2. Wait for a successful run.
3. Download the `lastclass-fabric-26.4` artifact.
4. Put the JAR in the Minecraft `mods` folder with Fabric Loader and the matching Fabric API.

The source archive is stored as base64 chunks under `modsrc/`. The workflow reassembles and verifies it before building. This avoids binary corruption in repository upload.

## Requirements
- Minecraft Java Edition 26.4.1
- Fabric Loader 0.20.1+
- Fabric API 0.170.1+26.4.1
- Java 25 for development/building

For local builds, reassemble the source archive:
```bash
cat modsrc/lastclass-00.b64 modsrc/lastclass-01.b64 modsrc/lastclass-02.b64 modsrc/lastclass-03.b64 | base64 -d > LastClass_Fabric_26.4_Source.tar.xz
xz -t LastClass_Fabric_26.4_Source.tar.xz
mkdir mod && tar -xJf LastClass_Fabric_26.4_Source.tar.xz -C mod
gradle --no-daemon -p mod clean build
```

The mod is an early playable foundation, not a fully polished campaign. Back up worlds before testing.
