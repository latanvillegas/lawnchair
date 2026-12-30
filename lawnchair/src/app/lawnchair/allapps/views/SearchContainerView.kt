package app.lawnchair.allapps.views

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.WindowInsets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import app.lawnchair.search.LawnchairSearchUiDelegate
import com.android.launcher3.allapps.LauncherAllAppsContainerView

class SearchContainerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LauncherAllAppsContainerView(context, attrs, defStyleAttr) {

    private var statusBarVisible = true
    private var displayCutoutTop: Int? = null

    override fun createSearchUiDelegate() = LawnchairSearchUiDelegate(this)

    override fun shouldShowBottomSheetHandle() = false

    override fun shouldExtendDrawerBackgroundToTop() = !statusBarVisible

    override fun getDrawerTopInset(insets: Rect): Int {
        if (statusBarVisible) return insets.top
        // Keep cutout protection, even when the status bar itself is hidden.
        val safeTop = displayCutoutTop ?: ViewCompat.getRootWindowInsets(this)
            ?.getInsets(WindowInsetsCompat.Type.displayCutout())?.top ?: insets.top
        return safeTop.coerceIn(0, insets.top)
    }

    fun updateStatusBarVisibility(visible: Boolean) {
        if (statusBarVisible == visible) return
        statusBarVisible = visible
        setInsets(mActivityContext.deviceProfile.insets)
        invalidateHeader()
    }

    override fun dispatchApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val safeTop = WindowInsetsCompat.toWindowInsetsCompat(insets, this)
            .getInsets(WindowInsetsCompat.Type.displayCutout()).top
        if (displayCutoutTop != safeTop) {
            displayCutoutTop = safeTop
            if (!statusBarVisible) setInsets(mActivityContext.deviceProfile.insets)
        }
        return super.dispatchApplyWindowInsets(insets)
    }
}
