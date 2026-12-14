# Task

Remove `VisualTransformation` from the design system text fields.

## Background

Compose 1.13 deprecates `VisualTransformation` and `PasswordVisualTransformation`. The deprecation messages point
to `OutputTransformation` and to `SecureTextField` for passwords. The compiler shows warnings in these places:

- `shared/src/commonMain/kotlin/me/sdi/ethwallet/ui/designsystem/EthTextField.kt`: both `EthTextField` overloads
  take a `visualTransformation` parameter.
- `shared/src/commonMain/kotlin/me/sdi/ethwallet/ui/wallet/PasswordField.kt`: hides the password with
  `PasswordVisualTransformation`.

Only `PasswordField` passes `visualTransformation`. The other `EthTextField` callers do not use it.

Found in the version catalog update (docs/tasks/done/update-library-versions/spec.md).

## Scope

- Delete the `visualTransformation` parameter from both `EthTextField` overloads.
- Add a design system secure text field built on the Material3 `OutlinedSecureTextField`.
- Use it in `PasswordField`. Keep the show and hide password button.
- Keep the existing `PasswordField` behavior: max width, error state, keyboard options, IME actions,
  `NoPersonalizedLearningInput` and `isSensitiveData` semantics.

## Out of scope

- Moving the other text fields to `TextFieldState`.

## Definition of done

- No `VisualTransformation` deprecation warnings remain.
- Password input, password hiding and IME actions work as before on Android and Desktop.
- `./gradlew spotlessApply` and the shared and app tests pass.
