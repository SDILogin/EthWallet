# Task

Replace `compose.desktop.currentOs` with explicit Compose dependencies.

## Background

The Compose Multiplatform Gradle plugin 1.13 deprecates `compose.desktop.currentOs`. Compose now publishes one
desktop artifact with binaries for all desktop operating systems. Packaging removes the binaries of other operating
systems. These build scripts use `currentOs`:

- `shared/build.gradle.kts` (`desktopMain` dependencies).
- `desktopApp/build.gradle.kts` (`desktopMain` dependencies).

Found in the version catalog update (docs/tasks/done/update-library-versions/spec.md).

## Scope

- Remove `compose.desktop.currentOs` from both build scripts.
- `:shared` already declares the Compose dependencies in `commonMain`, so it only loses the `currentOs` line.
- `:desktopApp` gets the Compose dependencies that it uses from the version catalog, for example `libs.compose.ui`.
  `:shared` adds its Compose dependencies with `implementation`, so they are not on the `:desktopApp` compile
  classpath.
- Do not add new libraries.

## Definition of done

- No `currentOs` deprecation warning remains.
- The Desktop app starts and the DMG package builds and runs on Apple Silicon macOS.
- The DMG does not grow because of binaries for other operating systems.
- `./gradlew spotlessApply` and the desktop and shared tests pass.
