// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal val previewMotionButtonBackground = Color(0xFF2167BA)
internal val previewMotionButtonForeground = Color.White

@Composable
internal fun PreviewMotionControls(
    animationEnabled: Boolean,
    sensorActive: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    motionAllowed: Boolean = true,
    readAvailable: Boolean = true,
    resumed: Boolean = true
) {
    var showMotionHelp by remember(motionAllowed) { mutableStateOf(false) }
    if (!motionAllowed && showMotionHelp) {
        AlertDialog(
            onDismissRequest = { showMotionHelp = false },
            title = { Text("Ograniczenia animacji") },
            text = { Text("Sprawdź w ustawieniach Androida dostępność oraz opcję usuwania animacji. Jeżeli korzystasz z opcji programistycznych, sprawdź skalę czasu trwania animatora. Nazwy ustawień mogą się różnić w zależności od urządzenia. Jeśli ruch jest dozwolony, a przycisk nadal nie działa, wróć do ekranu po ponownym uruchomieniu aplikacji. Ustawienia ograniczenia ruchu nie są zmieniane automatycznie.") },
            confirmButton = {
                TextButton(onClick = { showMotionHelp = false }) { Text("Zamknij") }
            }
        )
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onToggle,
            enabled = motionAllowed && readAvailable && resumed,
            modifier = Modifier.semantics {
                stateDescription = when {
                    !resumed -> "Oczekiwanie na aktywny podgląd"
                    !readAvailable -> "Nie odczytano ustawienia animacji"
                    !motionAllowed -> "Animacja niedostępna"
                    animationEnabled -> "Animacja włączona"
                    else -> "Animacja wyłączona"
                }
            },
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = previewMotionButtonBackground,
                contentColor = previewMotionButtonForeground
            ),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp)
        ) {
            Text(
                if (animationEnabled && motionAllowed) "Wyłącz animację" else "Animuj",
                fontWeight = FontWeight.SemiBold
            )
        }
        if (!resumed || !readAvailable || !motionAllowed) {
            Text(
                when {
                    !resumed -> "Oczekiwanie na aktywny podgląd."
                    !readAvailable -> "Nie można odczytać ustawienia animacji Androida. Odczyt zostanie ponowiony automatycznie."
                    else -> "Animacja niedostępna: system ogranicza ruch."
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { showMotionHelp = true }) {
                Text("Dlaczego animacja jest niedostępna?")
            }
        } else if (animationEnabled && !sensorActive) {
            Text(
                "Podgląd bez czujnika ruchu",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
