package io.github.vivekkumar9798.superlist.compose.style

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

@Immutable
public data class SuperListCardStyle(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
    val shape: Shape = RoundedCornerShape(16.dp),
    val elevation: Dp = 0.dp,
    val shadowColor: Color = Color.Black,
    val border: BorderStroke? = null,
    val fontFamily: FontFamily? = null,
    val fontSize: TextUnit = TextUnit.Unspecified,
)

@Composable
public fun SuperListCard(
    modifier: Modifier = Modifier,
    style: SuperListCardStyle = SuperListCardStyle(),
    content: @Composable () -> Unit,
) {
    val container = style.containerColor.takeOrElse { MaterialTheme.colorScheme.surface }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(style.elevation, style.shape, ambientColor = style.shadowColor, spotColor = style.shadowColor),
        shape = style.shape,
        color = container,
        contentColor = style.contentColor.takeOrElse { contentColorFor(container) },
        border = style.border,
    ) {
        val text = TextStyle(fontFamily = style.fontFamily, fontSize = style.fontSize)
        val current = LocalTextStyle.current
        val styled: @Composable () -> Unit = { ProvideTextStyle(current.merge(text), content) }
        if (style.fontFamily == null) {
            styled()
        } else {
            val typography = MaterialTheme.typography
            val themed = remember(typography, style.fontFamily) { typography.withFont(style.fontFamily) }
            MaterialTheme(typography = themed, content = styled)
        }
    }
}

private fun Typography.withFont(font: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = font),
    displayMedium = displayMedium.copy(fontFamily = font),
    displaySmall = displaySmall.copy(fontFamily = font),
    headlineLarge = headlineLarge.copy(fontFamily = font),
    headlineMedium = headlineMedium.copy(fontFamily = font),
    headlineSmall = headlineSmall.copy(fontFamily = font),
    titleLarge = titleLarge.copy(fontFamily = font),
    titleMedium = titleMedium.copy(fontFamily = font),
    titleSmall = titleSmall.copy(fontFamily = font),
    bodyLarge = bodyLarge.copy(fontFamily = font),
    bodyMedium = bodyMedium.copy(fontFamily = font),
    bodySmall = bodySmall.copy(fontFamily = font),
    labelLarge = labelLarge.copy(fontFamily = font),
    labelMedium = labelMedium.copy(fontFamily = font),
    labelSmall = labelSmall.copy(fontFamily = font),
)
