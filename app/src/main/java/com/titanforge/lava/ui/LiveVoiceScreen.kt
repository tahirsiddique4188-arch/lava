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
import androidx.compose.material.icons.rounded.Close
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

@Composable
fun LiveVoiceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember(context) { VoicePreferences(context) }

    var settings by remember { mutableStateOf(preferences.loadSettings()) }
    var transcripts by remember { mutableStateOf<List<TranscriptEntry>>(emptyList()) }
    var phase by remember { mutableStateOf(LivePhase.IDLE) }
    var statusLabel by remember { mutableStateOf("Ready for live voice") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var isCallActive by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var pendingStartAfterPermission by remember { mutableStateOf(false) }

    val engine = remember(context) {
        VoiceAssistantEngine(
            context = context,
            initialSettings = settings,
            onTranscriptUpdated = { updated -> transcripts = updated },
            onPhaseChanged = { nextPhase, nextStatus ->
                phase = nextPhase
                statusLabel = nextStatus
            },
            onRmsChanged = { level -> rmsLevel = level }
        )
    }

    DisposableEffect(engine) {
        onDispose {
            engine.destroy()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingStartAfterPermission
        pendingStartAfterPermission = false
        if (granted) {
            if (shouldStart) {
                isCallActive = true
                isMuted = false
                engine.startLiveCall()
            } else if (isCallActive && isMuted) {
                isMuted = false
                engine.setMuted(false)
            }
        } else {
            phase = LivePhase.ERROR
            statusLabel = "Microphone permission denied"
        }
    }

    fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun toggleLiveCall() {
        if (isCallActive) {
            isCallActive = false
            isMuted = false
            pendingStartAfterPermission = false
            engine.stopLiveCall()
        } else {
            if (hasMicPermission()) {
                isCallActive = true
                isMuted = false
                engine.startLiveCall()
            } else {
                pendingStartAfterPermission = true
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun toggleMute() {
        val nextMuted = !isMuted
        if (!nextMuted && !hasMicPermission()) {
            pendingStartAfterPermission = false
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        isMuted = nextMuted
        engine.setMuted(nextMuted)
    }

    fun switchLanguage(nextLanguage: VoiceLanguage) {
        if (settings.language == nextLanguage) return
        val updated = settings.copy(language = nextLanguage)
        settings = updated
        preferences.saveSettings(updated)
        engine.updateSettings(updated)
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
        TopHeaderBar(
            settings = settings,
            isCallActive = isCallActive,
            onSelectLanguage = ::switchLanguage,
            onOpenSettings = { showSettingsDialog = true }
        )

        GlowingVoiceOrbSection(
            phase = phase,
            statusLabel = statusLabel,
            rmsLevel = rmsLevel,
            isCallActive = isCallActive,
            isMuted = isMuted
        )

        TranscriptFeedSection(
            transcripts = transcripts,
            listState = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        BottomControlsBar(
            isCallActive = isCallActive,
            isMuted = isMuted,
            onToggleMute = ::toggleMute,
            onToggleCall = ::toggleLiveCall
        )
    }

    if (showSettingsDialog) {
        VoiceSettingsDialog(
            currentSettings = settings,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                settings = updated
                preferences.saveSettings(updated)
                engine.updateSettings(updated)
                showSettingsDialog = false
            }
        )
    }
}

@Composable
private fun TopHeaderBar(
    settings: VoiceSettings,
    isCallActive: Boolean,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isCallActive) StatusActive else MagmaCore)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "LAVA LIVE",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Obsidian Voice AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VoiceLanguage.entries.forEach { lang ->
                val selected = settings.language == lang
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = lang.shortLabel,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MagmaCore.copy(alpha = 0.22f),
                        selectedLabelColor = TextPrimary,
                        containerColor = ObsidianSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ObsidianBorder,
                        selectedBorderColor = MagmaCore
                    )
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, CircleShape)
            ) {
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
private fun GlowingVoiceOrbSection(
    phase: LivePhase,
    statusLabel: String,
    rmsLevel: Float,
    isCallActive: Boolean,
    isMuted: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lava_orb_transition")

    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == LivePhase.LISTENING || phase == LivePhase.SPEAKING) 1400 else 2800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val ringSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_sweep"
    )

    val animatedRms by animateFloatAsState(
        targetValue = if (isCallActive && !isMuted) rmsLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "rms_smooth"
    )

    val accentColor = when {
        isMuted || phase == LivePhase.MUTED -> StatusMuted
        phase == LivePhase.ERROR -> StatusMuted
        phase == LivePhase.SPEAKING -> MagmaCyan
        phase == LivePhase.THINKING -> MagmaViolet
        phase == LivePhase.LISTENING -> MagmaAmber
        else -> MagmaCore
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(188.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.25f
                val voiceBoost = animatedRms * (size.minDimension * 0.11f)
                val idleBreath = pulsePhase * (size.minDimension * 0.035f)
                val coreRadius = baseRadius + voiceBoost + idleBreath

                if (isCallActive && !isMuted) {
                    val outerRadius1 = coreRadius + size.minDimension * (0.08f + 0.14f * ringSweep)
                    drawCircle(
                        color = accentColor.copy(alpha = (0.34f * (1f - ringSweep)).coerceIn(0.03f, 0.35f)),
                        radius = outerRadius1,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )

                    val secondProgress = (ringSweep + 0.5f) % 1f
                    val outerRadius2 = coreRadius + size.minDimension * (0.08f + 0.14f * secondProgress)
                    drawCircle(
                        color = MagmaCore.copy(alpha = (0.28f * (1f - secondProgress)).coerceIn(0.03f, 0.30f)),
                        radius = outerRadius2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.42f),
                            MagmaCore.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = coreRadius * 1.65f
                    ),
                    radius = coreRadius * 1.65f,
                    center = center
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor,
                            MagmaCore,
                            ObsidianSurface
                        ),
                        center = Offset(center.x - coreRadius * 0.25f, center.y - coreRadius * 0.25f),
                        radius = coreRadius * 1.1f
                    ),
                    radius = coreRadius,
                    center = center
                )
            }

            Text(
                text = when {
                    isMuted || phase == LivePhase.MUTED -> "MUTED"
                    phase == LivePhase.SPEAKING -> "SPEAKING"
                    phase == LivePhase.THINKING -> "THINKING"
                    phase == LivePhase.LISTENING -> "LIVE"
                    phase == LivePhase.ERROR -> "ALERT"
                    else -> "READY"
                },
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = statusLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = if (phase == LivePhase.ERROR || isMuted) StatusMuted else TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

@Composable
private fun TranscriptFeedSection(
    transcripts: List<TranscriptEntry>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items = transcripts, key = { it.id }) { entry ->
            TranscriptCard(entry = entry)
        }
    }
}

