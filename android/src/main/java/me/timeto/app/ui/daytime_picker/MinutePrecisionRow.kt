package me.timeto.app.ui.daytime_picker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.timeto.app.ui.HStack
import me.timeto.app.ui.c
import me.timeto.app.ui.roundedShape

val minutePrecisions = listOf(1, 5, 10, 30)

@Composable
fun MinutePrecisionRow(
    precision: Int,
    onPrecisionChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    HStack(
        modifier = modifier.wrapContentWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        minutePrecisions.forEach { option ->
            Text(
                text = option.toString(),
                modifier = Modifier
                    .clip(roundedShape)
                    .background(if (option == precision) c.homeFg else c.fg)
                    .clickable { onPrecisionChange(option) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                color = if (option == precision) c.text else c.secondaryText,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
