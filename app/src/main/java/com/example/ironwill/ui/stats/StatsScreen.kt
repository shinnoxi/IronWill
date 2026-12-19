package com.example.ironwill.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.domain.model.WorkoutSession
import com.example.ironwill.domain.repository.WorkoutRepository
import com.example.ironwill.ui.components.AppCard
import com.example.ironwill.ui.components.ScreenHeader
import com.example.ironwill.ui.components.SegmentedControl
import com.example.ironwill.ui.theme.Dimens
import com.example.ironwill.ui.theme.IronWillTheme
import kotlinx.coroutines.flow.*
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private fun com.example.ironwill.domain.model.WorkoutSet.volumeKg(): Double = (weightKg * reps).toDouble()
private fun WorkoutSession.day(): LocalDate =
    Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
private fun WorkoutSession.totalVolume(): Double = sets.sumOf { it.volumeKg() }

object MuscleMapper {
    private val rules: List<Pair<String, List<String>>> = listOf(
        "Legs" to listOf("squat", "leg", "calf", "calves", "lunge", "romanian", "rdl", "hip thrust", "glute", "hamstring", "quad"),
        "Arms" to listOf("curl", "tricep", "bicep", "pushdown", "skull", "hammer", "preacher"),
        "Shoulders" to listOf("shoulder", "lateral", "overhead", "military", "rear delt", "face pull", "arnold", "delt"),
        "Back" to listOf("row", "pulldown", "pull-up", "pullup", "pull up", "chin", "deadlift", "lat ", "shrug"),
        "Chest" to listOf("bench", "chest", "fly", "flye", "push-up", "pushup", "push up", "press", "dip", "pec")
    )

    fun forExercise(name: String): String {
        val n = name.lowercase()
        return rules.firstOrNull { (_, keys) -> keys.any { n.contains(it) } }?.first ?: "Other"
    }
}

enum class StatsRange(val days: Int, val prevLabelRes: Int) {
    WEEK(7, R.string.range_week),
    MONTH(30, R.string.range_month),
    THREE_MONTHS(90, R.string.range_3months)
}

data class ChartData(
    val labels: List<String>,
    val logged: List<Double>,
    val forecast: Double?
)

data class MuscleStat(val name: String, val changePct: Int?, val progress: Float)

data class StatsUiState(
    val range: StatsRange = StatsRange.THREE_MONTHS,
    val totalVolume: Double = 0.0,
    val changePct: Int? = null,
    val changeKg: Double = 0.0,
    val chart: ChartData = ChartData(emptyList(), emptyList(), null),
    val muscles: List<MuscleStat> = emptyList()
)

object StatsCalculator {

    fun compute(sessions: List<WorkoutSession>, range: StatsRange, today: LocalDate): StatsUiState {
        val start = today.minusDays(range.days - 1L)
        val prevStart = start.minusDays(range.days.toLong())
        val prevEnd = start.minusDays(1)

        val cur = sessions.filter { it.day() in start..today }
        val prev = sessions.filter { it.day() in prevStart..prevEnd }

        val total = cur.sumOf { it.totalVolume() }
        val prevTotal = prev.sumOf { it.totalVolume() }
        val pct = if (prevTotal > 0) ((total - prevTotal) / prevTotal * 100).roundToInt() else null

        return StatsUiState(
            range = range,
            totalVolume = total,
            changePct = pct,
            changeKg = total - prevTotal,
            chart = buildChart(sessions, range, today),
            muscles = buildMuscles(cur, prev)
        )
    }

