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

@Composable
fun LiveVoiceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember(context) { VoicePreferences(context) }

    var settings by remember { mutableStateOf(preferences.loadSettings()) }
    var transcripts by remember { mutableStateOf<List<TranscriptEntry>>(emptyList()) }
    var phase by remember { mutableStateOf(LivePhase.IDLE) }
    var statusText by remember { mutableStateOf("Ready for live voice") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var isCallActive by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var pendingStartAfterPermission by remember { mutableStateOf(false) }

    val engine = remember {
        VoiceAssistantEngine(
            context = context,
            initialSettings = settings,
            onTranscriptUpdated = { transcripts = it },
            onPhaseChanged = { newPhase, message ->
                phase = newPhase
                statusText = message
            },
            onRmsChanged = { rmsLevel = it }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingStartAfterPermission) {
                pendingStartAfterPermission = false
                isCallActive = true
                isMuted = false
                engine.startLiveCall()
            }
        } else {
            pendingStartAfterPermission = false
            phase = LivePhase.ERROR
            statusText = "Microphone permission denied"
        }
    }

    fun requestOrStartCall() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            isCallActive = true
            isMuted = false
            engine.startLiveCall()
        } else {
            pendingStartAfterPermission = true
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(settings) {
        preferences.saveSettings(settings)
        engine.updateSettings(settings)
    }

    DisposableEffect(engine) {
        onDispose {
            engine.destroy()
        }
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopVoiceHeader(
            settings = settings,
            isCallActive = isCallActive,
            onLanguageSelected = { newLang ->
                settings = settings.copy(language = newLang)
            },
            onOpenSettings = { showSettingsDialog = true }
        )

        Spacer(modifier = Modifier.height(12.dp))

        GlowingVoiceOrb(
            phase = phase,
            rmsLevel = rmsLevel,
            statusText = statusText
        )

        Spacer(modifier = Modifier.height(14.dp))

        TranscriptFeed(
            entries = transcripts,
            listState = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Spacer(modifier = Modifier.height(14.dp))

        BottomCallControls(
            isCallActive = isCallActive,
            isMuted = isMuted,
            onToggleCall = {
                if (isCallActive) {
                    isCallActive = false
                    isMuted = false
                    engine.stopLiveCall()
                } else {
                    requestOrStartCall()
                }
            },
            onToggleMute = {
                if (isCallActive) {
                    val nextMuted = !isMuted
                    isMuted = nextMuted
                    engine.setMuted(nextMuted)
                }
            }
        )
    }

    if (showSettingsDialog) {
        VoiceSettingsDialog(
            currentSettings = settings,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                settings = updated
                showSettingsDialog = false
            }
        )
    }
}

