package me.timeto.shared.vm.summary

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import me.timeto.shared.Cache
import me.timeto.shared.UnixTime
import me.timeto.shared.localUtcOffset
import me.timeto.shared.reportApi
import me.timeto.shared.DayBarsUi
import me.timeto.shared.db.ActivityDb
import me.timeto.shared.textFeatures
import me.timeto.shared.toHms
import me.timeto.shared.vm.Vm

class SummaryVm : Vm<SummaryVm.State>() {

    private val periodScope = scopeVm()
    private var periodJob: Job? = null
    private var periodRequestId: Int = 0

    data class State(
        val pickerTimeStart: UnixTime,
        val pickerTimeFinish: UnixTime,
        val activitiesUi: List<ActivityUi>,
        val daysBarsUi: List<DayBarsUi>,
    ) {

        val dateTitle: String = run {
            // Single Day
            if (pickerTimeStart.localDay == pickerTimeFinish.localDay)
                return@run pickerTimeStart.getStringByComponents(
                    UnixTime.StringComponent.dayOfWeek3,
                    UnixTime.StringComponent.comma,
                    UnixTime.StringComponent.space,
                    UnixTime.StringComponent.month3,
                    UnixTime.StringComponent.space,
                    UnixTime.StringComponent.dayOfMonth,
                )
            // Inside Month
            val startMonth: Int = pickerTimeStart.month()
            val finishMonth: Int = pickerTimeFinish.month()
            if (startMonth == finishMonth) {
                return@run listOf(
                    pickerTimeStart.dayOfMonth().toString() + "-",
                    pickerTimeFinish.dayOfMonth().toString() + " ",
                    UnixTime.monthNames3[startMonth - 1],
                ).joinToString("")
            }
            // Different Months
            pickerTimeStart.getStringByComponents(
                UnixTime.StringComponent.dayOfMonth,
                UnixTime.StringComponent.space,
                UnixTime.StringComponent.month3,
            ) + " - " + pickerTimeFinish.getStringByComponents(
                UnixTime.StringComponent.dayOfMonth,
                UnixTime.StringComponent.space,
                UnixTime.StringComponent.month3,
            )
        }

        val minPickerTime: UnixTime = Cache.firstIntervalDb.unixTime()
        val maxPickerTime: UnixTime = UnixTime()

        val periodHints: List<PeriodHintUi> = run {
            val now = UnixTime()
            val yesterday = now.inDays(-1)
            listOf(
                PeriodHintUi(this, "t", now, now),
                PeriodHintUi(this, "y", yesterday, yesterday),
                PeriodHintUi(this, "w", periodWeekStart(now), now),
                PeriodHintUi(this, "M", now.copy(time = now.lastUnixDayOfMonth().time).inDays(-now.dayOfMonth() + 1), now),
                PeriodHintUi(this, "Y", now.inDays(-periodDaysSinceYearStart(now)), now),
                PeriodHintUi(this, "A", Cache.firstIntervalDb.unixTime(), now),
            )
        }

        val isCustomPeriodSelected: Boolean = !periodHints.any {
            it.pickerTimeStart.localDay == pickerTimeStart.localDay &&
                    it.pickerTimeFinish.localDay == pickerTimeFinish.localDay
        }

        val barsTimeRows: List<String> =
            ((2..22) + 0).filter { (it % 2) == 0 }.map { "$it".padStart(2, '0') }
    }

    override val state: MutableStateFlow<State>

    init {
        val now = UnixTime()
        state = MutableStateFlow(
            State(
                pickerTimeStart = now,
                pickerTimeFinish = now,
                activitiesUi = emptyList(),
                daysBarsUi = emptyList(),
            )
        )
        setPeriod(
            pickerTimeStart = state.value.pickerTimeStart,
            pickerTimeFinish = state.value.pickerTimeFinish,
        )
    }

    ///

    fun setPeriodToday() {
        val nowUnixTime = UnixTime()
        setPeriod(nowUnixTime, nowUnixTime)
    }

