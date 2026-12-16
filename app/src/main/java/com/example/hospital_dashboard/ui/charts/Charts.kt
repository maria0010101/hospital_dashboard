package com.example.hospital_dashboard.ui.charts

import com.example.hospital_dashboard.ui.theme.positiveTextColor
import com.example.hospital_dashboard.ui.theme.negativeTextColor

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import com.example.hospital_dashboard.ui.adaptive.adaptiveMarquee
import com.example.hospital_dashboard.ui.adaptive.currentAdaptiveSize
import com.example.hospital_dashboard.ui.adaptive.isAtLeastMedium
import com.example.hospital_dashboard.ui.adaptive.isCompact
import com.example.hospital_dashboard.ui.adaptive.pick
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.hospital_dashboard.data.DrillConfigs
import com.example.hospital_dashboard.data.DrillHierarchyType
import com.example.hospital_dashboard.data.DrillMetricConfig
import com.example.hospital_dashboard.data.UniversalDrillLevel
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hospital_dashboard.DashboardViewModel
import com.example.hospital_dashboard.data.BarSegment
import com.example.hospital_dashboard.data.DashboardRepo
import com.example.hospital_dashboard.data.Fmt
import com.example.hospital_dashboard.data.HBarData
import com.example.hospital_dashboard.data.LineChartData
import com.example.hospital_dashboard.data.PieData
import com.example.hospital_dashboard.data.TableData
import com.example.hospital_dashboard.data.VBarData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ── 顏色 ──────────────────────────────────────────────
val BRANCH_COLORS = mapOf(
    "仁愛" to Color(0xFFE74C3C), "中興" to Color(0xFF3498DB), "和平" to Color(0xFF2ECC71),
    "婦幼" to Color(0xFF9B59B6), "忠孝" to Color(0xFFF39C12), "陽明" to Color(0xFF1ABC9C),
    "松德" to Color(0xFFE67E22), "林森" to Color(0xFF95A5A6), "中醫" to Color(0xFFD35400),
    "昆明" to Color(0xFF7F8C8D), "院本部" to Color(0xFF34495E), "全院" to Color(0xFF1565C0)
)

val PALETTE = listOf(
    Color(0xFFE74C3C), Color(0xFF3498DB), Color(0xFF2ECC71), Color(0xFF9B59B6),
    Color(0xFFF39C12), Color(0xFF1ABC9C), Color(0xFFE67E22), Color(0xFF95A5A6),
    Color(0xFFD35400), Color(0xFF7F8C8D), Color(0xFF34495E), Color(0xFF16A085),
    Color(0xFFC0392B), Color(0xFF2980B9), Color(0xFF27AE60), Color(0xFF8E44AD)
)

fun seriesColor(name: String, index: Int): Color {
    val baseName = name.replace("(去年)", "").trim()
    return BRANCH_COLORS[baseName] ?: BRANCH_COLORS[name] ?: PALETTE[index % PALETTE.size]
}

// ── 圖表內容(可全螢幕橫向放大檢視) ──────────────────
/** 橫條圖點擊列的明細模式。 */
enum class HBarClick { None, DeptBranch, BranchDept, BedBranch, BranchIncome, DivDept, IpdDivDept, OffsiteBranch }

/** 直條圖點擊長條的明細模式。 */
enum class VBarClick { None, DeptBranch, PhysDept, BranchIncome, OpsMonth }

/** 點擊月份/列後帶出的「各院區多指標明細」定義。 */
data class BranchMetricDef(
    val sheetTitle: String,
    val table: String,
    val metrics: List<Pair<String, String>>, // (顯示名, SQL SUM 算式)
    val fmt: (Double) -> String = Fmt::compact
)

sealed class ChartContent {
    abstract val title: String

    data class Line(
        override val title: String,
        val data: LineChartData,
        val yFormatter: (Double) -> String = Fmt::compact,
        val monthDef: BranchMetricDef? = null, // 點月份 → 各院區多指標明細卡
        val clickAction: HBarClick = HBarClick.None // 點細項/部別 → 各科別明細卡
    ) : ChartContent()

    data class HBar(
        override val title: String,
        val data: HBarData,
        val valueFormatter: (Double) -> String = Fmt::compact,
        val clickAction: HBarClick = HBarClick.None, // 點擊列 → 科別各院區 / 院區各科別 / 病床 / 收入
        val branchMetricDef: BranchMetricDef? = null // BranchIncome 用：收入明細定義
    ) : ChartContent()

    data class VBar(
        override val title: String,
        val data: VBarData,
        val valueFormatter: (Double) -> String = Fmt::compact,
        val click: VBarClick = VBarClick.None, // 點擊長條 → 科別各院區 / 科別醫師 / 各院區收入 / 月份指標
        val monthDef: BranchMetricDef? = null  // OpsMonth 用：月份各院區明細定義
    ) : ChartContent()

    data class Pie(override val title: String, val data: PieData) : ChartContent()

    data class Table(override val title: String, val data: TableData) : ChartContent()
}

// ── 圖表卡片外框(onClick 提供時可點擊放大) ─────────
/** 計算折線圖高度：若為單一院區篩選，縮小高度至 140dp 避免大片空白 */
fun dynamicLineHeight(isSingleBranch: Boolean, normalHeight: Dp = 220.dp): Dp =
    if (isSingleBranch) 140.dp else normalHeight

/** 計算橫條圖高度：依列數自動調整高度（1列約80dp，避免大片空白） */
fun dynamicHBarHeight(rowCount: Int?, defaultHeight: Dp = 240.dp): Dp {
    val count = rowCount ?: return defaultHeight
    return when {
        count <= 1 -> 80.dp
        count == 2 -> 115.dp
        count == 3 -> 150.dp
        count <= 4 -> 185.dp
        else -> defaultHeight
    }
}

@Composable
fun ChartCard(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = MaterialTheme.shapes.large
    // 先裁切再加 clickable，讓點擊漣漪貼合圓角
    val clickMod = if (onClick != null) {
        Modifier.clip(shape).clickable(onClick = onClick)
    } else Modifier
    Card(
        modifier = modifier.fillMaxWidth().then(clickMod),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(width = 4.dp, height = 16.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).adaptiveMarquee(),
                    maxLines = 1
                )
                if (onClick != null) {
                    Spacer(Modifier.width(6.dp))
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            "🔍 放大",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun EmptyHint(text: String = "📭 無資料") {
    Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.outline)
    }
}

