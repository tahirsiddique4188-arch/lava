package com.titanforge.lava.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.titanforge.lava.model.VoiceLanguage
import com.titanforge.lava.theme.MagmaAmber
import com.titanforge.lava.theme.MagmaCore
import com.titanforge.lava.theme.ObsidianBorder
import com.titanforge.lava.theme.ObsidianSurface
import com.titanforge.lava.theme.StatusMuted
import com.titanforge.lava.theme.TextPrimary
import com.titanforge.lava.theme.TextSecondary

@Composable
fun VoiceControls(
    isCallActive: Boolean,
    isMuted: Boolean,
    selectedLanguage: VoiceLanguage,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onToggleCall: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, ObsidianBorder),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LanguageSwitcher(
                selectedLanguage = selectedLanguage,
                onSelectLanguage = onSelectLanguage
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleMute,
                    enabled = isCallActive,
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    color = when {
                        !isCallActive -> Color(0xFF151924)
                        isMuted -> StatusMuted.copy(alpha = 0.20f)
                        else -> Color(0xFF1A2030)
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            !isCallActive -> ObsidianBorder
                            isMuted -> StatusMuted
                            else -> MagmaAmber.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = if (isMuted) "Unmute microphone" else "Mute microphone",
                            tint = when {
                                !isCallActive -> TextSecondary.copy(alpha = 0.45f)
                                isMuted -> StatusMuted
                                else -> TextPrimary
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Button(
                    onClick = onToggleCall,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCallActive) StatusMuted else MagmaCore,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isCallActive) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isCallActive) "Stop Live" else "Start Live",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageSwitcher(
    selectedLanguage: VoiceLanguage,
    onSelectLanguage: (VoiceLanguage) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF121622),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VoiceLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                Surface(
                    onClick = { onSelectLanguage(lang) },
                    shape = RoundedCornerShape(17.dp),
                    color = if (isSelected) MagmaCore.copy(alpha = 0.22f) else Color.Transparent,
                    border = if (isSelected) {
                        BorderStroke(1.dp, MagmaCore.copy(alpha = 0.70f))
                    } else {
                        null
                    }
                ) {
                    Text(
                        text = lang.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
