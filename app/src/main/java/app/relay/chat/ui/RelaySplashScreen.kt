/*
 * RelaySplashScreen.kt  (app/src/main/java/app/relay/chat/ui/)
 *
 * An animated splash for Relay that continues the system splash without a visible seam:
 *
 *   launcher tap -> system splash (dark background, Relay mark)  ==  first Compose frame (pixel-identical mark)
 *                -> the mark comes alive: tier-coloured rings ping outward, an arc orbits, "Relay" writes in
 *                -> when the app is ready, the centre dot swells into a circular reveal of the real home screen.
 *
 * The mark is drawn from the same 108-unit artwork as res/drawable/ic_launcher_foreground.xml (dot r=8, ring r=17,
 * quarter arc r=27), scaled to the 288 dp icon canvas Android 12+ uses for a splash icon without an icon background.
 * That is what makes the hand-off from the system splash invisible.
 *
 * ---------------------------------------------------------------------------------------------------------------
 * ONE-TIME SETUP (this file needs these; nothing else in the project has to change shape)
 * ---------------------------------------------------------------------------------------------------------------
 * Gradle (app/build.gradle): Kotlin + Compose must be enabled for this module, plus
 *     implementation 'androidx.core:core-splashscreen:1.0.1'
 *     implementation platform('androidx.compose:compose-bom:<current>')
 *     implementation 'androidx.compose.ui:ui'
 *     implementation 'androidx.compose.foundation:foundation'
 *     implementation 'androidx.activity:activity-compose:<current>'
 *
 * res/values/themes.xml (the launcher-to-app theme; set it as android:theme of the application or MainActivity):
 *     <style name="Theme.Relay.Starting" parent="Theme.SplashScreen">
 *         <item name="windowSplashScreenBackground">@color/launcher_bg</item>
 *         <item name="windowSplashScreenAnimatedIcon">@drawable/ic_launcher_foreground</item>
 *         <item name="postSplashScreenTheme">@style/Theme.Relay</item>
 *     </style>
 *
 * Existing Java/XML MainActivity (overlay mode: the splash is a ComposeView on top of your normal UI, so the reveal
 * shows the real home screen, no rewrite needed):
 *     protected void onCreate(Bundle state) {
 *         RelaySplash.installSystemSplash(this);          // BEFORE super.onCreate
 *         super.onCreate(state);
 *         setContentView(R.layout.activity_main);
 *         RelaySplash.attachOverlay(this);                // AFTER setContentView
 *     }
 * To hold the splash until your data is ready:  Controller c = RelaySplash.attachOverlay(this, 1400, false);
 * then call c.markReady() when the home screen is ready.
 *
 * Compose-only apps: wrap your root content in RelaySplashHost { HomeScreen() } instead.
 *
 * Pixel-perfect hand-off is designed for Android 12+ (API 31+). Older versions use the compat theme, which centres the
 * same icon but may differ by a few dp; the animation still starts smoothly.
 * NOTE: this file was written without a Kotlin compiler available; compile and run it once and adjust if needed.
 * ---------------------------------------------------------------------------------------------------------------
 */
package app.relay.chat.ui

import android.app.Activity
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------------------------
// Design constants. The first three must match the system splash so the hand-off is seamless.
// ---------------------------------------------------------------------------------------------------------------

/** Same colour as @color/launcher_bg, which is the system splash background. */
private val SplashInk = Color(0xFF0E1116)

/** The static arc colour of ic_launcher_foreground.xml (#7C9BFF at 70 % alpha). */
private val StaticArc = Color(0xFF7C9BFF)

/** Android 12+ draws a splash icon without icon background on a 288 dp canvas; our artwork is 108 units wide. */
private const val ICON_CANVAS_DP = 288f
private const val ART_UNITS = 108f

/** Routing tiers: fast (teal), balanced (blue), deep (violet). The mark cycles through them while it waits. */
private val Tiers = listOf(Color(0xFF2DD4BF), Color(0xFF6F8CFF), Color(0xFFA78BFA))

private const val WORDMARK = "Relay"
private val RevealEasing = CubicBezierEasing(0.5f, 0f, 0.1f, 1f)

/** Lets the home screen stagger its own entrance: read `LocalSplashReveal.current()` (0..1) inside a graphicsLayer lambda. */
val LocalSplashReveal = staticCompositionLocalOf<() -> Float> { { 1f } }

private fun tierColor(phase: Float): Color {
    val p = ((phase % 3f) + 3f) % 3f
    val i = p.toInt() % 3
    return lerp(Tiers[i], Tiers[(i + 1) % 3], p - p.toInt())
}

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun clamp01(x: Float) = max(0f, min(1f, x))

