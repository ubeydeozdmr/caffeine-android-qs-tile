package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.CaffeineRuntimeState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CaffeineHeroMedallion(
    runtime: CaffeineRuntimeState,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isActive = runtime.isActive
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outline

    val medallionScale by animateFloatAsState(
        targetValue = if (isActive) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "medallionScale",
    )

    val ringColor by animateColorAsState(
        targetValue = if (isActive) primaryColor else outlineColor.copy(alpha = 0.55f),
        animationSpec = tween(260),
        label = "ringColor",
    )

    val coreBgColor by animateColorAsState(
        targetValue = if (isActive) primaryColor else surfaceHigh,
        animationSpec = tween(260),
        label = "coreBgColor",
    )

    val coreIconTint by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(260),
        label = "coreIconTint",
    )

    // Subtle breathing glow only while active
    val infiniteTransition = rememberInfiniteTransition(label = "awakeGlow")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseFraction",
    )

    // Live elapsed/remaining counter ticks ONLY while this composable is on-screen and active.
    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(isActive, runtime.activatedAtElapsedMs, runtime.expiresAtElapsedMs) {
        if (!isActive) return@LaunchedEffect
        while (true) {
            nowElapsedMs = SystemClock.elapsedRealtime()
            delay(1_000L)
        }
    }

    val statusText = stringResource(
        if (isActive) R.string.hero_status_awake else R.string.hero_status_asleep,
    )
    val medallionCd = stringResource(
        if (isActive) R.string.hero_medallion_cd_active else R.string.hero_medallion_cd_inactive,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(224.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Atmospheric radial aura & outer precision dial ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension / 2f

                if (isActive) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.34f * pulseFraction),
                                primaryColor.copy(alpha = 0.12f * pulseFraction),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = maxRadius,
                        ),
                        radius = maxRadius,
                        center = center,
                    )
                }

                // Precision outer track ring
                drawCircle(
                    color = ringColor.copy(alpha = if (isActive) 0.55f else 0.3f),
                    radius = maxRadius * 0.78f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Interactive tactile centerpiece medallion
            Surface(
                modifier = Modifier
                    .size(144.dp)
                    .scale(medallionScale)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = medallionCd
                        stateDescription = statusText
                    }
                    .testTag("caffeine_hero_toggle")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        role = Role.Switch,
                        onClick = onToggle,
                    ),
                shape = CircleShape,
                color = coreBgColor,
                border = BorderStroke(
                    width = if (isActive) 2.dp else 1.5.dp,
                    color = ringColor,
                ),
                tonalElevation = if (isActive) 8.dp else 2.dp,
                shadowElevation = if (isActive) 12.dp else 0.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (isActive) R.drawable.ic_qs_caffeine_on else R.drawable.ic_qs_caffeine_off,
                        ),
                        contentDescription = null,
                        tint = coreIconTint,
                        modifier = Modifier.size(62.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Crisp monospace status pill with live duration
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isActive) {
                    primaryColor.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
            modifier = Modifier.testTag("caffeine_status_pill"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (isActive) {
                    val timeLabel = formatActiveDuration(runtime, nowElapsedMs)
                    Text(
                        text = "· $timeLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(
                if (isActive) R.string.hero_hint_tap_off else R.string.hero_hint_tap_on,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

private fun formatActiveDuration(runtime: CaffeineRuntimeState, nowElapsedMs: Long): String {
    val expiresAt = runtime.expiresAtElapsedMs
    if (expiresAt != null) {
        val remainingSec = ((expiresAt - nowElapsedMs).coerceAtLeast(0L)) / 1_000L
        return formatMinSec(remainingSec)
    }
    val startedAt = runtime.activatedAtElapsedMs ?: return "00:00"
    val elapsedSec = ((nowElapsedMs - startedAt).coerceAtLeast(0L)) / 1_000L
    return formatMinSec(elapsedSec)
}

private fun formatMinSec(totalSeconds: Long): String {
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
