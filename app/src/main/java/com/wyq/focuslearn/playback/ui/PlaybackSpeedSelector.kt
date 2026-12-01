package com.wyq.focuslearn.playback.ui

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wyq.focuslearn.playback.domain.PlaybackRules

@Composable
fun PlaybackSpeedSelector(
    selectedSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(modifier = modifier) {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.sizeIn(minWidth = 64.dp, minHeight = 48.dp),
        ) {
            Text("${formatSpeed(selectedSpeed)}x")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            PlaybackRules.ALLOWED_SPEEDS.forEach { speed ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (speed == selectedSpeed) {
                                "${formatSpeed(speed)}x（当前）"
                            } else {
                                "${formatSpeed(speed)}x"
                            },
                        )
                    },
                    onClick = {
                        expanded = false
                        onSpeedSelected(speed)
                    },
                )
            }
        }
    }
}
