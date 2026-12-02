package com.titanforge.lava.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.titanforge.lava.model.VoiceSettings
import com.titanforge.lava.theme.MagmaAmber
import com.titanforge.lava.theme.MagmaCore
import com.titanforge.lava.theme.MagmaCyan
import com.titanforge.lava.theme.ObsidianBorder
import com.titanforge.lava.theme.ObsidianSurface
import com.titanforge.lava.theme.TextPrimary
import com.titanforge.lava.theme.TextSecondary
import java.util.Locale

@Composable
fun SettingsDialog(
    currentSettings: VoiceSettings,
    onDismiss: () -> Unit,
    onSave: (pitch: Float, speechRate: Float) -> Unit
) {
    var draftPitch by remember(currentSettings.pitch) {
        mutableFloatStateOf(currentSettings.pitch.coerceIn(0.5f, 2.0f))
    }
    var draftRate by remember(currentSettings.speechRate) {
        mutableFloatStateOf(currentSettings.speechRate.coerceIn(0.5f, 2.0f))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Text(
                    text = "Voice Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Saved automatically to device storage for spoken replies.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Voice Pitch",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", draftPitch),
                        style = MaterialTheme.typography.labelMedium,
                        color = MagmaAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Slider(
                    value = draftPitch,
                    onValueChange = { draftPitch = (Math.round(it * 20f) / 20f).coerceIn(0.5f, 2.0f) },
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MagmaCore,
                        activeTrackColor = MagmaCore,
                        inactiveTrackColor = Color(0xFF222838)
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Speech Speed",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", draftRate),
                        style = MaterialTheme.typography.labelMedium,
                        color = MagmaCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Slider(
                    value = draftRate,
                    onValueChange = { draftRate = (Math.round(it * 20f) / 20f).coerceIn(0.5f, 2.0f) },
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MagmaCyan,
                        activeTrackColor = MagmaCyan,
                        inactiveTrackColor = Color(0xFF222838)
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            draftPitch = 1.0f
                            draftRate = 1.0f
                        }
                    ) {
                        Text(
                            text = "Reset",
                            color = TextSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = "Cancel",
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = { onSave(draftPitch, draftRate) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MagmaCore,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Save",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
