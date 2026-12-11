# AGENTS.md

Instructions for AI coding agents working on Pulse EMR. Read `DESIGN.md` before touching any UI.

## Project
Offline-first Android EMR. Kotlin, Jetpack Compose (Material 3), Room, DataStore, WorkManager. Package `com.pulse.emr`. All data stays on the device unless the user exports or syncs.

Layout: `data/` (Room entities, DAO, Repository, Settings), `ui/theme/` (Theme, Type), `ui/components/` (shared widgets, FloatingNavBar), `ui/screens/`, `ui/Nav.kt` (destinations), `ui/PulseViewModel.kt`, `util/` (PDF, QR, backup), `work/` (BackupWorker).

## Rules for every new or changed screen
1. Follow `DESIGN.md`. Build from the shared components in `ui/components/`; if one is missing, add it there (stream-aware via `LocalPulse.current.stream`) instead of styling inline.
2. Colors, shapes and type come from `MaterialTheme` only. No hardcoded hex except the allowed list in `DESIGN.md`.
3. New destination: add it to `Dest` in `Nav.kt`, register it in `MainActivity` NavHost, decide whether the dock shows, and map it to a dock tab in `FloatingNavBar`.
4. Every list gets an empty state; every action that can fail shows a message; long forms stay scrollable with the primary action reachable at large font scale.
5. Keep the prescription paper and PDF ink-on-white regardless of theme.
6. Privacy: no network calls, analytics or remote assets. Never log patient data. Backups stay encrypted.
7. Data changes need a Room migration and a test; never reset the database.
8. Settings are stored by enum name in DataStore. Do not rename or remove an existing enum value (`UiStyle.Stream` is shown as "Modern" on purpose); add new values instead.
9. Surfaces use `Modifier.glass(shape)` or `PulseCard`; never `surfaceContainer*.copy(alpha)`.
10. Third-party UI references (for example StreamLah, GPL-3.0) are look-and-feel only. Do not copy their code or assets.

## Definition of done
- Previews or screenshots checked in Light, Dark and AMOLED, Classic and Modern.
- Works at font scale 1.3 and on a 360 dp wide screen.
- Add a line to `CHANGELOG.md` and bump `versionCode` and `versionName` in `app/build.gradle.kts` for user-visible changes.
- Build: `./gradlew assembleDebug`. Fix warnings you introduce.

## Style of work
Small, focused diffs. Reuse before creating. Ask before adding dependencies. Comments only where the reason is not obvious.
