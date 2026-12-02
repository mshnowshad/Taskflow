package com.example.ui.components

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

data class AlarmPermissionStatus(
    val notificationsGranted: Boolean,
    val exactAlarmsGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val fullScreenAlarmGranted: Boolean
) {
    val allRequiredReady: Boolean
        get() = notificationsGranted && exactAlarmsGranted && batteryUnrestricted && fullScreenAlarmGranted
}

fun readAlarmPermissionStatus(context: Context): AlarmPermissionStatus {
    val runtimeNotifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val notificationsGranted =
        runtimeNotifOk && NotificationManagerCompat.from(context).areNotificationsEnabled()

    val exactAlarmsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.canScheduleExactAlarms()
    } else {
        true
    }

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val batteryUnrestricted = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    val fullScreenAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.canUseFullScreenIntent()
    } else {
        true
    }

    return AlarmPermissionStatus(
        notificationsGranted = notificationsGranted,
        exactAlarmsGranted = exactAlarmsGranted,
        batteryUnrestricted = batteryUnrestricted,
        fullScreenAlarmGranted = fullScreenAlarmGranted
    )
}

@Composable
fun AlarmReliabilityCard(
    onScheduleTestAlarm: () -> Unit,
    compactWhenReady: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var status by remember { mutableStateOf(readAlarmPermissionStatus(context)) }
    var manualExpanded by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = readAlarmPermissionStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        status = readAlarmPermissionStatus(context)
    }

    val isExpanded = if (!compactWhenReady) {
        true
    } else {
        !status.allRequiredReady || manualExpanded
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (status.allRequiredReady) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("alarm_reliability_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (status.allRequiredReady) {
                            Icons.Default.CheckCircle
                        } else {
                            Icons.Default.NotificationsActive
                        },
                        contentDescription = null,
                        tint = if (status.allRequiredReady) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (status.allRequiredReady) {
                                "Alarm System Ready"
                            } else {
                                "Alarm Permissions Needed"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (status.allRequiredReady) {
                                "Ringing alarms can wake your screen when closed or restarted"
                            } else {
                                "Grant these permissions now so alarms ring when TaskFlow is closed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (compactWhenReady && status.allRequiredReady) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onScheduleTestAlarm,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("home_quick_test_alarm_button")
                        ) {
                            Text("Test (10s)")
                        }
                        IconButton(onClick = { manualExpanded = !manualExpanded }) {
                            Icon(
                                imageVector = if (manualExpanded) {
                                    Icons.Default.ExpandLess
                                } else {
                                    Icons.Default.ExpandMore
                                },
                                contentDescription = if (manualExpanded) "Collapse alarm setup" else "Expand alarm setup"
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AlarmPermissionRow(
                        title = "Notifications",
                        subtitle = if (status.notificationsGranted) {
                            "Allowed"
                        } else {
                            "Blocked — required for alarms and controls"
                        },
                        isGranted = status.notificationsGranted,
                        actionLabel = "Allow",
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openAppDetailsSettings(context)
                            }
                        }
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        AlarmPermissionRow(
                            title = "Alarms & reminders",
                            subtitle = if (status.exactAlarmsGranted) {
                                "Exact alarms allowed"
                            } else {
                                "Denied by default on Android 14 — tap Enable"
                            },
                            isGranted = status.exactAlarmsGranted,
                            actionLabel = "Enable",
                            onAction = {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${context.packageName}")
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openAppDetailsSettings(context)
                                }
                            }
                        )
                    }

                    AlarmPermissionRow(
                        title = "Battery Optimization",
                        subtitle = if (status.batteryUnrestricted) {
                            "Unrestricted"
                        } else {
                            "Set Battery -> Unrestricted (critical on Infinix / XOS)"
                        },
                        isGranted = status.batteryUnrestricted,
                        actionLabel = "Settings",
                        onAction = { openAppDetailsSettings(context) }
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        AlarmPermissionRow(
                            title = "Full-Screen Lock-Screen Alarm",
                            subtitle = if (status.fullScreenAlarmGranted) {
                                "Allowed to pop open over lock screen"
                            } else {
                                "Allow full-screen alarms to wake lock screen"
                            },
                            isGranted = status.fullScreenAlarmGranted,
                            actionLabel = "Allow",
                            onAction = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                    Uri.parse("package:${context.packageName}")
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openAppDetailsSettings(context)
                                }
                            }
                        )
                    }

                    Text(
                        text = "Infinix (XOS) tip: Also open Phone Master -> App Management / Auto-start Management and enable Auto-start for TaskFlow so alarms survive swiping from Recents and device restarts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onScheduleTestAlarm,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_alarm_10s_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Alarm (10s)")
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmPermissionRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isGranted) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isGranted) {
                TextButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun openAppDetailsSettings(context: Context) {
    val appInfoIntent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")
    )
    try {
        context.startActivity(appInfoIntent)
    } catch (_: Exception) {
        context.startActivity(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        )
    }
}
