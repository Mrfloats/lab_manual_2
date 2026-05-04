package com.obey.lab_2.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AppColorScheme = darkColorScheme(
    primary          = ElectricViolet,
    onPrimary        = OnSurface,
    secondary        = NeonCyan,
    onSecondary      = DeepSpace,
    tertiary         = SoftLavender,
    background       = DeepSpace,
    onBackground     = OnSurface,
    surface          = SurfaceDark,
    onSurface        = OnSurface,
    surfaceVariant   = SpaceBlue,
    onSurfaceVariant = SlateGrey,
)

@Composable
fun Lab_2Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography  = Typography,
        content     = content
    )
}