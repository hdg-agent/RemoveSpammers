package spam.blocker.widget

import android.content.Context
import android.content.Intent
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity as glanceActionStartActivity
import spam.blocker.ui.main.MainActivity

object WidgetLaunchIntent {
    const val EXTRA_OPEN_TAB = "open_tab"
    const val TAB_DASHBOARD = "dashboard"

    fun openTabIntent(ctx: Context, tabRoute: String): Intent {
        return Intent(ctx, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_OPEN_TAB, tabRoute)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
    }

    fun actionStartActivity(intent: Intent): Action {
        return glanceActionStartActivity(intent)
    }

    fun actionStartActivity(ctx: Context, tabRoute: String): Action {
        return glanceActionStartActivity(openTabIntent(ctx, tabRoute))
    }
}
