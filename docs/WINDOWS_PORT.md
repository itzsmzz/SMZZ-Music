# MUSIZZZ Windows Desktop port

This module is intentionally isolated from the Android application.

## Current milestone

- Adds a Compose Multiplatform JVM desktop target.
- Configures Windows MSI and EXE packaging.
- Adds a first desktop shell using the MUSIZZZ dark, glass-inspired visual direction.
- Leaves the Android application source, package, playback service, settings, and existing screens untouched.

## Porting rules

1. Android remains the visual and behavioural source of truth.
2. Do not redesign or remove Android screens to make desktop work.
3. Extract platform-neutral models and business logic only after checking their Android dependencies.
4. Replace Android-only services with desktop implementations behind shared interfaces.
5. Port UI components in small groups and compare each against Android before moving on.
6. Do not enable playback controls until the Windows playback backend is implemented and tested.

## Build

On Windows with JDK 25:

```powershell
.\gradlew.bat :desktopApp:run
.\gradlew.bat :desktopApp:packageReleaseDistributionForCurrentOS
```

The Windows workflow packages MSI/EXE installers and uploads them as a CI artifact.

## Not implemented yet

The first shell is not a finished music player. Playback, library access, lyrics, queue, analytics, sync, media keys, and Android companion control still need platform-specific implementations and parity testing.
