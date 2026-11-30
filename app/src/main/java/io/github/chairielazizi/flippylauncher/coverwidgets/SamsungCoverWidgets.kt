package io.github.chairielazizi.flippylauncher.coverwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import androidx.annotation.StringRes
import io.github.chairielazizi.flippylauncher.MainActivity
import io.github.chairielazizi.flippylauncher.R

/**
 * Base [AppWidgetProvider] for optional Samsung One UI cover-screen carousel widgets.
 * Renders a compact card and routes taps via deep links into [MainActivity].
 */
abstract class BaseSamsungCoverWidgetProvider(
    @StringRes private val titleRes: Int,
    @StringRes private val subtitleRes: Int,
    private val deepLinkUri: String
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = buildRemoteViews(context, appWidgetId)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    internal fun buildRemoteViews(context: Context, appWidgetId: Int): RemoteViews {
        val launchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri)).apply {
            setClass(context, MainActivity::class.java)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return RemoteViews(context.packageName, R.layout.cover_widget_card).apply {
            setTextViewText(R.id.cover_widget_title, context.getString(titleRes))
            setTextViewText(R.id.cover_widget_subtitle, context.getString(subtitleRes))
            setOnClickPendingIntent(R.id.cover_widget_root, pendingIntent)
        }
    }
}

/** Samsung cover carousel widget for jumping to the Flippy Phone Launcher app grid. */
class CoverAppGridWidgetProvider : BaseSamsungCoverWidgetProvider(
    titleRes = R.string.cover_widget_app_grid_title,
    subtitleRes = R.string.cover_widget_app_grid_subtitle,
    deepLinkUri = "flippylauncher://dashboard"
)

/** Samsung cover carousel widget for media controls integration. */
class CoverMediaWidgetProvider : BaseSamsungCoverWidgetProvider(
    titleRes = R.string.cover_widget_media_title,
    subtitleRes = R.string.cover_widget_media_subtitle,
    deepLinkUri = "flippylauncher://dashboard"
)

/** Samsung cover carousel widget for quick settings access. */
class CoverQuickSettingsWidgetProvider : BaseSamsungCoverWidgetProvider(
    titleRes = R.string.cover_widget_qs_title,
    subtitleRes = R.string.cover_widget_qs_subtitle,
    deepLinkUri = "flippylauncher://customize"
)
