package com.linklabs.sorcerersandspirits.ui.main.splash.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linklabs.sorcerersandspirits.ui.common.loading.ClassColorLightningBurst
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import sorcerersandspirits.composeapp.generated.resources.Res
import sorcerersandspirits.composeapp.generated.resources.outside_tavern_background
import sorcerersandspirits.composeapp.generated.resources.sorcerers_and_spirits_full_logo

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

@Composable
internal fun GameSplash(shouldRise: Boolean, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        var hasLightningStarted by remember { mutableStateOf(value = false) }
        LaunchedEffect(key1 = shouldRise) {
            if (!shouldRise) return@LaunchedEffect
            delay(timeMillis = LOGO_RISE_DURATION_MILLIS.toLong())
            hasLightningStarted = true
        }

        val riseProgress by animateFloatAsState(
            targetValue = if (shouldRise) 1f else 0f,
            animationSpec = tween(durationMillis = LOGO_RISE_DURATION_MILLIS, easing = FastOutSlowInEasing),
            label = LOGO_RISE_LABEL,
        )
        val lightningAlpha by animateFloatAsState(
            targetValue = if (hasLightningStarted) 1f else 0f,
            animationSpec = tween(durationMillis = LIGHTNING_FADE_IN_MILLIS),
            label = LIGHTNING_ALPHA_LABEL,
        )

        Image(
            painter = painterResource(resource = Res.drawable.outside_tavern_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        ClassColorLightningBurst(
            modifier = Modifier.fillMaxSize(),
            alpha = lightningAlpha,
            originFraction = Offset(x = 0.5f, y = (LOGO_REST_VERTICAL_BIAS + 1f) / 2f),
            intensity = LIGHTNING_INTENSITY,
        )

        val travelDistance = constraints.maxHeight.toFloat()
        Box(
            modifier = Modifier
                .align(alignment = BiasAlignment(horizontalBias = 0f, verticalBias = LOGO_REST_VERTICAL_BIAS))
                .fillMaxWidth(fraction = LOGO_WIDTH_FRACTION)
                .graphicsLayer {
                    translationY = (1f - riseProgress) * travelDistance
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

@Preview
@Composable
private fun GameSplashPreview() {
    Box(modifier = Modifier.fillMaxSize().background(color = Color.Black)) {
        GameSplash(shouldRise = true)
    }
}