@Composable
private fun TopVoiceHeader(
    settings: VoiceSettings,
    isCallActive: Boolean,
    onLanguageSelected: (VoiceLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "LAVA LIVE",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            VoiceLanguage.entries.forEach { lang ->
                val selected = settings.language == lang
                FilterChip(
                    selected = selected,
                    onClick = { onLanguageSelected(lang) },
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
                    ),
                    modifier = Modifier.padding(end = 6.dp)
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
private fun GlowingVoiceOrb(
    phase: LivePhase,
    rmsLevel: Float,
    statusText: String
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lava_orb_transition")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    val animatedRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "rms_smooth"
    )

    val primaryAccent = when (phase) {
        LivePhase.IDLE -> MagmaCore
        LivePhase.LISTENING -> MagmaCyan
        LivePhase.THINKING -> MagmaViolet
        LivePhase.SPEAKING -> MagmaAmber
        LivePhase.MUTED -> StatusMuted
        LivePhase.ERROR -> StatusMuted
    }

    val secondaryAccent = when (phase) {
        LivePhase.LISTENING -> StatusActive
        LivePhase.THINKING -> MagmaCore
        LivePhase.SPEAKING -> MagmaCore
        else -> MagmaAmber
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(184.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.24f * (1f + animatedRms * 0.22f)
                val maxRingRadius = size.minDimension * 0.48f

                val showRings = phase == LivePhase.LISTENING || phase == LivePhase.SPEAKING || phase == LivePhase.THINKING
                if (showRings) {
                    for (ringIndex in 0..2) {
                        val ringPhase = (pulseProgress + ringIndex * 0.33f) % 1f
                        val radius = baseRadius + (maxRingRadius - baseRadius) * ringPhase
                        val alpha = ((1f - ringPhase) * 0.45f).coerceIn(0f, 0.5f)
                        drawCircle(
                            color = primaryAccent.copy(alpha = alpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.42f),
                            secondaryAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * 1.85f
                    ),
                    radius = baseRadius * 1.85f,
                    center = center
                )

                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(primaryAccent, secondaryAccent),
                        start = Offset(
                            center.x + kotlin.math.cos(Math.toRadians(rotationAngle.toDouble())).toFloat() * baseRadius,
                            center.y + kotlin.math.sin(Math.toRadians(rotationAngle.toDouble())).toFloat() * baseRadius
                        ),
                        end = Offset(
                            center.x - kotlin.math.cos(Math.toRadians(rotationAngle.toDouble())).toFloat() * baseRadius,
                            center.y - kotlin.math.sin(Math.toRadians(rotationAngle.toDouble())).toFloat() * baseRadius
                        )
                    ),
                    radius = baseRadius,
                    center = center
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TranscriptFeed(
    entries: List<TranscriptEntry>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp)),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(entries, key = { it.id }) { entry ->
            TranscriptCard(entry = entry)
        }
    }
}

@Composable
private fun TranscriptCard(entry: TranscriptEntry) {
    val isUser = entry.speaker == SpeakerRole.USER
    val isSystem = entry.speaker == SpeakerRole.SYSTEM

    val cardColor = when {
        isSystem -> ObsidianSurface.copy(alpha = 0.9f)
        isUser -> ObsidianCardUser
        else -> ObsidianCardAssistant
    }

    val roleLabel = when (entry.speaker) {
        SpeakerRole.USER -> if (entry.isPartial) "YOU · LIVE" else "YOU"
        SpeakerRole.ASSISTANT -> "LAVA"
        SpeakerRole.SYSTEM -> "SYSTEM"
    }

    val badgeColor = when (entry.speaker) {
        SpeakerRole.USER -> MagmaCyan
        SpeakerRole.ASSISTANT -> MagmaAmber
        SpeakerRole.SYSTEM -> TextSecondary
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (entry.isPartial) MagmaCyan.copy(alpha = 0.5f) else ObsidianBorder,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$roleLabel · ${entry.language.shortLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold
                )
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
                color = if (entry.isPartial) TextPrimary.copy(alpha = 0.85f) else TextPrimary
            )
        }
    }
}

@Composable
private fun BottomCallControls(
    isCallActive: Boolean,
    isMuted: Boolean,
    onToggleCall: () -> Unit,
    onToggleMute: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isCallActive) {
            OutlinedButton(
                onClick = onToggleMute,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isMuted) StatusMuted.copy(alpha = 0.16f) else ObsidianSurface,
                    contentColor = if (isMuted) StatusMuted else TextPrimary
                ),
                modifier = Modifier.height(54.dp)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isMuted) "Unmute" else "Mute",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Button(
            onClick = onToggleCall,
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCallActive) StatusMuted else MagmaCore,
                contentColor = Color.White
            ),
            modifier = Modifier
                .weight(1f, fill = false)
                .height(54.dp)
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
                text = "Voice & Language Settings",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Recognition & TTS Language",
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
                                selectedContainerColor = MagmaCore.copy(alpha = 0.24f),
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianCardUser,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Text(
                    text = "Voice Pitch: ${String.format(Locale.US, "%.2f", draftPitch)}x",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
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

                Text(
                    text = "Speech Speed: ${String.format(Locale.US, "%.2f", draftRate)}x",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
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
