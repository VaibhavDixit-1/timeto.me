package me.timeto.shared

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filter
import me.timeto.shared.db.*

object Cache {

    var checklistsDb = listOf<ChecklistDb>()
    var checklistItemsDb = listOf<ChecklistItemDb>()
    var shortcutsDb = listOf<ShortcutDb>()
    var notesDb = listOf<NoteDb>()
    var noteFoldersDb = listOf<NoteFolderDb>()
    var kvDb = listOf<KvDb>()
    var tasksDb = listOf<TaskDb>()
    var eventsDb = listOf<EventDb>()
    var eventTemplatesDbSorted = listOf<EventTemplateDb>()
    var repeatingsDb = listOf<RepeatingDb>()
    var activitiesDb = listOf<ActivityDb>()

    lateinit var firstIntervalDb: IntervalDb
    lateinit var lastIntervalDb: IntervalDb

    //
    // Late Init

    fun isLateInitInitialized(): Boolean =
        ::firstIntervalDb.isInitialized && ::lastIntervalDb.isInitialized

    fun fillLateInit(firstInterval: IntervalDb, lastInterval: IntervalDb) {
        this.firstIntervalDb = firstInterval
        this.lastIntervalDb = lastInterval
    }

    ///

    val todayTaskScheduleUi: TaskScheduleUi get() = TaskScheduleUi.today
    val tomorrowTaskScheduleUi: TaskScheduleUi get() = TaskScheduleUi.tomorrow
    val somedayTaskScheduleUi: TaskScheduleUi get() = TaskScheduleUi.someday

    ///

    // todo refactoring to ignore using cache
    private var lastInitScope: CoroutineScope? = null

    internal suspend fun init() {

        val scope = ioScope()
        lastInitScope?.cancel()
        lastInitScope = scope

        //
        // Database Lists

        checklistsDb = ChecklistDb.selectAsc()
        ChecklistDb.selectAscFlow().onEachExIn(scope) { checklistsDb = it }

        checklistItemsDb = ChecklistItemDb.selectSorted()
        ChecklistItemDb.selectSortedFlow().onEachExIn(scope) { checklistItemsDb = it }

        shortcutsDb = ShortcutDb.selectAsc()
        ShortcutDb.selectAscFlow().onEachExIn(scope) { shortcutsDb = it }

        notesDb = NoteDb.selectAllSorted()
        NoteDb.selectAllSortedFlow().onEachExIn(scope) { notesDb = it }

        noteFoldersDb = NoteFolderDb.selectAllSorted()
        NoteFolderDb.selectAllSortedFlow().onEachExIn(scope) { noteFoldersDb = it }

        kvDb = KvDb.selectAll()
        KvDb.selectAllFlow().onEachExIn(scope) { kvDb = it }

        tasksDb = TaskDb.selectAsc()
        TaskDb.selectAscFlow().onEachExIn(scope) { tasksDb = it }

        eventsDb = EventDb.selectAscByTime()
        EventDb.selectAscByTimeFlow().onEachExIn(scope) { eventsDb = it }

        eventTemplatesDbSorted = EventTemplateDb.selectAscSorted()
        EventTemplateDb.selectAscSortedFlow().onEachExIn(scope) { eventTemplatesDbSorted = it }

        repeatingsDb = RepeatingDb.selectAsc()
        RepeatingDb.selectAscFlow().onEachExIn(scope) { repeatingsDb = it }

        activitiesDb = ActivityDb.selectAll()
        ActivityDb.selectAllFlow().onEachExIn(scope) { activitiesDb = it }

        //
        // Late Init

        IntervalDb.selectAsc(limit = 1).firstOrNull()?.let { firstIntervalDb = it }
        IntervalDb.selectAscFlow(limit = 1).filter { it.isNotEmpty() }
            .onEachExIn(scope) { firstIntervalDb = it.first() }

        IntervalDb.selectDesc(limit = 1).firstOrNull()?.let { lastIntervalDb = it }
        IntervalDb.selectDescFlow(limit = 1).filter { it.isNotEmpty() }
            .onEachExIn(scope) { lastIntervalDb = it.first() }
    }
}