@Composable
private fun TranscriptCard(entry: TranscriptEntry) {
    val (containerColor, badgeText, badgeColor) = when (entry.speaker) {
        SpeakerRole.USER -> Triple(ObsidianCardUser, "YOU", MagmaAmber)
        SpeakerRole.ASSISTANT -> Triple(ObsidianCardAssistant, "LAVA", MagmaCyan)
        SpeakerRole.SYSTEM -> Triple(ObsidianSurface, "SYSTEM", TextSecondary)
    }

    val alignment = when (entry.speaker) {
        SpeakerRole.USER -> Alignment.End
        else -> Alignment.Start
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(if (entry.speaker == SpeakerRole.SYSTEM) 1f else 0.88f)
                .border(
                    width = 1.dp,
                    color = if (entry.isPartial) MagmaAmber.copy(alpha = 0.6f) else ObsidianBorder,
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = badgeText,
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
                                text = "typing...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MagmaAmber
                            )
                        }
                    }

                    Text(
                        text = entry.timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun BottomControlsBar(
    isCallActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onToggleCall: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onToggleMute,
            enabled = isCallActive,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isMuted) StatusMuted.copy(alpha = 0.16f) else ObsidianBg,
                contentColor = if (isMuted) StatusMuted else TextPrimary,
                disabledContainerColor = ObsidianBg.copy(alpha = 0.5f),
                disabledContentColor = TextSecondary.copy(alpha = 0.5f)
            )
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Rounded.Close else Icons.Rounded.Phone,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isMuted) "Unmute" else "Mute Mic",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Button(
            onClick = onToggleCall,
            modifier = Modifier
                .weight(1.4f)
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCallActive) StatusMuted else MagmaCore,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = if (isCallActive) Icons.Rounded.Close else Icons.Rounded.Phone,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isCallActive) "Stop Live" else "Start Live",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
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
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Voice & Speech Settings",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Language",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = draftLanguage == lang,
                            onClick = { draftLanguage = lang },
                            label = {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MagmaCore.copy(alpha = 0.24f),
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Column {
                    Text(
                        text = String.format(Locale.US, "Voice Pitch: %.2fx", draftPitch),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = draftPitch,
                        onValueChange = { draftPitch = it.coerceIn(0.5f, 2.0f) },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MagmaCore,
                            activeTrackColor = MagmaCore,
                            inactiveTrackColor = ObsidianBorder
                        )
                    )
                }

                Column {
                    Text(
                        text = String.format(Locale.US, "Speech Speed: %.2fx", draftRate),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = draftRate,
                        onValueChange = { draftRate = it.coerceIn(0.5f, 2.0f) },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MagmaAmber,
                            activeTrackColor = MagmaAmber,
                            inactiveTrackColor = ObsidianBorder
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        VoiceSettings(
                            pitch = draftPitch.coerceIn(0.5f, 2.0f),
                            speechRate = draftRate.coerceIn(0.5f, 2.0f),
                            language = draftLanguage
                        )
                    )
                }
            ) {
                Text("Save", color = MagmaCore, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
