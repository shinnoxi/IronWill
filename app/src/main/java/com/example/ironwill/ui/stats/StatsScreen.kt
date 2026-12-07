package com.example.ironwill.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.data.WorkoutRepository
import com.example.ironwill.ui.home.ExerciseEntry
import com.example.ironwill.ui.home.WorkoutSession
import kotlinx.coroutines.flow.*
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/* ───────────────────────── 1) Adapter (مظبوط على models بتاعتك) ───────────────────────── */

private fun ExerciseEntry.volumeKg(): Double = (weightKg * reps).toDouble()
private fun ExerciseEntry.muscle(): String = MuscleMapper.forExercise(name)
private fun WorkoutSession.day(): LocalDate =
    Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
private fun WorkoutSession.totalVolume(): Double = exercises.sumOf { it.volumeKg() }

/** الـ ExerciseEntry مفيهوش عضلة، فبنحددها من اسم التمرين. زوّدي كلمات حسب تمارينك. */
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

/* ───────────────────────── 2) Models ───────────────────────── */

enum class StatsRange(val label: String, val days: Int, val prevLabel: String) {
    WEEK("Week", 7, "last week"),
    MONTH("Month", 30, "last month"),
    THREE_MONTHS("3 Months", 90, "previous 3 months")
}

data class ChartData(
    val labels: List<String>,      // كل الـ labels (بما فيها label التوقع)
    val logged: List<Double>,      // القيم الفعلية
    val forecast: Double?          // القيمة المتوقعة للنقطة اللي بعد آخر logged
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

/* ───────────────────────── 3) الحسابات (من تمارين Home الحقيقية) ───────────────────────── */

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
            // Mon..Sun للأسبوع الحالي، والأيام الجاية بتبقى forecast
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            val loggedDays = today.dayOfWeek.value            // Mon=1..Sun=7
            val logged = (0 until loggedDays).map { volumeBetween(monday.plusDays(it.toLong()), monday.plusDays(it.toLong())) }
            ChartData(names, logged, if (loggedDays < 7) forecast(logged) else null)
        } else {
            // أسابيع: 4 للشهر، 12 لـ 3 شهور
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

    /** توقع بسيط: آخر قيمة + متوسط التغيّر في آخر 3 نقاط */
    private fun forecast(logged: List<Double>): Double? {
        if (logged.size < 2) return null
        val tail = logged.takeLast(4)
        val avgDelta = tail.zipWithNext { a, b -> b - a }.average()
        return max(0.0, logged.last() + avgDelta)
    }

    private fun buildMuscles(cur: List<WorkoutSession>, prev: List<WorkoutSession>): List<MuscleStat> {
        fun byMuscle(list: List<WorkoutSession>) =
            list.flatMap { it.exercises }.groupBy { it.muscle() }.mapValues { (_, v) -> v.sumOf { it.volumeKg() } }

        val c = byMuscle(cur)
        val p = byMuscle(prev)
        val names = (listOf("Chest", "Back", "Legs", "Shoulders") + c.keys + p.keys).distinct()
            .filter { it != "Other" || (c[it] ?: 0.0) > 0 }

        return names.map { name ->
            val cv = c[name] ?: 0.0
            val pv = p[name] ?: 0.0
            val capacity = max(cv, pv) * 1.15            // السعة = أحسن حجم عضلة × 1.15
            MuscleStat(
                name = name,
                changePct = if (pv > 0) ((cv - pv) / pv * 100).roundToInt() else null,
                progress = if (capacity > 0) (cv / capacity).toFloat().coerceIn(0f, 1f) else 0f
            )
        }
    }
}

/* ───────────────────────── 4) ViewModel ───────────────────────── */

class StatsViewModel(repo: WorkoutRepository = WorkoutRepository) : ViewModel() {
    private val range = MutableStateFlow(StatsRange.THREE_MONTHS)

    val state: StateFlow<StatsUiState> =
        combine(repo.sessions, range) { sessions, r -> StatsCalculator.compute(sessions, r, LocalDate.now()) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                StatsCalculator.compute(emptyList(), StatsRange.THREE_MONTHS, LocalDate.now())
            )

    fun select(r: StatsRange) { range.value = r }
}

/* ───────────────────────── 5) UI ───────────────────────── */

private val Bg = Color(0xFF0D0D0F)
private val Card = Color(0xFF17171A)
private val Blue = Color(0xFF4561E8)
private val Green = Color(0xFF34D399)
private val Red = Color(0xFFF87171)
private val Muted = Color(0xFF8A8A93)
private val Gray = Color(0xFF6B6B73)

private fun kg(v: Double): String = NumberFormat.getIntegerInstance(Locale.US).format(v.roundToInt())

@Composable
fun StatsScreen(vm: StatsViewModel = viewModel()) {
    val ui by vm.state.collectAsState()

    Column(
        Modifier.fillMaxSize().background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Stats", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        RangeSelector(ui.range, vm::select)
        TotalVolumeCard(ui)
        ChartCard(ui.chart)
        MuscleCard(ui.muscles)

        Spacer(Modifier.height(80.dp)) // مساحة للـ bottom nav
    }
}

