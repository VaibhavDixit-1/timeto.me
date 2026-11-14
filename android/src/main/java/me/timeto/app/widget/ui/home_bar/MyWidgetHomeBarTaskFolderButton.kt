package me.timeto.app.widget.ui.home_bar

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.layout.size
import me.timeto.app.R
import me.timeto.app.toGlanceColorProvider
import me.timeto.app.widget.ui.symbol.MyWidgetSymbolView
import me.timeto.shared.TaskScheduleUi

@Composable
fun MyWidgetHomeBarTaskFolderButton(
    taskScheduleUi: TaskScheduleUi,
    color: Color,
    glanceModifier: GlanceModifier,
    onClickAction: Action,
) {

    MyWidgetHomeBarIconButton(
        onClickAction = onClickAction,
        glanceModifier = glanceModifier,
    ) {
        if (taskScheduleUi.isToday) {
            Image(
                provider = ImageProvider(R.drawable.ms_wb_sunny_fill),
                contentDescription = "Today",
                modifier = GlanceModifier
                    .size(myWidgetHomeBarIconSize),
                colorFilter = ColorFilter.tint(color.toGlanceColorProvider()),
            )
        } else if (taskScheduleUi.isTomorrow) {
            Image(
                provider = ImageProvider(R.drawable.ms_dark_mode_fill),
                contentDescription = "Tomorrow",
                modifier = GlanceModifier
                    .size(myWidgetHomeBarIconSize),
                colorFilter = ColorFilter.tint(color.toGlanceColorProvider()),
            )
        } else {
            MyWidgetSymbolView(
                symbol = taskScheduleUi.symbol,
                color = color,
                letterSize = myWidgetHomeBarLetterSize,
                iconSize = myWidgetHomeBarIconSize,
                emojiSize = myWidgetHomeBarLetterSize,
                glanceModifier = GlanceModifier,
            )
        }
    }
}
