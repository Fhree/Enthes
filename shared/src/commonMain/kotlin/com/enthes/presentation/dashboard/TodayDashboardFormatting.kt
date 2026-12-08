package com.enthes.presentation.dashboard

import androidx.compose.runtime.Composable
import com.enthes.presentation.checkin.StiffnessOption
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.day_of_week_friday
import enthes.shared.generated.resources.day_of_week_initial_friday
import enthes.shared.generated.resources.day_of_week_initial_monday
import enthes.shared.generated.resources.day_of_week_initial_saturday
import enthes.shared.generated.resources.day_of_week_initial_sunday
import enthes.shared.generated.resources.day_of_week_initial_thursday
import enthes.shared.generated.resources.day_of_week_initial_tuesday
import enthes.shared.generated.resources.day_of_week_initial_wednesday
import enthes.shared.generated.resources.day_of_week_monday
import enthes.shared.generated.resources.day_of_week_saturday
import enthes.shared.generated.resources.day_of_week_sunday
import enthes.shared.generated.resources.day_of_week_thursday
import enthes.shared.generated.resources.day_of_week_tuesday
import enthes.shared.generated.resources.day_of_week_wednesday
import enthes.shared.generated.resources.month_april
import enthes.shared.generated.resources.month_august
import enthes.shared.generated.resources.month_december
import enthes.shared.generated.resources.month_february
import enthes.shared.generated.resources.month_january
import enthes.shared.generated.resources.month_july
import enthes.shared.generated.resources.month_june
import enthes.shared.generated.resources.month_march
import enthes.shared.generated.resources.month_may
import enthes.shared.generated.resources.month_november
import enthes.shared.generated.resources.month_october
import enthes.shared.generated.resources.month_september
import enthes.shared.generated.resources.today_date_format
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val UNDER_30_MAX_MINUTES = 29
private const val THIRTY_TO_SIXTY_MAX_MINUTES = 60
private const val ONE_TO_TWO_HOURS_MAX_MINUTES = 120

fun stiffnessOptionForMinutes(minutes: Int): StiffnessOption = when {
    minutes <= 0 -> StiffnessOption.NONE
    minutes <= UNDER_30_MAX_MINUTES -> StiffnessOption.UNDER_30_MIN
    minutes <= THIRTY_TO_SIXTY_MAX_MINUTES -> StiffnessOption.THIRTY_TO_SIXTY_MIN
    minutes <= ONE_TO_TWO_HOURS_MAX_MINUTES -> StiffnessOption.ONE_TO_TWO_HOURS
    else -> StiffnessOption.OVER_TWO_HOURS
}

fun DayOfWeek.fullNameRes(): StringResource = when (this) {
    DayOfWeek.MONDAY -> Res.string.day_of_week_monday
    DayOfWeek.TUESDAY -> Res.string.day_of_week_tuesday
    DayOfWeek.WEDNESDAY -> Res.string.day_of_week_wednesday
    DayOfWeek.THURSDAY -> Res.string.day_of_week_thursday
    DayOfWeek.FRIDAY -> Res.string.day_of_week_friday
    DayOfWeek.SATURDAY -> Res.string.day_of_week_saturday
    DayOfWeek.SUNDAY -> Res.string.day_of_week_sunday
}

fun DayOfWeek.initialRes(): StringResource = when (this) {
    DayOfWeek.MONDAY -> Res.string.day_of_week_initial_monday
    DayOfWeek.TUESDAY -> Res.string.day_of_week_initial_tuesday
    DayOfWeek.WEDNESDAY -> Res.string.day_of_week_initial_wednesday
    DayOfWeek.THURSDAY -> Res.string.day_of_week_initial_thursday
    DayOfWeek.FRIDAY -> Res.string.day_of_week_initial_friday
    DayOfWeek.SATURDAY -> Res.string.day_of_week_initial_saturday
    DayOfWeek.SUNDAY -> Res.string.day_of_week_initial_sunday
}

fun Month.fullNameRes(): StringResource = when (this) {
    Month.JANUARY -> Res.string.month_january
    Month.FEBRUARY -> Res.string.month_february
    Month.MARCH -> Res.string.month_march
    Month.APRIL -> Res.string.month_april
    Month.MAY -> Res.string.month_may
    Month.JUNE -> Res.string.month_june
    Month.JULY -> Res.string.month_july
    Month.AUGUST -> Res.string.month_august
    Month.SEPTEMBER -> Res.string.month_september
    Month.OCTOBER -> Res.string.month_october
    Month.NOVEMBER -> Res.string.month_november
    Month.DECEMBER -> Res.string.month_december
}

@Composable
fun formatTodayHeaderDate(date: LocalDate): String = stringResource(
    Res.string.today_date_format,
    stringResource(date.dayOfWeek.fullNameRes()),
    stringResource(date.month.fullNameRes()),
    date.day,
)
