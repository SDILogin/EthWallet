package me.sdi.ethwallet.ui.designsystem

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The text field of the app for secret text, for example a password. It has one line.
 */
@Composable
fun EthSecureTextField(
    state: TextFieldState,
    label: String,
    textObfuscationMode: TextObfuscationMode,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    OutlinedSecureTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = { Text(label) },
        trailingIcon = trailingIcon,
        isError = isError,
        textObfuscationMode = textObfuscationMode,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
    )
}