    private fun buildChart(sessions: List<WorkoutSession>, range: StatsRange, today: LocalDate): ChartData {
        fun volumeBetween(from: LocalDate, to: LocalDate) =
            sessions.filter { it.day() in from..to }.sumOf { it.totalVolume() }

        return if (range == StatsRange.WEEK) {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            val loggedDays = today.dayOfWeek.value
            val logged = (0 until loggedDays).map { volumeBetween(monday.plusDays(it.toLong()), monday.plusDays(it.toLong())) }
            ChartData(names, logged, if (loggedDays < 7) forecast(logged) else null)
        } else {
            val buckets = range.days / 7
            val first = today.minusDays(buckets * 7L - 1)
            val logged = (0 until buckets).map {
                val s = first.plusDays(it * 7L)
                volumeBetween(s, s.plusDays(6))
            }
            val labels = (1..buckets).map { "W$it" } + "Next"
            ChartData(labels, logged, forecast(logged))
        }
    }

    private fun forecast(logged: List<Double>): Double? {
        if (logged.size < 2) return null
        val tail = logged.takeLast(4)
        val avgDelta = tail.zipWithNext { a, b -> b - a }.average()
        return max(0.0, logged.last() + avgDelta)
    }

    private fun buildMuscles(cur: List<WorkoutSession>, prev: List<WorkoutSession>): List<MuscleStat> {
        fun byMuscle(list: List<WorkoutSession>) =
            list.flatMap { it.sets }.groupBy { MuscleMapper.forExercise(it.exerciseName) }.mapValues { (_, v) -> v.sumOf { it.volumeKg() } }

        val c = byMuscle(cur)
        val p = byMuscle(prev)
        val names = (listOf("Chest", "Back", "Legs", "Shoulders") + c.keys + p.keys).distinct()
            .filter { it != "Other" || (c[it] ?: 0.0) > 0 }

        return names.map { name ->
            val cv = c[name] ?: 0.0
            val pv = p[name] ?: 0.0
            val capacity = max(cv, pv) * 1.15
            MuscleStat(
                name = name,
                changePct = if (pv > 0) ((cv - pv) / pv * 100).roundToInt() else null,
                progress = if (capacity > 0) (cv / capacity).toFloat().coerceIn(0f, 1f) else 0f
            )
        }
    }
}

class StatsViewModel(
    workoutRepository: WorkoutRepository
) : ViewModel() {
    private val range = MutableStateFlow(StatsRange.THREE_MONTHS)

    val state: StateFlow<StatsUiState> =
        combine(workoutRepository.observeAllSessions(), range) { sessions, r -> StatsCalculator.compute(sessions, r, LocalDate.now()) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                StatsCalculator.compute(emptyList(), StatsRange.THREE_MONTHS, LocalDate.now())
            )

    fun select(r: StatsRange) { range.value = r }

    companion object {
        fun provideFactory(repository: WorkoutRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StatsViewModel(repository) as T
                }
            }
    }
}

private fun kg(v: Double): String = NumberFormat.getIntegerInstance(Locale.US).format(v.roundToInt())

@Composable
fun StatsScreen(
    vm: StatsViewModel = viewModel(
        factory = StatsViewModel.provideFactory(
            (LocalContext.current.applicationContext as IronWillApplication).container.workoutRepository
        )
    )
) {
    val ui by vm.state.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge)
    ) {
        ScreenHeader(title = stringResource(R.string.stats_title))

        SegmentedControl(
            items = StatsRange.values().toList(),
            selectedItem = ui.range,
            onItemSelected = vm::select,
            labelProvider = { stringResource(it.prevLabelRes) }
        )

        TotalVolumeCard(ui)
        ChartCard(ui.chart)
        MuscleCard(ui.muscles)

        Spacer(Modifier.height(Dimens.bottomNavHeight))
    }
}

