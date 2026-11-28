package org.incrementalemom.timer

object Strings {
    const val EMOM = "EMOM"
    const val START = "START"
    const val DONE = "DONE"

    const val NAV_TIMER = "Timer"
    const val NAV_STATS = "Stats"

    const val STATS_TITLE = "Stats"
    const val STATS_PLANNED = "Planned"
    const val STATS_ACTUAL = "Actual"
    const val STATS_MINUTES = "min"
    const val STATS_NO_DATA = "No sessions yet — finish a workout to see it here"

    const val SETTINGS_ICON_DESC = "Open settings"
    const val HELP_ICON_DESC = "Open help"
    const val DURATION_FIELD_DESC = "Workout duration in minutes"
    const val START_BUTTON_DESC = "Start workout"

    const val EXIT_DIALOG_TITLE = "Exit workout?"
    const val EXIT_DIALOG_BODY = "Your progress will be lost."
    const val EXIT = "Exit"
    const val CANCEL = "Cancel"
    const val BACK_DESC = "Back"

    const val ADD_MINUTE = "+ add minute"
    const val ADD_ROUND_DESC = "Add one more minute"

    const val SETTINGS_TITLE = "Settings"
    const val TIMER_SECTION = "Timer"
    const val COUNT_IN = "Count-in"
    const val COUNT_IN_DESC = "Count-in seconds"
    const val WARNINGS = "Warnings"
    const val ALERTS_SECTION = "Alerts"
    const val SOUND = "Sound"
    const val HAPTIC = "Haptic"
    const val KEEP_SCREEN_ON = "Keep screen on"
    const val APPEARANCE_SECTION = "Appearance"
    const val THEME = "Theme"
    const val HISTORY_SECTION = "History"
    const val NO_SESSIONS = "No sessions yet — finish a workout to see it here"
    const val ON = "On"
    const val OFF = "Off"
    const val SETTINGS_BACK_DESC = "Back to timer"
    const val SECONDS_SUFFIX = "s"

    const val HELP_TITLE = "What is EMOM?"
    const val HOW_TITLE = "How the timer works"
    const val TIPS_TITLE = "Tips"
    const val HELP_INTRO = "EMOM stands for \"Every Minute on the Minute\". At the start of each minute, you perform a set of exercises. Any time left in that minute is your rest period."
    const val HELP_BACK_DESC = "Back to timer"

    const val HELP_MINUTES = "Minutes"
    const val HELP_MINUTES_DESC = "Total workout duration (1–99)"
    const val HELP_COUNT_IN = "Count-in"
    const val HELP_COUNT_IN_DESC = "Seconds before the first round starts. Audio plays on the last 3 ticks."
    const val HELP_WARNINGS = "Warnings"
    const val HELP_WARNINGS_DESC = "Optional mid-round alerts at 5s, 10s, 15s, or 30s"
    const val HELP_ROUNDS = "Round counter"
    const val HELP_ROUNDS_DESC = "Shows current round / total rounds"
    const val HELP_ADD = "+ add minute"
    const val HELP_ADD_DESC = "Extends the workout by one extra round while running"
    const val HELP_SETTINGS = "Settings (...)"
    const val HELP_SETTINGS_DESC = "Configure count-in, warnings, sound, haptic, theme, and view history"

    const val TIP_1 = "• Set up to 99 minutes total duration"
    const val TIP_2 = "• Count-in can be as short as 3 seconds or as long as 60 seconds"
    const val TIP_3 = "• Multiple warnings can be active at the same time"

    fun warningDesc(seconds: Int, active: Boolean) =
        "${seconds} second warning${if (active) ", active" else ""}"

    fun toggleDesc(label: String, on: Boolean) =
        "$label, ${if (on) "on" else "off"}"

    fun helpItem(label: String, description: String) = "$label — $description"

    fun roundsLabel(current: Int, total: Int) = "$current / $total"
    fun sessionLabel(minutes: Int, rounds: Int) = "${minutes}min · ${rounds} rounds"

    const val NAV_SCHEDULE = "Schedule"

    const val SCHEDULE_TITLE = "Session Schedule"
    const val SCHEDULE_CREATE = "Create Schedule"
    const val SCHEDULE_START = "Start"
    const val SCHEDULE_END = "End"
    const val SCHEDULE_STEP = "Step"
    const val SCHEDULE_START_DESC = "Starting interval in seconds"
    const val SCHEDULE_END_DESC = "Final interval in seconds"
    const val SCHEDULE_STEP_DESC = "Seconds to reduce per session"
    const val SCHEDULE_SESSIONS = "sessions"
    const val SCHEDULE_SESSION_PREFIX = "Session "
    const val SCHEDULE_INTERVAL_SUFFIX = "s intervals"
    const val SCHEDULE_REPS_PREFIX = "~"
    const val SCHEDULE_REPS_SUFFIX = " reps"
    const val SCHEDULE_CURRENT = "Current"
    const val SCHEDULE_DONE = "Done"
    const val SCHEDULE_LOCKED = "Locked"
    const val SCHEDULE_NO_CONFIG = "No schedule yet — create one to start"
    const val SCHEDULE_COMPLETED_ALL = "All sessions completed!"
}
