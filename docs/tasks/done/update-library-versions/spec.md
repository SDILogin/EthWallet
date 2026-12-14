# Task

Update every version in `gradle/libs.versions.toml` to its latest stable release. Do not use alpha, beta, RC or
other pre-release versions.

## Scope

- Bump each catalog version that has a newer stable release, including the inline `androidx-ui-tooling` and
  `androidx-ui-tooling-preview` versions.
- Fix compile errors, API changes and new deprecation errors that the updates cause. New deprecation warnings
  stay as they are.
- Haze 2.x moves the blur effect to the `haze-blur` artifact. Add it to the catalog with the `haze` version and
  use `hazeBlur` in `EthButtonsLayout`.
- androidx Compose 1.13.1 and Compottie 2.4.0 require compileSdk 37.1 or later. Raise the `:app` and `:shared`
  compileSdk to 37.1. `:ethwallet-kotlin` passes its AAR metadata check and stays at 37.
- The docker-agent image installs `platforms;android-37.1` next to `platforms;android-37.0`.
- If a version cannot work with the others, use the newest stable version that works.
- No compatibility code for old versions.

## Out of scope

- New deprecation warnings from the updates:
  - `VisualTransformation` and `PasswordVisualTransformation` in `EthTextField` and `PasswordField`.
  - The Material3 `ListItem` overload with `headlineContent` in `TokensListScreen`.
  - `compose.desktop.currentOs` in the `:shared` and `:desktopApp` build scripts.
  - `multiDexEnabled` in the `:app` build script.

- The Gradle wrapper version.
- The Rust toolchain and Rust crates.
- New libraries, except artifacts that an updated library split out of itself.

## Definition of done

- Every catalog version is the latest stable release that works with the others.
- `./gradlew spotlessApply` makes no further changes.
- All modules that build on Linux compile.
- The shared and app unit tests pass. The shared unit tests run only on Apple Silicon macOS.
