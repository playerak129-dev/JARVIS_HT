# Import status

Source: https://github.com/judejulius/jarvis
Audited source revision: `855bdd08`
Target repository: https://github.com/playerak129-dev/JARVIS_HT
Target branch: `dev`

## Files verified in the target branch

- `LICENSE` and `NOTICE`
- `settings.gradle.kts` and root `build.gradle.kts`
- `app/build.gradle.kts`
- `gradlew` and `gradle/wrapper/gradle-wrapper.properties`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/jarvis/assistant/ui/MainActivity.kt`
- `app/src/main/java/com/jarvis/assistant/agent/PhoneAgent.kt`

The checks above confirm that the Android source tree and build entry points exist on `dev`. They do not establish that every upstream file was imported or that the branch is buildable.

## Remaining import verification

- Compare the complete target tree against upstream revision `855bdd08`.
- Confirm all required source, resources, tests, wrapper files and CI workflows are present.
- Identify intentional exclusions, generated files, binaries and large model assets.
- Verify exact upstream file revisions before modifying the voice pipeline.

## Validation

No Gradle build, automated test or physical-device test has been run from this repository. Do not claim build success until those checks actually pass.

## Integration constraints

- Preserve upstream copyright notices and file-level licences.
- Track third-party model licences separately from the app's GPL licence.
- Do not integrate the proposed Haitian Creole STT/TTS models until runtime compatibility, Android ABI, redistribution terms and memory use are verified.
- Keep sensitive Android actions behind explicit user confirmation.
