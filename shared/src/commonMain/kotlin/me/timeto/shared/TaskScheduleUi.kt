package me.timeto.shared

/** A computed task date bucket. No folder row is stored in the database. */
data class TaskScheduleUi(
    val id: Int,
    val scheduledDate: Int?,
    val name: String,
    val sort: Int,
    val kind: Kind,
) {
    enum class Kind { Today, Tomorrow, Someday }

    val isToday: Boolean get() = kind == Kind.Today
    val isTomorrow: Boolean get() = kind == Kind.Tomorrow
    val isSomeday: Boolean get() = kind == Kind.Someday

    val colorRgba: ColorRgba = when (kind) {
        Kind.Today -> Palette.orange.dark
        Kind.Tomorrow -> Palette.indigo.dark
        Kind.Someday -> Palette.blue.dark
    }

    val symbol: Symbol = when (kind) {
        Kind.Today -> Symbol.Icon.IconEnum.sun.toIcon()
        Kind.Tomorrow -> Symbol.Icon.IconEnum.moon.toIcon()
        Kind.Someday -> Symbol.Icon.IconEnum.inbox.toIcon()
    }

    fun symbolOrDefault(): Symbol = symbol

    companion object {
        val today: TaskScheduleUi
            get() = TaskScheduleUi(1, UnixTime().localDay, "Today", 1, Kind.Today)
        val tomorrow: TaskScheduleUi
            get() = TaskScheduleUi(4, UnixTime().localDay + 1, "Tomorrow", 2, Kind.Tomorrow)
        val someday: TaskScheduleUi
            get() = TaskScheduleUi(5, null, "Someday", 3, Kind.Someday)
        val all: List<TaskScheduleUi>
            get() = listOf(today, tomorrow, someday)

        fun forDate(date: Int?): TaskScheduleUi = when (date) {
            UnixTime().localDay -> today
            UnixTime().localDay + 1 -> tomorrow
            else -> someday
        }
    }
}
