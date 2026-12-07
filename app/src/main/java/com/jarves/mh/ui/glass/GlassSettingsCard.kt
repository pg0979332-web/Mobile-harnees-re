package com.jarves.mh.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Settings card for the UI surface & motion switches. */
@Composable
fun GlassSettingsCard(modifier: Modifier = Modifier) {
    val glass by UiPrefs.glassEffects.collectAsStateWithLifecycle()
    val blur by UiPrefs.glassBlur.collectAsStateWithLifecycle()
    val reduce by UiPrefs.reduceAnimation.collectAsStateWithLifecycle()
    val minimal by UiPrefs.minimalUi.collectAsStateWithLifecycle()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("Appearance & motion", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            SwitchRow("Surface effects", "Subtle backdrop highlight & sheets", glass, UiPrefs::setGlassEffects)
            SwitchRow("Glass blur", "Blur behind translucent panels", blur, UiPrefs::setGlassBlur)
            SwitchRow("Reduce animation", "Instant tab changes, static background", reduce, UiPrefs::setReduceAnimation)
            SwitchRow("Minimal UI", "Flat solid surfaces, lowest battery use", minimal, UiPrefs::setMinimalUi)
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
