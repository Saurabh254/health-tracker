package com.healthtracker.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.healthtracker.R
import com.healthtracker.ui.HealthUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val ModernDockFont = FontFamily(
    Font(R.font.poppins_semibold, weight = FontWeight.SemiBold),
    Font(R.font.poppins_bold, weight = FontWeight.Bold)
)

private val CoralAccent = Color(0xFFFF453A)
private val AmberSweep = Color(0xFFFF9F0A)
private val MutedWeekend = Color(0xFF7A7A85)
private val TickMinor = Color(0xFF43434A)
private val SubtleRing = Color(0xFF1A1A20)

/**
 * Modern AMOLED StandBy Dock Mode:
 * - Bold geometric Poppins numerals on precision analog watch dial
 * - Silky-smooth continuous sweeping second hand (frame-synced, zero tick-tick)
 * - Clean bold Sunday-first monthly calendar with glowing coral-red today pill
 * - Auto-fading Exit button (hides after 5s, reappears on any touch)
 * - Gentle sinusoidal pixel-drift anti-burn-in motion
 */
@Composable
fun DockModeScreen(
    state: HealthUiState,
    onStartSleep: () -> Unit,
    onExit: () -> Unit
) {
    val view = LocalView.current

    DisposableEffect(Unit) {
        val activity = view.context as? Activity
        val window = activity?.window
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity?.requestedOrientation = prevOrientation
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Smooth frame-synced clock for continuous sweeping second hand
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis {
                nowMs = System.currentTimeMillis()
            }
        }
    }

    // Auto-fade Exit pill after 5 seconds; touching anywhere brings it back
    var showExitPill by remember { mutableStateOf(true) }
    var touchCounter by remember { mutableIntStateOf(0) }
    LaunchedEffect(touchCounter) {
        showExitPill = true
        delay(5_000L)
        showExitPill = false
    }
    val exitAlpha by animateFloatAsState(
        targetValue = if (showExitPill) 1f else 0f,
        animationSpec = tween(durationMillis = if (showExitPill) 180 else 500),
        label = "exitAlpha"
    )

    // Gentle anti-burn-in drift
    val infinite = rememberInfiniteTransition(label = "dockDrift")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val driftX = (sin(phase) * 5f).roundToInt()
    val driftY = (cos(phase * 1.3f) * 4f).roundToInt()

    // Keep references clean if callers pass callbacks
    @Suppress("UNUSED_EXPRESSION") state
    @Suppress("UNUSED_EXPRESSION") onStartSleep

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { touchCounter++ },
                    onDoubleTap = { onExit() }
                )
            }
            .displayCutoutPadding()
    ) {
        ModernAnalogCalendar(
            nowMs = nowMs,
            driftX = driftX,
            driftY = driftY
        )

        // Minimal Exit pill — auto-fades after 5s, reappears on tap
        if (exitAlpha > 0.01f) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF1F1F26).copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(10f)
                    .padding(top = 12.dp, end = 14.dp)
                    .alpha(exitAlpha)
                    .border(1.dp, Color(0xFF3E3E48), RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = showExitPill, onClick = onExit)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Exit Dock",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Exit",
                        fontFamily = ModernDockFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernAnalogCalendar(
    nowMs: Long,
    driftX: Int,
    driftY: Int
) {
    val density = LocalDensity.current
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    val secSmooth = cal.get(Calendar.SECOND) + (cal.get(Calendar.MILLISECOND) / 1000.0)
    val minSmooth = cal.get(Calendar.MINUTE) + (secSmooth / 60.0)
    val hrSmooth = cal.get(Calendar.HOUR) + (minSmooth / 60.0)

    val dayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    val monthTitle = remember(dayKey) {
        SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(nowMs)).uppercase(Locale.getDefault())
    }
    val todayDay = remember(dayKey) { cal.get(Calendar.DAY_OF_MONTH) }
    val monthCal = remember(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH)) {
        Calendar.getInstance().apply {
            set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1, 0, 0, 0)
        }
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = monthCal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday = 0

    Row(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(driftX, driftY) }
            .padding(horizontal = 26.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(30.dp)
    ) {
        // LEFT: Bold Modern Analog Dial with Smooth Sweep Second Hand
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            val dialSize = minOf(maxWidth, maxHeight) * 0.95f
            val numeralRadius = dialSize * 0.34f
            val numeralSp = with(density) { (dialSize * 0.120f).toSp() }

            Box(
                modifier = Modifier.size(dialSize),
                contentAlignment = Alignment.Center
            ) {
                // Static dial face: subtle ambient bezel + 60 crisp tick marks
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = size.minDimension / 2f

                    // Subtle modern radial surface sheen
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF0E0E13), Color.Black),
                            center = Offset(cx, cy),
                            radius = outerR
                        ),
                        radius = outerR,
                        center = Offset(cx, cy)
                    )
                    // Whisper-thin modern bezel ring
                    drawCircle(
                        color = SubtleRing,
                        radius = outerR,
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                    )

                    for (i in 0 until 60) {
                        val angleRad = Math.toRadians((i * 6.0) - 90.0)
                        val isHour = i % 5 == 0
                        val innerR = outerR * if (isHour) 0.895f else 0.922f
                        val tickOuter = outerR * 0.975f
                        drawLine(
                            color = if (isHour) Color.White else TickMinor,
                            start = Offset(
                                cx + (innerR * cos(angleRad)).toFloat(),
                                cy + (innerR * sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                cx + (tickOuter * cos(angleRad)).toFloat(),
                                cy + (tickOuter * sin(angleRad)).toFloat()
                            ),
                            strokeWidth = if (isHour) outerR * 0.025f else outerR * 0.012f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Bold modern upright Poppins numerals (1..12)
                for (num in 1..12) {
                    val angleRad = Math.toRadians((num * 30.0) - 90.0)
                    val xDp = numeralRadius * cos(angleRad).toFloat()
                    val yDp = numeralRadius * sin(angleRad).toFloat()
                    Text(
                        text = num.toString(),
                        style = TextStyle(
                            fontFamily = ModernDockFont,
                            fontSize = numeralSp,
                            lineHeight = numeralSp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.offset(x = xDp, y = yDp)
                    )
                }

                // Dynamic hands with silky continuous second sweep
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f

                    val secAngle = Math.toRadians((secSmooth * 6.0) - 90.0)
                    val minAngle = Math.toRadians((minSmooth * 6.0) - 90.0)
                    val hrAngle = Math.toRadians((hrSmooth * 30.0) - 90.0)

                    fun pt(angle: Double, dist: Float): Offset = Offset(
                        cx + (dist * cos(angle)).toFloat(),
                        cy + (dist * sin(angle)).toFloat()
                    )

                    // Hour hand (modern tapered white capsule)
                    drawLine(
                        color = Color.White,
                        start = Offset(cx, cy),
                        end = pt(hrAngle, r * 0.22f),
                        strokeWidth = r * 0.028f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White,
                        start = pt(hrAngle, r * 0.14f),
                        end = pt(hrAngle, r * 0.56f),
                        strokeWidth = r * 0.074f,
                        cap = StrokeCap.Round
                    )

                    // Minute hand (modern tapered white capsule)
                    drawLine(
                        color = Color.White,
                        start = Offset(cx, cy),
                        end = pt(minAngle, r * 0.24f),
                        strokeWidth = r * 0.028f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White,
                        start = pt(minAngle, r * 0.15f),
                        end = pt(minAngle, r * 0.85f),
                        strokeWidth = r * 0.068f,
                        cap = StrokeCap.Round
                    )

                    // Outer white hub
                    drawCircle(color = Color.White, radius = r * 0.060f, center = Offset(cx, cy))

                    // Subtle soft glow under the sweeping amber second hand
                    drawLine(
                        color = AmberSweep.copy(alpha = 0.24f),
                        start = pt(secAngle + Math.PI, r * 0.14f),
                        end = pt(secAngle, r * 0.94f),
                        strokeWidth = r * 0.040f,
                        cap = StrokeCap.Round
                    )
                    // Razor-sharp amber-orange continuous sweep second hand
                    drawLine(
                        color = AmberSweep,
                        start = pt(secAngle + Math.PI, r * 0.15f),
                        end = pt(secAngle, r * 0.945f),
                        strokeWidth = r * 0.018f,
                        cap = StrokeCap.Round
                    )

                    // Center pivot cap
                    drawCircle(color = AmberSweep, radius = r * 0.038f, center = Offset(cx, cy))
                    drawCircle(color = Color.Black, radius = r * 0.016f, center = Offset(cx, cy))
                }
            }
        }

        // RIGHT: Bold Modern Sunday-First Calendar
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            val calWidth = maxWidth.coerceAtMost(maxHeight * 1.20f)
            val totalCells = firstDayOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            val cellHeight = ((maxHeight * 0.66f) / rows.coerceAtLeast(5)).coerceIn(28.dp, 46.dp)
            val circleSize = (cellHeight * 0.90f).coerceIn(29.dp, 42.dp)
            val monthSp = with(density) { (calWidth * 0.088f).coerceIn(19.dp, 30.dp).toSp() }
            val dayHeaderSp = with(density) { (calWidth * 0.046f).coerceIn(11.dp, 16.dp).toSp() }
            val dayNumSp = with(density) { (calWidth * 0.058f).coerceIn(13.dp, 20.dp).toSp() }

            Column(
                modifier = Modifier.width(calWidth),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = monthTitle,
                    fontFamily = ModernDockFont,
                    fontSize = monthSp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = CoralAccent,
                    modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            text = d,
                            fontFamily = ModernDockFont,
                            fontSize = dayHeaderSp,
                            fontWeight = FontWeight.Bold,
                            color = MutedWeekend,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cellHeight),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (col in 0 until 7) {
                            val cellIdx = row * 7 + col
                            val dayNum = cellIdx - firstDayOffset + 1
                            val isWeekend = col == 0 || col == 6
                            val isToday = dayNum == todayDay

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (dayNum in 1..daysInMonth) {
                                    Box(
                                        modifier = Modifier
                                            .size(circleSize)
                                            .then(
                                                if (isToday) {
                                                    Modifier
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(Color(0xFFFF5E52), CoralAccent)
                                                            )
                                                        )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontFamily = ModernDockFont,
                                            fontSize = dayNumSp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isToday -> Color.White
                                                isWeekend -> MutedWeekend
                                                else -> Color.White
                                            },
                                            textAlign = TextAlign.Center,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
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
}
