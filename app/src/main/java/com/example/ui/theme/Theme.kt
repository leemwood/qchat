package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val QQDarkColorScheme = darkColorScheme(
    primary = QQBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF004B80),
    onPrimaryContainer = Color(0xFFD0EAFF),
    secondary = QQCyanAccent,
    onSecondary = Color(0xFF002438),
    secondaryContainer = Color(0xFF1F2B3D),
    onSecondaryContainer = Color(0xFFBFE7FF),
    tertiary = QQChannelAccent,
    onTertiary = Color.White,
    background = QQDarkBackground,
    onBackground = QQTextPrimaryDark,
    surface = QQDarkSurface,
    onSurface = QQTextPrimaryDark,
    surfaceVariant = QQDarkSurfaceVariant,
    onSurfaceVariant = QQTextSecondaryDark,
    outlineVariant = QQDividerDark,
    error = QQUnreadRed,
    onError = Color.White
)

private val QQLightColorScheme = lightColorScheme(
    primary = QQBlue,
    onPrimary = Color.White,
    primaryContainer = QQSkyContainer,
    onPrimaryContainer = QQOnSkyContainer,
    secondary = QQCyanAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAF3FC),
    onSecondaryContainer = Color(0xFF0C3454),
    tertiary = QQChannelAccent,
    onTertiary = Color.White,
    background = QQLightBackground,
    onBackground = QQTextPrimaryLight,
    surface = QQLightSurface,
    onSurface = QQTextPrimaryLight,
    surfaceVariant = QQLightSurfaceVariant,
    onSurfaceVariant = QQTextSecondaryLight,
    outlineVariant = QQDividerLight,
    error = QQUnreadRed,
    onError = Color.White
)

val QQShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun QChatTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) QQDarkColorScheme else QQLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = QQShapes,
        content = content
    )
}