// ── 全螢幕圖表檢視(可縮放，依手機顯示方向呈現，不固定為橫向或縱向) ─────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZoomChartScreen(vm: DashboardViewModel, content: ChartContent, onClose: () -> Unit) {
    val context = LocalContext.current
    val activity = context.findActivity()

    var showExportMenu by remember { mutableStateOf(false) }
    var showTextReportDialog by remember { mutableStateOf(false) }
    var showAiReportDialog by remember { mutableStateOf(false) }
    var chartBoundsInWindow by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    // 依手機顯示方向呈現，不固定為橫向顯示或縱向顯示；重設為跟隨系統方向
    DisposableEffect(Unit) {
        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onDispose {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    BackHandler(onBack = onClose)

    // 標題列在上、圖表在下：兩者完全不重疊，避免手勢偵測干擾關閉按鈕
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // statusBarsPadding：橫向時狀態列會蓋住頂部 0~104px，需將標題列下推避免點擊被攔截
        // zIndex：圖表放大時 graphicsLayer 會擴大觸控範圍，需確保標題列優先接收點擊
        Row(
            Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "📊 ${content.title}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            // 匯出按鈕
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { showExportMenu = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "📤 匯出",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(8.dp))
            // 關閉按鈕
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onClose)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "✕ 關閉",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 圖表區域(依可用高度填滿)
        var heightPx by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current
        val chartHeight = with(density) { heightPx.toDp() }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds() // 縮放時限制於圖表區，避免蓋住標題列
                .onGloballyPositioned { coordinates ->
                    chartBoundsInWindow = coordinates.boundsInWindow()
                }
                .onSizeChanged { heightPx = it.height }
        ) {
            var pointInfo by remember(content) { mutableStateOf<PointInfo?>(null) }

            when (content) {
                is ChartContent.Line -> {
                    var metricYm by remember(content) { mutableStateOf<Int?>(null) }
                    var selectedDiv by remember(content) { mutableStateOf<String?>(null) }
                    Column {
                        if (content.clickAction in listOf(HBarClick.DivDept, HBarClick.IpdDivDept, HBarClick.OffsiteBranch)) {
                            val divNames = content.data.series.filter { !it.dashed && !it.name.contains("(去年)") }.map { it.name }
                            if (divNames.isNotEmpty()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val promptText = if (content.clickAction == HBarClick.OffsiteBranch) "點選院區看門診部明細：" else "點選部別看科別明細："
                                    Text(promptText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    divNames.forEach { d ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { selectedDiv = d }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        XWindowZoom(content.data.xLabels.size) { win ->
                            LineChart(
                                content.data,
                                height = chartHeight.coerceAtLeast(160.dp),
                                yFormatter = content.yFormatter,
                                interactive = true,
                                window = win,
                                onPointSelected = { info ->
                                    if (content.monthDef != null) {
                                        info?.xLabel?.let { l ->
                                            parseYmLabel(l)?.let { (y, mo) -> metricYm = y * 100 + mo }
                                        }
                                    } else {
                                        pointInfo = info
                                    }
                                }
                            )
                        }
                    }
                    if (selectedDiv != null) {
                        if (content.clickAction == HBarClick.DivDept) {
                            DivDeptCard(
                                vm, selectedDiv!!,
                                modifier = Modifier.align(Alignment.BottomCenter),
                                onDismiss = { selectedDiv = null }
                            )
                        } else if (content.clickAction == HBarClick.IpdDivDept) {
                            IpdDivDeptCard(
                                vm, selectedDiv!!,
                                modifier = Modifier.align(Alignment.BottomCenter),
                                onDismiss = { selectedDiv = null }
                            )
                        } else if (content.clickAction == HBarClick.OffsiteBranch) {
                            OffsiteBranchCard(
                                vm, selectedDiv!!,
                                modifier = Modifier.align(Alignment.BottomCenter),
                                onDismiss = { selectedDiv = null }
                            )
                        }
                    }
                    val def = content.monthDef
                    if (def != null) {
                        // 點月份 → 各院區多指標明細(近三個月 + 去年同期)
                        metricYm?.let { ym ->
                            MetricOverlayCard(
                                vm, def, ym, null,
                                modifier = Modifier.align(Alignment.BottomCenter),
                                onDismiss = { metricYm = null }
                            )
                        }
                    } else {
                        // 點擊資料點 → 詳細數據工具卡(固定不隨縮放)
                        pointInfo?.let { info ->
                            val drillConfig = getDrillMetricConfig(content.title)
                            if (drillConfig != null) {
                                UniversalDrillDownCard(
                                    vm, info, drillConfig, drillConfig.yFormatter ?: content.yFormatter,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { pointInfo = null }
                                )
                            } else {
                                LineTooltipCard(
                                    info, content.yFormatter,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { pointInfo = null }
                                )
                            }
                        }
                    }
                }
                is ChartContent.HBar -> {
                    val drillConfig = getDrillMetricConfig(content.title)
                    var selectedRow by remember(content) {
                        mutableStateOf(if (content.data.rows.size == 1 && drillConfig != null) content.data.rows.first().name else null)
                    }
                    val isInteractive = content.clickAction != HBarClick.None || drillConfig != null
                    ZoomableBox {
                        HBarChart(
                            content.data,
                            height = chartHeight.coerceAtLeast(160.dp),
                            autoHeight = false,
                            valueFormatter = content.valueFormatter,
                            interactive = isInteractive,
                            onRowSelected = { idx ->
                                val name = content.data.rows.getOrNull(idx)?.name
                                if (name != null) {
                                    selectedRow = name
                                }
                            }
                        )
                    }
                    if (drillConfig != null) {
                        val parsedYm = remember(content.title, vm.filters.value) {
                            parseYmFromTitleOrFilters(content.title, vm.filters.value)
                        }
                        val xLabel = remember(parsedYm) {
                            "${parsedYm.first}年${parsedYm.second.toString().padStart(2, '0')}月"
                        }
                        val hbarPointInfo = remember(content.data, xLabel) {
                            val items = content.data.rows.map { row ->
                                val curVal = row.segments.firstOrNull()?.value ?: 0.0
                                val priorVal = if (row.segments.size > 1) row.segments[1].value else null
                                val deltaPct = if (priorVal != null && priorVal > 0) (curVal - priorVal) / priorVal * 100.0 else null
                                PointItem(
                                    seriesName = row.name,
                                    value = curVal,
                                    prior = priorVal,
                                    deltaPct = deltaPct
                                )
                            }
                            PointInfo(xLabel = xLabel, items = items)
                        }
                        selectedRow?.let { rowName ->
                            val initialLevel = UniversalDrillLevel.LEVEL_2
                            val initialBranch = if (drillConfig.hierarchy == DrillHierarchyType.BRANCH_FIRST) rowName else null
                            val initialDivision = if (drillConfig.hierarchy == DrillHierarchyType.DIVISION_FIRST) rowName else null
                            UniversalDrillDownCard(
                                vm = vm,
                                info = hbarPointInfo,
                                config = drillConfig,
                                yFormatter = drillConfig.yFormatter ?: content.valueFormatter,
                                initialLevel = initialLevel,
                                initialBranch = initialBranch,
                                initialDivision = initialDivision,
                                modifier = Modifier.align(Alignment.BottomCenter),
                                onDismiss = { selectedRow = null }
                            )
                        }
                    } else {
                        when (content.clickAction) {
                            HBarClick.DeptBranch -> selectedRow?.let { dept ->
                                DeptOpdCard(
                                    vm, dept,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { selectedRow = null }
                                )
                            }
                            HBarClick.BranchDept -> selectedRow?.let { branch ->
                                BranchDeptCard(
                                    vm, branch,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { selectedRow = null }
                                )
                            }
                            HBarClick.DivDept -> selectedRow?.let { div ->
                                DivDeptCard(
                                    vm, div,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { selectedRow = null }
                                )
                            }
                            HBarClick.IpdDivDept -> selectedRow?.let { div ->
                                IpdDivDeptCard(
                                    vm, div,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { selectedRow = null }
                                )
                            }
                            HBarClick.OffsiteBranch -> selectedRow?.let { branch ->
                                OffsiteBranchCard(
                                    vm, branch,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { selectedRow = null }
                                )
                            }
                            HBarClick.BedBranch -> selectedRow?.let { branch ->
                                BedBranchCard(
                                    vm, branch,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { selectedRow = null }
                                )
                            }
                            HBarClick.BranchIncome -> selectedRow?.let { branch ->
                                content.branchMetricDef?.let { def ->
                                    MetricOverlayCard(
                                        vm, def, null, branch,
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                        onDismiss = { selectedRow = null }
                                    )
                                }
                            }
                            HBarClick.None -> {}
                        }
                    }
                }
                is ChartContent.VBar -> {
                    var selectedLabel by remember(content) { mutableStateOf<String?>(null) }
                    if (content.monthDef != null) {
                        // 月份 X 軸(手術/生產等)：視窗縮放，縮放後顯示更多標籤
                        XWindowZoom(content.data.groups.size) { win ->
                            VBarChart(
                                content.data,
                                height = chartHeight.coerceAtLeast(160.dp),
                                valueFormatter = content.valueFormatter,
                                interactive = content.click != VBarClick.None,
                                window = win,
                                onBarSelected = { idx ->
                                    if (content.click != VBarClick.None) {
                                        selectedLabel = content.data.groups.getOrNull(idx)?.label
                                    }
                                }
                            )
                        }
                    } else {
                        ZoomableBox {
                            VBarChart(
                                content.data,
                                height = chartHeight.coerceAtLeast(160.dp),
                                valueFormatter = content.valueFormatter,
                                interactive = content.click != VBarClick.None,
                                onBarSelected = { idx ->
                                    if (content.click != VBarClick.None) {
                                        selectedLabel = content.data.groups.getOrNull(idx)?.label
                                    }
                                }
                            )
                        }
                    }
                    when (content.click) {
                        // 點擊科別長條 → 各院區明細(含去年同期 + 近三個月趨勢)
                        VBarClick.DeptBranch -> selectedLabel?.let { dept ->
                            DeptBranchCard(
                                vm, dept,
                                modifier = Modifier.align(Alignment.BottomCenter),
                                onDismiss = { selectedLabel = null }
                            )
                        }
                        // 點擊科別長條 → 該科別醫師服務量 + 近三個月 + 去年同期
                        VBarClick.PhysDept -> selectedLabel?.let { dept ->
                            PhysDeptSheet(vm, dept, onDismiss = { selectedLabel = null })
                        }
                        // 點擊月份長條 → 各院區收入(近三個月趨勢 + 去年同期成長率)
                        VBarClick.BranchIncome -> selectedLabel?.let { label ->
                            val ym = parseYmLabel(label)?.let { (y, m) -> y * 100 + m }
                            if (ym != null) {
                                IncomeDetailSheet(vm, ym, onDismiss = { selectedLabel = null })
                            }
                        }
                        // 點月份長條 → 該月各院區手術/生產明細(近三個月 + 去年同期)
                        VBarClick.OpsMonth -> selectedLabel?.let { label ->
                            val def = content.monthDef
                            val ym = parseYmLabel(label)?.let { (y, m) -> y * 100 + m }
                            if (def != null && ym != null) {
                                MetricOverlayCard(
                                    vm, def, ym, null,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onDismiss = { selectedLabel = null }
                                )
                            }
                        }
                        VBarClick.None -> {}
                    }
                }
                is ChartContent.Pie -> PieZoomLayout(vm, content.data)
                is ChartContent.Table -> {
                    // 去年同期佔床率比較表：點類別列 → 各院區實際佔床率明細
                    var drillCat by remember(content) { mutableStateOf<String?>(null) }
                    TableZoom(
                        content.data,
                        onRowClick = if (content.title.contains("去年同期")) {
                            { i -> content.data.rows.getOrNull(i)?.firstOrNull()?.text?.let { drillCat = it } }
                        } else null
                    )
                    drillCat?.let { cat ->
                        BedCategoryCard(
                            vm, cat,
                            modifier = Modifier.align(Alignment.BottomCenter),
                            onDismiss = { drillCat = null }
                        )
                    }
                }
            }

        }

        // 底部提示(置於圖表外頁尾，避免與 X 軸標籤重疊)
        val hint = when (content) {
            is ChartContent.Pie -> "圓餅圖於右側 ｜ 左側各區塊近三個月趨勢與去年同期比較 ｜ 點標題列關閉"
            is ChartContent.Table -> "可上下左右捲動檢視"
            else -> "雙指縮放 ｜ 拖曳移動 ｜ 雙擊還原 ｜ 點擊資料點/長條看明細"
        }
        Text(
            hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 4.dp),
            textAlign = TextAlign.Center
        )
    }

    if (showExportMenu && activity != null) {
        ChartExportMenuSheet(
            activity = activity,
            chartBounds = chartBoundsInWindow,
            content = content,
            onDismiss = { showExportMenu = false },
            onOpenTextReport = { showTextReportDialog = true },
            onOpenAiReport = { showAiReportDialog = true }
        )
    }

    if (showTextReportDialog) {
        ChartTextReportDialog(
            vm = vm,
            content = content,
            onDismiss = { showTextReportDialog = false }
        )
    }

    if (showAiReportDialog) {
        ChartAiReportDialog(
            vm = vm,
            content = content,
            onDismiss = { showAiReportDialog = false }
        )
    }
}

/** X 軸視窗縮放容器：縮放/拖曳對應到 x 索引區段並重繪(縮放後可顯示更多 X 軸標籤)。 */
@Composable
private fun XWindowZoom(n: Int, content: @Composable (IntRange) -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var startF by remember { mutableFloatStateOf(0f) } // 視窗起點佔全長比例
    var widthPx by remember { mutableIntStateOf(0) }
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { widthPx = it.width }
            .pointerInput(n, widthPx) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val maxScale = (n / 2.0).coerceAtLeast(1.0).toFloat()
                    val ns = (scale * zoom).coerceIn(1f, maxScale)
                    if (widthPx > 0 && ns != scale) {
                        val f = (centroid.x / widthPx).coerceIn(0f, 1f)
                        val oldWin = 1f / scale
                        val newWin = 1f / ns
                        startF = (f - (f - startF) * (oldWin / newWin)).coerceIn(0f, 1f - newWin)
                    }
                    if (widthPx > 0) {
                        val win = 1f / ns
                        startF = (startF - pan.x / widthPx * win).coerceIn(0f, 1f - win)
                    }
                    scale = ns
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    if (scale > 1f) { scale = 1f; startF = 0f }
                    else { scale = 2.5f; startF = (1f - 1f / 2.5f) / 2f }
                })
            },
        contentAlignment = Alignment.Center
    ) {
        val maxIdx = (n - 1).coerceAtLeast(0)
        val winFrac = 1f / scale
        var lo = (startF * maxIdx).toInt().coerceIn(0, maxIdx)
        var hi = ((startF + winFrac) * maxIdx).toInt().coerceIn(0, maxIdx)
        if (hi <= lo) hi = (lo + 1).coerceAtMost(maxIdx)
        if (hi <= lo) lo = (hi - 1).coerceAtLeast(0)
        content(lo..hi)
    }
}

/** 可縮放/平移容器：雙指縮放(1~8x)、拖曳、雙擊切換 2.5x。 */
@Composable
private fun ZoomableBox(content: @Composable () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offsetX
                translationY = offsetY
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 8f)
                    offsetX += pan.x
                    offsetY += pan.y
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    if (scale > 1f) {
                        scale = 1f; offsetX = 0f; offsetY = 0f
                    } else {
                        scale = 2.5f; offsetX = 0f; offsetY = 0f
                    }
                })
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** 表格類內容：橫向全螢幕 + 可捲動。 */
@Composable
private fun TableZoom(data: TableData, onRowClick: ((Int) -> Unit)? = null) {
    val size = currentAdaptiveSize()
    SelectionContainer {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 44.dp, bottom = 40.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (size.isCompact) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    DataTable(data, Modifier.width(960.dp), onRowClick)
                }
            } else {
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    DataTable(data, Modifier.fillMaxWidth(), onRowClick)
                }
            }
        }
    }
}