@Composable
private fun RangeSelector(selected: StatsRange, onSelect: (StatsRange) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Card).padding(4.dp)) {
        StatsRange.values().forEach { r ->
            val on = r == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (on) Color(0xFF2A2A2F) else Color.Transparent)
                    .clickable { onSelect(r) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(r.label, color = if (on) Color.White else Muted, fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun CardBox(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp), content = content)
}

@Composable
private fun TotalVolumeCard(ui: StatsUiState) = CardBox {
    Text("TOTAL VOLUME", color = Muted, fontSize = 11.sp, letterSpacing = 1.sp)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.Bottom) {
        Text(kg(ui.totalVolume), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text(" kg", color = Muted, fontSize = 16.sp, modifier = Modifier.padding(bottom = 6.dp))
    }
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        val pct = ui.changePct
        if (pct == null) {
            Text("No data for ${ui.range.prevLabel}", color = Muted, fontSize = 12.sp)
        } else {
            val up = pct >= 0
            Text(
                "${if (up) "▲" else "▼"} ${abs(pct)}% vs ${ui.range.prevLabel}",
                color = if (up) Green else Red, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Text("${if (ui.changeKg >= 0) "+" else "-"}${kg(abs(ui.changeKg))} kg", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ChartCard(chart: ChartData) = CardBox {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("Volume Distribution", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Daily tonnage & forecast", color = Muted, fontSize = 11.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(Blue))
            Text(" Logged  ", color = Muted, fontSize = 11.sp)
            Text("╌ Forecast", color = Green, fontSize = 11.sp)
        }
    }
    Spacer(Modifier.height(16.dp))
    VolumeChart(chart)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth()) {
        chart.labels.forEachIndexed { i, l ->
            val isLast = i == chart.logged.lastIndex
            val isForecast = i == chart.logged.size
            Text(
                l, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 10.sp,
                color = when { isForecast -> Green; isLast -> Color.White; else -> Muted },
                fontWeight = if (isLast || isForecast) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun VolumeChart(chart: ChartData) {
    val measurer = rememberTextMeasurer()
    val maxV = ((chart.logged + listOfNotNull(chart.forecast)).maxOrNull() ?: 0.0).let { if (it > 0) it * 1.25 else 1.0 }

    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        if (chart.logged.isEmpty() || chart.labels.isEmpty()) return@Canvas
        val slot = size.width / chart.labels.size
        fun pt(i: Int, v: Double) = Offset((i + 0.5f) * slot, size.height - (v / maxV).toFloat() * size.height)

        val points = chart.logged.mapIndexed { i, v -> pt(i, v) }

        // الخط + التعبئة
        val line = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }
        val fill = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height); lineTo(points.first().x, size.height); close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(Blue.copy(alpha = 0.30f), Color.Transparent)))
        drawPath(line, Blue, style = Stroke(width = 3.dp.toPx()))

        // التوقع (خط متقطع أخضر)
        chart.forecast?.let { f ->
            val fp = pt(chart.logged.size, f)
            drawLine(Green, points.last(), fp, strokeWidth = 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
            drawCircle(Green, 4.dp.toPx(), fp)
        }

        // آخر نقطة + tooltip
        val last = points.last()
        drawCircle(Color.White, 5.dp.toPx(), last)
        drawCircle(Blue, 5.dp.toPx(), last, style = Stroke(2.dp.toPx()))

        val layout = measurer.measure("${kg(chart.logged.last())} kg", TextStyle(color = Color.White, fontSize = 10.sp))
        val w = layout.size.width + 16.dp.toPx()
        val h = layout.size.height + 8.dp.toPx()
        val x = (last.x - w / 2).coerceIn(0f, size.width - w)
        val y = (last.y - h - 10.dp.toPx()).coerceAtLeast(0f)
        drawRoundRect(Color(0xFF26262B), Offset(x, y), Size(w, h), CornerRadius(6.dp.toPx()))
        drawText(layout, topLeft = Offset(x + 8.dp.toPx(), y + 4.dp.toPx()))
    }
}

@Composable
private fun MuscleCard(muscles: List<MuscleStat>) = CardBox {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column {
            Text("Muscle progress", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Weekly adaptive fatigue & load", color = Muted, fontSize = 11.sp)
        }
        Text("Capacity", color = Muted, fontSize = 11.sp)
    }
    Spacer(Modifier.height(14.dp))
    muscles.forEach { m ->
        val pct = m.changePct
        val color = when { pct == null -> Muted; pct >= 0 -> Green; else -> Red }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(m.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(if (pct == null) "—" else "${if (pct >= 0) "+" else ""}$pct%", color = color, fontSize = 12.sp)
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(Color(0xFF26262B))) {
            Box(
                Modifier.fillMaxWidth(m.progress).fillMaxHeight().clip(RoundedCornerShape(50))
                    .background(if (pct != null && pct < 0) Gray else Blue)
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}