package com.njagakneai.velapdf.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.njagakneai.velapdf.ui.theme.md_theme_light_secondary
import com.njagakneai.velapdf.ui.theme.md_theme_light_secondaryContainer

/**
 * Tombol kembali reusable VelaPDF dengan kontras tinggi (WCAG AA/AAA) di Light & Dark Mode:
 * - Area sentuh (touch target) penuh 48dp x 48dp sesuai standar aksesibilitas Material 3.
 * - Container membulat 40dp berwarna biru tegas tema aplikasi (#0058BE di Light, #2170E4 di Dark).
 * - Ikon panah putih (#FFFFFF) yang tajam dan mudah dikenali.
 */
@Composable
fun VelaBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = "Kembali"
) {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val activeBlue = if (isDarkSurface) {
        md_theme_light_secondaryContainer
    } else {
        md_theme_light_secondary
    }
    val containerColor = if (enabled) {
        activeBlue
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val iconColor = if (enabled) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }

    Box(
        modifier = modifier
            .padding(start = 4.dp, end = 4.dp)
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = containerColor,
            shadowElevation = if (enabled) 2.dp else 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = contentDescription,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
