package com.linklabs.sorcerersandspirits.ui.main.splash.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linklabs.sorcerersandspirits.ui.common.characterclasses.classFamilyColors
import com.linklabs.sorcerersandspirits.ui.common.loading.ClassColorLightningBurst
import com.linklabs.sorcerersandspirits.ui.common.loading.rememberSharedFrameClock
import org.jetbrains.compose.resources.painterResource
import sorcerersandspirits.composeapp.generated.resources.Res
import sorcerersandspirits.composeapp.generated.resources.outside_tavern_background
import sorcerersandspirits.composeapp.generated.resources.sorcerers_and_spirits_full_logo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.ui.graphics.lerp as lerpColor

private const val LOGO_RISE_LABEL = "gameSplashLogoRise"
private const val LOGO_RISE_DURATION_MILLIS = 2000
private const val LOGO_WIDTH_FRACTION = 0.6f
private const val LOGO_REST_VERTICAL_BIAS = -0.5f
private const val LIGHTNING_INTENSITY = 1.8f

private const val LOGO_BLOOM_SCALE = 1.08f
private const val LOGO_BLOOM_ALPHA = 0.6f
private val LOGO_BLOOM_BLUR = 28.dp
private val LOGO_BOB_AMPLITUDE = 9.dp
private const val LOGO_BOB_PERIOD_MILLIS = 3400

private const val SETTLE_RAMP_START = 0.82f

private const val MAGIC_MOTE_COUNT = 36
private const val MOTE_CYCLE_MILLIS = 4200
private const val AURA_PULSE_PERIOD_MILLIS = 2600
private const val AURA_COLOR_CYCLE_MILLIS = 12000

private class MagicMote(
    val horizontalFraction: Float,
    val riseSpan: Float,
    val sizeFraction: Float,
    val lifePhase: Float,
    val swayAmplitude: Float,
    val swayFrequency: Float,
    val colorIndex: Int,
)

@Composable
internal fun GameSplash(shouldRise: Boolean, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val riseProgress = animateFloatAsState(
            targetValue = if (shouldRise) 1f else 0f,
            animationSpec = tween(durationMillis = LOGO_RISE_DURATION_MILLIS, easing = FastOutSlowInEasing),
            label = LOGO_RISE_LABEL,
        )
        val clock = rememberSharedFrameClock()

        Image(
            painter = painterResource(resource = Res.drawable.outside_tavern_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        MagicAura(
            clock = clock,
            riseProgress = riseProgress,
            modifier = Modifier.fillMaxSize(),
        )

        ClassColorLightningBurst(
            modifier = Modifier.fillMaxSize(),
            alpha = { settleWeight(riseProgress = riseProgress.value) },
            originFraction = Offset(x = 0.5f, y = (LOGO_REST_VERTICAL_BIAS + 1f) / 2f),
            intensity = LIGHTNING_INTENSITY,
        )

        val travelDistance = constraints.maxHeight.toFloat()
        Box(
            modifier = Modifier
                .align(alignment = BiasAlignment(horizontalBias = 0f, verticalBias = LOGO_REST_VERTICAL_BIAS))
                .fillMaxWidth(fraction = LOGO_WIDTH_FRACTION)
                .graphicsLayer {
                    val rise = riseProgress.value
                    val bob = bobOffset(millis = clock.longValue) * LOGO_BOB_AMPLITUDE.toPx() * settleWeight(riseProgress = rise)
                    translationY = (1f - rise) * travelDistance + bob
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(resource = Res.drawable.sorcerers_and_spirits_full_logo),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = LOGO_BLOOM_SCALE
                        scaleY = LOGO_BLOOM_SCALE
                        alpha = LOGO_BLOOM_ALPHA
                    }
                    .blur(radius = LOGO_BLOOM_BLUR, edgeTreatment = BlurredEdgeTreatment.Unbounded),
            )

            Image(
                painter = painterResource(resource = Res.drawable.sorcerers_and_spirits_full_logo),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MagicAura(clock: LongState, riseProgress: State<Float>, modifier: Modifier = Modifier) {
    val colors = remember { classFamilyColors() }
    val motes = remember { magicMotes(colorCount = colors.size) }

    Canvas(modifier = modifier) {
        val rise = riseProgress.value
        if (rise <= 0f) return@Canvas
        val millis = clock.longValue
        val pulse = oscillation(millis = millis, periodMillis = AURA_PULSE_PERIOD_MILLIS)
        val glowColor = cyclingAuraColor(colors = colors, millis = millis)
        val moteProgress = (millis % MOTE_CYCLE_MILLIS).toFloat() / MOTE_CYCLE_MILLIS
        val logoWidth = size.width * LOGO_WIDTH_FRACTION
        val bob = bobOffset(millis = millis) * LOGO_BOB_AMPLITUDE.toPx() * settleWeight(riseProgress = rise)
        val centerY = size.height * 0.25f + logoWidth * 0.25f + (1f - rise) * size.height + bob
        val center = Offset(x = size.width * 0.5f, y = centerY)

        drawMagicAuraGlow(center = center, logoWidth = logoWidth, pulse = pulse, glowColor = glowColor)
        drawMagicMotes(
            motes = motes,
            colors = colors,
            center = center,
            logoWidth = logoWidth,
            moteProgress = moteProgress,
        )
    }
}

private fun DrawScope.drawMagicAuraGlow(center: Offset, logoWidth: Float, pulse: Float, glowColor: Color) {
    val haloRadius = logoWidth * (0.85f + 0.2f * pulse)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                glowColor.copy(alpha = 0.5f * (0.7f + 0.3f * pulse)),
                glowColor.copy(alpha = 0f),
            ),
            center = center,
            radius = haloRadius,
        ),
        radius = haloRadius,
        center = center,
    )
    val coreRadius = logoWidth * 0.55f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f * pulse),
                glowColor.copy(alpha = 0f),
            ),
            center = center,
            radius = coreRadius,
        ),
        radius = coreRadius,
        center = center,
    )
}

