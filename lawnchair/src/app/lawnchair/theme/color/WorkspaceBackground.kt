package app.lawnchair.theme.color

import android.content.Context
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.preferences2.firstCached

/** Resolves the same fixed ARGB color for the home canvas and automatic foreground contrast. */
object WorkspaceBackground {
    @JvmStatic
    fun resolveColor(context: Context): Int {
        val prefs = PreferenceManager2.getInstance(context)
        val option = prefs.workspaceBackgroundColor.firstCached(prefs)
        if (option !is ColorOption.CustomColor) return 0
        if (option.isAmoledBlack) return option.color
        return WorkspaceBackgroundMath.withOpacity(option.color, prefs.workspaceBackgroundOpacity.firstCached(prefs))
    }
}