/** 資料點工具卡：顯示該 x 點各序列數值與去年同期增減比率。 */
@Composable
private fun LineTooltipCard(
    info: PointInfo,
    yFormatter: (Double) -> String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    Card(
        modifier
            .fillMaxWidth(0.94f)
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "📅 ${info.xLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "✕",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                info.items.forEachIndexed { i, item ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(seriesColor(item.seriesName, i)))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                item.seriesName,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                yFormatter(item.value),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            if (item.prior != null) {
                                Text(
                                    "去年 ${yFormatter(item.prior)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (item.deltaPct != null) {
                                val up = item.deltaPct >= 0
                                Text(
                                    (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", item.deltaPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (up) positiveTextColor() else negativeTextColor()
                                )
                            } else {
                                Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                        // 近三個月增減趨勢
                        if (item.recent3.any { it != null }) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 15.dp, top = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "近三個月 " + item.recent3.joinToString(" → ") { v ->
                                        if (v != null) yFormatter(v) else "—"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.recentDeltaPct != null) {
                                    val up = item.recentDeltaPct >= 0
                                    Text(
                                        (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", item.recentDeltaPct),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (up) positiveTextColor() else negativeTextColor()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 門診人次月趨勢（依院區）四層展開詳細資訊卡片：
 * 第 1 層：院區詳細資訊 (Branch)
 * 第 2 層：該院區各部別詳細資訊 (Division)
 * 第 3 層：該院區該部別各科別詳細資訊 (Department)
 * 第 4 層：該院區該部別該科別各醫師服務量詳細資訊 (Doctor)
 */
typealias DrillHierarchyType = com.example.hospital_dashboard.data.DrillHierarchyType
typealias UniversalDrillLevel = com.example.hospital_dashboard.data.UniversalDrillLevel
typealias DrillMetricConfig = com.example.hospital_dashboard.data.DrillMetricConfig

internal fun getDrillMetricConfig(title: String): DrillMetricConfig? = DrillConfigs.find(title)

internal fun parseYmFromTitleOrFilters(title: String, filters: DashboardRepo.Filters): Pair<Int, Int> {
    val ymRegex = Regex("""(\d+)年(\d+)月""").find(title)
    if (ymRegex != null) {
        val y = ymRegex.groupValues[1].toIntOrNull()
        val mo = ymRegex.groupValues[2].toIntOrNull()
        if (y != null && mo != null) return Pair(y, mo)
    }
    val moRegex = Regex("""(\d+)月""").find(title)
    val yr = filters.years.maxOrNull()?.toIntOrNull() ?: filters.years.lastOrNull()?.toIntOrNull() ?: 115
    val mo = moRegex?.groupValues?.get(1)?.toIntOrNull()
        ?: filters.months.firstOrNull()?.toIntOrNull() ?: 8
    return Pair(yr, mo)
}

/** 通用多維度下鑽詳細資訊卡片 */
@Composable
private fun UniversalDrillDownCard(
    vm: DashboardViewModel,
    info: PointInfo,
    config: DrillMetricConfig,
    yFormatter: (Double) -> String,
    initialLevel: UniversalDrillLevel = UniversalDrillLevel.LEVEL_1,
    initialBranch: String? = null,
    initialDivision: String? = null,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    var level by remember(info, config, initialLevel, initialBranch, initialDivision) { mutableStateOf(initialLevel) }
    var selectedBranch by remember(info, config, initialLevel, initialBranch, initialDivision) { mutableStateOf(initialBranch) }
    var selectedDivision by remember(info, config, initialLevel, initialBranch, initialDivision) { mutableStateOf(initialDivision) }
    var selectedDepartment by remember(info, config, initialLevel, initialBranch, initialDivision) { mutableStateOf<String?>(null) }
    val isWide = currentAdaptiveSize().isAtLeastMedium

    val parsedYm: Pair<Int, Int> = remember(info.xLabel) {
        parseYmLabel(info.xLabel) ?: run {
            val m = Regex("""(\d+)[年/-](\d+)""").find(info.xLabel)
            if (m != null) {
                val y = m.groupValues[1].toIntOrNull()
                val mo = m.groupValues[2].toIntOrNull()
                if (y != null && mo != null) Pair(y, mo) else null
            } else null
        } ?: run {
            val y = vm.filters.value.years.maxOrNull()?.toIntOrNull() ?: vm.filters.value.years.lastOrNull()?.toIntOrNull() ?: 115
            val m = vm.filters.value.months.firstOrNull()?.toIntOrNull() ?: 8
            Pair(y, m)
        }
    }

    // Android 返回鍵攔截：逐層返回
    BackHandler(enabled = true) {
        when (level) {
            UniversalDrillLevel.LEVEL_4 -> {
                level = UniversalDrillLevel.LEVEL_3
                selectedDepartment = null
            }
            UniversalDrillLevel.LEVEL_3 -> {
                level = UniversalDrillLevel.LEVEL_2
                if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) {
                    selectedDivision = null
                } else {
                    selectedBranch = null
                }
            }
            UniversalDrillLevel.LEVEL_2 -> {
                level = UniversalDrillLevel.LEVEL_1
                if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) {
                    selectedBranch = null
                } else {
                    selectedDivision = null
                }
            }
            UniversalDrillLevel.LEVEL_1 -> onDismiss()
        }
    }

    val size = currentAdaptiveSize()
    val cardWidth = size.pick(0.96f, 0.90f, 0.80f)
    val maxHeight = size.pick(260.dp, 360.dp, 440.dp)

    Card(
        modifier = modifier
            .fillMaxWidth(cardWidth)
            .padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = maxHeight)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
            // 頂部導航列：返回按鈕 + 麵包屑導航 + 關閉按鈕
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (level != UniversalDrillLevel.LEVEL_1) {
                    Text(
                        "← 返回",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable {
                                when (level) {
                                    UniversalDrillLevel.LEVEL_4 -> {
                                        level = UniversalDrillLevel.LEVEL_3
                                        selectedDepartment = null
                                    }
                                    UniversalDrillLevel.LEVEL_3 -> {
                                        level = UniversalDrillLevel.LEVEL_2
                                        if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) {
                                            selectedDivision = null
                                        } else {
                                            selectedBranch = null
                                        }
                                    }
                                    UniversalDrillLevel.LEVEL_2 -> {
                                        level = UniversalDrillLevel.LEVEL_1
                                        if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) {
                                            selectedBranch = null
                                        } else {
                                            selectedDivision = null
                                        }
                                    }
                                    UniversalDrillLevel.LEVEL_1 -> {}
                                }
                            }
                            .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
                    )
                }

                Row(
                    Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "📅 ${info.xLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (level == UniversalDrillLevel.LEVEL_1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            level = UniversalDrillLevel.LEVEL_1
                            selectedBranch = null
                            selectedDivision = null
                            selectedDepartment = null
                        }
                    )
                    if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) {
                        if (selectedBranch != null) {
                            Text(" › ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                selectedBranch!!,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (level == UniversalDrillLevel.LEVEL_2) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    level = UniversalDrillLevel.LEVEL_2
                                    selectedDivision = null
                                    selectedDepartment = null
                                }
                            )
                        }
                        if (selectedDivision != null) {
                            Text(" › ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                selectedDivision!!,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (level == UniversalDrillLevel.LEVEL_3) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    level = UniversalDrillLevel.LEVEL_3
                                    selectedDepartment = null
                                }
                            )
                        }
                        if (selectedDepartment != null) {
                            Text(" › ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                selectedDepartment!!,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        // DIVISION_FIRST
                        if (selectedDivision != null) {
                            Text(" › ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                selectedDivision!!,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (level == UniversalDrillLevel.LEVEL_2) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    level = UniversalDrillLevel.LEVEL_2
                                    selectedBranch = null
                                    selectedDepartment = null
                                }
                            )
                        }
                        if (selectedBranch != null) {
                            Text(" › ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                selectedBranch!!,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (level == UniversalDrillLevel.LEVEL_3) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    level = UniversalDrillLevel.LEVEL_3
                                    selectedDepartment = null
                                }
                            )
                        }
                        if (selectedDepartment != null) {
                            Text(" › ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.outline)
                            Text(
                                selectedDepartment!!,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Text(
                    "✕",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(4.dp)
                )
            }

            // 層級提示列
            val levelHint = when (level) {
                UniversalDrillLevel.LEVEL_1 -> {
                    if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) "💡 院區詳細資訊（點擊院區展開部別）"
                    else "💡 部別詳細資訊（點擊部別展開院區）"
                }
                UniversalDrillLevel.LEVEL_2 -> {
                    if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) "💡 部別詳細資訊（點擊部別展開科別）"
                    else "💡 院區詳細資訊（點擊院區展開科別）"
                }
                UniversalDrillLevel.LEVEL_3 -> {
                    if (config.maxLevels == 4) "💡 科別詳細資訊（點擊科別展開醫師別）"
                    else "💡 科別詳細資訊"
                }
                UniversalDrillLevel.LEVEL_4 -> "💡 醫師別詳細資訊"
            }
            Text(
                levelHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(vertical = 2.dp)
            )

            Spacer(Modifier.height(4.dp))

            // 滾動內容區域
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                when (level) {
                    UniversalDrillLevel.LEVEL_1 -> {
                        val level1Items = remember(info.items) { info.items.filter { it.value > 0.0 } }
                        if (level1Items.isEmpty()) {
                            Text(
                                "此月份無${config.unit}大於 0 之資料",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            level1Items.forEachIndexed { i, item ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable {
                                            if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) {
                                                selectedBranch = item.seriesName
                                            } else {
                                                selectedDivision = item.seriesName
                                            }
                                            level = UniversalDrillLevel.LEVEL_2
                                        },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    if (isWide) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // 1. 左側：院區與圖例顏色
                                            Row(
                                                Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    Modifier
                                                        .size(10.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(seriesColor(item.seriesName, i))
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    item.seriesName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            // 2. 中間空白處：近三個月趨勢
                                            if (item.recent3.any { it != null }) {
                                                Column(
                                                    Modifier
                                                        .weight(1.3f)
                                                        .padding(horizontal = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        "近三個月 " + item.recent3.joinToString(" → ") { v -> if (v != null) yFormatter(v) else "—" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.outline,
                                                        maxLines = 1
                                                    )
                                                    if (item.recentDeltaPct != null) {
                                                        val up = item.recentDeltaPct >= 0
                                                        Text(
                                                            (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", item.recentDeltaPct),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (up) positiveTextColor() else negativeTextColor()
                                                        )
                                                    }
                                                }
                                            } else {
                                                Spacer(Modifier.weight(1.3f))
                                            }

                                            // 3. 右側：當月數據與去年同期
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    "${yFormatter(item.value)} ${config.unit}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (item.prior != null) {
                                                        Text(
                                                            "去年 ${yFormatter(item.prior)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.outline
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                    }
                                                    if (item.deltaPct != null) {
                                                        val up = item.deltaPct >= 0
                                                        Text(
                                                            (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", item.deltaPct),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (up) positiveTextColor() else negativeTextColor()
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "›",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    Modifier
                                                        .size(10.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(seriesColor(item.seriesName, i))
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    item.seriesName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    "${yFormatter(item.value)} ${config.unit}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                if (item.prior != null) {
                                                    Text(
                                                        "去年 ${yFormatter(item.prior)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                }
                                                if (item.deltaPct != null) {
                                                    val up = item.deltaPct >= 0
                                                    Text(
                                                        (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", item.deltaPct),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (up) positiveTextColor() else negativeTextColor()
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                }
                                                Text(
                                                    "›",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            if (item.recent3.any { it != null }) {
                                                Row(
                                                    Modifier.fillMaxWidth().padding(start = 18.dp, top = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "近三個月 " + item.recent3.joinToString(" → ") { v ->
                                                            if (v != null) yFormatter(v) else "—"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.outline,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (item.recentDeltaPct != null) {
                                                        val up = item.recentDeltaPct >= 0
                                                        Text(
                                                            (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", item.recentDeltaPct),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (up) positiveTextColor() else negativeTextColor()
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    UniversalDrillLevel.LEVEL_2 -> {
                        val branch = selectedBranch ?: ""
                        val div = selectedDivision ?: ""
                        val targetLevel = if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) "DIVISION" else "BRANCH"
                        val excludeVaccine = vm.filters.value.excludeVaccine
                        val l2Stats by produceState<List<DashboardRepo.UniversalDrillStat>?>(initialValue = null, branch, div, parsedYm, config, excludeVaccine) {
                            value = withContext(Dispatchers.IO) {
                                val y = parsedYm.first
                                val m = parsedYm.second
                                vm.repo.universalDrillStats(
                                    metricType = config.metricType,
                                    targetLevel = targetLevel,
                                    branch = branch,
                                    deptDiv = div,
                                    dept = null,
                                    year = y,
                                    month = m,
                                    showYoy = true,
                                    excludeVaccine = excludeVaccine
                                )
                            }
                        }
                        val activeItems = remember(l2Stats) { l2Stats?.filter { it.value > 0.0 } }
                        if (activeItems == null) {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(24.dp))
                            }
                        } else if (activeItems.isEmpty()) {
                            Text(
                                "查無此維度${config.unit}大於 0 之明細資料",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            activeItems.forEach { stat ->
                                DrillStatCard(
                                    stat = stat,
                                    config = config,
                                    yFormatter = yFormatter,
                                    isWide = isWide,
                                    showArrow = true,
                                    onClick = {
                                        if (config.hierarchy == DrillHierarchyType.BRANCH_FIRST) {
                                            selectedDivision = stat.name
                                        } else {
                                            selectedBranch = stat.name
                                        }
                                        level = UniversalDrillLevel.LEVEL_3
                                    }
                                )
                            }
                        }
                    }

                    UniversalDrillLevel.LEVEL_3 -> {
                        val branch = selectedBranch ?: ""
                        val div = selectedDivision ?: ""
                        val excludeVaccine = vm.filters.value.excludeVaccine
                        val l3Stats by produceState<List<DashboardRepo.UniversalDrillStat>?>(initialValue = null, branch, div, parsedYm, config, excludeVaccine) {
                            value = withContext(Dispatchers.IO) {
                                val y = parsedYm.first
                                val m = parsedYm.second
                                vm.repo.universalDrillStats(
                                    metricType = config.metricType,
                                    targetLevel = "DEPARTMENT",
                                    branch = branch,
                                    deptDiv = div,
                                    dept = null,
                                    year = y,
                                    month = m,
                                    showYoy = true,
                                    excludeVaccine = excludeVaccine
                                )
                            }
                        }
                        val activeDepts = remember(l3Stats) { l3Stats?.filter { it.value > 0.0 } }
                        if (activeDepts == null) {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(24.dp))
                            }
                        } else if (activeDepts.isEmpty()) {
                            Text(
                                "查無此部別${config.unit}大於 0 之科別資料",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            activeDepts.forEach { stat ->
                                DrillStatCard(
                                    stat = stat,
                                    config = config,
                                    yFormatter = yFormatter,
                                    isWide = isWide,
                                    showArrow = (config.maxLevels == 4),
                                    onClick = if (config.maxLevels == 4) {
                                        {
                                            selectedDepartment = stat.name
                                            level = UniversalDrillLevel.LEVEL_4
                                        }
                                    } else null
                                )
                            }
                        }
                    }

                    UniversalDrillLevel.LEVEL_4 -> {
                        val branch = selectedBranch ?: ""
                        val div = selectedDivision ?: ""
                        val dept = selectedDepartment ?: ""
                        val docStats by produceState<List<DashboardRepo.UniversalDrillStat>?>(initialValue = null, branch, div, dept, parsedYm, config) {
                            value = withContext(Dispatchers.IO) {
                                val y = parsedYm.first
                                val m = parsedYm.second
                                vm.repo.universalDrillStats(
                                    metricType = config.metricType,
                                    targetLevel = "DOCTOR",
                                    branch = branch,
                                    deptDiv = div,
                                    dept = dept,
                                    year = y,
                                    month = m,
                                    showYoy = true
                                )
                            }
                        }
                        val activeDocs = remember(docStats) { docStats?.filter { it.value > 0.0 } }
                        if (activeDocs == null) {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(24.dp))
                            }
                        } else if (activeDocs.isEmpty()) {
                            Text(
                                "此科別暫無${config.unit}大於 0 之醫師明細資料",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            Text(
                                "👨‍⚕️ 共 ${activeDocs.size} 位醫師（排除數值為 0）",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            activeDocs.forEach { stat ->
                                DrillStatCard(
                                    stat = stat,
                                    config = config,
                                    yFormatter = yFormatter,
                                    isWide = isWide,
                                    showArrow = false,
                                    onClick = null
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}

/** 通用多維度下鑽統計項目卡片（支援寬螢幕中間欄位呈現近三個月趨勢） */
@Composable
private fun DrillStatCard(
    stat: DashboardRepo.UniversalDrillStat,
    config: DrillMetricConfig,
    yFormatter: (Double) -> String,
    isWide: Boolean,
    showArrow: Boolean,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(6.dp)
    ) {
        if (isWide) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. 左側：名稱與次要指標
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stat.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (!stat.extraId.isNullOrEmpty()) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "(${stat.extraId})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        val tag = stat.tag
                        if (!tag.isNullOrEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    val secVal = stat.secondaryValue
                    if (secVal != null && secVal > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${secVal.toInt()} ${stat.secondaryLabel ?: ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            val avg = stat.avgPerUnit
                            if (avg != null) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "平均 ${String.format("%.1f", avg)} ${stat.avgLabel ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }

                // 2. 中間空白處：呈現近三個月趨勢
                if (stat.recent3.any { it != null }) {
                    Column(
                        Modifier
                            .weight(1.3f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "近三個月 " + stat.recent3.joinToString(" → ") { v -> if (v != null) yFormatter(v) else "—" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1
                        )
                        val recDelta = stat.recentDeltaPct
                        if (recDelta != null) {
                            val up = recDelta >= 0
                            Text(
                                (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", recDelta),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (up) positiveTextColor() else negativeTextColor()
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1.3f))
                }

                // 3. 右側：當月數據與去年同期
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${yFormatter(stat.value)} ${config.unit}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val prior = stat.prior
                        if (prior != null) {
                            Text(
                                "去年 ${yFormatter(prior)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        val delta = stat.deltaPct
                        if (delta != null) {
                            val up = delta >= 0
                            Text(
                                (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", delta),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (up) positiveTextColor() else negativeTextColor()
                            )
                        }
                    }
                }

                if (showArrow) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // 直向模式 (portrait)
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stat.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (!stat.extraId.isNullOrEmpty()) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "(${stat.extraId})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            val tag = stat.tag
                            if (!tag.isNullOrEmpty()) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        val secVal = stat.secondaryValue
                        if (secVal != null && secVal > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${secVal.toInt()} ${stat.secondaryLabel ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                val avg = stat.avgPerUnit
                                if (avg != null) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "平均 ${String.format("%.1f", avg)} ${stat.avgLabel ?: ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${yFormatter(stat.value)} ${config.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val prior = stat.prior
                            if (prior != null) {
                                Text(
                                    "去年 ${yFormatter(prior)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            val delta = stat.deltaPct
                            if (delta != null) {
                                val up = delta >= 0
                                Text(
                                    (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", delta),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (up) positiveTextColor() else negativeTextColor()
                                )
                            }
                        }
                    }
                    if (showArrow) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "›",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (stat.recent3.any { it != null }) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "近三個月 " + stat.recent3.joinToString(" → ") { v -> if (v != null) yFormatter(v) else "—" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.weight(1f)
                        )
                        val recDelta = stat.recentDeltaPct
                        if (recDelta != null) {
                            val up = recDelta >= 0
                            Text(
                                (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", recDelta),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (up) positiveTextColor() else negativeTextColor()
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 科別門診各院區明細卡片(點擊「科別門診人次 vs 診次」科別列顯示)。 */
@Composable
private fun DeptOpdCard(
    vm: DashboardViewModel,
    dept: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val stats by produceState<List<DashboardRepo.DeptOpdBranchStat>>(emptyList(), dept) {
        value = withContext(Dispatchers.IO) { vm.repo.deptOpdBranchStats(vm.filters.value, dept) }
    }
    val recent3 by produceState<Map<String, List<Double?>>>(emptyMap(), dept) {
        value = withContext(Dispatchers.IO) { vm.repo.deptOpdBranchRecent3(vm.filters.value, dept) }
    }
    val periodNote = periodNoteOf(vm)

    Card(
        modifier
            .fillMaxWidth(0.94f)
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "🏥 $dept 各院區明細",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("✕", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp))
                }
                if (periodNote.isNotEmpty()) {
                    Text(periodNote, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.height(4.dp))
                stats.forEach { s ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text("🏢 ${s.branch}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        DeptMetricLine("門診人次", s.opd, s.opdPrior, Fmt::compact, pct = true)
                        DeptMetricLine("總診次", s.sessions, s.sessionsPrior, Fmt::compact, pct = true)
                        Recent3Line(recent3[s.branch] ?: emptyList(), Fmt::compact)
                    }
                }
            }
        }
    }
}

/** 院區門診各科別明細卡片(點擊「各院區門診人次」院區列顯示)。 */
@Composable
private fun BranchDeptCard(
    vm: DashboardViewModel,
    branch: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val stats by produceState<List<DashboardRepo.BranchOpdDeptStat>>(emptyList(), branch) {
        value = withContext(Dispatchers.IO) { vm.repo.branchOpdDeptStats(vm.filters.value, branch) }
    }
    val recent3 by produceState<Map<String, List<Double?>>>(emptyMap(), branch) {
        value = withContext(Dispatchers.IO) { vm.repo.branchOpdDeptRecent3(vm.filters.value, branch) }
    }
    val periodNote = periodNoteOf(vm)

    Card(
        modifier
            .fillMaxWidth(0.94f)
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "🏢 $branch 各科別門診人次",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("✕", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp))
                }
                if (periodNote.isNotEmpty()) {
                    Text(periodNote, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.height(4.dp))
                stats.forEach { s ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.dept, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            Text(Fmt.compact(s.opd), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            val opdPrior = s.opdPrior
                            if (opdPrior != null) {
                                Text("去年 ${Fmt.compact(opdPrior)}", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.width(8.dp))
                                if (opdPrior != 0.0) {
                                    val d = (s.opd - opdPrior) / opdPrior * 100.0
                                    val up = d >= 0
                                    Text(
                                        (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", d),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (up) positiveTextColor() else negativeTextColor()
                                    )
                                } else {
                                    Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                }
                            } else {
                                Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                        Recent3Line(recent3[s.dept] ?: emptyList(), Fmt::compact)
                    }
                }
            }
        }
    }
}

/** 部別門診各科別明細卡片(點擊「各部別門診人次」部別列或放大細項顯示)。 */
@Composable
private fun DivDeptCard(
    vm: DashboardViewModel,
    div: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val stats by produceState<List<DashboardRepo.DivDeptOpdStat>>(emptyList(), div) {
        value = withContext(Dispatchers.IO) { vm.repo.divOpdDeptStats(vm.filters.value, div) }
    }
    val periodNote = periodNoteOf(vm)

    Card(
        modifier
            .fillMaxWidth(0.94f)
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "🏥 $div 各科別門診人次明細",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("✕", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp))
                }
                if (periodNote.isNotEmpty()) {
                    Text(periodNote, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.height(4.dp))
                if (stats.isEmpty()) {
                    Text("📭 無資料", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                } else {
                    stats.forEach { s ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.dept, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("門診 ${Fmt.int(s.opd)}", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.width(8.dp))
                                Text("診次 ${Fmt.int(s.sessions)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.width(6.dp))
                                Text("平均每診 ${String.format("%.1f", s.avgPerSession)}人", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            val opdPrior = s.opdPrior
                            if (opdPrior != null && opdPrior > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    val d = s.deltaPct ?: 0.0
                                    val sign = if (d >= 0) "+" else ""
                                    val up = d >= 0
                                    Text("去年同期 ${Fmt.compact(opdPrior)} ($sign${String.format("%.1f%%", d)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (up) positiveTextColor() else negativeTextColor())
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

/** 部別住院各科別明細卡片(點擊「住院人日月趨勢（依部別）」部別列或放大細項顯示)。 */
@Composable
private fun IpdDivDeptCard(
    vm: DashboardViewModel,
    div: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val stats by produceState<List<DashboardRepo.DivDeptIpdStat>>(emptyList(), div) {
        value = withContext(Dispatchers.IO) { vm.repo.ipdDivDeptDaysStats(vm.filters.value, div) }
    }
    val periodNote = periodNoteOf(vm)

    Card(
        modifier
            .fillMaxWidth(0.94f)
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "🏥 $div 各科別住院明細",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("✕", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp))
                }
                if (periodNote.isNotEmpty()) {
                    Text(periodNote, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.height(4.dp))
                if (stats.isEmpty()) {
                    Text("📭 無資料", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                } else {
                    stats.forEach { s ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.dept, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("人日 ${Fmt.int(s.days)}", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.width(8.dp))
                                Text("人次 ${Fmt.int(s.adm)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.width(6.dp))
                                Text("平均 ${String.format("%.1f日", s.los)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            val daysPrior = s.daysPrior
                            if (daysPrior != null && daysPrior > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    val d = s.deltaPct ?: 0.0
                                    val sign = if (d >= 0) "+" else ""
                                    val up = d >= 0
                                    Text("人日去年同期 ${Fmt.compact(daysPrior)} ($sign${String.format("%.1f%%", d)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (up) positiveTextColor() else negativeTextColor())
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

/** 院外門診部各明細卡片(點擊院外門診部服務量院區列或放大細項顯示)。 */
@Composable
private fun OffsiteBranchCard(
    vm: DashboardViewModel,
    branch: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val stats by produceState<List<DashboardRepo.OffsiteClinicStat>>(emptyList(), branch) {
        value = withContext(Dispatchers.IO) { vm.repo.offsiteBranchClinics(vm.filters.value, branch) }
    }
    val periodNote = periodNoteOf(vm)

    Card(
        modifier
            .fillMaxWidth(0.94f)
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "🏥 $branch 各院外門診部明細",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("✕", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp))
                }
                if (periodNote.isNotEmpty()) {
                    Text(periodNote, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.height(4.dp))
                if (stats.isEmpty()) {
                    Text("📭 無院外門診部資料", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                } else {
                    stats.forEach { s ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.clinicName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("合計 ${Fmt.int(s.total)}", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.width(8.dp))
                                Text("醫療 ${Fmt.int(s.medical)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.width(6.dp))
                                Text("保健 ${Fmt.int(s.health)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            val totalPrior = s.totalPrior
                            if (totalPrior != null && totalPrior > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    val d = s.deltaPct ?: 0.0
                                    val sign = if (d >= 0) "+" else ""
                                    val up = d >= 0
                                    Text("去年同期 ${Fmt.compact(totalPrior)} ($sign${String.format("%.1f%%", d)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (up) positiveTextColor() else negativeTextColor())
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

/** 病床明細卡：某院區實際佔床率近三月趨勢 + 去年同期（點病床橫條後顯示）。 */
@Composable
private fun BedBranchCard(
    vm: DashboardViewModel,
    branch: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val data by produceState<Pair<List<DashboardRepo.BedMonthTrend>, Double?>?>(null, branch) {
        value = withContext(Dispatchers.IO) {
            vm.repo.bedBranchTrend(vm.filters.value, emptyList(), branch)
        }
    }
    Card(
        modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        SelectionContainer {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🛏️ $branch 實際佔床率（近三個月與去年同期）",
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("✕ 關閉") }
                }
                val d = data
                if (d == null || d.first.isEmpty()) {
                    Text("📭 無資料", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                } else {
                    d.first.forEachIndexed { i, t ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(t.label, style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f))
                            Text("實開 ${Fmt.int(t.openBeds)} 床", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline)
                            Spacer(Modifier.width(8.dp))
                            Text(Fmt.percent(t.actOcc), style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold)
                        }
                        if (i == 0) {
                            // 最新月與去年同期比較
                            val prior = d.second
                            if (prior != null) {
                                val delta = t.actOcc - prior
                                val up = delta >= 0
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("去年同期 ${Fmt.percent(prior)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        (if (up) "▲ " else "▼ ") + String.format("%+.1fpp", delta),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (up) positiveTextColor() else negativeTextColor()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 病床類別明細卡：點去年同期比較表的類別列 → 各院區實際佔床率(近三個月 + 去年同月)。 */
@Composable
private fun BedCategoryCard(
    vm: DashboardViewModel,
    category: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val rows by produceState<List<DashboardRepo.BedCatBranchRow>?>(null, category) {
        value = withContext(Dispatchers.IO) {
            vm.repo.bedCategoryBranchDetail(vm.filters.value, category)
        }
    }
    Card(
        modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        SelectionContainer {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("🛏️ 病床類別「$category」各院區實際佔床率",
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                        maxLines = 1, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("✕ 關閉") }
                }
                val r = rows
                if (r == null || r.isEmpty()) {
                    Text("📭 無資料", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 320.dp)) {
                        r.forEach { row ->
                            Text("🏢 ${row.branch}", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold)
                            val anchor = row.trend.lastOrNull()
                            if (anchor != null) {
                                Row(Modifier.fillMaxWidth().padding(start = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text("近三個月 ", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        row.trend.joinToString(" → ") { Fmt.percent(it.actOcc) },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline)
                                    Spacer(Modifier.weight(1f))
                                    Text(Fmt.percent(anchor.actOcc),
                                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                val prior = row.prior
                                if (prior != null) {
                                    val delta = anchor.actOcc - prior
                                    val up = delta >= 0
                                    Row(Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Text("去年同期 ${Fmt.percent(prior)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline)
                                        Spacer(Modifier.width(8.dp))
                                        Text((if (up) "▲ " else "▼ ") + String.format("%+.1fpp", delta),
                                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                            color = if (up) positiveTextColor() else negativeTextColor())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 多指標明細浮層卡：指定月份(各院區)或指定院區的多指標數值＋近三個月趨勢＋去年同期。 */
@Composable
private fun MetricOverlayCard(
    vm: DashboardViewModel,
    def: BranchMetricDef,
    ym: Int?,      // 指定月份(null = 以錨點月帶入，用於院區收入列)
    branch: String?, // null = 列出全院區
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val rows by produceState<List<DashboardRepo.BranchMetricRow>?>(null, ym, branch) {
        value = withContext(Dispatchers.IO) {
            val f = vm.filters.value
            val m = ym ?: vm.repo.anchorYm(f)?.let { it.first * 100 + it.second } ?: return@withContext null
            vm.repo.branchMonthMetrics(f, m, def.table, def.metrics, branch)
        }
    }
    val label = when {
        ym != null -> (ym / 100).toString() + "年" + (ym % 100).toString().padStart(2, '0') + "月"
        branch != null -> branch
        else -> ""
    }
    Card(
        modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        SelectionContainer {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${def.sheetTitle}${if (label.isNotEmpty()) "（$label）" else ""}",
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("✕ 關閉") }
                }
                val r = rows
                if (r == null) {
                    Text("📭 無資料", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 300.dp)) {
                        r.forEachIndexed { i, row ->
                            Row(
                                Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🏢 ${row.branch}", style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            }
                            row.metricNames.forEachIndexed { mi, name ->
                                val v = row.cur.getOrElse(mi) { 0.0 }
                                val p = row.prior.getOrElse(mi) { null }
                                val tr = row.trend3.getOrElse(mi) { emptyList() }
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 8.dp, top = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(name, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f))
                                    if (p != null && p != 0.0 && v != 0.0) {
                                        val d = (v - p) / p * 100.0
                                        val up = d >= 0
                                        Text((if (up) "▲ " else "▼ ") + String.format("%+.1f%%", d),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (up) positiveTextColor() else negativeTextColor())
                                        Spacer(Modifier.width(8.dp))
                                        Text("去年 ${def.fmt(p)}", style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(def.fmt(v), style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold)
                                }
                                Recent3Line(tr, def.fmt, prefix = name)
                            }
                            if (i < r.size - 1) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

/** 近三個月增減趨勢列(用於各明細卡)。 */
@Composable
private fun Recent3Line(
    values: List<Double?>,
    fmt: (Double) -> String,
    prefix: String = "近三個月"
) {
    val present = values.filterNotNull()
    if (present.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, top = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$prefix ", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline)
        Text(
            values.joinToString(" → ") { v -> if (v != null) fmt(v) else "—" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.weight(1f)
        )
        if (present.size >= 2) {
            val prev = present[present.size - 2]
            if (prev != 0.0) {
                val d = (present.last() - prev) / prev * 100.0
                val up = d >= 0
                Text(
                    (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", d),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (up) positiveTextColor() else negativeTextColor()
                )
            }
        }
    }
}

/** 篩選區間說明文字。 */
private fun periodNoteOf(vm: DashboardViewModel): String {
    val years = vm.filters.value.years.mapNotNull { it.toIntOrNull() }
    return if (years.isNotEmpty()) {
        val minY = years.min(); val maxY = years.max()
        if (vm.filters.value.showYoy) {
            "篩選區間 民國${minY}-${maxY}年 累計 ｜ 與去年同期 民國${minY - 1}-${maxY - 1}年 比較"
        } else {
            "篩選區間 民國${minY}-${maxY}年 累計"
        }
    } else ""
}

/** 科別各院區明細卡片(點擊科別長條顯示)。 */
@Composable
private fun DeptBranchCard(
    vm: DashboardViewModel,
    dept: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    val stats by produceState<List<DashboardRepo.DeptBranchStat>>(emptyList(), dept) {
        value = withContext(Dispatchers.IO) { vm.repo.deptBranchStats(vm.filters.value, dept) }
    }
    val recent3 by produceState<Map<String, List<Double?>>>(emptyMap(), dept) {
        value = withContext(Dispatchers.IO) { vm.repo.deptBranchRecent3(vm.filters.value, dept) }
    }
    val periodNote = periodNoteOf(vm)

    Card(
        modifier
            .fillMaxWidth(0.94f)
            .padding(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        SelectionContainer {
            Column(
                Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "🏥 $dept 各院區明細",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "✕",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp)
                    )
                }
                if (periodNote.isNotEmpty()) {
                    Text(periodNote, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.height(4.dp))
                stats.forEach { s ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text("🏢 ${s.branch}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        DeptMetricLine("住院人次", s.adm, s.admPrior, Fmt::compact, pct = true)
                        DeptMetricLine("住院人日", s.days, s.daysPrior, Fmt::compact, pct = true)
                        DeptMetricLine(
                            "平均住院日", s.los, s.losPrior,
                            { String.format("%.1f天", it) },
                            pct = false
                        )
                        Recent3Line(recent3[s.branch] ?: emptyList(), Fmt::compact, prefix = "近三月住院人次")
                    }
                }
            }
        }
    }
}

@Composable
private fun DeptMetricLine(
    name: String,
    value: Double,
    prior: Double?,
    fmt: (Double) -> String,
    pct: Boolean
) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        Text(fmt(value), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        if (prior != null) {
            Text("去年 ${fmt(prior)}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.width(8.dp))
            val delta = if (pct) {
                if (prior != 0.0) (value - prior) / prior * 100.0 else null
            } else value - prior
            if (delta != null) {
                val up = delta >= 0
                Text(
                    (if (up) "▲ " else "▼ ") +
                        (if (pct) String.format("%+.1f%%", delta) else String.format("%+.1f天", delta)),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (up) positiveTextColor() else negativeTextColor()
                )
            } else {
                Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
        } else {
            Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

/** 近三個月趨勢列(4 指標)＋去年同期成長率。 */
@Composable
private fun TrendMetricRow(name: String, values: List<Double>, fmt: (Double) -> String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        Text(
            values.joinToString(" → ") { fmt(it) },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(8.dp))
        if (values.size >= 2 && values[values.size - 2] != 0.0) {
            val d = (values.last() - values[values.size - 2]) / values[values.size - 2] * 100.0
            val up = d >= 0
            Text(
                (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", d),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (up) positiveTextColor() else negativeTextColor()
            )
        }
    }
}

@Composable
private fun YoyMetricLine(name: String, cur: Double, prior: Double?, fmt: (Double) -> String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        Text(fmt(cur), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        if (prior != null) {
            Text("去年 ${fmt(prior)}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.width(8.dp))
            if (prior != 0.0 && cur != 0.0) {
                val d = (cur - prior) / prior * 100.0
                val up = d >= 0
                Text(
                    (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", d),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (up) positiveTextColor() else negativeTextColor()
                )
            } else {
                Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
        } else {
            Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

/** 科別醫師服務量明細(點擊醫師服務量分頁科別長條顯示)。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysDeptSheet(vm: DashboardViewModel, dept: String, onDismiss: () -> Unit) {
    val filters = vm.filters.value
    val anchor by produceState<Pair<Int, Int>?>(null, dept) {
        value = withContext(Dispatchers.IO) { vm.repo.anchorYm(filters) }
    }
    val trend by produceState<List<DashboardRepo.PhysTrend>>(emptyList(), dept) {
        value = withContext(Dispatchers.IO) { vm.repo.physDeptTrend3(filters, dept) }
    }
    val yoy by produceState<Pair<DashboardRepo.PhysTrend?, DashboardRepo.PhysTrend?>>(null to null, dept) {
        value = withContext(Dispatchers.IO) { vm.repo.physDeptYoy(filters, dept) }
    }
    val doctors by produceState<List<DashboardRepo.PhysDoctorStat>>(emptyList(), dept) {
        value = withContext(Dispatchers.IO) { vm.repo.physDoctorsForDept(filters, dept) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        SelectionContainer {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            ) {
                Text("🩺 $dept 醫師服務量明細",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val note = periodNoteOf(vm)
                if (note.isNotEmpty()) {
                    Text(note, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.height(8.dp))

                // 近三個月增減趨勢
                Text("📈 近三個月增減趨勢", style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (trend.isNotEmpty()) {
                    TrendMetricRow("門診人次", trend.map { it.opd }, Fmt::compact)
                    TrendMetricRow("急診人次", trend.map { it.er }, Fmt::compact)
                    TrendMetricRow("住院人次", trend.map { it.adm }, Fmt::compact)
                    TrendMetricRow("住院人日", trend.map { it.days }, Fmt::compact)
                } else {
                    Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }

                Spacer(Modifier.height(8.dp))
                // 去年同期成長率
                val cur = yoy.first
                val prior = yoy.second
                val anchorLabel = anchor?.let { "${it.first}年${it.second.toString().padStart(2, '0')}月" } ?: "本月"
                Text("📊 去年同期成長率（$anchorLabel vs 去年同月）",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (cur != null) {
                    YoyMetricLine("門診人次", cur.opd, prior?.opd, Fmt::compact)
                    YoyMetricLine("急診人次", cur.er, prior?.er, Fmt::compact)
                    YoyMetricLine("住院人次", cur.adm, prior?.adm, Fmt::compact)
                    YoyMetricLine("住院人日", cur.days, prior?.days, Fmt::compact)
                } else {
                    Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }

                Spacer(Modifier.height(8.dp))
                // 醫師服務量
                Text("👨‍⚕️ 醫師服務量（依門診人次排序）", style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (doctors.isEmpty()) {
                    Text("此科別於篩選區間無醫師服務資料", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                doctors.forEach { d ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(d.doctorName, style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                                Text("門診 ${Fmt.int(d.opd)}", style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                "診次 ${Fmt.int(d.sessions)} ｜ 急診 ${Fmt.int(d.er)} ｜ " +
                                    "住院人次 ${Fmt.int(d.adm)} ｜ 住院人日 ${Fmt.int(d.days)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** 各院區收入明細(點擊收入月份長條顯示)。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeDetailSheet(vm: DashboardViewModel, ym: Int, onDismiss: () -> Unit) {
    val filters = vm.filters.value
    val stats by produceState<List<DashboardRepo.BranchIncomeStat>>(emptyList(), ym) {
        value = withContext(Dispatchers.IO) { vm.repo.physBranchIncome(filters, ym) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        SelectionContainer {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            ) {
                Text("💰 ${ym / 100}年${(ym % 100).toString().padStart(2, '0')}月 各院區收入明細",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("近三個月趨勢 ｜ 與去年同期比較", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(8.dp))
                stats.forEach { s ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🏢 ${s.branch}", style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("本月 ${Fmt.money(s.cur)}", style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                val prior = s.prior
                                if (prior != null) {
                                    Text("去年 ${Fmt.money(prior)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline)
                                    Spacer(Modifier.width(8.dp))
                                    val deltaPct = s.deltaPct
                                    if (deltaPct != null) {
                                        val up = deltaPct >= 0
                                        Text(
                                            (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", deltaPct),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (up) positiveTextColor() else negativeTextColor()
                                        )
                                    }
                                }
                            }
                            Recent3Line(s.trend, Fmt::money, prefix = "近三個月")
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** 從 Context 找回 Activity(用於切換螢幕方向)。 */
fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(names: List<String>) {
    if (names.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        names.forEachIndexed { i, n ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                val baseColor = seriesColor(n, i)
                val boxColor = if (n.contains("去年") || n.contains("登記")) baseColor.copy(alpha = 0.45f) else baseColor
                Box(
                    Modifier.size(10.dp).clip(RoundedCornerShape(2.dp))
                        .background(boxColor)
                )
                Spacer(Modifier.width(4.dp))
                Text(n, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// ── 折線圖 ───────────────────────────────────────────

/** 單一序列在該 x 點的資料(含去年同期增減 + 近三個月趨勢)。 */
data class PointItem(
    val seriesName: String,
    val value: Double,
    val prior: Double?,
    val deltaPct: Double?, // 去年同期增減比率(%)
    val recent3: List<Double?> = emptyList(), // 近三個月(含本期，由舊到新)
    val recentDeltaPct: Double? = null        // 本期 vs 上個月增減(%)
)

/** 某 x 點的詳細資料(所有本期序列)。 */
data class PointInfo(val xLabel: String, val items: List<PointItem>)

/** 折線圖幾何參數(繪圖與點擊命中共用)。 */
private class LineGeo(
    val labelW: Float, val chartW: Float, val topPad: Float, val chartH: Float,
    val bottomH: Float, val yMin: Double, val yMax: Double, val yRange: Double
) {
    fun xPos(i: Int, n: Int): Float = labelW + chartW * i / (n - 1).coerceAtLeast(1)
    fun yPos(v: Double): Float = topPad + chartH * ((yMax - v) / yRange).toFloat()
}

private fun computeLineGeo(size: Size, data: LineChartData, density: Density): LineGeo {
    val scale = density.fontScale.coerceAtLeast(1f)
    val labelW = with(density) { (46 * scale).dp.toPx() }
    val bottomH = with(density) { (18 * scale).dp.toPx() }
    val topPad = with(density) { 8.dp.toPx() }
    val chartW = size.width - labelW - with(density) { 4.dp.toPx() }
    val chartH = size.height - bottomH - topPad
    val allVals = data.series.flatMap { it.values }.filterNotNull()
    val rawMin = allVals.minOrNull() ?: 0.0
    val rawMax = allVals.maxOrNull() ?: 1.0
    val range = (rawMax - rawMin).coerceAtLeast(1e-9)
    // 資料全為正值時從 0 開始，避免負數軸標籤
    val yMin = if (rawMin >= 0) 0.0 else rawMin - range * 0.08
    val yMax = rawMax + range * 0.08
    val yRange = (yMax - yMin).coerceAtLeast(1e-9)
    return LineGeo(labelW, chartW, topPad, chartH, bottomH, yMin, yMax, yRange)
}

/**
 * 被動監聽單指點擊(不 consume 事件，避免干擾外層縮放/雙擊手勢)。
 * 僅在單指按下→放開且移動極小時觸發 onTap。
 */
private suspend fun AwaitPointerEventScope.passiveTapListener(onTap: (Offset) -> Unit) {
    var downPos: Offset? = null
    var downCount = 0
    var multi = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        val newDown = event.changes.filter { it.pressed && !it.previousPressed }
        val newUp = event.changes.filter { !it.pressed && it.previousPressed }
        if (newDown.isNotEmpty()) {
            if (downCount > 0 || pressed > 1) multi = true
            downCount = pressed
            downPos = newDown.first().position
        }
        if (newUp.isNotEmpty() && !multi && downPos != null) {
            val pos = newUp.first().position
            if ((pos - downPos).getDistance() <= 24f) onTap(pos)
            downPos = null; downCount = 0; multi = false
        }
        if (pressed == 0) { downPos = null; downCount = 0; multi = false }
    }
}

/** 依點擊位置找最近的資料點(只以本期序列為目標)，回傳該 x 的全部序列明細。 */
private fun findNearestPoint(
    data: LineChartData, tap: Offset, size: IntSize, density: Density,
    w0: Int = 0, w1: Int = Int.MAX_VALUE
): PointInfo? {
    if (size.width <= 0 || size.height <= 0) return null
    val n = data.xLabels.size
    val lo = w0.coerceIn(0, (n - 1).coerceAtLeast(0))
    val hi = w1.coerceIn(lo, (n - 1).coerceAtLeast(lo))
    val cnt = (hi - lo).coerceAtLeast(1)
    val geo = computeLineGeo(Size(size.width.toFloat(), size.height.toFloat()), data, density)
    fun xFor(i: Int): Float = geo.labelW + geo.chartW * (i - lo) / cnt.toFloat()
    val xSpacing = geo.chartW / cnt.toFloat().coerceAtLeast(1f)

    var bestIdx = -1
    var bestDist = Float.MAX_VALUE
    for (s in data.series) {
        if (s.dashed) continue
        for (xi in lo..hi) {
            val v = s.values.getOrNull(xi) ?: continue
            val dx = tap.x - xFor(xi)
            if (abs(dx) > xSpacing * 0.6f) continue // 需靠近該 x 欄位
            val dy = tap.y - geo.yPos(v)
            if (abs(dy) > 90f) continue // 需靠近線條(離線太遠不選點)
            val d = dx * dx + dy * dy * 1.2f
            if (d < bestDist) { bestDist = d; bestIdx = xi }
        }
    }
    if (bestIdx < 0) return null

    // 去年同期 = (年-1, 同月) 的 x 索引(圖表 x 軸為 民國年月)
    val ym = parseYmLabel(data.xLabels.getOrNull(bestIdx) ?: "")
    val priorIdx = ym?.let { (y, m) ->
        // 注意：軸標籤月份為補零格式(09月)，搜尋字串須同樣補零
        data.xLabels.indexOfFirst { it.startsWith("${y - 1}年${m.toString().padStart(2, '0')}月") }
    } ?: -1

    val items = data.series.filter { !it.dashed }.mapNotNull { s ->
        val v = s.values.getOrNull(bestIdx) ?: return@mapNotNull null
        val baseName = s.name.replace("(去年)", "").trim()
        val priorSeries = data.series.firstOrNull { it.dashed && (it.name == "${baseName}(去年)" || it.name == "${baseName} (去年)" || it.name == baseName || it.name == "去年同期") }
        val p = priorSeries?.values?.getOrNull(bestIdx) ?: if (priorIdx >= 0) priorSeries?.values?.getOrNull(priorIdx) else null
        val delta = if (v != 0.0 && p != null && p != 0.0 && !p.isNaN()) (v - p) / p * 100.0 else null
        // 近三個月(含本期)：直接取自該序列的 x 索引(前兩期 + 本期)
        val recent = (bestIdx - 2..bestIdx).map { s.values.getOrNull(it) }
        val prevV = s.values.getOrNull(bestIdx - 1)
        val rd = if (prevV != null && prevV != 0.0 && v != 0.0 && !prevV.isNaN()) (v - prevV) / prevV * 100.0 else null
        PointItem(s.name, v, p, delta, recent, rd)
    }
    return PointInfo(data.xLabels[bestIdx], items)
}

/** 解析「114年11月 (2025/11)」→ (114, 11)。 */
private fun parseYmLabel(label: String): Pair<Int, Int>? {
    val m = Regex("""^(\d+)年(\d+)月""").find(label) ?: return null
    val y = m.groupValues[1].toIntOrNull() ?: return null
    val mo = m.groupValues[2].toIntOrNull() ?: return null
    return y to mo
}

@Composable
fun LineChart(
    data: LineChartData,
    height: Dp = 220.dp,
    yFormatter: (Double) -> String = Fmt::compact,
    interactive: Boolean = false,
    onPointSelected: ((PointInfo?) -> Unit)? = null,
    window: IntRange? = null // 僅繪製 [window] 的 x 區段並伸展至全寬(縮放後可顯示更多標籤)
) {
    if (data.xLabels.isEmpty() || data.series.isEmpty()) {
        EmptyHint(); return
    }
    val nFull = data.xLabels.size
    val w0 = (window?.first ?: 0).coerceIn(0, nFull - 1)
    val w1 = (window?.last ?: nFull - 1).coerceIn(0, nFull - 1).coerceAtLeast(w0)
    if (w0 > w1) { EmptyHint(); return }
    val wCnt = (w1 - w0).coerceAtLeast(1)
    Column {
        val legendNames = data.series.filter { !it.dashed && !it.name.contains("(去年)") }.map { it.name }
        Legend(legendNames)
        Spacer(Modifier.height(4.dp))
        val textMeasurer = rememberTextMeasurer()
        val labelStyle = TextStyle(fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        var canvasSize by remember { mutableStateOf(IntSize.Zero) }
        val density = LocalDensity.current

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .onSizeChanged { canvasSize = it }
                .then(
                    if (interactive) Modifier.pointerInput(data, canvasSize, w0, w1) {
                        awaitPointerEventScope {
                            passiveTapListener { pos ->
                                onPointSelected?.invoke(
                                    findNearestPoint(data, pos, canvasSize, density, w0, w1)
                                )
                            }
                        }
                    } else Modifier
                )
        ) {
            val geo = computeLineGeo(size, data, this)
            val labelH = 16.dp.toPx()
            // x 座標：依視窗區段伸展至全寬
            fun xFor(i: Int): Float = geo.labelW + geo.chartW * (i - w0) / wCnt.toFloat()

            // 水平網格 + Y 標籤
            val gridN = 4
            for (i in 0..gridN) {
                val t = i.toFloat() / gridN
                val y = geo.topPad + geo.chartH * t
                val v = geo.yMax - (geo.yMax - geo.yMin) * t
                drawLine(gridColor, Offset(geo.labelW, y), Offset(geo.labelW + geo.chartW, y), strokeWidth = 1f)
                drawText(textMeasurer, yFormatter(v), topLeft = Offset(2.dp.toPx(), y - labelH / 2), style = labelStyle)
            }

            // X 標籤：民國年月，依標籤實測寬度自適應間距，避免重疊（縮放後視窗變窄 → 可顯示更多標籤）
            val xSpacing = geo.chartW / wCnt.toFloat().coerceAtLeast(1f)
            val pad = 6.dp.toPx()
            val maxW = (w0..w1).maxOfOrNull {
                textMeasurer.measure(AnnotatedString(data.xLabels[it]), labelStyle).size.width
            } ?: 0
            val step = max(1, kotlin.math.ceil((maxW + pad) / xSpacing.coerceAtLeast(1f)).toInt())
            var prevRight = -1e9f
            var lastDrawn = -1
            var i = w0
            while (i <= w1) {
                val x = xFor(i)
                val tw = textMeasurer.measure(AnnotatedString(data.xLabels[i]), labelStyle).size.width
                val left = (x - tw / 2).coerceAtLeast(0f)
                if (left >= prevRight + pad) {
                    drawText(textMeasurer, data.xLabels[i],
                        topLeft = Offset(left, size.height - geo.bottomH + 2.dp.toPx()), style = labelStyle)
                    prevRight = left + tw
                    lastDrawn = i
                }
                i += step
            }
            if (w1 != lastDrawn && w1 > w0) {
                val x = xFor(w1)
                val tw = textMeasurer.measure(AnnotatedString(data.xLabels[w1]), labelStyle).size.width
                val left = (x - tw / 2).coerceAtLeast(0f)
                if (left >= prevRight + pad)
                    drawText(textMeasurer, data.xLabels[w1],
                        topLeft = Offset(left, size.height - geo.bottomH + 2.dp.toPx()), style = labelStyle)
            }

            // 序列（僅視窗範圍）
            data.series.forEachIndexed { si, s ->
                val baseName = s.name.replace("(去年)", "").trim()
                val baseIndex = data.series.indexOfFirst { !it.dashed && (it.name == baseName || it.name == s.name) }
                    .let { if (it >= 0) it else si }
                val color = seriesColor(baseName, baseIndex)
                val dash = if (s.dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null
                val path = androidx.compose.ui.graphics.Path()
                var started = false
                for (idx in w0..w1) {
                    val v = s.values.getOrNull(idx)
                    if (v != null) {
                        val x = xFor(idx); val y = geo.yPos(v)
                        if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                        if (!s.dashed) drawCircle(color, radius = 2.6.dp.toPx(), center = Offset(x, y))
                    } else started = false
                }
                drawPath(path, color, style = Stroke(width = 2.dp.toPx(), pathEffect = dash))
            }
        }
    }
}

// ── 橫條圖 ───────────────────────────────────────────

/** 依點擊位置找橫條圖的列索引。 */
internal fun hbarNameWidth(data: HBarData, density: Density): Float {
    val maxNameLen = data.rows.maxOfOrNull { it.name.length } ?: 6
    val scale = density.fontScale.coerceAtLeast(1f)
    val dpVal = when {
        maxNameLen <= 3 -> (44 * scale).dp
        maxNameLen <= 5 -> (60 * scale).dp
        else -> (88 * scale).dp
    }
    return with(density) { dpVal.toPx() }
}

private fun findRowIndex(data: HBarData, tap: Offset, size: IntSize, density: Density): Int? {
    if (size.width <= 0 || size.height <= 0 || data.rows.isEmpty()) return null
    if (tap.x < 0 || tap.x > size.width || tap.y < 0 || tap.y > size.height) return null
    if (data.rows.size == 1) return 0
    val scale = density.fontScale.coerceAtLeast(1f)
    val barH = (size.height / data.rows.size).toFloat().coerceAtMost(with(density) { (26 * scale).dp.toPx() })
    val topPad = ((size.height - barH * data.rows.size) / 2).coerceAtLeast(0f)
    val idx = ((tap.y - topPad) / barH).toInt().coerceIn(0, data.rows.size - 1)
    return idx
}

@Composable
fun HBarChart(
    data: HBarData,
    height: Dp = 240.dp,
    autoHeight: Boolean = true,
    valueFormatter: (Double) -> String = Fmt::compact,
    interactive: Boolean = false,
    onRowSelected: ((Int) -> Unit)? = null
) {
    if (data.rows.isEmpty()) { EmptyHint(); return }
    val effectiveHeight = if (autoHeight) {
        dynamicHBarHeight(data.rows.size, height).coerceAtMost(height)
    } else height
    val segNames = data.rows.flatMap { it.segments.map { s -> s.label } }.distinct()
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outline
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    Column {
        if (segNames.size > 1) { Legend(segNames); Spacer(Modifier.height(4.dp)) }
        val textMeasurer = rememberTextMeasurer()
        val nameStyle = TextStyle(fontSize = 10.sp, color = onSurfaceColor)
        val valStyle = TextStyle(fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
        val targetStyle = TextStyle(fontSize = 9.sp, color = Color(0xFFE74C3C))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(effectiveHeight)
                .onSizeChanged { canvasSize = it }
                .then(
                    if (interactive) Modifier.pointerInput(data, canvasSize) {
                        awaitPointerEventScope {
                            passiveTapListener { pos ->
                                onRowSelected?.invoke(findRowIndex(data, pos, canvasSize, density) ?: return@passiveTapListener)
                            }
                        }
                    } else Modifier
                )
        ) {
            val nameW = hbarNameWidth(data, density)
            val gap = 6.dp.toPx()
            val scale = density.fontScale.coerceAtLeast(1f)
            val barH = (size.height / data.rows.size).coerceAtMost(with(density) { (26 * scale).dp.toPx() })
            val topPad = ((size.height - barH * data.rows.size) / 2).coerceAtLeast(0f)
            val chartW = size.width - nameW - gap - 6.dp.toPx()

            // 刻度：群組/重疊圖取最大分段值；累計/堆疊圖取「整列總和」，避免超長條溢出色繪區
            val maxSeg = data.rows.flatMap { it.segments.map { s -> s.value } }.maxOrNull()?.coerceAtLeast(1e-9) ?: 1.0
            val maxTotal = data.rows.maxOfOrNull { r -> r.segments.sumOf { it.value } }?.coerceAtLeast(1e-9) ?: 1.0
            val maxVal = if (data.grouped || data.overlap) maxSeg else maxTotal
            val target = data.targetLine
            val rightMultiplier = if (data.overlap || data.rows.any { it.trailing != null }) 1.55 else 1.15
            val scaleMax = max(maxVal, target ?: 0.0) * rightMultiplier

            fun xOf(v: Double) = (v / scaleMax * chartW).toFloat()

            // 目標線
            if (target != null) {
                val tx = xOf(target)
                drawLine(Color(0xFFE74C3C), Offset(nameW + gap + tx, 0f), Offset(nameW + gap + tx, size.height),
                    strokeWidth = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                drawText(textMeasurer, "目標 $target", topLeft = Offset(nameW + gap + tx + 3.dp.toPx(), 2.dp.toPx()), style = targetStyle)
            }

            val lblStyle = TextStyle(fontSize = 9.sp, color = onSurfaceColor)
            data.rows.forEachIndexed { ri, row ->
                val y = topPad + ri * barH
                drawText(textMeasurer, row.name, topLeft = Offset(2.dp.toPx(), y + barH / 2 - 7.dp.toPx()), style = nameStyle)

                val rowTotal = row.segments.sumOf { it.value }
                val barW = xOf(rowTotal)
                val isYoyRow = row.segments.any { it.label.contains("去年") }
                val isOverlapSameBase = data.overlap && (isYoyRow || row.segments.any { it.label.contains("登記") })
                val mainColor = BRANCH_COLORS[row.name] ?: seriesColor(row.name, ri)
                val colors = if (isOverlapSameBase) {
                    listOf(mainColor, mainColor)
                } else {
                    row.segments.mapIndexed { si, _ -> seriesColor(row.segments[si].label, si) }
                }
                if (data.grouped) {
                    // 群組：各段並排
                    val segW = barW / row.segments.size
                    row.segments.forEachIndexed { si, s ->
                        val x = nameW + gap + si * segW
                        val w = xOf(s.value)
                        drawRoundRect(colors[si], Offset(x, y + 3.dp.toPx()), Size(w.coerceAtLeast(1f), barH - 6.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                        if (w > 30.dp.toPx()) drawText(textMeasurer, valueFormatter(s.value), topLeft = Offset(x + 3.dp.toPx(), y + barH / 2 - 7.dp.toPx()), style = valStyle)
                    }
                } else if (data.overlap && row.segments.size >= 2) {
                    // 重疊橫條：兩段皆以座標原點起算，第二段疊於第一段上方
                    val s0 = row.segments[0]
                    val s1 = row.segments[1]
                    val w0 = xOf(s0.value)
                    val w1 = xOf(s1.value)
                    val bh = barH - 6.dp.toPx()
                    val x0 = nameW + gap
                    // 底層：第一段(登記/去年同期)淡色全高
                    drawRect(colors[0].copy(alpha = 0.45f), Offset(x0, y + 3.dp.toPx()),
                        Size(w0.coerceAtLeast(1f), bh))
                    // 上層：第二段(實際/今年門診)同起點、置於上緣(高度 62%)，疊加於第一段之上
                    drawRect(colors[1], Offset(x0, y + 3.dp.toPx()),
                        Size(w1.coerceAtLeast(1f), bh * 0.62f))
                    if (w1 > 44.dp.toPx()) {
                        val lbl = valueFormatter(s1.value)
                        val tw = textMeasurer.measure(AnnotatedString(lbl), valStyle).size.width
                        if (tw < w1 - 6.dp.toPx())
                            drawText(textMeasurer, lbl,
                                topLeft = Offset(x0 + (w1 - tw) / 2, y + 3.dp.toPx() + bh * 0.62f / 2 - 7.dp.toPx()),
                                style = valStyle)
                    }
                    // 條尾：數值 + 變化率（超出畫布寬時省略，避免文字重疊裁切）
                    val endX = x0 + w0.coerceAtLeast(w1) + 4.dp.toPx()
                    val headStyle = TextStyle(fontSize = 9.sp, color = onSurfaceColor, fontWeight = FontWeight.Bold)
                    val hasDrawnInside = w1 > 44.dp.toPx()
                    val isDualOverlap = row.segments.size > 1 && (row.segments[0].label.contains("去年") || row.segments[0].label.contains("登記"))
                    val mainSeg = if (isDualOverlap) row.segments[1] else row.segments[0]
                    val vtxt = valueFormatter(mainSeg.value)
                    val vw = textMeasurer.measure(AnnotatedString(vtxt), headStyle).size.width
                    if (vw < size.width - endX) {
                        if (!hasDrawnInside || !isDualOverlap) {
                            drawText(textMeasurer, vtxt, topLeft = Offset(endX, y + barH / 2 - 7.dp.toPx()), style = headStyle)
                        }
                        val textOffset = if (!hasDrawnInside || !isDualOverlap) endX + vw + 8.dp.toPx() else endX
                        val tr = row.trailing
                        if (tr != null) {
                            val trStyle = TextStyle(fontSize = 8.5.sp, color = outlineColor)
                            val trw = textMeasurer.measure(AnnotatedString(tr), trStyle).size.width
                            if (trw < size.width - textOffset)
                                drawText(textMeasurer, tr, topLeft = Offset(textOffset, y + barH / 2 - 7.dp.toPx()),
                                    style = trStyle)
                        }
                    }
                } else {
                    // 累計/堆疊或單段：各段緊密相連(以 drawRect 避免圓角造成分段分離)，段寬足時於段內標示數值
                    var acc = 0f
                    row.segments.forEachIndexed { si, s ->
                        val x = nameW + gap + acc
                        val w = xOf(s.value)
                        drawRect(colors[si], Offset(x, y + 3.dp.toPx()), Size(w.coerceAtLeast(1f), barH - 6.dp.toPx()))
                        if (w > 42.dp.toPx() && row.segments.size > 1) {
                            val lbl = valueFormatter(s.value)
                            val tw = textMeasurer.measure(AnnotatedString(lbl), valStyle).size.width
                            if (tw < w - 8.dp.toPx())
                                drawText(textMeasurer, lbl, topLeft = Offset(x + (w - tw) / 2, y + barH / 2 - 7.dp.toPx()), style = valStyle)
                        }
                        acc += w
                    }
                    if (row.segments.size == 1) {
                        val endX = nameW + gap + barW + 4.dp.toPx()
                        val tr = row.trailing
                        if (tr == null) {
                            if (barW > 34.dp.toPx())
                                drawText(textMeasurer, valueFormatter(row.segments[0].value), topLeft = Offset(endX, y + barH / 2 - 7.dp.toPx()), style = lblStyle)
                        } else {
                            // 數值置於色塊起始處(白字)，條尾保留給補充數據(平均每診…)
                            val s0 = row.segments[0]
                            val vtxt = valueFormatter(s0.value)
                            val vw = textMeasurer.measure(AnnotatedString(vtxt), valStyle).size.width
                            val trw = textMeasurer.measure(AnnotatedString(tr),
                                TextStyle(fontSize = 9.sp, color = outlineColor)).size.width
                            val drawnInside = barW > 30.dp.toPx() && vw < barW - 8.dp.toPx()
                            if (drawnInside) {
                                drawText(textMeasurer, vtxt,
                                    topLeft = Offset(nameW + gap + 4.dp.toPx(), y + barH / 2 - 7.dp.toPx()),
                                    style = valStyle)
                                if (trw < size.width - endX)
                                    drawText(textMeasurer, tr, topLeft = Offset(endX, y + barH / 2 - 7.dp.toPx()),
                                        style = TextStyle(fontSize = 9.sp, color = outlineColor))
                            } else if (barW > 20.dp.toPx()) {
                                // 條過窄：數值與補充數據皆置於條外(依剩餘空間省略)
                                var cx = endX
                                val lblW = textMeasurer.measure(AnnotatedString(vtxt), lblStyle).size.width
                                if (lblW < size.width - cx) {
                                    drawText(textMeasurer, vtxt, topLeft = Offset(cx, y + barH / 2 - 7.dp.toPx()),
                                        style = lblStyle)
                                    cx += lblW + 8.dp.toPx()
                                }
                                if (trw < size.width - cx)
                                    drawText(textMeasurer, tr, topLeft = Offset(cx, y + barH / 2 - 7.dp.toPx()),
                                        style = TextStyle(fontSize = 9.sp, color = outlineColor))
                            }
                        }
                    } else if (barW > 20.dp.toPx()) {
                        // 累計長條尾端標示整列總和(寬度不足時省略，避免超出畫布)
                        val lbl = valueFormatter(rowTotal)
                        val tw = textMeasurer.measure(AnnotatedString(lbl),
                            TextStyle(fontSize = 9.sp, color = onSurfaceColor, fontWeight = FontWeight.Bold)).size.width
                        val endX = nameW + gap + barW + 4.dp.toPx()
                        if (tw < size.width - endX)
                            drawText(textMeasurer, lbl, topLeft = Offset(endX, y + barH / 2 - 7.dp.toPx()),
                                style = TextStyle(fontSize = 9.sp, color = onSurfaceColor, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

// ── 直條圖 ───────────────────────────────────────────

/** 依點擊位置找直條圖的群組索引。 */
private fun findBarIndex(
    data: VBarData, tap: Offset, size: IntSize, density: Density,
    lo: Int = 0, hi: Int = Int.MAX_VALUE
): Int? {
    if (size.width <= 0 || size.height <= 0 || data.groups.isEmpty()) return null
    val n = data.groups.size
    val l = lo.coerceIn(0, (n - 1).coerceAtLeast(0))
    val h = hi.coerceIn(l, (n - 1).coerceAtLeast(l))
    val cnt = (h - l).coerceAtLeast(1)
    val labelW = with(density) { 46.dp.toPx() }
    val bottomH = with(density) { 18.dp.toPx() }
    val topPad = with(density) { 10.dp.toPx() }
    val chartW = size.width - labelW - with(density) { 4.dp.toPx() }
    val chartH = size.height - bottomH - topPad
    if (tap.x < labelW || tap.x > labelW + chartW) return null
    if (tap.y < topPad || tap.y > topPad + chartH) return null
    val frac = ((tap.x - labelW) / chartW).coerceIn(0f, 1f)
    val idx = (l + frac * cnt).toInt().coerceIn(l, h)
    return idx
}

@Composable
fun VBarChart(
    data: VBarData,
    height: Dp = 240.dp,
    valueFormatter: (Double) -> String = Fmt::compact,
    interactive: Boolean = false,
    onBarSelected: ((Int) -> Unit)? = null,
    window: IntRange? = null // 僅繪製 [window] 區段並伸展至全寬(縮放後可顯示更多標籤)
) {
    if (data.groups.isEmpty()) { EmptyHint(); return }
    val nFull = data.groups.size
    val v0 = (window?.first ?: 0).coerceIn(0, nFull - 1)
    val v1 = (window?.last ?: nFull - 1).coerceIn(0, nFull - 1).coerceAtLeast(v0)
    val segNames = data.groups.flatMap { it.segments.map { s -> s.label } }.distinct()
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    Column {
        if (segNames.size > 1) { Legend(segNames); Spacer(Modifier.height(4.dp)) }
        val textMeasurer = rememberTextMeasurer()
        val labelStyle = TextStyle(fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .onSizeChanged { canvasSize = it }
                .then(
                    if (interactive) Modifier.pointerInput(data, canvasSize, v0, v1) {
                        awaitPointerEventScope {
                            passiveTapListener { pos ->
                                onBarSelected?.invoke(
                                    findBarIndex(data, pos, canvasSize, density, v0, v1) ?: return@passiveTapListener
                                )
                            }
                        }
                    } else Modifier
                )
        ) {
            val labelW = 46.dp.toPx()
            val bottomH = 18.dp.toPx()
            val topPad = 10.dp.toPx()
            val chartW = size.width - labelW - 4.dp.toPx()
            val chartH = size.height - bottomH - topPad
            val cnt = (v1 - v0).coerceAtLeast(1)

            val maxVal = if (data.stacked) {
                // 堆疊圖：以每根長條的「整柱總和」計算刻度，避免溢出色繪區
                (v0..v1).maxOfOrNull { g -> data.groups[g].segments.sumOf { it.value } } ?: 1.0
            } else {
                (v0..v1).flatMap { data.groups[it].segments.map { s -> s.value } }.maxOrNull() ?: 1.0
            }.coerceAtLeast(1e-9)
            val scaleMax = maxVal * 1.15
            val groupW = chartW / cnt.coerceAtLeast(1)
            val barW = (groupW * 0.6f) / if (data.stacked) 1 else segNames.size.coerceAtLeast(1)

            // 網格 + Y 標籤
            for (i in 0..4) {
                val t = i / 4f
                val y = topPad + chartH * t
                val v = scaleMax * (1 - t)
                drawLine(gridColor, Offset(labelW, y), Offset(labelW + chartW, y), strokeWidth = 1f)
                drawText(textMeasurer, valueFormatter(v), topLeft = Offset(2.dp.toPx(), y - 7.dp.toPx()), style = labelStyle)
            }
            // X 標籤：依標籤寬度與可用寬度自動決定間距(縮放後視窗變窄 → 更多標籤)
            val pad = 4.dp.toPx()
            val maxLabelW = (v0..v1).maxOfOrNull { g ->
                textMeasurer.measure(AnnotatedString(data.groups[g].label), labelStyle).size.width
            } ?: 0
            val step = max(1, kotlin.math.ceil((maxLabelW + pad) / groupW.coerceAtLeast(1f)).toInt())
            var i = v0
            var lastDrawn = -1
            while (i <= v1) {
                val x = labelW + groupW * (i - v0) + groupW / 2
                drawText(textMeasurer, data.groups[i].label,
                    topLeft = Offset((x - 18.dp.toPx()).coerceAtLeast(0f), size.height - bottomH + 2.dp.toPx()),
                    style = labelStyle)
                lastDrawn = i
                i += step
            }
            if (lastDrawn != v1 && v1 > v0) {
                val x = labelW + groupW * (v1 - v0) + groupW / 2
                drawText(textMeasurer, data.groups[v1].label,
                    topLeft = Offset((x - 18.dp.toPx()).coerceAtLeast(0f), size.height - bottomH + 2.dp.toPx()),
                    style = labelStyle)
            }

            for (gi in v0..v1) {
                val g = data.groups[gi]
                val x0 = labelW + groupW * (gi - v0)
                if (data.stacked) {
                    var acc = 0f
                    g.segments.forEachIndexed { si, s ->
                        val h = (s.value / scaleMax * chartH).toFloat()
                        val color = seriesColor(s.label, si)
                        drawRect(color, Offset(x0 + groupW * 0.2f, topPad + chartH - acc - h),
                            Size(groupW * 0.6f, h.coerceAtLeast(0.5f)))
                        acc += h
                    }
                } else {
                    g.segments.forEachIndexed { si, s ->
                        val h = (s.value / scaleMax * chartH).toFloat()
                        val color = seriesColor(s.label, si)
                        drawRect(color, Offset(x0 + groupW * 0.2f + si * barW, topPad + chartH - h),
                            Size(barW * 0.8f, h.coerceAtLeast(0.5f)))
                    }
                }
            }
        }
    }
}

// ── 圓餅圖 ───────────────────────────────────────────
@Composable
fun PieChart(data: PieData, height: Dp = 160.dp) {
    if (data.slices.isEmpty()) { EmptyHint(); return }
    val total = data.slices.sumOf { it.value }.coerceAtLeast(1e-9)
    Column {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            // 圓環外緣 = r + 線寬/2 = r×1.21：以 1.21 反推半徑，確保整個圓環
            // 完整容納於畫布內(不被上下裁切、不與圖例/標題相黏)
            val fitR = min(size.width, size.height) / 2 - 8.dp.toPx()
            val r = (fitR / 1.21f).coerceAtLeast(1f)
            val c = Offset(size.width / 2, size.height / 2)
            var start = -90f
            data.slices.forEachIndexed { i, s ->
                val sweep = (s.value / total * 360f).toFloat()
                drawArc(
                    color = seriesColor(s.label, i),
                    startAngle = start, sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = r * 0.42f)
                )
                start += sweep
            }
        }
        Spacer(Modifier.height(4.dp))
        data.slices.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(seriesColor(s.label, i)))
                Spacer(Modifier.width(6.dp))
                Text(s.label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text(Fmt.int(s.value), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(String.format("%.1f%%", s.value / total * 100),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

/** 圓餅放大檢視：圓餅圖置右、左方呈現各區塊近三個月趨勢與去年同期比較。 */
@Composable
private fun PieZoomLayout(vm: DashboardViewModel, data: PieData) {
    val detail by produceState<List<DashboardRepo.IncomeSliceStat>>(emptyList()) {
        value = withContext(Dispatchers.IO) { vm.repo.physIncomeSliceDetail(vm.filters.value) }
    }
    val total = data.slices.sumOf { it.value }.coerceAtLeast(1e-9)
    val items = if (detail.isNotEmpty()) detail
        else data.slices.map { DashboardRepo.IncomeSliceStat(it.label, it.value, emptyList(), null, null) }
    val periodNote = periodNoteOf(vm)

    SelectionContainer {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 左方：各區塊明細
            Column(
                Modifier.weight(1.15f).fillMaxHeight()
                    .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("📋 各區塊近三個月趨勢 ＋ 去年同期比較",
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (periodNote.isNotEmpty()) {
                    Text(periodNote, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                items.forEachIndexed { i, s ->
                    IncomeSliceCard(s, i, total)
                }
            }
            // 右方：圓餅圖
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                PieChart(data, height = 150.dp)
            }
        }
    }
}

/** 圓餅單一區塊明細卡(近三個月趨勢 + 去年同期增減)。 */
@Composable
private fun IncomeSliceCard(s: DashboardRepo.IncomeSliceStat, index: Int, total: Double) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(seriesColor(s.label, index)))
                Spacer(Modifier.width(6.dp))
                Text(s.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f), maxLines = 1)
                Text(String.format("%.1f%%", s.value / total * 100),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
            }
            // 近三個月變化趨勢
            val present = s.recent3.filterNotNull()
            if (present.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("近三個月", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline, modifier = Modifier.weight(1f))
                    Text(
                        s.recent3.joinToString(" → ") { v -> if (v != null) Fmt.money(v) else "—" },
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold
                    )
                    if (present.size >= 2 && present[present.size - 2] != 0.0) {
                        Spacer(Modifier.width(8.dp))
                        val d = (present.last() - present[present.size - 2]) / present[present.size - 2] * 100.0
                        val up = d >= 0
                        Text(
                            (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", d),
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            color = if (up) positiveTextColor() else negativeTextColor()
                        )
                    }
                }
            }
            // 去年同期增減
            Row(Modifier.fillMaxWidth().padding(top = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("去年同期", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline, modifier = Modifier.weight(1f))
                val prior = s.prior
                if (prior != null) {
                    Text(Fmt.money(prior), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.width(8.dp))
                    val deltaPct = s.deltaPct
                    if (deltaPct != null) {
                        val up = deltaPct >= 0
                        Text(
                            (if (up) "▲ " else "▼ ") + String.format("%+.1f%%", deltaPct),
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            color = if (up) positiveTextColor() else negativeTextColor()
                        )
                    } else {
                        Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                } else {
                    Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

// ── 資料表(含色階儲存格) ────────────────────────────
@Composable
fun DataTable(data: TableData, modifier: Modifier = Modifier, onRowClick: ((Int) -> Unit)? = null) {
    if (data.rows.isEmpty()) { EmptyHint(); return }
    val textMeasurer = rememberTextMeasurer()
    val headerStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold)
    val cellStyle = TextStyle(fontSize = 11.sp)

    // 計算欄寬權重：依表頭與最長內容(上限 6 字元)
    val weights = data.columns.indices.map { ci ->
        val maxLen = (listOf(data.columns[ci]) + data.rows.map { it.getOrNull(ci)?.text ?: "" })
            .maxOf { it.length }.coerceIn(2, 6)
        maxLen.toFloat()
    }
    val weightSum = weights.sum().coerceAtLeast(1f)

    SelectionContainer {
        Column(modifier) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = 6.dp)
            ) {
                data.columns.forEachIndexed { ci, c ->
                    Box(Modifier.weight(weights[ci] / weightSum)) {
                        Text(c, style = headerStyle, modifier = Modifier.padding(horizontal = 6.dp))
                    }
                }
            }
            data.rows.forEachIndexed { ri, row ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        .then(if (onRowClick != null) Modifier.clickable { onRowClick(ri) } else Modifier)
                ) {
                    row.forEachIndexed { ci, cell ->
                        val bg = cell.bgArgb
                        Box(
                            Modifier.weight(weights[ci] / weightSum)
                                .clip(RoundedCornerShape(4.dp))
                                .then(if (bg != null) Modifier.background(Color(bg)) else Modifier)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(cell.text, style = cellStyle,
                                color = if (bg != null) {
                                    if (Color(bg).luminance() > 0.45f) Color.Black else Color.White
                                } else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}
