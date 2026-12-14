# Task

Use the non-deprecated Material3 `ListItem` overload in the tokens list screen.

## Background

Material3 1.13 deprecates the `ListItem` overload with a `headlineContent` parameter. The new overload takes the
headline as a trailing `content` lambda. `TokenListItem` in
`shared/src/commonMain/kotlin/me/sdi/ethwallet/ui/wallet/TokensListScreen.kt` uses the old overload.

Found in the version catalog update (docs/tasks/done/update-library-versions/spec.md).

## Scope

- Move `TokenListItem` to the new `ListItem` overload. Material3 1.13 also has a
  `ListItem(checked, onCheckedChange, ...)` overload, which can replace `Modifier.toggleable`.
- Keep the toggle semantics, the leading icons and the switch.

## Definition of done

- No `ListItem` deprecation warning remains.
- The tokens list looks and works as before.
- `./gradlew spotlessApply` and the shared and app tests pass.
