package app.lawnchair.theme.color

import android.content.Context
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.preferences2.firstCached
import com.android.launcher3.Utilities

/** Resolves the same ARGB color for the home canvas and automatic foreground contrast. */
object WorkspaceBackground {
    @JvmStatic
    fun resolveColor(context: Context): Int {
        val prefs = PreferenceManager2.getInstance(context)
        val option = prefs.workspaceBackgroundColor.firstCached(prefs)
        if (option == ColorOption.SystemAccent) {
            return WorkspaceBackgroundMath.pureThemeColor(Utilities.isDarkTheme(context))
        }
        if (option !is ColorOption.CustomColor) return 0
        return WorkspaceBackgroundMath.withOpacity(option.color, prefs.workspaceBackgroundOpacity.firstCached(prefs))
    }
}
