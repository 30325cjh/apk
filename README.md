# 잔화: 마지막 종례 (Last Class)
Minecraft Java Edition 26.4.1 / Fabric story-horror mod.

A story-driven exploration mod about an abandoned school, distorted memories, and a forgotten fire. This repository replaces the former Android app project.

## Gameplay in this source build
- Use the 낡은 출석부 to summon a ruined school set piece in the world.
- Explore a classroom, corridor, staff room, archive and burned annex.
- Encounter two custom entities: 빈자리 and 종례 선생님.
- Collect the class photo, teacher's note, fire report and old keyring.
- Recover the memories and return to the bell to trigger the ending.
- Story progress is tracked per player.

## Build and install
1. Open **Actions** and select **Build Last Class Fabric Mod**.
2. Wait for a successful run.
3. Download the **lastclass-fabric-26.4** artifact.
4. Put the JAR in the Minecraft `mods` folder with Fabric Loader and Fabric API 0.170.0+26.4.1 or newer.

## Requirements
- Minecraft Java Edition 26.4.1
- Fabric Loader 0.20.1+
- Fabric API 0.170.0+26.4.1
- Java 25 for development/building

The GitHub Actions workflow reassembles and verifies the source archive, aligns the Fabric API metadata and compile dependency with 0.170.0, then builds and uploads the JAR.

This is a first playable story scenario, not a polished multi-region campaign. Back up worlds before testing.
