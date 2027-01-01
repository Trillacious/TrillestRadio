package com.trillai.trillestradio.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.R
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

/**
 * First-run onboarding and loading experience. The truck finishes driving before consent can be
 * submitted, and the host activity only opens the receiver after [onAcceptTerms] persists consent.
 */
@Composable
fun TrillestRadioSplashScreen(
    onAcceptTerms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showBrandIntro by rememberSaveable { mutableStateOf(true) }
    if (showBrandIntro) {
        TrillBrandIntroScreen(
            onFinished = { showBrandIntro = false },
            modifier = modifier,
        )
        return
    }

    val loading = remember { Animatable(0f) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    val loadingComplete = loading.value >= 1f
    val lightTransition = rememberInfiniteTransition()
    val lightPhase by lightTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
    )

    LaunchedEffect(Unit) {
        loading.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 4_200, easing = LinearEasing),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Trill Neighborhood Informer",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.testTag("onboarding_title"),
        )
        Text(
            text = "OFFICIAL TRILL PRODUCTIONS EXPERIENCE  ·  CLEVELAND, TN",
            style = MaterialTheme.typography.labelMedium,
            color = RadarCyan,
        )
        Text(
            text = "Loading the Cleveland City Police truck and receiver…",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        TruckLoadingCanvas(
            progress = loading.value,
            lightPhase = lightPhase,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(640f / 223f)
                .testTag("onboarding_truck_animation"),
        )

        LinearProgressIndicator(
            progress = { loading.value },
            color = RadarCyan,
            trackColor = RadarCyanContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)),
        )
        Text(
            text = if (loadingComplete) "Vehicle stopped · ready for terms" else "Driving across the loading bay…",
            style = MaterialTheme.typography.labelSmall,
            color = if (loadingComplete) RadarCyan else TextSecondary,
        )

        if (loadingComplete) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDeck, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "TERMS OF SERVICE",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Text(
                    text = "Trill Neighborhood Informer is a Trill Productions receiver for publicly available streams and map data. " +
                        "It is not an official service of any police department, fire department, or government agency. " +
                        "Do not rely on it for emergency dispatch. You are responsible for lawful use of the streams you add.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Start,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = agreed,
                        onCheckedChange = { agreed = it },
                        colors = CheckboxDefaults.colors(checkedColor = RadarCyan),
                        modifier = Modifier.testTag("onboarding_terms_checkbox"),
                    )
                    Text(
                        text = "I agree to the Terms of Service",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = onAcceptTerms,
                    enabled = agreed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadarCyan,
                        contentColor = TextInverse,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("onboarding_continue_button"),
                ) {
                    Text(if (agreed) "Agree & Continue" else "Check the box to continue")
                }
            }
        } else {
            Text(
                text = "Please wait for the vehicle to stop.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun TruckLoadingCanvas(
    progress: Float,
    lightPhase: Float,
    modifier: Modifier = Modifier,
) {
    val body = ImageBitmap.imageResource(R.drawable.truck_body)
    val rearWheel = ImageBitmap.imageResource(R.drawable.truck_wheel_rear)
    val frontWheel = ImageBitmap.imageResource(R.drawable.truck_wheel_front)

    androidx.compose.foundation.Canvas(modifier = modifier) {
        // Leave room for a clearly visible drive across the loading bay rather than a small nudge.
        val truckWidth = size.width * 0.52f
        val scale = truckWidth / 640f
        val truckHeight = 223f * scale
        val travel = (size.width - truckWidth).coerceAtLeast(0f)
        val truckX = travel * progress
        val truckY = (size.height - truckHeight) / 2f
        val wheelDiameter = 104f * scale
        val wheelRotation = progress * 1_440f

        fun drawWheel(bitmap: ImageBitmap, centerX: Float, centerY: Float) {
            val left = centerX - wheelDiameter / 2f
            val top = centerY - wheelDiameter / 2f
            rotate(degrees = wheelRotation, pivot = Offset(centerX, centerY)) {
                drawImageRect(
                    image = bitmap,
                    srcOffset = IntRect(0, 0, bitmap.width, bitmap.height),
                    dstOffset = IntRect(
                        left.toInt(),
                        top.toInt(),
                        (left + wheelDiameter).toInt(),
                        (top + wheelDiameter).toInt(),
                    ),
                )
            }
        }

        // Wheels sit behind the body so the body-only artwork forms the wheel arches.
        drawWheel(rearWheel, truckX + 145f * scale, truckY + 170f * scale)
        drawWheel(frontWheel, truckX + 535f * scale, truckY + 170f * scale)
        drawImageRect(
            image = body,
            srcOffset = IntRect(0, 0, body.width, body.height),
            dstOffset = IntRect(
                truckX.toInt(),
                truckY.toInt(),
                (truckX + truckWidth).toInt(),
                (truckY + truckHeight).toInt(),
            ),
        )

        // Blue and white emergency lights alternate above the cab.
        val blueCenter = Offset(truckX + 330f * scale, truckY + 24f * scale)
        val whiteCenter = Offset(truckX + 366f * scale, truckY + 24f * scale)
        val lightRadius = (7f * scale).coerceAtLeast(2f)
        drawCircle(
            color = Color(0xFF2196F3).copy(alpha = 0.25f + 0.75f * lightPhase),
            radius = lightRadius * 2.2f,
            center = blueCenter,
        )
        drawCircle(
            color = Color(0xFF2196F3),
            radius = lightRadius,
            center = blueCenter,
            alpha = 0.35f + 0.65f * lightPhase,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.25f + 0.75f * (1f - lightPhase)),
            radius = lightRadius * 2.2f,
            center = whiteCenter,
        )
        drawCircle(
            color = Color.White,
            radius = lightRadius,
            center = whiteCenter,
            alpha = 0.35f + 0.65f * (1f - lightPhase),
        )
    }
}

/** Draws a source rect of [image] into a destination rect (Compose has no drawImageRect). */
private fun DrawScope.drawImageRect(image: ImageBitmap, srcOffset: IntRect, dstOffset: IntRect) {
    drawImage(
        image = image,
        srcOffset = IntOffset(srcOffset.left, srcOffset.top),
        srcSize = IntSize(srcOffset.width, srcOffset.height),
        dstOffset = IntOffset(dstOffset.left, dstOffset.top),
        dstSize = IntSize(dstOffset.width, dstOffset.height),
    )
}
