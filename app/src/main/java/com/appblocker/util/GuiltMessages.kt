package com.appblocker.util

object GuiltMessages {
    val blockScreenMessages: List<String> = listOf(
        "You blocked this for a reason. Remember?",
        "Is this really worth your goal?",
        "Future you is watching."
    )

    const val UNBLOCK_CONFIRM_BUTTON_STAY = "Stay blocked"
    const val UNBLOCK_CONFIRM_BUTTON_UNBLOCK = "Unblock anyway"
    const val EARLY_UNBLOCK_MONTH_MESSAGE =
        "You gave in this month. That time could've built something. Start again?"

    fun unblockConfirmationMessage(elapsedMillis: Long): String {
        val humanTime = TimeFormatter.formatHumanDuration(elapsedMillis)
        return "You've held on for $humanTime. Throw it away for a few reels?"
    }

    fun monthlyReportMessage(hoursSaved: Int): String {
        val skill = skillForHours(hoursSaved)
        return "At your old pace, you'd have lost $hoursSaved hours to scrolling. Enough to $skill. Don't hand them back."
    }

    fun skillForHours(hours: Int): String = when {
        hours >= 60 -> "build and launch a full side project"
        hours >= 40 -> "learn a new language to basics"
        hours >= 20 -> "learn basic guitar chords"
        hours >= 10 -> "read 2 full books"
        hours >= 4 -> "finish a focused mini-course"
        else -> "pick up a useful new habit"
    }
}
