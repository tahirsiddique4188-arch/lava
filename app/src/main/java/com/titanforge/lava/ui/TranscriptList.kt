package com.titanforge.lava.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.titanforge.lava.model.SpeakerRole
import com.titanforge.lava.model.TranscriptEntry
import com.titanforge.lava.theme.MagmaAmber
import com.titanforge.lava.theme.MagmaCore
import com.titanforge.lava.theme.MagmaCyan
import com.titanforge.lava.theme.ObsidianBorder
import com.titanforge.lava.theme.ObsidianCardAssistant
import com.titanforge.lava.theme.ObsidianCardUser
import com.titanforge.lava.theme.TextPrimary
import com.titanforge.lava.theme.TextSecondary

@Composable
fun TranscriptList(
    entries: List<TranscriptEntry>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(entries.size, entries.lastOrNull()?.text) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            items = entries,
            key = { it.id }
        ) { entry ->
            TranscriptBubble(entry = entry)
        }
    }
}

@Composable
private fun TranscriptBubble(entry: TranscriptEntry) {
    when (entry.speaker) {
        SpeakerRole.USER -> {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 310.dp),
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 4.dp
                    ),
                    color = ObsidianCardUser,
                    border = BorderStroke(
                        1.dp,
                        if (entry.isPartial) MagmaAmber.copy(alpha = 0.55f) else ObsidianBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (entry.isPartial) "YOU · LIVE" else "YOU",
                                style = MaterialTheme.typography.labelSmall,
                                color = MagmaAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = entry.language.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.weight(1f))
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
                            color = TextPrimary.copy(alpha = if (entry.isPartial) 0.85f else 1f),
                            fontStyle = if (entry.isPartial) FontStyle.Italic else FontStyle.Normal
                        )
                    }
                }
            }
        }

        SpeakerRole.ASSISTANT -> {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 320.dp),
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 18.dp
                    ),
                    color = ObsidianCardAssistant,
                    border = BorderStroke(1.dp, MagmaCyan.copy(alpha = 0.30f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "LAVA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MagmaCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = entry.language.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Spacer(modifier = Modifier.weight(1f))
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

        SpeakerRole.SYSTEM -> {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF121520),
                    border = BorderStroke(1.dp, MagmaCore.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = entry.text,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
