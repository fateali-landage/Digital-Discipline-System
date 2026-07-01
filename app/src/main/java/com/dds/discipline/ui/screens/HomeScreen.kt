package com.dds.discipline.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.dds.discipline.ui.navigation.Screen
import com.dds.discipline.ui.theme.DigitalDisciplineSystemTheme
import com.dds.discipline.utils.PermissionUtils

// ── Layout constants ────────────────────────────────────────────────────────
private val IconBoxSize = 80.dp
private val CardCornerRadius = 24.dp
private val ContentPadding = 24.dp
private val ButtonHeight = 52.dp
private val SectionSpacingLarge = 48.dp
private val SectionSpacingMedium = 24.dp
private val SectionSpacingSmall = 12.dp

/**
 * Entry point screen for the Digital Discipline System.
 *
 * Responsibilities:
 * - Display app branding (title + subtitle).
 * - Reactively show the current Usage Access permission state.
 * - Offer a "Grant Permission" deep-link when access is denied, or a
 *   "Continue" button (no-op in Sprint 1) when access is granted.
 *
 * The screen re-checks the permission every time the app returns to the
 * foreground (via [LifecycleEventObserver]) so the UI refreshes automatically
 * after the user toggles the setting.
 *
 * @param navController Navigation controller — reserved for future sprints.
 */
@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Reactive permission state — refreshes on every ON_RESUME event.
    var hasPermission by remember {
        mutableStateOf(PermissionUtils.hasUsageAccessPermission(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = PermissionUtils.hasUsageAccessPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = ContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                // ── App Icon Badge ──────────────────────────────────────────
                AppIconBadge(hasPermission = hasPermission)

                Spacer(modifier = Modifier.height(SectionSpacingMedium))

                // ── Title ───────────────────────────────────────────────────
                Text(
                    text = "Digital Discipline System",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(SectionSpacingSmall))

                // ── Subtitle ────────────────────────────────────────────────
                Text(
                    text = "Take control of your digital habits.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(SectionSpacingLarge))

                // ── Permission Status Card ──────────────────────────────────
                PermissionStatusCard(hasPermission = hasPermission)

                Spacer(modifier = Modifier.height(SectionSpacingMedium))

                // ── Action Button ───────────────────────────────────────────
                AnimatedVisibility(
                    visible = !hasPermission,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut()
                ) {
                    GrantPermissionButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    )
                }

                AnimatedVisibility(
                    visible = hasPermission,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut()
                ) {
                    ContinueButton(onClick = { navController.navigate(Screen.InstalledApps.route) })
                }
            }
        }
    }
}

// ── Private composable helpers ───────────────────────────────────────────────

/**
 * Circular icon badge whose tint reflects the current permission state.
 */
@Composable
private fun AppIconBadge(hasPermission: Boolean) {
    val containerColor = if (hasPermission) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (hasPermission) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    val icon: ImageVector = if (hasPermission) {
        Icons.Outlined.CheckCircle
    } else {
        Icons.Outlined.Lock
    }

    Box(
        modifier = Modifier
            .size(IconBoxSize)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(40.dp)
        )
    }
}

/**
 * Card that displays the human-readable Usage Access permission state.
 *
 * Shows "Permission Granted" (success tones) or "Permission Required" (warning tones).
 */
@Composable
private fun PermissionStatusCard(hasPermission: Boolean) {
    val cardColor = if (hasPermission) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
    }
    val labelColor = if (hasPermission) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    val statusText = if (hasPermission) "Permission Granted" else "Permission Required"
    val subtitleText = if (hasPermission) {
        "Usage access is enabled. DDS can monitor your app activity."
    } else {
        "Usage access is required for DDS to track your digital habits."
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(ContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = labelColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = labelColor.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Primary action button that opens [Settings.ACTION_USAGE_ACCESS_SETTINGS].
 * Only shown when Usage Access is not yet granted.
 */
@Composable
private fun GrantPermissionButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(ButtonHeight),
        shape = RoundedCornerShape(CardCornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error
        )
    ) {
        Text(
            text = "Grant Permission",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

/**
 * Secondary call-to-action shown when Usage Access has been granted.
 * Currently a no-op placeholder; will navigate to the Dashboard in Sprint 2.
 */
@Composable
private fun ContinueButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(ButtonHeight),
        shape = RoundedCornerShape(CardCornerRadius)
    ) {
        Text(
            text = "Continue",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

// ── Previews ─────────────────────────────────────────────────────────────────

@Preview(showBackground = true, name = "HomeScreen – Permission Required")
@Composable
private fun HomeScreenNoPermissionPreview() {
    DigitalDisciplineSystemTheme {
        Surface {
            HomeScreen(navController = rememberNavController())
        }
    }
}

@Preview(showBackground = true, name = "HomeScreen – Permission Granted", showSystemUi = true)
@Composable
private fun HomeScreenWithPermissionPreview() {
    DigitalDisciplineSystemTheme {
        Surface {
            HomeScreen(navController = rememberNavController())
        }
    }
}
