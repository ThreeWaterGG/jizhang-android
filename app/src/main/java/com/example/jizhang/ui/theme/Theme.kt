package com.example.jizhang.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF1F6F63),
    onPrimary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFCDEEE5),
    secondary = androidx.compose.ui.graphics.Color(0xFF6A8A84),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFDCECE7),
    tertiary = androidx.compose.ui.graphics.Color(0xFFB86B3D),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDFC9),
    background = androidx.compose.ui.graphics.Color(0xFFF4F1EA),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFCF7),
    onSurface = androidx.compose.ui.graphics.Color(0xFF1B1C18),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF666A63)
)

private val DarkColors = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF8ED4C5),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF003730),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF125046),
    secondary = androidx.compose.ui.graphics.Color(0xFFB8CCC6),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF314A45),
    tertiary = androidx.compose.ui.graphics.Color(0xFFF3B78E),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF6F3D1E),
    background = androidx.compose.ui.graphics.Color(0xFF121512),
    surface = androidx.compose.ui.graphics.Color(0xFF1A1D1A),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE5E2DB),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFBFC8BF)
)

@Composable
fun JiZhangTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
