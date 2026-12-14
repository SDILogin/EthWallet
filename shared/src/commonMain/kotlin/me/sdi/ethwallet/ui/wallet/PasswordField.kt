package me.sdi.ethwallet.ui.wallet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isSensitiveData
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import me.sdi.ethwallet.resources.Res
import me.sdi.ethwallet.resources.password_hide
import me.sdi.ethwallet.resources.password_show
import me.sdi.ethwallet.resources.visibility_24px
import me.sdi.ethwallet.resources.visibility_off_24px
import me.sdi.ethwallet.ui.designsystem.EthIconButton
import me.sdi.ethwallet.ui.designsystem.EthSecureTextField
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The field reads [value] only when it enters the composition. After that, only user input
 * changes the text. The field sends each change to [onValueChange].
 */
@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    isError: Boolean,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier,
) {
    var isVisible by rememberSaveable { mutableStateOf(false) }
    val state = remember { TextFieldState(initialText = value) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(state) {
        var sentText = value
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != sentText) {
                sentText = text
                currentOnValueChange(text)
            }
        }
    }
    NoPersonalizedLearningInput {
        EthSecureTextField(
            state = state,
            label = label,
            textObfuscationMode = if (isVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
            modifier = modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .semantics { isSensitiveData = true },
            enabled = enabled,
            isError = isError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = imeAction,
            ),
            onKeyboardAction = { onImeAction() },
            trailingIcon = {
                EthIconButton(onClick = { isVisible = !isVisible }) {
                    Icon(
                        painter = painterResource(if (isVisible) Res.drawable.visibility_off_24px else Res.drawable.visibility_24px),
                        contentDescription = stringResource(if (isVisible) Res.string.password_hide else Res.string.password_show),
                    )
                }
            },
        )
    }
}
