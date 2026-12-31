# Import status

Source: https://github.com/judejulius/jarvis
Audited source revision: `855bdd08`
Target repository: https://github.com/playerak129-dev/JARVIS_HT
Target branch: `dev`

## Imported

- `LICENSE` — upstream licence text.
- `NOTICE` — copyright, attribution and licence history.
- `settings.gradle.kts` — Gradle project settings.
- `build.gradle.kts` — root Android/Kotlin plugin configuration.
- `app/build.gradle.kts` — Android application build configuration and dependencies.

## Still missing

The Android application source tree, resources, tests, Gradle wrapper, CI workflows, native libraries and model assets have not yet been verified as imported. This is not a complete source import and must not be treated as buildable.

## Validation

No Gradle build or Android test has been run from this repository.

## Integration constraints

- Preserve upstream copyright notices and file-level licences.
- Track third-party model licences separately from the app's GPL licence.
- Do not integrate the proposed Haitian Creole STT/TTS models until runtime compatibility, Android ABI, redistribution terms and memory use are verified.
- Keep sensitive Android actions behind explicit user confirmation.
