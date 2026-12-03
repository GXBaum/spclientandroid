package de.rafaelbeckmann.hvkclient.features.vp.presentation

import de.rafaelbeckmann.hvkclient.features.vp.domain.SelectedCourse
import de.rafaelbeckmann.hvkclient.features.vp.domain.VpSubstitution
import kotlinx.datetime.LocalDate

data class VpScreenState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val schedules: List<VpCourseSchedule> = emptyList()
)

data class VpCourseSchedule(
    val course: SelectedCourse,
    val today: VpDayContent?,
    val tomorrow: VpDayContent?
)

data class VpDayContent(
    val substitutions: VpEntryGroup,
    val roomChanges: VpEntryGroup,
    val info: String?,
    val dayString: String,
    val targetDate: LocalDate
) {
    val hasNoEntries = substitutions.isEmpty && roomChanges.isEmpty
}

data class VpEntryGroup(
    val active: List<VpSubstitution> = emptyList(),
    val deleted: List<VpSubstitution> = emptyList()
) {
    val isEmpty = active.isEmpty() && deleted.isEmpty()
}