    fun setPeriod(
        pickerTimeStart: UnixTime,
        pickerTimeFinish: UnixTime,
    ) {
        val requestId = ++periodRequestId
        state.update {
            it.copy(
                pickerTimeStart = pickerTimeStart,
                pickerTimeFinish = pickerTimeFinish,
            )
        }
        periodJob?.cancel()
        periodJob = periodScope.launch {
            try {
                val daysBarsUi = DayBarsUi.buildList(
                    dayStart = pickerTimeStart.localDay,
                    dayFinish = pickerTimeFinish.localDay,
                    utcOffset = localUtcOffset,
                )
                val activitiesUi = prepActivitiesUi(daysBarsUi)
                state.update {
                    if (requestId == periodRequestId) it.copy(
                        activitiesUi = activitiesUi,
                        daysBarsUi = daysBarsUi.reversed(),
                    ) else it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                reportApi("SummaryVm.setPeriod $e")
            }
        }
    }

    fun setPickerTimeStart(unixTime: UnixTime) {
        setPeriod(
            pickerTimeStart = unixTime,
            pickerTimeFinish = state.value.pickerTimeFinish,
        )
    }

    fun setPickerTimeFinish(unixTime: UnixTime) {
        setPeriod(
            pickerTimeStart = state.value.pickerTimeStart,
            pickerTimeFinish = unixTime,
        )
    }

    ///

    class ActivityUi(
        val activityDb: ActivityDb,
        val seconds: Int,
        val ratio: Float,
        val children: MutableList<ActivityUi>,
        secondsPerDay: Int,
    ) {

        val title: String = activityDb.name.textFeatures().textUi()
        val percentageString: String = "${(ratio * 100).toInt()}%"
        val perDayString: String = prepTimeString(secondsPerDay) + " / day"
        val totalTimeString: String = prepTimeString(seconds)

        companion object {

            private fun prepTimeString(seconds: Int): String {
                val (h, m, _) = seconds.toHms(roundToNextMinute = true)
                val items = mutableListOf<String>()
                if (h > 0) items.add("${h}h")
                if (m > 0) items.add("${m}m")
                return items.joinToString(" ")
            }
        }
    }

    class PeriodHintUi(
        state: State,
        val title: String,
        val pickerTimeStart: UnixTime,
        val pickerTimeFinish: UnixTime,
    ) {
        val isActive: Boolean =
            state.pickerTimeStart.localDay == pickerTimeStart.localDay &&
                    state.pickerTimeFinish.localDay == pickerTimeFinish.localDay
    }
}

///

private fun prepActivitiesUi(
    daysBarsUi: List<DayBarsUi>
): List<SummaryVm.ActivityUi> {

    val activeDaysCount: Int =
        daysBarsUi.count { it.barsUi.any { it.intervalDb != null } }
    val barsUiWithInterval: List<DayBarsUi.BarUi> =
        daysBarsUi.flatMap { it.barsUi }.filter { it.intervalDb != null }
    val activeTotalSeconds: Int =
        barsUiWithInterval.last().timeFinish - barsUiWithInterval.first().timeStart

    val mapActivitySeconds: MutableMap<Int, Int> = mutableMapOf()
    daysBarsUi.forEach { dayBarsUi ->
        dayBarsUi.barsUi.forEach { sectionItem ->
            val activityId = sectionItem.intervalDb?.activityId
            if (activityId != null)
                mapActivitySeconds.incOrSet(activityId, sectionItem.seconds)
        }
    }

    val recursiveMapGoalSeconds: MutableMap<Int, Int> = mutableMapOf()
    ActivityDb.selectParentRecursiveMapCached().forEach { (activityId, childrenActivitiesDb) ->
        val totalSeconds: Int =
            (mapActivitySeconds[activityId] ?: 0) + childrenActivitiesDb.sumOf { mapActivitySeconds[it.id] ?: 0 }
        if (totalSeconds > 0)
            recursiveMapGoalSeconds[activityId] = totalSeconds
    }

    val allActivitiesUi: List<SummaryVm.ActivityUi> =
        recursiveMapGoalSeconds
            .map { (activityId, seconds) ->
                val activityDb: ActivityDb =
                    Cache.activitiesDb.first { it.id == activityId }
                SummaryVm.ActivityUi(
                    activityDb = activityDb,
                    seconds = seconds,
                    ratio = seconds.toFloat() / activeTotalSeconds,
                    children = mutableListOf(),
                    secondsPerDay = seconds / activeDaysCount,
                )
            }
            .sortedByDescending { it.seconds }

    allActivitiesUi.forEach { goalUi ->
        val parentGoalId: Int = goalUi.activityDb.parent_id ?: return@forEach
        val parentGoalUi: SummaryVm.ActivityUi = allActivitiesUi.first { it.activityDb.id == parentGoalId }
        parentGoalUi.children.add(goalUi)
    }

    return allActivitiesUi.filter { it.activityDb.parent_id == null }
}

private fun periodWeekStart(now: UnixTime): UnixTime = now.inDays(-((now.dayOfWeek() + 1) % 7))

private fun periodDaysSinceYearStart(now: UnixTime): Int {
    val year = now.year()
    val leap = year % 400 == 0 || year % 4 == 0 && year % 100 != 0
    val monthLengths = listOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    return monthLengths.take(now.month() - 1).sum() + now.dayOfMonth() - 1
}

private fun <T> MutableMap<T, Int>.incOrSet(key: T, value: Int) {
    set(key, (get(key) ?: 0) + value)
}
