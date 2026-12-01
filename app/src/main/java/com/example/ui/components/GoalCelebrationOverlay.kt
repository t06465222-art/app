package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.Campaign
import com.example.model.SupportedCurrency
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiParticle(
    val angleRad: Float,
    val speedScale: Float,
    val gravity: Float,
    val sizeDp: Float,
    val spinFactor: Float,
    val colorIndex: Int,
    val isDiamond: Boolean
)

@Composable
fun CampaignGoalCelebrationDialog(
    campaign: Campaign,
    displayCurrency: SupportedCurrency,
    rateFromUsd: Double,
    hasPendingReceipt: Boolean,
    onDismiss: () -> Unit
) {
    val reliefColors = LocalReliefColors.current
    var replayTrigger by remember(campaign.id) { mutableIntStateOf(0) }
    val burstProgress = remember(campaign.id) { Animatable(0f) }
    val crestScale = remember(campaign.id) { Animatable(0.35f) }

    LaunchedEffect(campaign.id, replayTrigger) {
        burstProgress.snapTo(0f)
        crestScale.snapTo(0.35f)
        crestScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    LaunchedEffect(campaign.id, replayTrigger) {
        burstProgress.snapTo(0f)
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2500, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "goal_celebration_loop")
    val ambientRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunburst_rotation"
    )
    val crestPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_pulse"
    )

    val particles = remember {
        List(36) { idx ->
            val angleDeg = (idx * (360f / 36f)) + ((idx % 3) * 7f)
            ConfettiParticle(
                angleRad = (angleDeg * PI / 180.0).toFloat(),
                speedScale = 0.55f + (idx % 5) * 0.14f,
                gravity = 140f + (idx % 4) * 55f,
                sizeDp = 7f + (idx % 4) * 3f,
                spinFactor = if (idx % 2 == 0) 240f else -240f,
                colorIndex = idx % 6,
                isDiamond = idx % 3 == 0
            )
        }
    }

    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        reliefColors.verifiedAccent,
        reliefColors.urgentAccent,
        MaterialTheme.colorScheme.primaryContainer
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("goal_celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Opaque Compose Canvas Starburst & Confetti Celebration Layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width * 0.5f
                val centerY = size.height * 0.34f
                val maxTravel = size.minDimension * 0.58f
                val progress = burstProgress.value

                // Subtle rotating solid sunburst dots behind the celebration card
                val ringRadius = size.minDimension * 0.38f
                for (ray in 0 until 12) {
                    val angle = ((ray * 30f + ambientRotation) * PI / 180.0).toFloat()
                    val dotX = centerX + cos(angle) * ringRadius
                    val dotY = centerY + sin(angle) * ringRadius
                    drawCircle(
                        color = palette[ray % palette.size],
                        radius = 5.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                }

                if (progress > 0f && progress < 1f) {
                    val scaleEnvelope = sin(progress * PI).toFloat().coerceIn(0f, 1f)
                    particles.forEach { p ->
                        val distance = maxTravel * p.speedScale * progress
                        val px = centerX + cos(p.angleRad) * distance
                        val py = centerY + sin(p.angleRad) * distance + (p.gravity.dp.toPx() * progress * progress)
                        val sidePx = (p.sizeDp.dp.toPx() * (0.4f + 0.85f * scaleEnvelope))
                        val color = palette[p.colorIndex]

                        if (sidePx > 1f) {
                            rotate(
                                degrees = (if (p.isDiamond) 45f else 0f) + p.spinFactor * progress,
                                pivot = Offset(px, py)
                            ) {
                                if (p.isDiamond) {
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(px - sidePx / 2f, py - sidePx / 2f),
                                        size = Size(sidePx, sidePx)
                                    )
                                } else {
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(px - sidePx * 0.7f, py - sidePx * 0.35f),
                                        size = Size(sidePx * 1.4f, sidePx * 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Centered Opaque Celebration Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .widthIn(max = 460.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, reliefColors.verifiedAccent)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Animated Spring Crest Badge
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                val combinedScale = crestScale.value * crestPulse
                                scaleX = combinedScale
                                scaleY = combinedScale
                            }
                            .clip(CircleShape)
                            .background(reliefColors.verifiedContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(reliefColors.verifiedAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Celebration,
                                contentDescription = "Campaign goal reached celebration",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "100% CAMPAIGN GOAL REACHED",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Text(
                        text = campaign.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "${campaign.region}, ${campaign.country} · ${campaign.partnerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayCurrency.formatFromUsd(campaign.raisedUsd, rateFromUsd),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Goal ${displayCurrency.formatFromUsd(campaign.goalUsd, rateFromUsd)} fully funded",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = reliefColors.verifiedAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${campaign.unitsDelivered} ${campaign.unitLabel}s · ${campaign.activeDonorsCount} global donors",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { replayTrigger++ },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Replay goal reached celebration animation"
                                }
                                .testTag("goal_celebration_replay_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, reliefColors.cardBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Replay")
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = if (hasPendingReceipt) {
                                        "Continue and view donation receipt"
                                    } else {
                                        "Dismiss campaign goal celebration"
                                    }
                                }
                                .testTag("goal_celebration_dismiss_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(if (hasPendingReceipt) "View Receipt" else "Continue")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalReachedCelebrationBanner(
    onCelebrateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val pulseTransition = rememberInfiniteTransition(label = "goal_badge_pulse")
    val iconScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "goal_badge_icon_scale"
    )

    Surface(
        onClick = onCelebrateClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics {
                role = Role.Button
                contentDescription = "100 percent campaign goal reached. Double tap to celebrate milestone."
            },
        shape = RoundedCornerShape(12.dp),
        color = reliefColors.verifiedContainer,
        border = BorderStroke(1.dp, reliefColors.verifiedAccent)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Celebration,
                    contentDescription = "Goal reached celebration",
                    tint = reliefColors.onVerifiedContainer,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
                Text(
                    text = "100% Goal Reached! Tap to celebrate milestone",
                    style = MaterialTheme.typography.labelLarge,
                    color = reliefColors.onVerifiedContainer
                )
            }
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = reliefColors.onVerifiedContainer,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
