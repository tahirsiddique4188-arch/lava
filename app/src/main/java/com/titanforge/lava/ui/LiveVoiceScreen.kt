package com.titanforge.lava.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.titanforge.lava.engine.VoiceAssistantEngine
import com.titanforge.lava.model.LivePhase
import com.titanforge.lava.model.SpeakerRole
import com.titanforge.lava.model.TranscriptEntry
import com.titanforge.lava.model.VoiceLanguage
import com.titanforge.lava.model.VoiceSettings
import com.titanforge.lava.prefs.VoicePreferences
import com.titanforge.lava.theme.MagmaAmber
import com.titanforge.lava.theme.MagmaCore
import com.titanforge.lava.theme.MagmaCyan
import com.titanforge.lava.theme.MagmaViolet
import com.titanforge.lava.theme.ObsidianBg
import com.titanforge.lava.theme.ObsidianBorder
import com.titanforge.lava.theme.ObsidianCardAssistant
import com.titanforge.lava.theme.ObsidianCardUser
import com.titanforge.lava.theme.ObsidianSurface
import com.titanforge.lava.theme.StatusActive
import com.titanforge.lava.theme.StatusMuted
import com.titanforge.lava.theme.TextPrimary
import com.titanforge.lava.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LiveVoiceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember { VoicePreferences(context) }

    var settings by remember { mutableStateOf(preferences.loadSettings()) }
    var isCallActive by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(LivePhase.IDLE) }
    var statusText by remember { mutableStateOf("Ready for live voice") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var transcripts by remember { mutableStateOf<List<TranscriptEntry>>(emptyList()) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val engine = remember {
        VoiceAssistantEngine(
            context = context,
            initialSettings = settings,
            onTranscriptUpdated = { updated -> transcripts = updated },
            onPhaseChanged = { nextPhase, nextStatus ->
                phase = nextPhase
                statusText = nextStatus
            },
            onRmsChanged = { level -> rmsLevel = level }
        )
    }

    LaunchedEffect(settings) {
        engine.updateSettings(settings)
    }

    DisposableEffect(engine) {
        onDispose {
            engine.destroy()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isCallActive = true
            isMuted = false
            engine.startLiveCall()
        } else {
            isCallActive = false
            phase = LivePhase.ERROR
            statusText = "Microphone permission denied"
        }
    }

    fun startCallWithPermissionCheck() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            isCallActive = true
            isMuted = false
            engine.startLiveCall()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun toggleLiveCall() {
        if (isCallActive) {
            isCallActive = false
            isMuted = false
            engine.stopLiveCall()
        } else {
            startCallWithPermissionCheck()
        }
    }

    fun toggleMute() {
        if (!isCallActive) return
        val nextMuted = !isMuted
        isMuted = nextMuted
        engine.setMuted(nextMuted)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(transcripts.size, transcripts.lastOrNull()?.text) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBarSection(
            selectedLanguage = settings.language,
            onSelectLanguage = { lang ->
                val updated = settings.copy(language = lang)
                settings = updated
                preferences.saveSettings(updated)
            },
            onOpenSettings = { showSettingsDialog = true }
        )

        OrbSection(
            phase = phase,
            statusText = statusText,
            rmsLevel = rmsLevel,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        TranscriptSection(
            entries = transcripts,
            listState = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        BottomControlsSection(
            isCallActive = isCallActive,
            isMuted = isMuted,
            onToggleCall = ::toggleLiveCall,
            onToggleMute = ::toggleMute
        )
    }

    if (showSettingsDialog) {
        VoiceSettingsDialog(
            currentSettings = settings,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                settings = updated
                preferences.saveSettings(updated)
                showSettingsDialog = false
            }
        )
    }
}

@Composable
private fun TopBarSection(
    selectedLanguage: VoiceLanguage,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "LAVA LIVE",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Obsidian Voice Studio",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VoiceLanguage.entries.forEach { lang ->
                val selected = selectedLanguage == lang
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = lang.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurface,
                        labelColor = TextSecondary,
                        selectedContainerColor = MagmaCore.copy(alpha = 0.22f),
                        selectedLabelColor = TextPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ObsidianBorder,
                        selectedBorderColor = MagmaCore
                    )
                )
            }

            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Voice Settings",
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun OrbSection(
    phase: LivePhase,
    statusText: String,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lava_orb_transition")

    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )

    val ring1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_1"
    )

    val ring2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 730, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_2"
    )

    val ring3Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 1460, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_3"
    )

    val animatedRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "rms_level"
    )

    val showRings = phase == LivePhase.LISTENING || phase == LivePhase.SPEAKING || phase == LivePhase.THINKING
    val ringBoost = if (showRings) (1f + animatedRms * 0.25f) else 0.85f

    val accentPrimary = when (phase) {
        LivePhase.LISTENING -> MagmaCore
        LivePhase.SPEAKING -> MagmaCyan
        LivePhase.THINKING -> MagmaViolet
        LivePhase.MUTED -> StatusMuted
        LivePhase.ERROR -> StatusMuted
        LivePhase.IDLE -> MagmaAmber
    }

    val accentSecondary = when (phase) {
        LivePhase.LISTENING -> MagmaAmber
        LivePhase.SPEAKING -> MagmaViolet
        LivePhase.THINKING -> MagmaCyan
        LivePhase.MUTED -> ObsidianBorder
        LivePhase.ERROR -> MagmaCore
        LivePhase.IDLE -> MagmaCore
    }

    val statusDotColor = when (phase) {
        LivePhase.LISTENING, LivePhase.SPEAKING -> StatusActive
        LivePhase.THINKING -> MagmaViolet
        LivePhase.MUTED, LivePhase.ERROR -> StatusMuted
        LivePhase.IDLE -> TextSecondary
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.25f * breathScale * (1f + animatedRms * 0.18f)

                if (showRings) {
                    val rings = listOf(ring1Progress, ring2Progress, ring3Progress)
                    rings.forEach { progress ->
                        val maxRadius = size.minDimension * 0.48f * ringBoost
                        val radius = baseRadius + (maxRadius - baseRadius) * progress
                        val alpha = ((1f - progress) * 0.45f).coerceIn(0f, 1f)
                        drawCircle(
                            color = accentPrimary.copy(alpha = alpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentPrimary.copy(alpha = 0.34f),
                            accentSecondary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * 1.65f
                    ),
                    radius = baseRadius * 1.65f,
                    center = center
                )

                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(accentPrimary, accentSecondary),
                        start = Offset(center.x - baseRadius, center.y - baseRadius),
                        end = Offset(center.x + baseRadius, center.y + baseRadius)
                    ),
                    radius = baseRadius,
                    center = center
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ObsidianSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun TranscriptSection(
    entries: List<TranscriptEntry>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = entries,
                key = { it.id }
            ) { entry ->
                TranscriptCard(entry = entry)
            }
        }
    }
}

