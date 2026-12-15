package com.sakinah.app.ui.sky

import android.graphics.RuntimeShader
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.model.SkyMomentState
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Reusable, GPU-accelerated animated sky background inspired by Apple Weather, tuned for
 * smooth performance on budget GPUs (e.g. Mali-G52) as well as flagships.
 *
 * - Android 13+ (API 33+): Renders Rayleigh/Mie atmospheric scattering, domain-warped volumetric
 *   clouds with directional sun-rim lighting, off-screen sunbeams/moonbeams, and subtle Milky Way
 *   via an AGSL [RuntimeShader] into a downscaled (~220px short-edge) hardware offscreen layer
 *   updated at ~8 FPS and upscaled cleanly by the GPU compositor.
 * - Crisp twinkling stars and rain streaks are composited in a lightweight native [Canvas] pass
 *   so they stay razor-sharp without inflating AGSL per-pixel cost.
 * - Android 8–12 (API 26–32): Lightweight vertical atmospheric gradient + stars/rain fallback.
 * - Lifecycle-aware: Automatically pauses animation ticks when the app moves to the background.
 */
@Composable
fun RealisticSkyBackground(
    skyMoment: SkyMomentState,
    palette: SkyPalette,
    modifier: Modifier = Modifier,
    scrollParallaxPx: Float = 0f,
    scrollParallaxProvider: (() -> Float)? = null,
    scrimAlpha: Float = 0.08f,
    timeOverride: Float? = null,
    animate: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val effectiveMoment = remember(skyMoment, timeOverride) {
        if (timeOverride == null) skyMoment
        else buildMomentFromHour(timeOverride, skyMoment.skyCondition)
    }
    val isRaining = effectiveMoment.skyCondition == SkyCondition.RAIN

    val lifecycleOwner = LocalLifecycleOwner.current
    val skyTimeState = remember { mutableFloatStateOf(0f) }
    val rainTimeState = remember { mutableFloatStateOf(0f) }

    // Calm ~2.5 FPS ticker for slow-drifting clouds when animating (paused on non-Home tabs to free Mali-G52 GPU)
    LaunchedEffect(lifecycleOwner, animate) {
        if (!animate) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastMs = SystemClock.uptimeMillis()
            while (true) {
                delay(400L)
                val nowMs = SystemClock.uptimeMillis()
                val dt = ((nowMs - lastMs) / 1000f).coerceIn(0f, 0.5f)
                lastMs = nowMs
                skyTimeState.floatValue = (skyTimeState.floatValue + dt) % 100_000f
            }
        }
    }

    // Separate ~24 FPS ticker active ONLY while raining and animating
    LaunchedEffect(lifecycleOwner, isRaining, animate) {
        if (!isRaining || !animate) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastMs = SystemClock.uptimeMillis()
            while (true) {
                delay(42L)
                val nowMs = SystemClock.uptimeMillis()
                val dt = ((nowMs - lastMs) / 1000f).coerceIn(0f, 0.1f)
                lastMs = nowMs
                rainTimeState.floatValue = (rainTimeState.floatValue + dt) % 100_000f
            }
        }
    }

    val parallaxProvider = scrollParallaxProvider ?: { scrollParallaxPx }

    Box(modifier = modifier.fillMaxSize()) {
        val agslShader = remember {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching { RuntimeShader(REALISTIC_SKY_AGSL) }.getOrNull()
            } else {
                null
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
            AgslSkyLayer(
                shader = agslShader,
                moment = effectiveMoment,
                elapsedTimeProvider = { skyTimeState.floatValue },
                scrollParallaxProvider = parallaxProvider,
                scrimAlpha = scrimAlpha,
                modifier = Modifier.fillMaxSize()
            )
            if (effectiveMoment.starVisibility > 0.04f) {
                SkyStarsOverlay(
                    starVisibility = effectiveMoment.starVisibility,
                    elapsedTimeProvider = { skyTimeState.floatValue },
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (isRaining) {
                SkyRainOverlay(
                    daylightFactor = effectiveMoment.daylightFactor,
                    elapsedTimeProvider = { rainTimeState.floatValue },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            LegacySkyFallbackLayer(
                moment = effectiveMoment,
                palette = palette,
                rainTimeProvider = { rainTimeState.floatValue },
                scrimAlpha = scrimAlpha,
                modifier = Modifier.fillMaxSize()
            )
        }
        content()
    }
}

/**
 * Convenience overload driven purely by device local time (or optional [timeOverride] in 0f..24f)
 * for standalone reuse anywhere in the app.
 */
@Composable
fun RealisticSkyBackground(
    modifier: Modifier = Modifier,
    skyCondition: SkyCondition = SkyCondition.CLEAR,
    timeOverride: Float? = null,
    scrimAlpha: Float = 0.08f,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val hour = timeOverride ?: LocalTime.now().let { it.hour + it.minute / 60f }
    val moment = remember(hour, skyCondition) { buildMomentFromHour(hour, skyCondition) }
    val palette = remember(moment) { SkyPaletteResolver.resolve(moment) }
    RealisticSkyBackground(
        skyMoment = moment,
        palette = palette,
        modifier = modifier,
        scrimAlpha = scrimAlpha,
        timeOverride = null,
        content = content
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslSkyLayer(
    shader: RuntimeShader,
    moment: SkyMomentState,
    elapsedTimeProvider: () -> Float,
    scrollParallaxProvider: () -> Float,
    scrimAlpha: Float,
    modifier: Modifier = Modifier
) {
    // Reuse pre-validated RuntimeShader & ShaderBrush — zero allocations in the draw loop
    val brush = remember(shader) { ShaderBrush(shader) }
    val latestMoment = rememberUpdatedState(moment)
    val latestParallax = rememberUpdatedState(scrollParallaxProvider)
    val latestScrim = rememberUpdatedState(scrimAlpha)
    val density = LocalDensity.current

    // Render into a ~220px short-edge hardware Offscreen layer (~11x-24x fewer fragment shader pixels)
    // and upscale smoothly via GPU bilinear filtering; Alignment.Center + TransformOrigin.Center is RTL-safe.
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.clipToBounds()
    ) {
        val widthPx = constraints.maxWidth.coerceAtLeast(1)
        val heightPx = constraints.maxHeight.coerceAtLeast(1)
        val shortEdgePx = minOf(widthPx, heightPx).toFloat()
        val downscale = (shortEdgePx / 135f).coerceIn(2.5f, 6.5f)
        val renderW = (widthPx / downscale).coerceAtLeast(64f)
        val renderH = (heightPx / downscale).coerceAtLeast(64f)
        val renderWDp = with(density) { renderW.toDp() }
        val renderHDp = with(density) { renderH.toDp() }
        // 8% overscan allows zero-cost GPU compositor scroll parallax without exposing edges
        val scaleUp = downscale * 1.08f
        val maxShiftPx = heightPx * 0.035f

        Box(
            modifier = Modifier
                .requiredSize(renderWDp, renderHDp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    transformOrigin = TransformOrigin.Center
                    scaleX = scaleUp
                    scaleY = scaleUp
                    val shift = (latestParallax.value() * 0.05f).coerceIn(0f, maxShiftPx)
                    translationY = -shift
                }
                .drawWithCache {
                    val width = size.width.coerceAtLeast(1f)
                    val height = size.height.coerceAtLeast(1f)

                    onDrawBehind {
                        val m = latestMoment.value
                        val cloudCover = when (m.skyCondition) {
                            SkyCondition.CLEAR -> 0.24f
                            SkyCondition.PARTLY_CLOUDY -> 0.58f
                            SkyCondition.RAIN -> 0.94f
                        }
                        val rainAmount = if (m.skyCondition == SkyCondition.RAIN) 1.0f else 0.0f
                        val isMorning = if (m.minuteOfDay < 750f) 1.0f else 0.0f

                        shader.setFloatUniform("iResolution", width, height)
                        shader.setFloatUniform("iTime", elapsedTimeProvider())
                        shader.setFloatUniform("uSolarAlt", m.solarAltitudeDegrees.toFloat())
                        shader.setFloatUniform("uIsMorning", isMorning)
                        shader.setFloatUniform("uSunArc", m.sunArcProgress)
                        shader.setFloatUniform("uMoonArc", m.moonArcProgress)
                        shader.setFloatUniform("uLunarPhase", m.lunarPhaseFraction)
                        shader.setFloatUniform("uCloudCover", cloudCover)
                        shader.setFloatUniform("uRainAmount", rainAmount)
                        shader.setFloatUniform("uScrimAlpha", latestScrim.value.coerceIn(0f, 0.65f))
                        drawRect(brush = brush)
                    }
                }
        )
    }
}

private data class StarSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
    val speed: Float,
    val phase: Float,
    val color: Color
)

@Composable
private fun SkyStarsOverlay(
    starVisibility: Float,
    elapsedTimeProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        val rng = Random(2026)
        val cool = Color(0xFFC8E0FF)
        val warm = Color(0xFFFFF0D4)
        List(65) {
            val t = rng.nextFloat()
            StarSpec(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat() * 0.62f,
                radiusPx = 1.0f + rng.nextFloat() * 1.6f,
                speed = 1.1f + rng.nextFloat() * 2.6f,
                phase = rng.nextFloat() * 40f,
                color = if (t < 0.5f) cool else warm
            )
        }
    }

    Canvas(modifier = modifier) {
        val time = elapsedTimeProvider()
        val vis = starVisibility.coerceIn(0f, 1f)
        for (star in stars) {
            val horizonFade = (1f - star.yFrac / 0.65f).coerceIn(0f, 1f)
            val twinkle = 0.66f + 0.34f * sin(time * star.speed + star.phase)
            val alpha = (vis * horizonFade * twinkle * 0.85f).coerceIn(0f, 1f)
            if (alpha > 0.02f) {
                drawCircle(
                    color = star.color.copy(alpha = alpha),
                    radius = star.radiusPx,
                    center = Offset(star.xFrac * size.width, star.yFrac * size.height)
                )
            }
        }
    }
}

@Composable
private fun SkyRainOverlay(
    daylightFactor: Float,
    elapsedTimeProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val streaks = remember {
        val rng = Random(9091)
        List(28) { Triple(rng.nextFloat(), rng.nextFloat(), 580f + rng.nextFloat() * 420f) }
    }

    Canvas(modifier = modifier) {
        val t = elapsedTimeProvider()
        val baseColor = if (daylightFactor > 0.45f) Color(0x2EDCEEFF) else Color(0x24B8D4F0)
        for ((rx, ry, speed) in streaks) {
            val y = ((ry * size.height + t * speed) % (size.height + 64f)) - 32f
            val x = ((rx * size.width - y * 0.11f) % size.width + size.width) % size.width
            drawLine(
                color = baseColor,
                start = Offset(x + 3.5f, y - 26f),
                end = Offset(x, y),
                strokeWidth = 1.05f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Lightweight atmospheric gradient + subtle star/rain fallback for Android 8–12 (API < 33).
 */
@Composable
private fun LegacySkyFallbackLayer(
    moment: SkyMomentState,
    palette: SkyPalette,
    rainTimeProvider: () -> Float,
    scrimAlpha: Float,
    modifier: Modifier = Modifier
) {
    val fallbackStars = remember {
        val rng = Random(2026)
        List(70) { Triple(rng.nextFloat(), rng.nextFloat() * 0.6f, 0.9f + rng.nextFloat() * 1.4f) }
    }
    val fallbackRain = remember {
        val rng = Random(9091)
        List(26) { Triple(rng.nextFloat(), rng.nextFloat(), 620f + rng.nextFloat() * 380f) }
    }

    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to palette.zenith,
                    0.36f to palette.upperSky,
                    0.72f to palette.lowerSky,
                    1.00f to palette.horizon
                )
            )
        )

        if (moment.starVisibility > 0.05f) {
            for ((sx, sy, r) in fallbackStars) {
                val a = (moment.starVisibility * (1f - sy / 0.65f) * 0.8f).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(0xFFEAF3FF).copy(alpha = a),
                    radius = r,
                    center = Offset(sx * size.width, sy * size.height)
                )
            }
        }

        if (moment.skyCondition == SkyCondition.RAIN) {
            val elapsedTime = rainTimeProvider()
            for ((rx, ry, speed) in fallbackRain) {
                val y = ((ry * size.height + elapsedTime * speed) % (size.height + 60f)) - 30f
                val x = ((rx * size.width - y * 0.11f) % size.width + size.width) % size.width
                drawLine(
                    color = Color(0x28DCEEFF),
                    start = Offset(x + 3.5f, y - 26f),
                    end = Offset(x, y),
                    strokeWidth = 1.05f,
                    cap = StrokeCap.Round
                )
            }
        }

        val dayBoost = ((moment.daylightFactor - 0.35f) / 0.65f).coerceIn(0f, 1f)
        if (dayBoost > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF0A1B33).copy(alpha = 0.18f * dayBoost),
                        0.38f to Color(0xFF0C2240).copy(alpha = 0.09f * dayBoost),
                        0.72f to Color.Transparent
                    )
                )
            )
        }

        if (scrimAlpha > 0.001f) {
            drawRect(color = Color.Black.copy(alpha = scrimAlpha))
        }
    }
}

