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

## Decisions

- `EthSecureTextField` takes a `String` value. The view state stays an immutable `StateFlow`.
- `EthSecureTextField` owns the `TextFieldState`, the show and hide button, the text hiding, the password keyboard
  options and the `isSensitiveData` semantics.
- `PasswordField` keeps only `NoPersonalizedLearningInput` and the max width. `NoPersonalizedLearningInput` is in the
  wallet package, and the design system must not use the wallet package.
- `EthSecureTextField` reads the value only when it enters the composition. After that, it sends user changes to the
  ViewModel. No ViewModel writes the password from outside the field.
- `EthSecureTextField` uses `remember`, not `rememberTextFieldState`. The password must not go into the saved instance
  state. The ViewModel keeps the password across configuration changes.
- A hidden password uses `TextObfuscationMode.Hidden`. It masks all characters, like `PasswordVisualTransformation`.
- `REVIEW.md` lists the new Material import and the new design system field.

## Out of scope

- Moving the other text fields to `TextFieldState`.

## Definition of done

- No `VisualTransformation` deprecation warnings remain.
- Password input, password hiding and IME actions work as before on Android and Desktop.
- `./gradlew spotlessApply` and the shared and app tests pass.
