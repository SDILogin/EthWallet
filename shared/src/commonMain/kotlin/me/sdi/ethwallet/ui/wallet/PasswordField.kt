package me.sdi.ethwallet.ui.wallet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import me.sdi.ethwallet.ui.designsystem.EthSecureTextField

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
    NoPersonalizedLearningInput {
        EthSecureTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            imeAction = imeAction,
            onImeAction = onImeAction,
            modifier = modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            enabled = enabled,
            isError = isError,
        )
    }
}
