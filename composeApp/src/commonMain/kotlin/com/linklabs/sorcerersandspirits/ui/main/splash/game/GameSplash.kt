package com.linklabs.sorcerersandspirits.ui.main.splash.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.util.lerp
import com.linklabs.sorcerersandspirits.ui.common.characterclasses.classFamilyColors
import com.linklabs.sorcerersandspirits.ui.common.loading.ClassColorLightningBurst
import kotlinx.coroutines.delay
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
private const val LIGHTNING_ALPHA_LABEL = "gameSplashLightningAlpha"
private const val LOGO_RISE_DURATION_MILLIS = 2000
private const val LIGHTNING_FADE_IN_MILLIS = 400
private const val LOGO_WIDTH_FRACTION = 0.6f
private const val LOGO_REST_VERTICAL_BIAS = -0.5f
private const val LIGHTNING_INTENSITY = 1.8f

private const val LOGO_BLOOM_SCALE = 1.08f
private const val LOGO_BLOOM_ALPHA = 0.6f
private val LOGO_BLOOM_BLUR = 28.dp
private val LOGO_BOB_AMPLITUDE = 10.dp
private const val LOGO_BOB_PERIOD_MILLIS = 3200

private const val MAGIC_MOTE_COUNT = 30
private const val MOTE_CYCLE_MILLIS = 3400
private const val AURA_PULSE_PERIOD_MILLIS = 2600
private const val AURA_COLOR_CYCLE_MILLIS = 12000

private class MagicMote(
    val horizontalFraction: Float,
    val sizeFraction: Float,
    val lifePhase: Float,
    val swayAmplitude: Float,
    val swayFrequency: Float,
    val colorIndex: Int,
)

