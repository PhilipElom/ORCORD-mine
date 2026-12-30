package com.music.ochord.ui.screens

import com.music.ochord.ui.components.OchordButton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The page's one big action: full width, fully rounded. */
@Composable
internal fun PrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    OchordButton(
        modifier = Modifier.fillMaxWidth().height(50.dp),
        enabled = enabled, onClick = onClick,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}
