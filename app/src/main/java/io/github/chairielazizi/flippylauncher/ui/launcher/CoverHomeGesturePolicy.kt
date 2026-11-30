package io.github.chairielazizi.flippylauncher.ui.launcher

/**
 * Action resolved from a vertical swipe gesture on the cover home/lockscreen page.
 */
internal enum class HomeVerticalSwipeAction {
    NONE,
    OPEN_POWER_CONTROL,
    OPEN_NOTIFICATIONS
}

/**
 * Resolves a vertical drag on the cover home page into [HomeVerticalSwipeAction]:
 * - Swipe down starting on the **upper/right half** (`startX >= widthPx / 2`) opens Power Control / Quick Settings.
 * - Swipe down starting on the **upper/left half** (`startX < widthPx / 2`) opens Notifications.
 * - Swipe up also opens Power Control / Quick Settings.
 */
internal fun resolveHomeVerticalSwipeAction(
    startX: Float,
    startY: Float,
    widthPx: Int,
    heightPx: Int,
    cumulativeDragY: Float,
    thresholdPx: Float
): HomeVerticalSwipeAction {
    if (widthPx <= 0 || heightPx <= 0 || thresholdPx <= 0f) return HomeVerticalSwipeAction.NONE
    return when {
        cumulativeDragY >= thresholdPx -> {
            if (startX >= widthPx * 0.5f) {
                HomeVerticalSwipeAction.OPEN_POWER_CONTROL
            } else {
                HomeVerticalSwipeAction.OPEN_NOTIFICATIONS
            }
        }
        cumulativeDragY <= -thresholdPx -> HomeVerticalSwipeAction.OPEN_POWER_CONTROL
        else -> HomeVerticalSwipeAction.NONE
    }
}
