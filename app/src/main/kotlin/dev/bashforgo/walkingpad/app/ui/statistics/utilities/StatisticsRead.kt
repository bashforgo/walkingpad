package dev.bashforgo.walkingpad.app.ui.statistics.utilities

import android.content.Context
import androidx.lifecycle.ProcessLifecycleInitializer
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.startup.Initializer
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.HistoryInitializer
import dev.bashforgo.walkingpad.app.history.readStoredSegments
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn

/**
 * The statistics' one read of the segmented workouts, process-wide like [History], so the
 * Summary, the Workouts tab and the statistics settings share it, however many of them collect.
 * Started at process start by [StatisticsReadInitializer]; it reads nothing until collected.
 */
object StatisticsRead {
    /**
     * Every workout, newest first ([workoutsNewestFirst]), with its segments
     * ([segmentedWorkoutsOf]), read while collected. A collector coming back gets nothing until the
     * workouts are read again, and their stored segments only if an ended workout changed since.
     * Set once by [start].
     */
    lateinit var segmentedWorkouts: SharedFlow<SegmentedWorkouts>
        private set

    /**
     * Reads on [ioDispatcher] and pairs the open workout's segments with the rows, then throttles,
     * on [defaultDispatcher], in the process's scope.
     */
    fun start(
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) {
        val processScope = ProcessLifecycleOwner.get().lifecycleScope
        segmentedWorkouts = segmentedWorkoutsOf(
            workoutsNewestFirst(ioDispatcher),
            History.segmentedOpenWorkout,
            readStoredSegments = { readStoredSegments(History.queries) },
            ioDispatcher,
        ).flowOn(defaultDispatcher)
            .shareIn(
                processScope,
                SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
                replay = 1,
            )
    }
}

/**
 * Starts [StatisticsRead] at process start, through `androidx.startup` (see the manifest), after
 * [History], whose segmented open workout it takes.
 */
class StatisticsReadInitializer : Initializer<StatisticsRead> {
    override fun create(context: Context): StatisticsRead = StatisticsRead.apply { start() }

    override fun dependencies(): List<Class<out Initializer<*>>> =
        listOf(HistoryInitializer::class.java, ProcessLifecycleInitializer::class.java)
}
