# SMZZ Music for Windows

The standalone Windows desktop client lives in this folder so it does not change the Android Gradle project.

## Build

Requirements:
- JDK 17
- Gradle 8.14.3 or compatible

From the repository root:

```powershell
gradle -p desktop packageExe
```

The installer is generated under:

```
desktop/build/compose/binaries/main/exe/
```

## Current preview scope

This first desktop foundation establishes the Windows application shell and Material OS / Liquid Glass visual direction:
- Responsive three-column desktop layout
- Home and local library views
- Multi-file local audio import
- Track selection and a desktop player control surface

Playback engine, metadata extraction, synced lyrics, Smart Queue, account sync, and the web client are subsequent milestones. The current play controls are UI scaffolding and do not yet decode or play audio.
