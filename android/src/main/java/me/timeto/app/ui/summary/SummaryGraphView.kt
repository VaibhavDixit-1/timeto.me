package me.timeto.app.ui.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import me.timeto.app.toColor
import me.timeto.app.ui.HStack
import me.timeto.app.ui.VStack
import me.timeto.app.ui.c
import me.timeto.shared.vm.summary.SummaryVm

@Composable
fun SummaryGraphView(activitiesUi: List<SummaryVm.ActivityUi>, topInset: Dp = 0.dp) {
    VStack(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(top = topInset + 20.dp, bottom = 108.dp, start = 16.dp, end = 16.dp),
    ) {
        activitiesUi.forEach { activity ->
            HStack(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(activity.title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(activity.totalTimeString, color = c.secondaryText, fontSize = 12.sp)
            }
            Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(10.dp).clip(RoundedCornerShape(99.dp)).background(c.gray5)) {
                Box(Modifier.fillMaxWidth(activity.ratio.coerceIn(0f, 1f)).fillMaxHeight()
                    .clip(RoundedCornerShape(99.dp)).background(activity.activityDb.colorRgba.toColor()))
            }
        }
    }
}
