# Task

Use the non-deprecated Material3 `ListItem` overload in the tokens list screen.

## Background

Material3 1.13 deprecates the `ListItem` overload with a `headlineContent` parameter. The new overload takes the
headline as a trailing `content` lambda. `TokenListItem` in
`shared/src/commonMain/kotlin/me/sdi/ethwallet/ui/wallet/TokensListScreen.kt` uses the old overload.

Found in the version catalog update (docs/tasks/done/update-library-versions/spec.md).

## Scope

- Move `TokenListItem` to the new `ListItem` overload without interaction handling. Keep
  `Modifier.toggleable` with `Role.Switch`.
- Do not use the `ListItem(checked, onCheckedChange, ...)` overload. It sets `Role.Checkbox`. It also shows checked
  rows with the selected container color.
- Keep the toggle semantics, the leading icons and the switch.
- Keep the rectangular row shape. The new overload has rounded corners by default.
- Use the Material3 default spacing of the new overload. The row height stays 72 dp. The vertical padding changes
  from 8 dp to 10 dp, or to 12 dp with a precision pointer. The gap next to the leading and trailing content changes
  from 16 dp to 12 dp.

## Definition of done

- No `ListItem` deprecation warning remains.
- The tokens list works as before. Only the spacing changes as described above.
- `./gradlew spotlessApply` and the shared and app tests pass.
