package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DonorPreferences
import com.example.model.ReminderCadence
import com.example.model.SupportedCurrency
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors
import com.example.util.NotificationTopic
import com.example.util.ReliefNotificationPayload

@Composable
fun GentleReminderBanner(
    payload: ReliefNotificationPayload,
    onOpenDestination: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("in_app_gentle_reminder_banner"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (payload.topic) {
                            NotificationTopic.RECURRING_GOAL -> Icons.Filled.Schedule
                            NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE -> Icons.Filled.VolunteerActivism
                            NotificationTopic.WORLD_RELIEF_DISPATCH -> Icons.Filled.Public
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = payload.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics {
                            contentDescription = "Dismiss gentle reminder banner"
                        }
                        .testTag("dismiss_in_app_reminder_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss reminder",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = payload.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = { onOpenDestination(payload.targetRoute) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = when (payload.topic) {
                                NotificationTopic.RECURRING_GOAL -> "Review your recurring monthly giving goal"
                                NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE -> "View updates for the campaign you supported"
                                NotificationTopic.WORLD_RELIEF_DISPATCH -> "Open worldwide relief dispatch overview"
                            }
                        }
                        .testTag("open_reminder_target_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, reliefColors.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = when (payload.topic) {
                            NotificationTopic.RECURRING_GOAL -> "Review Goal"
                            NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE -> "View Supported Cause"
                            NotificationTopic.WORLD_RELIEF_DISPATCH -> "Open World Dispatch"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsCard(
    preferences: DonorPreferences,
    currency: SupportedCurrency,
    rateFromUsd: Double,
    hasSystemPermission: Boolean,
    onRequestPermission: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onToggleRecurring: (Boolean) -> Unit,
    onToggleSupportedUpdates: (Boolean) -> Unit,
    onToggleWorldDispatches: (Boolean) -> Unit,
    onSelectCadence: (ReminderCadence) -> Unit,
    onSelectMonthlyGoalUsd: (Double) -> Unit,
    onSendPreviewNotification: (NotificationTopic) -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    var selectedPreviewTopic by remember { mutableStateOf(NotificationTopic.RECURRING_GOAL) }
    val goalPresetsUsd = remember { listOf(25.0, 50.0, 100.0, 250.0) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("notification_settings_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, reliefColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (preferences.notificationsEnabled) {
                            Icons.Filled.NotificationsActive
                        } else {
                            Icons.Filled.NotificationsOff
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.notif_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Quiet local & global impact check-ins without noise",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = preferences.notificationsEnabled,
                    onCheckedChange = onToggleMaster,
                    modifier = Modifier
                        .semantics {
                            contentDescription = "Enable or pause gentle world and local relief reminders"
                            stateDescription = if (preferences.notificationsEnabled) "Enabled" else "Paused"
                        }
                        .testTag("notif_master_switch")
                )
            }

            if (!hasSystemPermission) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = reliefColors.urgentContainer,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "System notifications are not enabled yet. Allow notifications to receive background goal reminders and cause updates, or preview them in-app below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = reliefColors.onUrgentContainer
                        )
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Allow system notification permission for gentle relief reminders"
                                }
                                .testTag("notif_permission_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.notif_enable_permission))
                        }
                    }
                }
            }

            HorizontalDivider(color = reliefColors.cardBorder)

            NotificationTopicToggleRow(
                icon = Icons.Filled.Schedule,
                title = "Recurring Donation Goal Reminders",
                subtitle = "Gentle progress check-ins on your monthly giving goal & pledges",
                checked = preferences.recurringRemindersEnabled,
                enabled = preferences.notificationsEnabled,
                onCheckedChange = onToggleRecurring,
                testTag = "notif_recurring_switch"
            )

            NotificationTopicToggleRow(
                icon = Icons.Filled.VolunteerActivism,
                title = "Supported Campaign Updates",
                subtitle = "Verified field milestones on Pakistan causes you funded",
                checked = preferences.supportedCampaignUpdatesEnabled,
                enabled = preferences.notificationsEnabled,
                onCheckedChange = onToggleSupportedUpdates,
                testTag = "notif_supported_switch"
            )

            NotificationTopicToggleRow(
                icon = Icons.Filled.Public,
                title = "World Relief Dispatches",
                subtitle = "International donor pool updates across 38 countries",
                checked = preferences.worldReliefUpdatesEnabled,
                enabled = preferences.notificationsEnabled,
                onCheckedChange = onToggleWorldDispatches,
                testTag = "notif_world_switch"
            )

            HorizontalDivider(color = reliefColors.cardBorder)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monthly Giving Goal",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${currency.formatFromUsd(preferences.monthlyGivingGoalUsd, rateFromUsd, showDecimals = false)} / month",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    goalPresetsUsd.forEach { goalUsd ->
                        val selected = kotlin.math.abs(preferences.monthlyGivingGoalUsd - goalUsd) < 0.5
                        val formattedGoal = currency.formatFromUsd(goalUsd, rateFromUsd, showDecimals = false)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMonthlyGoalUsd(goalUsd) },
                            label = {
                                Text(
                                    text = formattedGoal,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Set monthly giving goal to $formattedGoal ${currency.code}"
                                    stateDescription = if (selected) "Selected" else "Not selected"
                                }
                                .testTag("notif_goal_${goalUsd.toInt()}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = reliefColors.cardBorder,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Reminder Cadence",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderCadence.entries.forEach { cadence ->
                        val selected = cadence == preferences.reminderCadence
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCadence(cadence) },
                            label = { Text(cadence.label) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Set reminder cadence to ${cadence.label}"
                                    stateDescription = if (selected) "Selected" else "Not selected"
                                }
                                .testTag("notif_cadence_${cadence.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = reliefColors.cardBorder,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = reliefColors.cardBorder)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Preview & Test Notification Channel",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val topics = listOf(
                        NotificationTopic.RECURRING_GOAL to "Goal",
                        NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE to "Cause",
                        NotificationTopic.WORLD_RELIEF_DISPATCH to "World"
                    )
                    topics.forEach { (topic, label) ->
                        val selected = selectedPreviewTopic == topic
                        FilterChip(
                            selected = selected,
                            onClick = { selectedPreviewTopic = topic },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Select $label notification channel to preview"
                                    stateDescription = if (selected) "Selected" else "Not selected"
                                }
                                .testTag("notif_topic_chip_${topic.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = reliefColors.cardBorder,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Button(
                    onClick = { onSendPreviewNotification(selectedPreviewTopic) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = "Send gentle ${selectedPreviewTopic.name.lowercase().replace('_', ' ')} reminder notification now"
                        }
                        .testTag("notif_preview_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.notif_preview_cta),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationTopicToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .semantics {
                    contentDescription = title
                    stateDescription = if (checked) "On" else "Off"
                }
                .testTag(testTag)
        )
    }
}
