# Task

Remove `multiDexEnabled` from the app build script.

## Background

AGP 9.4 deprecates `multiDexEnabled`. Legacy multidex is only for minSdk 20 or lower. The app uses minSdk 26, so
native multidex always applies. `app/build.gradle.kts` still sets `multiDexEnabled = true`.

Found in the version catalog update (docs/tasks/done/update-library-versions/spec.md).

## Scope

- Remove `multiDexEnabled = true` from `app/build.gradle.kts`.

## Definition of done

- No `multiDexEnabled` deprecation warning remains.
- `./gradlew :app:assembleDebug :app:assembleRelease` passes.
- `./gradlew spotlessApply` and the app tests pass.
