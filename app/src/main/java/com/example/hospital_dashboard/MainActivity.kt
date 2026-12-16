package com.example.hospital_dashboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.hospital_dashboard.ui.DashboardScreen
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.example.hospital_dashboard.ui.FilePickScreen
import com.example.hospital_dashboard.ui.adaptive.LocalWindowSize
import com.example.hospital_dashboard.ui.charts.ZoomChartScreen
import com.example.hospital_dashboard.ui.theme.Hospital_dashboardTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val vm: DashboardViewModel = viewModel()
            val isDarkMode by vm.isDarkMode.collectAsState()
            val paletteIndex by vm.paletteIndex.collectAsState()
            // 狀態列／導覽列圖示顏色跟隨 App 內的深色模式設定，而非系統設定
            LaunchedEffect(isDarkMode) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (isDarkMode) SystemBarStyle.dark(transparent)
                    else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            Hospital_dashboardTheme(darkTheme = isDarkMode, paletteIndex = paletteIndex) {
              // 最外層 Surface 提供主題背景色與文字顏色，避免透出淺色視窗背景
              Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val fontScaleLevel by vm.fontScaleLevel.collectAsState()
                val fontMultiplier = DashboardViewModel.FONT_SCALE_MULTIPLIERS.getOrElse(fontScaleLevel) { 1.0f }
                val baseDensity = LocalDensity.current
                val customDensity = remember(baseDensity, fontMultiplier) {
                    Density(
                        density = baseDensity.density,
                        fontScale = baseDensity.fontScale * fontMultiplier
                    )
                }
                CompositionLocalProvider(
                    LocalDensity provides customDensity,
                    LocalWindowSize provides windowSizeClass
                ) {
                    val zoom by vm.zoomChart.collectAsState()
                    if (zoom != null) {
                        ZoomChartScreen(vm, zoom!!, onClose = { vm.closeZoom() })
                    } else {
                        when (val s = vm.uiState.collectAsState().value) {
                            is UiState.Ready -> DashboardScreen(vm, s)
                            is UiState.NoData,
                            is UiState.Importing,
                            is UiState.ImportError -> FilePickScreen(vm)
                            UiState.Loading -> Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        }
                    }
                }
              }
            }
        }
    }
}