@Composable
private fun TotalVolumeCard(ui: StatsUiState) = AppCard {
    Text(
        text = stringResource(R.string.total_volume),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.sp
    )
    Spacer(Modifier.height(Dimens.spacingSmall))
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = kg(ui.totalVolume),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = " kg",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.spacingSmall)
        )
    }
    Spacer(Modifier.height(Dimens.spacingSmall))
    Row(verticalAlignment = Alignment.CenterVertically) {
        val pct = ui.changePct
        if (pct == null) {
            Text(
                text = "No previous period data",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val up = pct >= 0
            Text(
                text = "${if (up) "▲" else "▼"} ${abs(pct)}% vs previous",
                color = if (up) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(Dimens.paddingSmall))
            Text(
                text = "${if (ui.changeKg >= 0) "+" else "-"}${kg(abs(ui.changeKg))} kg",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartCard(chart: ChartData) = AppCard {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text(
                text = stringResource(R.string.volume_distribution),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.daily_tonnage),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(Dimens.spacingSmall).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary))
            Text(
                text = " ${stringResource(R.string.logged)}  ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "╌ ${stringResource(R.string.forecast)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
    Spacer(Modifier.height(Dimens.spacingLarge))
    VolumeChart(chart)
    Spacer(Modifier.height(Dimens.paddingSmall))
    Row(Modifier.fillMaxWidth()) {
        chart.labels.forEachIndexed { i, l ->
            val isLast = i == chart.logged.lastIndex
            val isForecast = i == chart.logged.size
            Text(
                text = l,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    isForecast -> MaterialTheme.colorScheme.tertiary
                    isLast -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (isLast || isForecast) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun VolumeChart(chart: ChartData) {
    val measurer = rememberTextMeasurer()
    val maxV = ((chart.logged + listOfNotNull(chart.forecast)).maxOrNull() ?: 0.0).let { if (it > 0) it * 1.25 else 1.0 }
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val containerHighColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        if (chart.logged.isEmpty() || chart.labels.isEmpty()) return@Canvas
        val slot = size.width / chart.labels.size
        fun pt(i: Int, v: Double) = Offset((i + 0.5f) * slot, size.height - (v / maxV).toFloat() * size.height)

        val points = chart.logged.mapIndexed { i, v -> pt(i, v) }

        val line = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }
        val fill = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height); lineTo(points.first().x, size.height); close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.30f), Color.Transparent)))
        drawPath(line, primaryColor, style = Stroke(width = 3.dp.toPx()))

        chart.forecast?.let { f ->
            val fp = pt(chart.logged.size, f)
            drawLine(tertiaryColor, points.last(), fp, strokeWidth = 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
            drawCircle(tertiaryColor, 4.dp.toPx(), fp)
        }

        val last = points.last()
        drawCircle(onSurfaceColor, 5.dp.toPx(), last)
        drawCircle(primaryColor, 5.dp.toPx(), last, style = Stroke(2.dp.toPx()))

        val layout = measurer.measure("${kg(chart.logged.last())} kg", TextStyle(color = onSurfaceColor, fontSize = 10.sp))
        val w = layout.size.width + 16.dp.toPx()
        val h = layout.size.height + 8.dp.toPx()
        val x = (last.x - w / 2).coerceIn(0f, size.width - w)
        val y = (last.y - h - 10.dp.toPx()).coerceAtLeast(0f)
        drawRoundRect(containerHighColor, Offset(x, y), Size(w, h), CornerRadius(6.dp.toPx()))
        drawText(layout, topLeft = Offset(x + 8.dp.toPx(), y + 4.dp.toPx()))
    }
}

@Composable
private fun MuscleCard(muscles: List<MuscleStat>) = AppCard {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column {
            Text(
                text = stringResource(R.string.muscle_progress),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.weekly_fatigue),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.capacity),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(Modifier.height(Dimens.spacingMedium))
    muscles.forEach { m ->
        val pct = m.changePct
        val color = when {
            pct == null -> MaterialTheme.colorScheme.onSurfaceVariant
            pct >= 0 -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.error
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = m.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (pct == null) "—" else "${if (pct >= 0) "+" else ""}$pct%",
                color = color,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(Dimens.spacingSmall))
        Box(
            Modifier
                .fillMaxWidth()
                .height(Dimens.spacingSmall)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(m.progress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(if (pct != null && pct < 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
            )
        }
        Spacer(Modifier.height(Dimens.spacingMedium))
    }
}

@Preview(showBackground = true)
@Composable
private fun StatsScreenPreview() {
    IronWillTheme {
        StatsScreen()
    }
}
