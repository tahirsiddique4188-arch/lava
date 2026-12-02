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
    val preferences = remember { VoicePreferences(context) }

    var settings by remember { mutableStateOf(preferences.loadSettings()) }
    var transcripts by remember { mutableStateOf<List<TranscriptEntry>>(emptyList()) }
    var phase by remember { mutableStateOf(LivePhase.IDLE) }
    var statusText by remember { mutableStateOf("Ready for live voice") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var isCallActive by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val engine = remember {
        VoiceAssistantEngine(
            context = context,
            initialSettings = settings,
            onTranscriptUpdated = { updated -> transcripts = updated },
            onPhaseChanged = { newPhase, message ->
                phase = newPhase
                statusText = message
            },
            onRmsChanged = { level -> rmsLevel = level }
        )
    }

    LaunchedEffect(settings) {
        engine.updateSettings(settings)
        preferences.saveSettings(settings)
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
            phase = LivePhase.ERROR
            statusText = "Microphone permission is required for live voice"
        }
    }

    fun toggleLiveCall() {
        if (isCallActive) {
            isCallActive = false
            isMuted = false
            engine.stopLiveCall()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                isCallActive = true
                isMuted = false
                engine.startLiveCall()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun toggleMute() {
        if (!isCallActive) return
        val nextMuted = !isMuted
        isMuted = nextMuted
        engine.setMuted(nextMuted)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(transcripts.size) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBg, ObsidianSurface, ObsidianBg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopBar(
                language = settings.language,
                isCallActive = isCallActive,
                onLanguageSelected = { selected ->
                    settings = settings.copy(language = selected)
                },
                onOpenSettings = { showSettingsDialog = true }
            )

            Spacer(modifier = Modifier.height(12.dp))

            GlowingVoiceOrb(
                phase = phase,
                rmsLevel = rmsLevel,
                isCallActive = isCallActive,
                isMuted = isMuted
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = when (phase) {
                    LivePhase.LISTENING -> StatusActive
                    LivePhase.SPEAKING -> MagmaAmber
                    LivePhase.THINKING -> MagmaCyan
                    LivePhase.MUTED, LivePhase.ERROR -> StatusMuted
                    LivePhase.IDLE -> TextSecondary
                },
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(transcripts, key = { it.id }) { item ->
                    TranscriptCard(entry = item)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            BottomControlsBar(
                isCallActive = isCallActive,
                isMuted = isMuted,
                onToggleCall = ::toggleLiveCall,
                onToggleMute = ::toggleMute
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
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
private fun TopBar(
    language: VoiceLanguage,
    isCallActive: Boolean,
    onLanguageSelected: (VoiceLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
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
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            VoiceLanguage.entries.forEach { lang ->
                val selected = language == lang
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
                        containerColor = ObsidianCardUser,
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
    isCallActive: Boolean,
    isMuted: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lava_orb")
    val pulseA by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_a"
    )
    val pulseB by infiniteTransition.animateFloat(
        initialValue = 1.05f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_b"
    )

    val dynamicScale by animateFloatAsState(
        targetValue = when {
            !isCallActive || isMuted -> 0.95f
            phase == LivePhase.SPEAKING -> 1.04f + (rmsLevel * 0.16f)
            phase == LivePhase.LISTENING -> 0.98f + (rmsLevel * 0.22f)
            phase == LivePhase.THINKING -> 1.02f
            else -> 1.0f
        },
        animationSpec = tween(durationMillis = 140),
        label = "orb_scale"
    )

    val ringColor = when {
        isMuted -> StatusMuted
        phase == LivePhase.SPEAKING -> MagmaAmber
        phase == LivePhase.THINKING -> MagmaViolet
        phase == LivePhase.LISTENING -> MagmaCyan
        else -> MagmaCore
    }

    Box(
        modifier = Modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.27f * dynamicScale

            if (isCallActive && !isMuted) {
                drawCircle(
                    color = ringColor.copy(alpha = 0.16f),
                    radius = baseRadius * pulseB,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.28f),
                    radius = baseRadius * pulseA,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MagmaAmber,
                        MagmaCore,
                        MagmaViolet.copy(alpha = 0.85f)
                    ),
                    center = center,
                    radius = baseRadius * 1.15f
                ),
                radius = baseRadius,
                center = center
            )
        }
    }
}

@Composable
private fun TranscriptCard(entry: TranscriptEntry) {
    val (containerColor, badgeLabel, alignment) = when (entry.speaker) {
        SpeakerRole.USER -> Triple(ObsidianCardUser, "YOU · ${entry.language.shortLabel}", Alignment.End)
        SpeakerRole.ASSISTANT -> Triple(ObsidianCardAssistant, "LAVA · ${entry.language.shortLabel}", Alignment.Start)
        SpeakerRole.SYSTEM -> Triple(ObsidianSurface, "SYSTEM", Alignment.CenterHorizontally)
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = when (alignment) {
            Alignment.End -> Alignment.CenterEnd
            Alignment.CenterHorizontally -> Alignment.Center
            else -> Alignment.CenterStart
        }
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(if (entry.speaker == SpeakerRole.SYSTEM) 0.96f else 0.88f)
                .border(
                    width = 1.dp,
                    color = if (entry.isPartial) MagmaCyan.copy(alpha = 0.65f) else ObsidianBorder,
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (entry.isPartial) "$badgeLabel (LIVE)" else badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.isPartial) MagmaCyan else TextSecondary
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
    onToggleCall: () -> Unit,
    onToggleMute: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onToggleMute,
            enabled = isCallActive,
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isMuted) StatusMuted.copy(alpha = 0.16f) else ObsidianCardUser,
                contentColor = if (isMuted) StatusMuted else TextPrimary,
                disabledContainerColor = ObsidianSurface,
                disabledContentColor = TextSecondary
            ),
            modifier = Modifier.height(52.dp)
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isMuted) "Unmute" else "Mute",
                style = MaterialTheme.typography.labelMedium
            )
        }

        Button(
            onClick = onToggleCall,
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCallActive) StatusMuted else MagmaCore,
                contentColor = Color.White
            ),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Icon(
                imageVector = if (isCallActive) Icons.Rounded.CallEnd else Icons.Rounded.Phone,
                contentDescription = if (isCallActive) "Stop Live Call" else "Start Live Call"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isCallActive) "Stop Live" else "Start Live",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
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
    var pitch by remember { mutableFloatStateOf(currentSettings.pitch) }
    var speechRate by remember { mutableFloatStateOf(currentSettings.speechRate) }
    var language by remember { mutableStateOf(currentSettings.language) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        title = {
            Text(
                text = "Voice Settings",
                style = MaterialTheme.typography.titleMedium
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
                            selected = language == lang,
                            onClick = { language = lang },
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

                Column {
                    Text(
                        text = String.format(Locale.US, "Voice Pitch: %.2fx", pitch),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = pitch,
                        onValueChange = { pitch = it.coerceIn(0.5f, 2.0f) },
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
                        text = String.format(Locale.US, "Speech Speed: %.2fx", speechRate),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = speechRate,
                        onValueChange = { speechRate = it.coerceIn(0.5f, 2.0f) },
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
            Button(
                onClick = {
                    onSave(
                        VoiceSettings(
                            pitch = pitch,
                            speechRate = speechRate,
                            language = language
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