private fun DrawScope.drawMagicMotes(
    motes: List<MagicMote>,
    colors: List<Color>,
    center: Offset,
    logoWidth: Float,
    moteProgress: Float,
) {
    val riseHeight = logoWidth * 1.3f
    motes.forEach { mote ->
        val life = (moteProgress + mote.lifePhase).mod(other = 1f)
        val y = center.y + riseHeight * 0.5f - life * riseHeight * mote.riseSpan
        val sway = mote.swayAmplitude *
            sin(x = life * mote.swayFrequency * 2f * PI.toFloat() + mote.lifePhase * 2f * PI.toFloat())
        val x = center.x + (mote.horizontalFraction * 0.8f + sway) * logoWidth
        val fadeIn = (life / 0.12f).coerceAtMost(maximumValue = 1f)
        val fadeOut = ((1f - life) / 0.2f).coerceAtMost(maximumValue = 1f)
        val moteAlpha = fadeIn * fadeOut
        if (moteAlpha <= 0f) return@forEach
        val radius = mote.sizeFraction * logoWidth
        val moteColor = colors[mote.colorIndex]
        val position = Offset(x = x, y = y)
        val bloomRadius = radius * 3.2f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    moteColor.copy(alpha = moteAlpha * 0.85f),
                    moteColor.copy(alpha = moteAlpha * 0.3f),
                    moteColor.copy(alpha = 0f),
                ),
                center = position,
                radius = bloomRadius,
            ),
            radius = bloomRadius,
            center = position,
        )
        drawCircle(color = moteColor.copy(alpha = moteAlpha), radius = radius, center = position)
        val highlight = Offset(x = position.x - radius * 0.3f, y = position.y - radius * 0.3f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = moteAlpha), Color.White.copy(alpha = 0f)),
                center = highlight,
                radius = radius * 0.7f,
            ),
            radius = radius * 0.7f,
            center = highlight,
        )
    }
}

private fun settleWeight(riseProgress: Float): Float {
    val raw = ((riseProgress - SETTLE_RAMP_START) / (1f - SETTLE_RAMP_START)).coerceIn(minimumValue = 0f, maximumValue = 1f)
    return raw * raw * (3f - 2f * raw)
}

private fun oscillation(millis: Long, periodMillis: Int): Float {
    val progress = (millis % periodMillis).toFloat() / periodMillis
    return (1f - cos(x = progress * 2f * PI.toFloat())) / 2f
}

private fun bobOffset(millis: Long): Float {
    val progress = (millis % LOGO_BOB_PERIOD_MILLIS).toFloat() / LOGO_BOB_PERIOD_MILLIS
    return sin(x = progress * 2f * PI.toFloat())
}

private fun cyclingAuraColor(colors: List<Color>, millis: Long): Color {
    val colorCycle = (millis % AURA_COLOR_CYCLE_MILLIS).toFloat() / AURA_COLOR_CYCLE_MILLIS * colors.size
    val index = colorCycle.toInt() % colors.size
    return lerpColor(
        start = colors[index],
        stop = colors[(index + 1) % colors.size],
        fraction = colorCycle - colorCycle.toInt(),
    )
}

private fun magicMotes(colorCount: Int): List<MagicMote> {
    val random = Random(seed = 0x5A17)
    return (0 until MAGIC_MOTE_COUNT).map { index ->
        MagicMote(
            horizontalFraction = random.nextFloat() * 2f - 1f,
            riseSpan = 0.6f + random.nextFloat() * 0.4f,
            sizeFraction = 0.04f + random.nextFloat() * 0.055f,
            lifePhase = random.nextFloat(),
            swayAmplitude = 0.04f + random.nextFloat() * 0.08f,
            swayFrequency = 1f + random.nextFloat() * 2f,
            colorIndex = index % colorCount,
        )
    }
}

@Preview
@Composable
private fun GameSplashPreview() {
    Box(modifier = Modifier.fillMaxSize().background(color = Color.Black)) {
        GameSplash(shouldRise = true)
    }
}