@Composable
internal fun GameSplash(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        var hasStarted by remember { mutableStateOf(value = false) }
        var hasLightningStarted by remember { mutableStateOf(value = false) }
        LaunchedEffect(key1 = Unit) {
            hasStarted = true
            delay(timeMillis = LOGO_RISE_DURATION_MILLIS.toLong())
            hasLightningStarted = true
        }

        val riseProgress by animateFloatAsState(
            targetValue = if (hasStarted) 1f else 0f,
            animationSpec = tween(durationMillis = LOGO_RISE_DURATION_MILLIS, easing = FastOutSlowInEasing),
            label = LOGO_RISE_LABEL,
        )
        val lightningAlpha by animateFloatAsState(
            targetValue = if (hasLightningStarted) 1f else 0f,
            animationSpec = tween(durationMillis = LIGHTNING_FADE_IN_MILLIS),
            label = LIGHTNING_ALPHA_LABEL,
        )
        val frameMillis = splashFrameMillis()

        Image(
            painter = painterResource(resource = Res.drawable.outside_tavern_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        MagicAura(
            riseProgress = riseProgress,
            frameMillis = frameMillis,
            modifier = Modifier.fillMaxSize(),
        )

        ClassColorLightningBurst(
            modifier = Modifier.fillMaxSize(),
            alpha = lightningAlpha,
            originFraction = Offset(x = 0.5f, y = (LOGO_REST_VERTICAL_BIAS + 1f) / 2f),
            intensity = LIGHTNING_INTENSITY,
        )

        val travelDistance = constraints.maxHeight.toFloat()
        val bobOffset = magicFloatBob(frameMillis = frameMillis)
        Box(
            modifier = Modifier
                .align(alignment = BiasAlignment(horizontalBias = 0f, verticalBias = LOGO_REST_VERTICAL_BIAS))
                .fillMaxWidth(fraction = LOGO_WIDTH_FRACTION)
                .graphicsLayer {
                    translationY = (1f - riseProgress) * travelDistance +
                        bobOffset * LOGO_BOB_AMPLITUDE.toPx() * riseProgress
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
private fun MagicAura(riseProgress: Float, frameMillis: Long, modifier: Modifier = Modifier) {
    val colors = remember { classFamilyColors() }
    val motes = remember { magicMotes(colorCount = colors.size) }
    val moteProgress = (frameMillis % MOTE_CYCLE_MILLIS).toFloat() / MOTE_CYCLE_MILLIS
    val pulsePhase = (frameMillis % AURA_PULSE_PERIOD_MILLIS).toFloat() / AURA_PULSE_PERIOD_MILLIS
    val auraPulse = (1f - cos(x = pulsePhase * 2f * PI.toFloat())) / 2f
    val colorCycle = (frameMillis % AURA_COLOR_CYCLE_MILLIS).toFloat() / AURA_COLOR_CYCLE_MILLIS * colors.size
    val colorIndex = colorCycle.toInt() % colors.size
    val glowColor = lerpColor(
        start = colors[colorIndex],
        stop = colors[(colorIndex + 1) % colors.size],
        fraction = colorCycle - colorCycle.toInt(),
    )

    Canvas(modifier = modifier) {
        val logoWidth = size.width * LOGO_WIDTH_FRACTION
        val centerX = size.width * 0.5f
        val centerY = size.height * 0.25f + logoWidth * 0.25f + (1f - riseProgress) * size.height
        val center = Offset(x = centerX, y = centerY)
        val trailBelow = lerp(
            start = logoWidth * 0.6f,
            stop = size.height * 0.75f,
            fraction = 1f - riseProgress,
        )

        drawMagicAuraGlow(center = center, logoWidth = logoWidth, pulse = auraPulse, glowColor = glowColor)
        drawMagicTrail(
            motes = motes,
            colors = colors,
            center = center,
            logoWidth = logoWidth,
            trailBelow = trailBelow,
            moteProgress = moteProgress,
        )
    }
}

private fun DrawScope.drawMagicAuraGlow(center: Offset, logoWidth: Float, pulse: Float, glowColor: Color) {
    val haloRadius = logoWidth * (0.9f + 0.2f * pulse)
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
                Color.White.copy(alpha = 0.18f * pulse),
                glowColor.copy(alpha = 0f),
            ),
            center = center,
            radius = coreRadius,
        ),
        radius = coreRadius,
        center = center,
    )
}

private fun DrawScope.drawMagicTrail(
    motes: List<MagicMote>,
    colors: List<Color>,
    center: Offset,
    logoWidth: Float,
    trailBelow: Float,
    moteProgress: Float,
) {
    val yStart = center.y + trailBelow
    val yEnd = center.y - logoWidth * 0.65f
    motes.forEach { mote ->
        val life = (moteProgress + mote.lifePhase).mod(other = 1f)
        val y = lerp(start = yStart, stop = yEnd, fraction = life)
        val sway = mote.swayAmplitude *
            sin(x = life * mote.swayFrequency * 2f * PI.toFloat() + mote.lifePhase * 2f * PI.toFloat())
        val x = center.x + (mote.horizontalFraction * 0.5f + sway) * logoWidth
        val fadeIn = (life / 0.15f).coerceAtMost(maximumValue = 1f)
        val fadeOut = ((1f - life) / 0.3f).coerceAtMost(maximumValue = 1f)
        val alpha = fadeIn * fadeOut
        val radius = mote.sizeFraction * logoWidth * (0.5f + 0.8f * life)
        val moteColor = colors[mote.colorIndex]
        val position = Offset(x = x, y = y)

        drawCircle(color = moteColor.copy(alpha = alpha * 0.45f), radius = radius * 2.4f, center = position)
        drawCircle(color = moteColor.copy(alpha = alpha * 0.9f), radius = radius, center = position)
        drawCircle(color = Color.White.copy(alpha = alpha * 0.8f), radius = radius * 0.45f, center = position)
    }
}

@Composable
private fun splashFrameMillis(): Long {
    var frameMillis by remember { mutableLongStateOf(value = 0L) }
    LaunchedEffect(key1 = Unit) {
        while (true) {
            withInfiniteAnimationFrameMillis { frameMillis = it }
        }
    }
    return frameMillis
}

private fun magicFloatBob(frameMillis: Long): Float {
    val phase = (frameMillis % LOGO_BOB_PERIOD_MILLIS).toFloat() / LOGO_BOB_PERIOD_MILLIS
    return sin(x = phase * 2f * PI.toFloat())
}

private fun magicMotes(colorCount: Int): List<MagicMote> {
    val random = Random(seed = 0x5A17)

    return (0 until MAGIC_MOTE_COUNT).map {
        MagicMote(
            horizontalFraction = random.nextFloat() * 2f - 1f,
            sizeFraction = 0.018f + random.nextFloat() * 0.04f,
            lifePhase = random.nextFloat(),
            swayAmplitude = 0.03f + random.nextFloat() * 0.1f,
            swayFrequency = 1f + random.nextFloat() * 2f,
            colorIndex = random.nextInt(until = colorCount),
        )
    }
}

@Preview
@Composable
private fun GameSplashPreview() {
    Box(modifier = Modifier.fillMaxSize().background(color = Color.Black)) {
        GameSplash()
    }
}