// ---------------------------------------------------------------------------------------------------------------
// Public API
// ---------------------------------------------------------------------------------------------------------------

object RelaySplash {

    /** Lets you tell the overlay that the home screen is ready (only needed with readyImmediately = false). */
    class Controller internal constructor(private val ready: MutableState<Boolean>) {
        fun markReady() {
            ready.value = true
        }
    }

    /**
     * Installs the platform splash and removes its own exit animation, so the first Compose frame (identical artwork)
     * takes over with no fade or zoom in between. Call BEFORE super.onCreate().
     */
    @JvmStatic
    fun installSystemSplash(activity: ComponentActivity) {
        val splash = activity.installSplashScreen()
        splash.setOnExitAnimationListener { provider -> provider.remove() }
    }

    /**
     * Adds the animated splash as an overlay on top of whatever the activity shows, then reveals that content with an
     * expanding circle. Call AFTER setContentView(). The overlay removes itself when the reveal is done.
     */
    @JvmStatic
    @JvmOverloads
    fun attachOverlay(
        activity: ComponentActivity,
        minDisplayMillis: Int = 1400,
        readyImmediately: Boolean = true,
    ): Controller {
        val ready = mutableStateOf(readyImmediately)
        val window = activity.window
        val insets = WindowCompat.getInsetsController(window, window.decorView)
        val previousLightStatus = insets.isAppearanceLightStatusBars
        val previousLightNav = insets.isAppearanceLightNavigationBars
        insets.isAppearanceLightStatusBars = false   // the splash is dark: keep system bar icons light while it shows
        insets.isAppearanceLightNavigationBars = false

        val view = ComposeView(activity)
        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        view.setContent {
            val reveal = remember { Animatable(0f) }
            RelaySplashLayer(
                isReady = ready.value,
                minDisplayMillis = minDisplayMillis,
                caption = "free models \u00B7 auto-routed",
                reveal = reveal,
                onDone = {
                    insets.isAppearanceLightStatusBars = previousLightStatus
                    insets.isAppearanceLightNavigationBars = previousLightNav
                    view.post { (view.parent as? ViewGroup)?.removeView(view) }
                },
            )
        }
        activity.addContentView(
            view,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        return Controller(ready)
    }
}

/**
 * Compose-only variant: shows [content] beneath the splash and reveals it. [content] is composed as soon as
 * [isReady] is true, so its first frame is prepared under the splash.
 */
@Composable
fun RelaySplashHost(
    modifier: Modifier = Modifier,
    isReady: Boolean = true,
    minDisplayMillis: Int = 1400,
    caption: String? = "free models \u00B7 auto-routed",
    onFinished: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    var finished by rememberSaveable { mutableStateOf(false) }
    val reveal = remember { Animatable(0f) }
    CompositionLocalProvider(LocalSplashReveal provides { if (finished) 1f else reveal.value }) {
        Box(modifier.fillMaxSize()) {
            if (isReady) content()
            if (!finished) {
                RelaySplashLayer(
                    isReady = isReady,
                    minDisplayMillis = minDisplayMillis,
                    caption = caption,
                    reveal = reveal,
                    onDone = {
                        finished = true
                        onFinished()
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------
// The animation
// ---------------------------------------------------------------------------------------------------------------

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
private fun RelaySplashLayer(
    isReady: Boolean,
    minDisplayMillis: Int,
    caption: String?,
    reveal: Animatable<Float, AnimationVector1D>,
    onDone: () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    val reduceMotion = rememberReducedMotion()
    val ready by rememberUpdatedState(isReady)
    val haptic = LocalHapticFeedback.current

    // 0 -> 1 over the first ~0.9 s. At 0 the frame is exactly the system splash; everything extra is scaled by it.
    val intro = remember { Animatable(0f) }
    val letters = remember { List(WORDMARK.length) { Animatable(0f) } }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            intro.snapTo(1f)
            letters.forEach { it.snapTo(1f) }
        } else {
            launch { intro.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
            letters.forEachIndexed { i, a ->
                launch {
                    delay(480L + i * 70L)
                    a.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                }
            }
        }
        // Show the splash at least this long, then wait until the app is ready, then reveal.
        delay(if (reduceMotion) 250L else minDisplayMillis.toLong())
        snapshotFlow { ready }.first { it }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        reveal.animateTo(1f, tween(if (reduceMotion) 220 else 760, easing = RevealEasing))
        onDone()
    }

    val infinite = rememberInfiniteTransition(label = "relay-splash")
    val spin = infinite.animateFloat(0f, 360f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "spin")
    val pulse = infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "pulse")
    val tier = infinite.animateFloat(0f, 3f, infiniteRepeatable(tween(4800, easing = LinearEasing)), label = "tier")

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                // The splash covers the app: swallow touches until it is gone.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent().changes.forEach { it.consume() }
                    }
                },
        ) {
            val r = reveal.value
            val i = intro.value
            val u = ICON_CANVAS_DP.dp.toPx() / ART_UNITS          // one artwork unit in pixels
            val c = center
            val motion = if (reduceMotion) 0f else 1f
            val tc = tierColor(if (reduceMotion) 0f else tier.value)
            val wave = sin(pulse.value * 2f * PI.toFloat()) * motion
            val logoAlpha = 1f - clamp01(r / 0.38f)                // mark dissolves as the circle opens
            val maxR = hypot(size.width, size.height) / 2f + 24.dp.toPx()
            val eased = RevealEasing.transform(r)
            val holeR = if (r > 0f) 8f * u + (maxR - 8f * u) * eased else 0f

            // 1) Background. With a hole once the reveal starts, so the real home screen shows through it.
            if (holeR <= 0f) {
                drawRect(SplashInk)
            } else {
                val path = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(Offset.Zero, size))
                    addOval(Rect(c, holeR))
                }
                drawPath(path, SplashInk)
                // Glowing rim on the expanding edge, in the current tier colour.
                val rim = (1f - r).pow(2f)
                drawCircle(tc.copy(alpha = 0.55f * rim), radius = holeR, center = c, style = Stroke(width = mix(7f, 2f, r) * u / 2.6f))
            }

            // 2) Soft glow behind the mark (fades in; zero on the very first frame).
            if (logoAlpha > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tc.copy(alpha = 0.30f * i * logoAlpha), Color.Transparent),
                        center = c,
                        radius = 58f * u,
                    ),
                    radius = 58f * u,
                    center = c,
                )

                // 3) Sonar pings: three rings expanding from the ring and fading out.
                for (k in 0 until 3) {
                    val p = (pulse.value + k / 3f) % 1f
                    val e = 1f - (1f - p).pow(2.2f)
                    drawCircle(
                        color = tc.copy(alpha = 0.50f * (1f - p).pow(1.6f) * i * logoAlpha * motion),
                        radius = mix(19f * u, 66f * u, e),
                        center = c,
                        style = Stroke(width = mix(3f, 0.8f, p) * u),
                    )
                }

                // 4) The mark: ring, orbiting arcs, centre dot. At i == 0 this equals ic_launcher_foreground exactly.
                val ringR = 17f * u * (1f + 0.03f * wave * i)
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f * logoAlpha),
                    radius = ringR,
                    center = c,
                    style = Stroke(width = 4f * u, cap = StrokeCap.Round),
                )
                val arcR = 27f * u
                val arcColor = lerp(StaticArc, tc, i).copy(alpha = mix(0.70f, 0.95f, i) * logoAlpha)
                rotate(spin.value * motion, pivot = c) {
                    drawArc(
                        color = arcColor,
                        startAngle = 180f,
                        sweepAngle = 90f + 50f * i,
                        useCenter = false,
                        topLeft = Offset(c.x - arcR, c.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = 4f * u, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = tc.copy(alpha = 0.55f * i * logoAlpha),
                        startAngle = 0f,
                        sweepAngle = 38f * i,
                        useCenter = false,
                        topLeft = Offset(c.x - arcR, c.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = 4f * u, cap = StrokeCap.Round),
                    )
                }
                // The dot breathes, then hands over to the reveal: it fades as the hole (same size) opens.
                val dotAlpha = 1f - clamp01(r / 0.12f)
                drawCircle(
                    color = Color.White.copy(alpha = dotAlpha),
                    radius = 8f * u * (1f + 0.07f * wave * i),
                    center = c,
                )
            }
        }

        // Wordmark and caption: they appear after the mark comes alive and lift away when the reveal starts.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .offset(y = 118.dp)
                    .graphicsLayer {
                        alpha = 1f - clamp01(reveal.value / 0.25f)
                        translationY = -24.dp.toPx() * reveal.value
                    },
                horizontalArrangement = Arrangement.Center,
            ) {
                WORDMARK.forEachIndexed { index, ch ->
                    BasicText(
                        text = ch.toString(),
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 4.sp,
                        ),
                        modifier = Modifier.graphicsLayer {
                            val a = letters[index].value
                            alpha = a
                            translationY = (1f - a) * 14.dp.toPx()
                        },
                    )
                }
            }
            if (caption != null) {
                BasicText(
                    text = caption,
                    style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, letterSpacing = 1.5.sp),
                    modifier = Modifier
                        .offset(y = 160.dp)
                        .graphicsLayer {
                            alpha = clamp01((intro.value - 0.6f) / 0.4f) * (1f - clamp01(reveal.value / 0.25f))
                        },
                )
            }
        }
    }
}
