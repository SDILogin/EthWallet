package me.sdi.ethwallet.ui.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import me.sdi.ethwallet.ui.components.FormFactorPreviews
import me.sdi.ethwallet.ui.theme.EthWalletTheme
import kotlin.math.roundToInt

private const val BUTTONS_PADDING_DP = 24
private const val BUTTONS_SPACING_DP = 8
private const val BUTTONS_AREA_MAX_WIDTH_DP = 452
private const val BUTTONS_SLIDE_MS = 300
private const val BLUR_RADIUS_DP = 12
private const val TINT_ALPHA = 0.3f
private const val CONTENT_LAYOUT_ID = "content"
private const val BUTTONS_LAYOUT_ID = "buttons"

/**
 * Places [buttons] over the bottom of [content] and blurs the part of [content] under them.
 *
 * [content] gets the buttons area height as bottom padding. Pass it to `contentPadding` of a
 * lazy list so the last item can scroll above the buttons. The padding changes during layout,
 * so read it in layout, not in composition.
 *
 * Buttons are centered and no wider than the max width. Put the primary button last.
 *
 * A change of [buttonsVisible] slides the buttons area in from the bottom or out to the bottom.
 * Keep [buttons] in the composition while the area is hidden, so the slide out can draw them.
 *
 * Blur needs Android 12 or newer. Older Android versions show a translucent surface color.
 */
@Composable
fun EthButtonsLayout(
    buttons: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    buttonsVisible: Boolean = true,
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    val contentPadding = remember { ButtonsAreaPadding() }
    val visibleFraction = animateFloatAsState(
        targetValue = if (buttonsVisible) 1f else 0f,
        animationSpec = tween(BUTTONS_SLIDE_MS),
    )
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hazeState = rememberHazeState()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val hazeStyle = remember(surfaceColor) {
        HazeBlurStyle {
            backgroundColor(surfaceColor)
            colorEffects(listOf(HazeColorEffect.tint(surfaceColor.copy(alpha = TINT_ALPHA))))
            blurRadius(BLUR_RADIUS_DP.dp)
        }
    }

    // High probably this is an over-engineering from coding agent.
    // Alternative solution is a Box with onSizeChange modifier or similar.
    Layout(
        modifier = modifier,
        content = {
            Box(modifier = Modifier.layoutId(CONTENT_LAYOUT_ID).hazeSource(hazeState)) {
                content(contentPadding)
            }
            Column(
                modifier = Modifier
                    .layoutId(BUTTONS_LAYOUT_ID)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .hazeBlur(input = HazeInput.Sources(hazeState), style = hazeStyle)
                    .navigationBarsPadding()
                    .wrapContentWidth()
                    .widthIn(max = BUTTONS_AREA_MAX_WIDTH_DP.dp)
                    .padding(
                        horizontal = BUTTONS_PADDING_DP.dp,
                        vertical = 8.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(BUTTONS_SPACING_DP.dp),
                content = buttons,
            )
        },
    ) { measurables, constraints ->
        val buttonsMeasurable = measurables.first { it.layoutId == BUTTONS_LAYOUT_ID }
        val contentMeasurable = measurables.first { it.layoutId == CONTENT_LAYOUT_ID }
        val buttonsPlaceable = buttonsMeasurable.measure(constraints.copy(minHeight = 0))
        val visibleHeight = (buttonsPlaceable.height * visibleFraction.value).roundToInt()
        contentPadding.bottomDp = maxOf(visibleHeight.toDp(), navigationBarHeight) + 8.dp
        val contentPlaceable = contentMeasurable.measure(constraints)
        layout(contentPlaceable.width, contentPlaceable.height) {
            contentPlaceable.place(0, 0)
            if (visibleHeight > 0) {
                buttonsPlaceable.place(0, contentPlaceable.height - visibleHeight)
            }
        }
    }
}

private class ButtonsAreaPadding : PaddingValues {
    var bottomDp by mutableStateOf(0.dp)

    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp

    override fun calculateTopPadding(): Dp = 0.dp

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp

    override fun calculateBottomPadding(): Dp = bottomDp
}

@FormFactorPreviews
@Composable
private fun EthButtonsLayoutPreview() {
    EthWalletTheme(dynamicColor = false) {
        Surface {
            EthButtonsLayout(
                buttons = {
                    EthButton(
                        text = "Receive",
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        style = EthButtonStyle.Secondary,
                    )
                    EthButton(text = "Send", onClick = {}, modifier = Modifier.fillMaxWidth())
                },
                modifier = Modifier.fillMaxSize(),
            ) { contentPadding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                ) {
                    items(count = 30) { index ->
                        EthCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                            EthText(text = "Token ${index + 1}", modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        }
    }
}