private fun buildMomentFromHour(hour24: Float, condition: SkyCondition): SkyMomentState {
    val wrappedHour = ((hour24 % 24f) + 24f) % 24f
    val minuteOfDay = wrappedHour * 60f
    // Smooth approximate solar altitude curve peaking at 12:30
    val angle = ((wrappedHour - 12.5f) / 12f) * PI
    val solarAlt = cos(angle) * 52.0 - 2.0
    val sunArc = if (wrappedHour in 6.0f..18.5f) ((wrappedHour - 6.0f) / 12.5f).coerceIn(0f, 1f) else -1f
    val moonArc = if (sunArc < 0f) {
        val elapsed = if (wrappedHour > 18.5f) wrappedHour - 18.5f else (24f - 18.5f) + wrappedHour
        (elapsed / 11.5f).coerceIn(0f, 1f)
    } else -1f
    val daylight = ((solarAlt + 14.0) / 30.0).coerceIn(0.0, 1.0).toFloat()
    val starVis = (1.0 - ((solarAlt + 12.0) / 11.0).coerceIn(0.0, 1.0)).toFloat() * when (condition) {
        SkyCondition.CLEAR -> 1f
        SkyCondition.PARTLY_CLOUDY -> 0.45f
        SkyCondition.RAIN -> 0.08f
    }
    return SkyMomentState(
        solarAltitudeDegrees = solarAlt,
        sunArcProgress = sunArc,
        moonArcProgress = moonArc,
        minuteOfDay = minuteOfDay,
        phase = com.sakinah.app.domain.model.SkyPhase.DAYLIGHT,
        skyCondition = condition,
        daylightFactor = daylight,
        horizonWarmth = 0.5f,
        starVisibility = starVis,
        lunarPhaseFraction = 0.32f
    )
}

