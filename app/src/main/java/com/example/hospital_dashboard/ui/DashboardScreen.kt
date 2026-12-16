package com.example.hospital_dashboard.ui

import com.example.hospital_dashboard.ui.theme.positiveTextColor
import com.example.hospital_dashboard.ui.theme.negativeTextColor
import com.example.hospital_dashboard.ui.theme.financeAccentColor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.example.hospital_dashboard.ui.adaptive.AdaptiveSheet
import com.example.hospital_dashboard.ui.adaptive.AdaptiveTabs
import androidx.compose.foundation.text.selection.SelectionContainer
import com.example.hospital_dashboard.ui.adaptive.adaptiveMarquee
import com.example.hospital_dashboard.ui.adaptive.currentAdaptiveSize
import com.example.hospital_dashboard.ui.adaptive.isCompact
import com.example.hospital_dashboard.ui.adaptive.isExpanded
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hospital_dashboard.DashboardViewModel
import kotlin.math.roundToInt
import com.example.hospital_dashboard.UiState
import com.example.hospital_dashboard.data.DashboardRepo
import com.example.hospital_dashboard.data.Fmt
import com.example.hospital_dashboard.data.KpiSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: DashboardViewModel, state: UiState.Ready) {
    val filters by vm.filters.collectAsState()
    val tabIndex by vm.tabIndex.collectAsState()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val size = currentAdaptiveSize()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Text(
                        "🏥 醫院營運儀表板",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (size.isCompact) {
                        TextButton(onClick = { showFilters = true }) {
                            Text("⚙ 篩選${if (filters.showHospitalTotal) " (全院)" else ""}", maxLines = 1)
                        }
                        TextButton(onClick = { vm.backToFilePick() }) { Text("🔄 更換", maxLines = 1) }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (size.isCompact) {
            Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
            ) {
                DataUpdateLabel(state.updateDate)
                KpiRow(vm)
                AdaptiveTabs(
                    size = size,
                    selected = tabIndex,
                    onSelect = { vm.tabIndex.value = it }
                )
                when (tabIndex) {
                    0 -> OpdTab(vm, filters)
                    1 -> IpdTab(vm, filters)
                    2 -> BedTab(vm, filters)
                    3 -> OtherTab(vm, filters)
                    4 -> AnalysisTab(vm)
                }
                Spacer(Modifier.height(24.dp))
            }
        } else {
            Row(
                Modifier.padding(padding).fillMaxSize()
            ) {
                AdaptiveTabs(
                    size = size,
                    selected = tabIndex,
                    onSelect = { vm.tabIndex.value = it },
                    onShowFilters = { showFilters = true },
                    onBackToFilePick = { vm.backToFilePick() },
                    filterLabel = "⚙ 篩選${if (filters.showHospitalTotal) " (全院)" else ""}"
                )
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                ) {
                    DataUpdateLabel(state.updateDate)
                    KpiRow(vm)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (tabIndex) {
                            0 -> OpdTab(vm, filters)
                            1 -> IpdTab(vm, filters)
                            2 -> BedTab(vm, filters)
                            3 -> OtherTab(vm, filters)
                            4 -> Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                AnalysisTab(vm)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(vm, filters, onDismiss = { showFilters = false })
    }
}

@Composable
private fun DataUpdateLabel(updateDate: String?) {
    Text("📅 資料更新日期：${updateDate ?: "未知"}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        maxLines = 2)
}

// ── KPI 列(固定最新月份 + 去年同期，與圖表篩選分離；門急診口徑依排除疫苗開關) ──
/** KPI 分類，決定卡片左側強調色。 */
private enum class KpiGroup { OPD, IPD, SERVICE, FINANCE }

private data class KpiDef(
    val title: String,
    val value: Double?,
    val prior: Double?,
    val fmt: (Double) -> String,
    val group: KpiGroup,
    /** 比率型指標：與去年比較採百分點差(pp)。 */
    val pp: Boolean = false
) {
    val delta: Double?
        get() = when {
            value == null || prior == null -> null
            pp -> value - prior
            prior == 0.0 -> null
            else -> (value - prior) / prior * 100
        }
}

@Composable
private fun KpiGroup.accent(): Color = when (this) {
    KpiGroup.OPD -> MaterialTheme.colorScheme.primary
    KpiGroup.IPD -> MaterialTheme.colorScheme.tertiary
    KpiGroup.SERVICE -> MaterialTheme.colorScheme.secondary
    KpiGroup.FINANCE -> financeAccentColor()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KpiRow(vm: DashboardViewModel) {
    val filters by vm.filters.collectAsState()
    val excludeVaccine = filters.excludeVaccine
    val month by produceState<Pair<String, String>?>(null) {
        value = withContext(Dispatchers.IO) { vm.repo.latestMonth() }
    }
    // 門診／急診人次與初診率依「排除疫苗施打人次」開關切換口徑；其他指標不受影響。
    val cur by produceState<KpiSet?>(null, month, excludeVaccine) {
        value = month?.let { (y, m) ->
            withContext(Dispatchers.IO) { vm.repo.kpiForMonth(y, m, excludeVaccine) }
        }
    }
    val prev by produceState<KpiSet?>(null, month, excludeVaccine) {
        value = month?.let { (y, m) ->
            val py = y.toIntOrNull()?.minus(1)?.toString()
            if (py != null) withContext(Dispatchers.IO) { vm.repo.kpiForMonth(py, m, excludeVaccine) } else null
        }
    }
    val k = cur ?: return
    val m = month
    val p = prev
    var selectedMetric by remember { mutableStateOf<KpiDef?>(null) }

    val defs = listOf(
        KpiDef("門診人次", k.opd, p?.opd, Fmt::compact, KpiGroup.OPD),
        KpiDef("急診人次", k.er, p?.er, Fmt::compact, KpiGroup.OPD),
        KpiDef(DashboardRepo.FIRST_VISIT_RATE_METRIC, k.firstVisitRate, p?.firstVisitRate, Fmt::percent, KpiGroup.OPD, pp = true),
        KpiDef("總診次", k.sessions, p?.sessions, Fmt::compact, KpiGroup.OPD),
        KpiDef("住院人次", k.ipdAdm, p?.ipdAdm, Fmt::compact, KpiGroup.IPD),
        KpiDef("住院人日", k.ipdDays, p?.ipdDays, Fmt::compact, KpiGroup.IPD),
        KpiDef("總佔床率(實開病床)", k.occ, p?.occ, Fmt::percent, KpiGroup.IPD, pp = true),
        KpiDef("院外門診", k.offsite, p?.offsite, Fmt::compact, KpiGroup.SERVICE),
        KpiDef("洗腎人次", k.dialysis, p?.dialysis, Fmt::compact, KpiGroup.SERVICE),
        KpiDef("健檢人次", k.checkup, p?.checkup, Fmt::compact, KpiGroup.SERVICE),
        KpiDef("總收入", k.incomeTotal, p?.incomeTotal, Fmt::money, KpiGroup.FINANCE),
        KpiDef("自費收入", k.incomeSelf, p?.incomeSelf, Fmt::money, KpiGroup.FINANCE),
    )

    val size = currentAdaptiveSize()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "全院營運概況",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            InfoChip("最新 ${m?.let { formatMonth(it.first, it.second) } ?: "—"}")
            if (excludeVaccine) InfoChip("門急診已排除疫苗施打", highlighted = true)
        }
        Spacer(Modifier.height(2.dp))
        Text("與去年同月比較｜點擊指標查看各院區明細", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline)
    }

    SelectionContainer {
        if (size.isCompact) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(defs) { d ->
                    KpiCard(d, modifier = Modifier.widthIn(min = 140.dp, max = 172.dp),
                        onClick = { selectedMetric = d })
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                val cols = (maxWidth / 168.dp).toInt().coerceIn(2, 6)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    defs.chunked(cols).forEach { rowDefs ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowDefs.forEach { d ->
                                KpiCard(d, modifier = Modifier.weight(1f), onClick = { selectedMetric = d })
                            }
                            repeat(cols - rowDefs.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedMetric != null && m != null) {
        BranchSummarySheet(vm, m.first, m.second, selectedMetric!!, excludeVaccine,
            onDismiss = { selectedMetric = null })
    }
}

private fun formatMonth(year: String, month: String): String {
    val y = year.toIntOrNull() ?: return "$year/$month"
    val mo = month.toIntOrNull() ?: return "$year/$month"
    return "${y}年${mo.toString().padStart(2, '0')}月 (${y + 1911}/${mo.toString().padStart(2, '0')})"
}

// ── 各院區單月明細(含去年同期)底部面板 ─────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BranchSummarySheet(
    vm: DashboardViewModel,
    year: String,
    month: String,
    metric: KpiDef,
    excludeVaccine: Boolean,
    onDismiss: () -> Unit
) {
    val stats by produceState<List<DashboardRepo.BranchKpiDetail>>(emptyList(), year, month, metric.title, excludeVaccine) {
        value = withContext(Dispatchers.IO) { vm.repo.branchKpiDetails(year, month, metric.title, excludeVaccine) }
    }
    val priorY = year.toIntOrNull()?.minus(1)?.toString() ?: year

    AdaptiveSheet(onDismissRequest = onDismiss) {
        SelectionContainer {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            ) {
                Text(
                    "🏢 ${metric.title}｜${year}年${month.toIntOrNull()?.toString()?.padStart(2, '0') ?: month}月 各院區明細",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "與去年同期 ${priorY}年${month}月 比較" +
                        if (excludeVaccine && metric.group == KpiGroup.OPD && metric.title != "總診次") "｜已排除疫苗施打人次" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
                Spacer(Modifier.height(8.dp))
                if (stats.isEmpty()) Text("此月份沒有可顯示的院區資料")
                stats.forEach { s -> BranchKpiCard(s, metric) }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun BranchKpiCard(s: DashboardRepo.BranchKpiDetail, metric: KpiDef) {
    androidx.compose.material3.OutlinedCard(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("🏢 ${s.branch}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val pp = metric.pp
            val fmt = if (pp) Fmt::percent else Fmt::int
            val unit = if (metric.title.contains("收入")) " 元" else ""
            fun display(value: Double?): String = value?.let { fmt(it) + unit } ?: "—"
            Text("本月數據：${display(s.value)}", style = MaterialTheme.typography.bodyMedium)
            val change = s.prior?.let { if (pp) s.value - it else if (it != 0.0) (s.value - it) / it * 100 else null }
            Text("去年同期：${display(s.prior)}  ${change?.let { String.format(if (pp) "%+.1fpp" else "%+.1f%%", it) } ?: "—"}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("近三個月：${s.trend3.joinToString(" → ") { display(it) }}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("今年度累計至當月：${display(s.ytd)}", style = MaterialTheme.typography.bodyMedium)
            val ytdChange = s.priorYtd?.let { prior ->
                s.ytd?.let { current -> if (pp) current - prior else if (prior != 0.0) (current - prior) / prior * 100 else null }
            }
            Text("去年同期累計至當月：${display(s.priorYtd)}  ${ytdChange?.let { String.format(if (pp) "%+.1fpp" else "%+.1f%%", it) } ?: "—"}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BranchStatCard(s: DashboardRepo.BranchMonthStat) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        SelectionContainer {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text("🏢 ${s.branch}", fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                MetricLine("門診人次", s.opd, s.opdPrior, Fmt::int)
                MetricLine("急診人次", s.er, s.erPrior, Fmt::compact)
                MetricLine("住院人次", s.ipdAdm, s.ipdAdmPrior, Fmt::compact)
                MetricLine("住院人日", s.ipdDays, s.ipdDaysPrior, Fmt::compact)
                MetricLine("平均佔床率", s.occ, s.occPrior, Fmt::percent, pp = true)
            }
        }
    }
}

@Composable
private fun MetricLine(
    name: String,
    value: Double?,
    prior: Double?,
    fmt: (Double) -> String,
    pp: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(fmt(value), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        } else {
            Text("—", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        }
        Spacer(Modifier.width(8.dp))
        if (prior != null && value != null) {
            Text(
                "去年 ${fmt(prior)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.width(8.dp))
            val delta = if (pp) value - prior
            else if (prior != 0.0) (value - prior) / prior * 100.0 else null
            if (delta != null) {
                val up = delta >= 0
                Text(
                    (if (up) "▲ " else "▼ ") +
                        (if (pp) String.format("%+.1fpp", delta) else String.format("%+.1f%%", delta)),
                    style = MaterialTheme.typography.labelMedium,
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

@Composable
private fun KpiCard(d: KpiDef, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = d.group.accent()
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(accent))
            Column(Modifier.padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)) {
                Text(
                    d.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.adaptiveMarquee()
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    d.value?.let(d.fmt) ?: "—",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    modifier = Modifier.adaptiveMarquee()
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DeltaPill(d.delta, d.pp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "去年 ${d.prior?.let(d.fmt) ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ── 篩選底部面板 ─────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    vm: DashboardViewModel,
    filters: DashboardRepo.Filters,
    onDismiss: () -> Unit
) {
    var years by remember { mutableStateOf(filters.years) }
    var monthsAll by remember { mutableStateOf(filters.months.isEmpty()) }
    var months by remember { mutableStateOf(filters.months) }
    var branchesAll by remember { mutableStateOf(filters.branches.isEmpty()) }
    var branches by remember { mutableStateOf(filters.branches) }
    var divsAll by remember { mutableStateOf(filters.deptDivs.isEmpty()) }
    var divs by remember { mutableStateOf(filters.deptDivs) }
    var deptsAll by remember { mutableStateOf(filters.depts.isEmpty()) }
    var depts by remember { mutableStateOf(filters.depts) }
    var yoy by remember { mutableStateOf(filters.showYoy) }
    var showHospitalTotal by remember { mutableStateOf(filters.showHospitalTotal) }
    var paletteIndex by remember { mutableIntStateOf(vm.paletteIndex.value) }

    val yearOpts = remember { vm.availableYears() }
    val monthOpts = remember { vm.availableMonths() }
    val branchOpts = remember { vm.availableBranches() }
    val divOpts = remember { vm.availableDeptDivs() }
    val deptOpts by produceState(emptyList<String>(), divsAll, divs) {
        value = withContext(Dispatchers.IO) {
            vm.availableDepts(if (divsAll || divs.isEmpty()) null else divs)
        }
    }

    AdaptiveSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
        ) {
            Text("⚙ 篩選條件", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("資料範圍與呈現方式", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))

            SectionLabel("📅 年度（至少一項）")
            if (years.isEmpty()) {
                Text("⚠️ 請至少選擇一個年度", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall)
            }
            ChipFlow(yearOpts.map { it to it }, years.toSet()) { opt ->
                years = if (opt in years) years - opt else years + opt
            }

            SectionLabel("📆 月份")
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                FilterChip(selected = monthsAll, onClick = {
                    if (monthsAll) {
                        // 取消全選：展開選項(未勾選=全部)，點選即加入
                        monthsAll = false
                        months = emptyList()
                    } else {
                        monthsAll = true; months = emptyList()
                    }
                }, label = { Text("全選") })
                Spacer(Modifier.width(6.dp))
                if (!monthsAll) {
                    Text("點選月份取消勾選即排除", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
            }
            if (!monthsAll) {
                ChipFlow(monthOpts.map { it to "${it}月" }, months.toSet()) { opt ->
                    months = if (opt in months) months - opt else months + opt
                    if (months.isEmpty()) monthsAll = true // 全部取消 → 回到全選
                }
            }

            SectionLabel("🏢 院區")
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = branchesAll && !showHospitalTotal, onClick = {
                    if (branchesAll && !showHospitalTotal) {
                        // 取消全選：展開選項(未勾選=全部)，點選即加入
                        branchesAll = false
                        branches = emptyList()
                    } else {
                        branchesAll = true; branches = emptyList()
                    }
                    showHospitalTotal = false
                }, label = { Text("全選") })
                FilterChip(
                    selected = showHospitalTotal,
                    onClick = {
                        showHospitalTotal = !showHospitalTotal
                    },
                    label = { Text("顯示全院") }
                )
            }
            if (!branchesAll) {
                ChipFlow(branchOpts.map { it to it }, branches.toSet()) { opt ->
                    branches = if (opt in branches) branches - opt else branches + opt
                    if (branches.isEmpty()) branchesAll = true
                }
            }

            SectionLabel("🏥 部別")
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                FilterChip(selected = divsAll, onClick = {
                    if (divsAll) {
                        // 取消全選：展開選項(未勾選=全部)，點選即加入
                        divsAll = false
                        divs = emptyList()
                    } else {
                        divsAll = true; divs = emptyList()
                    }
                }, label = { Text("全選") })
            }
            if (!divsAll) {
                ChipFlow(divOpts.map { it to it }, divs.toSet()) { opt ->
                    divs = if (opt in divs) divs - opt else divs + opt
                    if (divs.isEmpty()) divsAll = true
                }
            }

            SectionLabel("🩺 科別")
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                FilterChip(selected = deptsAll, onClick = {
                    if (deptsAll) {
                        // 取消全選：展開選項(未勾選=全部)，點選即加入
                        deptsAll = false
                        depts = emptyList()
                    } else {
                        deptsAll = true; depts = emptyList()
                    }
                }, label = { Text("全選") })
            }
            if (!deptsAll) {
                ChipFlow(deptOpts.map { it to it }, depts.toSet()) { opt ->
                    depts = if (opt in depts) depts - opt else depts + opt
                    if (depts.isEmpty()) deptsAll = true
                }
            }

            SectionLabel("📊 去年同期比較 (YoY)")
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("顯示去年同期比較", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = yoy, onCheckedChange = { yoy = it })
            }

            SectionLabel("🎨 顯示與外觀")
            Text("配色模式", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("典雅紫", "專業藍", "清新青").forEachIndexed { i, label ->
                    FilterChip(selected = paletteIndex == i, onClick = {
                        paletteIndex = i; vm.setPaletteIndex(i)
                    }, label = { Text(label) })
                }
            }
            SectionLabel("🌙 深色模式")
            var isDark by remember { mutableStateOf(vm.isDarkMode.value) }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("深色配色模式", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = isDark,
                    onCheckedChange = {
                        isDark = it
                        vm.setDarkMode(it)
                    }
                )
            }

            SectionLabel("🔤 字型大小設定")
            var fontLevel by remember { mutableIntStateOf(vm.fontScaleLevel.value) }
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("字型大小", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${DashboardViewModel.FONT_SCALE_NAMES[fontLevel]} (${String.format("%.1fx", DashboardViewModel.FONT_SCALE_MULTIPLIERS[fontLevel])})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("A", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
                        Slider(
                            value = fontLevel.toFloat(),
                            onValueChange = {
                                val newLevel = it.roundToInt().coerceIn(0, 4)
                                fontLevel = newLevel
                                vm.setFontScaleLevel(newLevel)
                            },
                            valueRange = 0f..4f,
                            steps = 3,
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                        )
                        Text("A", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DashboardViewModel.FONT_SCALE_NAMES.forEachIndexed { idx, name ->
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (fontLevel == idx) FontWeight.Bold else FontWeight.Normal,
                                color = if (fontLevel == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.clickable {
                                    fontLevel = idx
                                    vm.setFontScaleLevel(idx)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        years = vm.defaultYears(yearOpts) // 預設排除 113，取 114、115
                        monthsAll = true; months = emptyList()
                        branchesAll = true; branches = emptyList()
                        divsAll = true; divs = emptyList()
                        deptsAll = true; depts = emptyList()
                        showHospitalTotal = false
                        fontLevel = 0
                        vm.setFontScaleLevel(0)
                        isDark = false
                        vm.setDarkMode(false)
                        paletteIndex = 0
                        vm.setPaletteIndex(0)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("重設") }
                Button(
                    onClick = {
                        if (years.isEmpty()) return@Button // 需至少一個年度
                        vm.setFontScaleLevel(fontLevel)
                        vm.setDarkMode(isDark)
                        vm.filters.value = DashboardRepo.Filters(
                            years = years,
                            months = if (monthsAll) emptyList() else months,
                            branches = if (branchesAll) emptyList() else branches,
                            deptDivs = if (divsAll) emptyList() else divs,
                            depts = if (deptsAll) emptyList() else depts,
                            showYoy = yoy,
                            showHospitalTotal = showHospitalTotal,
                            excludeVaccine = filters.excludeVaccine
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("套用") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(Modifier.height(10.dp))
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(
    options: List<Pair<String, String>>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (key, label) ->
            FilterChip(
                selected = key in selected,
                onClick = { onToggle(key) },
                label = { Text(label) }
            )
        }
    }
}
