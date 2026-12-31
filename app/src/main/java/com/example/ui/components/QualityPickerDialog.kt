package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.QualityPreset
import com.example.data.model.VideoQualityOption
import com.example.ui.theme.LocalIsTvTheme

@Composable
fun QualityPickerDialog(
    availableTracks: List<VideoQualityOption>,
    selectedTrackId: String?,
    selectedPreset: QualityPreset,
    onSelectTrack: (VideoQualityOption) -> Unit,
    onSelectPreset: (QualityPreset) -> Unit,
    onDismiss: () -> Unit,
    audioInfo: String? = null,
) {
    val isTv = LocalIsTvTheme.current
    val colors = MaterialTheme.colorScheme
    var closeFocused by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerLow,
        icon = {
            Icon(
                imageVector = if (isTv) Icons.Filled.Hd else Icons.Filled.HighQuality,
                contentDescription = null,
                tint = colors.primary,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.quality_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onBackground,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (availableTracks.size > 1) {
                    Text(
                        text = stringResource(R.string.quality_stream_tracks),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                    availableTracks.forEach { option ->
                        val selected = selectedTrackId == option.id
                        QualityOptionRow(
                            title = option.label,
                            subtitle = option.subLabel,
                            selected = selected,
                            tag = "quality_track_${option.height}",
                            onClick = {
                                onSelectTrack(option)
                                onDismiss()
                            },
                        )
                    }
                    HorizontalDivider(
                        color = colors.outline,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.quality_single_track_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = stringResource(R.string.quality_max_limit),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                QualityPreset.entries.forEach { preset ->
                    val selected = selectedTrackId == null && selectedPreset == preset
                    QualityOptionRow(
                        title = stringResource(preset.labelRes),
                        subtitle = stringResource(preset.descRes),
                        selected = selected,
                        tag = "quality_preset_${preset.name.lowercase()}",
                        onClick = {
                            onSelectPreset(preset)
                            onDismiss()
                        },
                    )
                }
                if (!audioInfo.isNullOrBlank()) {
                    HorizontalDivider(
                        color = colors.outline,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    Text(
                        text = audioInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.onFocusChanged { closeFocused = it.isFocused },
            ) {
                Text(
                    text = stringResource(R.string.action_close),
                    color = if (closeFocused) colors.secondary else colors.primary,
                )
            }
        },
    )
}

@Composable
private fun QualityOptionRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            isFocused -> colors.surfaceContainerHighest
            selected -> colors.primaryContainer.copy(alpha = 0.28f)
            else -> colors.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = when {
                isFocused -> colors.primary
                selected -> colors.primary.copy(alpha = 0.85f)
                else -> colors.outline
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(12.dp))
            .testTag(tag)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected || isFocused) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected || isFocused) colors.primary else colors.onBackground,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