/**
 * Optimized Apple Weather-inspired AGSL fragment shader (Android 13+ / API 33+).
 * Designed to run inside a downscaled offscreen GPU layer (~220px short edge, ~8 FPS)
 * with ~10 noise lookups per pixel (down from 34) while keeping volumetric cloud depth,
 * directional sun-rim lighting, corner sunbeams/moonbeams, and bright-sky contrast protection.
 */
private const val REALISTIC_SKY_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float uSolarAlt;
uniform float uIsMorning;
uniform float uSunArc;
uniform float uMoonArc;
uniform float uLunarPhase;
uniform float uCloudCover;
uniform float uRainAmount;
uniform float uScrimAlpha;

const float CLOUD_DRIFT_SPEED   = 0.011;
const float CLOUD_DENSITY_BOOST = 1.05;
const float SKY_BRIGHTNESS      = 1.00;

float hash12(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash12(i);
    float b = hash12(i + float2(1.0, 0.0));
    float c = hash12(i + float2(0.0, 1.0));
    float d = hash12(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// 4-octave rotated fBM for fluffy cumulus shapes
float fbm4(float2 p) {
    float value = 0.0;
    float amp = 0.54;
    float2x2 rot = float2x2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        value += amp * valueNoise(p);
        p = rot * p * 2.03 + float2(17.3, 9.2);
        amp *= 0.50;
    }
    return value;
}

// Fast 2-octave fBM for directional rim shading, wispy cirrus, and Milky Way dust
float fbm2(float2 p) {
    float2x2 rot = float2x2(0.80, -0.60, 0.60, 0.80);
    float v = 0.66 * valueNoise(p);
    p = rot * p * 2.04 + float2(11.7, 5.4);
    v += 0.34 * valueNoise(p);
    return v;
}

float normRange(float v, float a, float b) {
    return clamp((v - a) / max(0.0001, b - a), 0.0, 1.0);
}

half4 main(float2 fragCoord) {
    float2 res = max(iResolution, float2(1.0, 1.0));
    float aspect = res.x / res.y;
    // AGSL fragCoord.y = 0 at TOP; invert so uv.y = 1 at zenith, 0 at horizon
    float2 uv = float2(fragCoord.x / res.x, 1.0 - fragCoord.y / res.y);
    float2 skyUv = float2(uv.x, clamp(uv.y, 0.0, 1.0));

    // --- 1. Continuous Atmospheric Sky Palette (Clear & Rain) ---
    float alt = uSolarAlt;

    float3 nightZ   = float3(0.016, 0.032, 0.082);
    float3 nightM   = float3(0.045, 0.088, 0.185);
    float3 nightH   = float3(0.105, 0.175, 0.315);

    float3 fajrZ    = float3(0.055, 0.105, 0.245);
    float3 fajrM    = float3(0.245, 0.295, 0.495);
    float3 fajrH    = float3(0.860, 0.575, 0.495);

    float3 riseZ    = float3(0.095, 0.285, 0.545);
    float3 riseM    = float3(0.325, 0.535, 0.765);
    float3 riseH    = float3(0.965, 0.745, 0.525);

    float3 dayZ     = float3(0.072, 0.325, 0.645);
    float3 dayM     = float3(0.195, 0.515, 0.815);
    float3 dayH     = float3(0.585, 0.785, 0.945);

    float3 asrZ     = float3(0.115, 0.355, 0.635);
    float3 asrM     = float3(0.295, 0.535, 0.765);
    float3 asrH     = float3(0.895, 0.775, 0.625);

    float3 maghZ    = float3(0.085, 0.165, 0.365);
    float3 maghM    = float3(0.415, 0.295, 0.465);
    float3 maghH    = float3(0.945, 0.525, 0.305);

    float3 ishaZ    = float3(0.035, 0.072, 0.185);
    float3 ishaM    = float3(0.125, 0.172, 0.345);
    float3 ishaH    = float3(0.355, 0.285, 0.425);

    float3 cZ = nightZ;
    float3 cM = nightM;
    float3 cH = nightH;

    if (uIsMorning > 0.5) {
        float t1 = normRange(alt, -14.0, -6.0);
        float t2 = normRange(alt, -6.0, 2.5);
        float t3 = normRange(alt, 2.5, 19.0);
        cZ = mix(mix(mix(nightZ, fajrZ, t1), riseZ, t2), dayZ, t3);
        cM = mix(mix(mix(nightM, fajrM, t1), riseM, t2), dayM, t3);
        cH = mix(mix(mix(nightH, fajrH, t1), riseH, t2), dayH, t3);
    } else {
        float t1 = normRange(28.0 - alt, 0.0, 16.0);
        float t2 = normRange(12.0 - alt, 0.0, 13.0);
        float t3 = normRange(-1.0 - alt, 0.0, 8.0);
        float t4 = normRange(-9.0 - alt, 0.0, 7.0);
        cZ = mix(mix(mix(mix(dayZ, asrZ, t1), maghZ, t2), ishaZ, t3), nightZ, t4);
        cM = mix(mix(mix(mix(dayM, asrM, t1), maghM, t2), ishaM, t3), nightM, t4);
        cH = mix(mix(mix(mix(dayH, asrH, t1), maghH, t2), ishaH, t3), nightH, t4);
    }

    // Moody realistic rain-storm palettes (Apple Weather steel/slate/indigo)
    float3 rNightZ = float3(0.038, 0.060, 0.102);
    float3 rNightM = float3(0.075, 0.115, 0.178);
    float3 rNightH = float3(0.135, 0.192, 0.272);

    float3 rTwilZ  = float3(0.105, 0.145, 0.215);
    float3 rTwilM  = float3(0.205, 0.258, 0.335);
    float3 rTwilH  = float3(0.395, 0.422, 0.472);

    float3 rDayZ   = float3(0.155, 0.232, 0.315);
    float3 rDayM   = float3(0.275, 0.362, 0.448);
    float3 rDayH   = float3(0.475, 0.552, 0.625);

    float rt1 = normRange(alt, -10.0, 2.0);
    float rt2 = normRange(alt, 2.0, 15.0);
    float3 rZ = mix(mix(rNightZ, rTwilZ, rt1), rDayZ, rt2);
    float3 rM = mix(mix(rNightM, rTwilM, rt1), rDayM, rt2);
    float3 rH = mix(mix(rNightH, rTwilH, rt1), rDayH, rt2);

    float stormBlend = clamp(uRainAmount * 0.86 + max(0.0, uCloudCover - 0.35) * 0.38, 0.0, 0.90);
    float3 zenithCol  = mix(cZ, rZ, stormBlend);
    float3 midCol     = mix(cM, rM, stormBlend);
    float3 horizonCol = mix(cH, rH, stormBlend);

    // Non-linear Rayleigh-inspired sky dome curve (avoiding expensive pow calls)
    float hFactor = clamp(1.0 - skyUv.y, 0.0, 1.0);
    float3 skyColor = mix(zenithCol, midCol, hFactor);
    skyColor = mix(skyColor, horizonCol, hFactor * hFactor * sqrt(hFactor));

    // --- 2. Off-Screen Sun & Moon Origins (Strictly Around Outer Edges / Corners) ---
    float daylightFactor = normRange(alt, -12.0, 15.0);
    float warmth = clamp(1.0 - abs(alt - 2.0) / 16.0, 0.0, 1.0);
    warmth = warmth * warmth;

    float sunAngle = uSunArc >= 0.0
        ? mix(2.7646, 0.3770, clamp(uSunArc, 0.0, 1.0))
        : (uIsMorning > 0.5 ? 2.82 : 0.32);
    float2 sunUv = float2(
        0.5 + cos(sunAngle) * 0.82,
        0.56 + sin(sunAngle) * 0.66
    );
    float2 sunDelta = (skyUv - sunUv) * float2(aspect, 1.0);
    float sunDist = length(sunDelta);

    // Soft horizon Mie scattering bloom anchored toward the sun's horizontal side
    float2 horizDelta = float2((skyUv.x - clamp(sunUv.x, 0.0, 1.0)) * aspect * 0.72, (skyUv.y - 0.04) * 1.65);
    float horizBloom = exp(-dot(horizDelta, horizDelta) * 1.9);
    float3 bloomTint = mix(horizonCol * 1.15, float3(1.0, 0.68, 0.42), warmth);
    skyColor += bloomTint * horizBloom * (0.12 + warmth * 0.38) * (1.0 - uRainAmount * 0.72);

    // --- 3. Subtle Clear-Night Milky Way Band ---
    float nightFactor = 1.0 - normRange(alt, -13.0, -1.0);
    float mwClear = nightFactor * smoothstep(0.06, 0.62, skyUv.y) * (1.0 - uRainAmount * 0.92) * (1.0 - clamp(uCloudCover * 1.6, 0.0, 1.0));
    if (mwClear > 0.05) {
        float mwX = (skyUv.x * 0.92 - skyUv.y * 0.65 + 0.12) * 3.4;
        float mwBand = exp(-(mwX * mwX));
        float mwDust = fbm2(float2(skyUv.x * aspect, skyUv.y) * 4.5 + float2(2.1, 4.3));
        skyColor += float3(0.16, 0.23, 0.38) * mwBand * mwDust * mwClear * 0.24;
    }

    // --- 4. Off-Screen Sunbeams & Moonbeams Spilling From Corners / Edges ---
    float3 beamLight = float3(0.0);
    float3 sunTint = mix(float3(1.0, 0.97, 0.88), float3(1.0, 0.76, 0.48), warmth);
    float2 moonUv = float2(0.86, 1.12);

    if (uSunArc >= 0.0) {
        float clearSun = 1.0 - uRainAmount * 0.82;
        float sunFadeInOut = max(0.0, sin(clamp(uSunArc, 0.0, 1.0) * 3.14159265));
        float sunStrength = (0.35 + 0.65 * sqrt(sunFadeInOut)) * clearSun;

        float cornerGlow = exp(-sunDist * 1.78) * 0.37 + exp(-sunDist * 3.9) * 0.20;

        float rayAng = atan(sunDelta.y, sunDelta.x);
        float r1 = 0.5 + 0.5 * sin(rayAng * 7.0 + iTime * 0.05);
        float r2 = 0.5 + 0.5 * sin(rayAng * 13.0 - iTime * 0.035 + 1.8);
        float sp = r1 * 0.62 + r2 * 0.38;
        float shafts = exp(-sunDist * 1.38) * (sp * sp) * 0.29;

        beamLight += sunTint * (cornerGlow + shafts) * sunStrength;
    }

    if (uMoonArc >= 0.0) {
        float moonAngle = mix(2.58, 0.56, clamp(uMoonArc, 0.0, 1.0));
        moonUv = float2(
            0.5 + cos(moonAngle) * 0.80,
            0.58 + sin(moonAngle) * 0.64
        );
        float2 mDelta = (skyUv - moonUv) * float2(aspect, 1.0);
        float mDist = length(mDelta);
        float clearMoon = (1.0 - uRainAmount * 0.88) * (0.62 + 0.38 * clamp(uLunarPhase, 0.0, 1.0));

        float moonCornerGlow = exp(-mDist * 2.1) * 0.28 + exp(-mDist * 4.5) * 0.14;
        float mAng = atan(mDelta.y, mDelta.x);
        float mr1 = 0.5 + 0.5 * sin(mAng * 6.0 - iTime * 0.03);
        float mr2 = 0.5 + 0.5 * sin(mAng * 11.0 + iTime * 0.02 + 2.4);
        float msp = mr1 * 0.58 + mr2 * 0.42;
        float moonShafts = exp(-mDist * 1.55) * (msp * msp) * 0.18;

        beamLight += float3(0.68, 0.82, 1.0) * (moonCornerGlow + moonShafts) * clearMoon;
    }

    // --- 5. Optimized Volumetric Domain-Warped Clouds (~10 noise lookups total) ---
    float drift = iTime * CLOUD_DRIFT_SPEED;
    float yPersp = clamp(skyUv.y, 0.02, 1.0);
    float perspScale = mix(2.75, 0.82, sqrt(yPersp));
    float2 cloudPos = float2((skyUv.x - 0.5) * aspect * perspScale, (1.0 - yPersp) * perspScale * 1.15);

    // Single-octave domain warp + 4-octave cumulus field (6 noise calls)
    float2 warp = float2(
        valueNoise(cloudPos * 0.72 + float2(drift * 0.42, 1.7)),
        valueNoise(cloudPos * 0.72 + float2(-drift * 0.28, 6.3))
    );
    float2 warpedPos = cloudPos + (warp - 0.5) * 0.88 + float2(drift, 0.0);
    float baseNoise = fbm4(warpedPos);

    float threshold = mix(0.64, 0.25, uCloudCover);
    float softness  = mix(0.24, 0.34, uCloudCover);
    float dMain = smoothstep(threshold, threshold + softness, baseNoise) * CLOUD_DENSITY_BOOST;

    // Fast 2-octave directional sample toward light source for sun-rim self-shadowing (2 noise calls)
    float2 lightTarget = uSunArc >= 0.0 ? sunUv : moonUv;
    float2 lightStep = normalize(lightTarget - skyUv + float2(0.001, 0.05)) * 0.16;
    float towardNoise = fbm2(warpedPos + lightStep);
    float dTowardLight = smoothstep(threshold, threshold + softness, towardNoise) * CLOUD_DENSITY_BOOST;

    float rimDiff = clamp((dMain - dTowardLight) * 2.4 + 0.50, 0.0, 1.0);
    float heightLight = clamp(skyUv.y * 0.45 + 0.35, 0.0, 1.0);
    float cloudShade = clamp(rimDiff * 0.72 + heightLight * 0.28, 0.0, 1.0);

    // Subtle high wispy cirrus filaments (2 noise calls, skipped in heavy rain)
    float cirrusAlpha = 0.0;
    if (uRainAmount < 0.85) {
        float2 cirrusPos = cloudPos * float2(0.75, 1.85) + float2(drift * 0.65, 3.1);
        float cirrus = fbm2(cirrusPos);
        cirrusAlpha = smoothstep(0.56, 0.84, cirrus) * (0.26 + uCloudCover * 0.20) * smoothstep(0.08, 0.42, skyUv.y);
    }

    float3 cloudLitClear = mix(
        mix(float3(0.32, 0.43, 0.62), float3(0.97, 0.98, 1.00), daylightFactor),
        float3(0.99, 0.76, 0.56),
        warmth * 0.85
    );
    float3 cloudDarkClear = mix(
        mix(float3(0.06, 0.10, 0.19), float3(0.44, 0.59, 0.77), daylightFactor),
        float3(0.34, 0.25, 0.40),
        warmth * 0.80
    );

    float3 cloudLitRain  = mix(float3(0.16, 0.22, 0.31), float3(0.58, 0.65, 0.73), daylightFactor);
    float3 cloudDarkRain = mix(float3(0.05, 0.08, 0.13), float3(0.22, 0.29, 0.37), daylightFactor);

    float3 cloudLit  = mix(cloudLitClear, cloudLitRain, uRainAmount * 0.88);
    float3 cloudDark = mix(cloudDarkClear, cloudDarkRain, uRainAmount * 0.88);
    float3 cloudColor = mix(cloudDark, cloudLit, cloudShade);

    if (uSunArc >= 0.0) {
        float silverLining = exp(-sunDist * 2.1) * (1.0 - dMain * 0.55) * (1.0 - uRainAmount * 0.78);
        cloudColor += sunTint * silverLining * 0.46;
    }

    float horizonMask = smoothstep(0.02, 0.34, skyUv.y);
    float mainAlpha = clamp(dMain * mix(0.65, 0.94, uCloudCover) * horizonMask, 0.0, 0.94);
    float totalCloudAlpha = clamp(mainAlpha + cirrusAlpha * (1.0 - mainAlpha * 0.7), 0.0, 0.96);
    float occlusion = 1.0 - totalCloudAlpha * 0.86;

    float3 color = skyColor;
    color = mix(color, mix(horizonCol, cloudLit, 0.75), cirrusAlpha * 0.65);
    color = mix(color, cloudColor, mainAlpha);
    color += beamLight * (0.45 + 0.55 * occlusion);

    // Subtle lower-screen rain mist veil
    if (uRainAmount > 0.01) {
        float h = clamp(1.0 - uv.y, 0.0, 1.0);
        float mist = (h * h * sqrt(h)) * 0.10 * uRainAmount;
        color = mix(color, horizonCol * 1.04, mist);
    }

    // --- 6. Balanced Bright-Sky Contrast Protection & Anti-Banding Dither ---
    color *= SKY_BRIGHTNESS;
    float lum = dot(color, float3(0.2126, 0.7152, 0.0722));
    if (lum > 0.66) {
        float targetLum = 0.66 + (lum - 0.66) / (1.0 + (lum - 0.66) * 1.65);
        color *= targetLum / max(0.0001, lum);
        lum = targetLum;
    }
    float brightMask = smoothstep(0.62, 0.96, lum);
    float heroZone = mix(0.18, 0.52, smoothstep(0.45, 0.95, uv.y));
    float3 deepSkyTint = mix(zenithCol * 0.78, float3(0.06, 0.20, 0.42), 0.38);
    color = mix(color, deepSkyTint, brightMask * heroZone * 0.54);

    float topBottomVig = smoothstep(0.80, 1.0, uv.y) * 0.16 + (1.0 - smoothstep(0.0, 0.22, uv.y)) * 0.18;
    color *= (1.0 - topBottomVig);
    color = mix(color, float3(0.02, 0.04, 0.08), uScrimAlpha);

    float dither = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715))));
    color += (dither - 0.5) / 255.0;

    return half4(clamp(color, 0.0, 1.0), 1.0);
}
"""
