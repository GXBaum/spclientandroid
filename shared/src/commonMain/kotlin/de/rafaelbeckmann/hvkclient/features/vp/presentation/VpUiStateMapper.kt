package de.rafaelbeckmann.hvkclient.features.vp.presentation

import de.rafaelbeckmann.hvkclient.features.vp.domain.SelectedCourse
import de.rafaelbeckmann.hvkclient.features.vp.domain.VpDay
import de.rafaelbeckmann.hvkclient.features.vp.domain.VpDays
import de.rafaelbeckmann.hvkclient.features.vp.domain.VpSubstitution
import de.rafaelbeckmann.hvkclient.features.vp.domain.VpType

internal fun buildCourseSchedules(
    days: VpDays,
    courses: List<SelectedCourse>
): List<VpCourseSchedule> {
    return courses.map {
        VpCourseSchedule(
            course = it,
            today = days.today?.toDayContent(it.name),
            tomorrow = days.tomorrow?.toDayContent(it.name)
        )
    }
}

private fun VpDay.toDayContent(courseName: String): VpDayContent {
    val entriesForCourse = substitutions.filter { it.courseName == courseName }
    val substitutionsForCourse = entriesForCourse.filter { it.VpType == VpType.substitution }
    val differentRoomsForCourse = entriesForCourse.filter { it.VpType == VpType.differentRoom }

    val info = info?.lastOrNull()?.text?.takeIf { it.isNotBlank() }

    return VpDayContent(
        substitutions = substitutionsForCourse.toEntryGroup(),
        roomChanges = differentRoomsForCourse.toEntryGroup(),
        info = info,
        dayString = dayString,
        targetDate = targetDate
    )
}

private fun List<VpSubstitution>.toEntryGroup(): VpEntryGroup {
    val (deleted, active) = partition { it.isDeleted }

    return VpEntryGroup(
        active = active,
        deleted = deleted
    )
}
