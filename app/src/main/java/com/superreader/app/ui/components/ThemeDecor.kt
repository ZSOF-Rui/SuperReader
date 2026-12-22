package com.superreader.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.superreader.app.ui.theme.LocalAppPalette

@Composable
fun BrandMark(size: Dp = 42.dp, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(13.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(palette.pineDeep),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "阅",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.onPine
        )
    }
}