@Composable
private fun TranscriptCard(entry: TranscriptEntry) {
    val (containerColor, badgeLabel, badgeColor) = when (entry.speaker) {
        SpeakerRole.USER -> Triple(ObsidianCardUser, "YOU", MagmaAmber)
        SpeakerRole.ASSISTANT -> Triple(ObsidianCardAssistant, "LAVA", MagmaCyan)
        SpeakerRole.SYSTEM -> Triple(ObsidianSurface, "INFO", TextSecondary)
    }

    val borderColor = if (entry.isPartial) {
        MagmaCore.copy(alpha = 0.75f)
    } else {
        ObsidianBorder
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = entry.language.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                if (entry.isPartial) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MagmaCore
                    )
                }
            }

            Text(
                text = entry.timestampLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun BottomControlsSection(
    isCallActive: Boolean,
    isMuted: Boolean,
    onToggleCall: () -> Unit,
    onToggleMute: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onToggleMute,
            enabled = isCallActive,
            modifier = Modifier.height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isMuted) StatusMuted.copy(alpha = 0.16f) else ObsidianSurface,
                contentColor = if (isMuted) StatusMuted else TextPrimary,
                disabledContainerColor = ObsidianSurface.copy(alpha = 0.5f),
                disabledContentColor = TextSecondary.copy(alpha = 0.5f)
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isMuted) StatusMuted else ObsidianBorder
            )
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isMuted) "Muted" else "Mute",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Button(
            onClick = onToggleCall,
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCallActive) StatusMuted else MagmaCore,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = if (isCallActive) Icons.Rounded.CallEnd else Icons.Rounded.Phone,
                contentDescription = if (isCallActive) "Stop Live Call" else "Start Live Call"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isCallActive) "Stop Live" else "Start Live",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun VoiceSettingsDialog(
    currentSettings: VoiceSettings,
    onDismiss: () -> Unit,
    onSave: (VoiceSettings) -> Unit
) {
    var draftPitch by remember(currentSettings) { mutableFloatStateOf(currentSettings.pitch) }
    var draftRate by remember(currentSettings) { mutableFloatStateOf(currentSettings.speechRate) }
    var draftLanguage by remember(currentSettings) { mutableStateOf(currentSettings.language) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        title = {
            Text(
                text = "Voice Settings",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Language",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = draftLanguage == lang,
                            onClick = { draftLanguage = lang },
                            label = { Text(lang.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianCardUser,
                                labelColor = TextSecondary,
                                selectedContainerColor = MagmaCore.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Voice Pitch",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.2f", draftPitch)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = MagmaAmber
                        )
                    }
                    Slider(
                        value = draftPitch,
                        onValueChange = { value ->
                            draftPitch = ((value * 20f).roundToInt() / 20f).coerceIn(0.5f, 2.0f)
                        },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MagmaCore,
                            activeTrackColor = MagmaCore,
                            inactiveTrackColor = ObsidianBorder
                        )
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Speech Speed",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.2f", draftRate)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = MagmaCyan
                        )
                    }
                    Slider(
                        value = draftRate,
                        onValueChange = { value ->
                            draftRate = ((value * 20f).roundToInt() / 20f).coerceIn(0.5f, 2.0f)
                        },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MagmaCyan,
                            activeTrackColor = MagmaCyan,
                            inactiveTrackColor = ObsidianBorder
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        VoiceSettings(
                            pitch = draftPitch,
                            speechRate = draftRate,
                            language = draftLanguage
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MagmaCore,
                    contentColor = Color.White
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
