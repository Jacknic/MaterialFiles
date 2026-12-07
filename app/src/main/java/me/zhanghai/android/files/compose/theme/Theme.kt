/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.compose.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.theme.custom.ThemeColor

@Composable
fun MaterialFilesTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val materialDesign3 by Settings.MATERIAL_DESIGN_3.observeAsState(false)
    val blackNightMode by Settings.BLACK_NIGHT_MODE.observeAsState(false)
    val themeColor by Settings.THEME_COLOR.observeAsState(ThemeColor.COLOR_PRIMARY)
    val darkTheme = isSystemInDarkTheme()

    val colorScheme = when {
        materialDesign3 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> colorScheme(
            seed = colorResource(themeColor.resourceId),
            darkTheme = darkTheme,
            blackNightMode = blackNightMode
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}

@Composable
fun MaterialFilesTheme(
    darkTheme: Boolean,
    blackNightMode: Boolean = false,
    themeColor: ThemeColor = ThemeColor.COLOR_PRIMARY,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorScheme(
            seed = colorResource(themeColor.resourceId),
            darkTheme = darkTheme,
            blackNightMode = blackNightMode
        ),
        typography = Typography(),
        content = content
    )
}

private fun colorScheme(
    seed: Color,
    darkTheme: Boolean,
    blackNightMode: Boolean
): ColorScheme {
    val onPrimary = if (seed.luminance() > 0.5f) Color.Black else Color.White
    val primaryContainer = lerp(
        seed,
        if (darkTheme) Color.Black else Color.White,
        if (darkTheme) 0.7f else 0.85f
    )
    val background = when {
        darkTheme && blackNightMode -> Color.Black
        darkTheme -> Color(0xFF121212)
        else -> Color.White
    }
    val surface = background
    val surfaceVariant = if (darkTheme) Color(0xFF1E1E1E) else Color(0xFFE8E8E8)
    val onSurface = if (darkTheme) Color.White else Color.Black
    val onSurfaceVariant = if (darkTheme) Color(0xFFCAC4D0) else Color(0xFF49454F)
    return if (darkTheme) {
        darkColorScheme(
            primary = seed,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onSurface,
            secondary = seed,
            onSecondary = onPrimary,
            secondaryContainer = primaryContainer,
            onSecondaryContainer = onSurface,
            tertiary = seed,
            onTertiary = onPrimary,
            tertiaryContainer = primaryContainer,
            onTertiaryContainer = onSurface,
            background = background,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant
        )
    } else {
        lightColorScheme(
            primary = seed,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = if (seed.luminance() > 0.5f) Color.Black else Color.White,
            secondary = seed,
            onSecondary = onPrimary,
            secondaryContainer = primaryContainer,
            onSecondaryContainer = if (seed.luminance() > 0.5f) Color.Black else Color.White,
            tertiary = seed,
            onTertiary = onPrimary,
            tertiaryContainer = primaryContainer,
            onTertiaryContainer = if (seed.luminance() > 0.5f) Color.Black else Color.White,
            background = background,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant
        )
    }
}
