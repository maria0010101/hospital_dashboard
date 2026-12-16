package com.example.hospital_dashboard.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.hospital_dashboard.desktop.theme.HospitalDashboardDesktopTheme
import com.example.hospital_dashboard.desktop.ui.DashboardScreen
import com.example.hospital_dashboard.desktop.ui.FilePickScreen
import com.example.hospital_dashboard.desktop.DesktopViewModel.Companion.FONT_SCALE_MULTIPLIERS
import com.example.hospital_dashboard.desktop.ui.adaptive.AdaptiveSize
import com.example.hospital_dashboard.desktop.ui.adaptive.LocalAdaptiveSize
import com.example.hospital_dashboard.desktop.ui.adaptive.LocalConfiguration
import com.example.hospital_dashboard.desktop.ui.adaptive.WindowConfig

fun main() = application {
    val vm = remember { DesktopViewModel() }
    val uiState by vm.uiState.collectAsState()
    val isDarkMode by vm.isDarkMode.collectAsState()
    val fontScaleLevel by vm.fontScaleLevel.collectAsState()
    val paletteIndex by vm.paletteIndex.collectAsState()

    val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)

    Window(
        onCloseRequest = {
            vm.close()
            exitApplication()
        },
        state = windowState,
        title = "🏥 醫院營運業務儀表板"
    ) {
        HospitalDashboardDesktopTheme(darkTheme = isDarkMode, paletteIndex = paletteIndex) {
            // Surface 同時提供主題背景與文字顏色(LocalContentColor)，深色模式下文字不會維持黑色
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val baseDensity = LocalDensity.current
                val scale = FONT_SCALE_MULTIPLIERS.getOrElse(fontScaleLevel) { 1f }
                val size = when {
                    maxWidth < 600.dp -> AdaptiveSize.Compact
                    maxWidth < 840.dp -> AdaptiveSize.Medium
                    else -> AdaptiveSize.Expanded
                }
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * scale),
                    LocalAdaptiveSize provides size,
                    LocalConfiguration provides WindowConfig(maxWidth.value.toInt(), maxHeight.value.toInt())
                ) {
                    when (val state = uiState) {
                        is UiState.Ready -> DashboardScreen(vm, state)
                        else -> FilePickScreen(vm, state)
                    }
                }
            }
            }
        }
    }
}
