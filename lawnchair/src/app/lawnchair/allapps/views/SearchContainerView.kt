package app.lawnchair.allapps.views

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.WindowInsets
import app.lawnchair.search.LawnchairSearchUiDelegate
import com.android.launcher3.allapps.LauncherAllAppsContainerView

class SearchContainerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LauncherAllAppsContainerView(context, attrs, defStyleAttr) {

    private var requestedStatusBarVisible = true
    private var windowStatusBarVisible: Boolean? = null
    private var windowStatusBarTop = 0
    private var displayCutoutTop: Int? = null

    private val isTablet get() = mActivityContext.deviceProfile.deviceProperties.isTablet

    private fun isDrawerStatusBarVisible(): Boolean =
        if (isTablet) requestedStatusBarVisible else windowStatusBarVisible ?: requestedStatusBarVisible

    override fun createSearchUiDelegate() = LawnchairSearchUiDelegate(this)

    override fun shouldShowBottomSheetHandle() = false

    override fun shouldExtendDrawerBackgroundToTop() = !isDrawerStatusBarVisible()

    private fun getDisplayCutoutTop(insets: WindowInsets): Int = maxOf(
        insets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout()).top,
        insets.displayCutout?.safeInsetTop ?: 0,
    )

    override fun getDrawerTopInset(insets: Rect): Int {
        val safeTop = displayCutoutTop ?: rootWindowInsets?.let(::getDisplayCutoutTop) ?: insets.top
        if (isTablet) {
            // Retain the existing tablet layout and its preference-driven inset behavior.
            return if (requestedStatusBarVisible) insets.top else safeTop.coerceIn(0, insets.top)
        }
        // The normalized device-profile inset can omit the cutout on some devices.
        // Never reduce the physical safe area to that inset when the bar is hidden.
        return if (isDrawerStatusBarVisible()) {
            maxOf(insets.top, windowStatusBarTop, safeTop)
        } else {
            safeTop
        }
    }

    fun updateStatusBarVisibility(visible: Boolean) {
        if (requestedStatusBarVisible == visible) return
        val wasVisible = isDrawerStatusBarVisible()
        requestedStatusBarVisible = visible
        if (wasVisible != isDrawerStatusBarVisible()) {
            setInsets(mActivityContext.deviceProfile.insets)
            invalidateHeader()
        }
        // The preference requests a change; the window reports when it actually happens.
        requestApplyInsets()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestApplyInsets()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        windowStatusBarVisible = null
        windowStatusBarTop = 0
        displayCutoutTop = null
    }

    override fun dispatchApplyWindowInsets(insets: WindowInsets): WindowInsets {
        // Read the original window insets rather than the launcher's normalized status bar size.
        val actualInsets = rootWindowInsets ?: insets
        val visible = actualInsets.isVisible(WindowInsets.Type.statusBars())
        val statusTop = actualInsets.getInsets(WindowInsets.Type.statusBars()).top
        val safeTop = getDisplayCutoutTop(actualInsets)
        val visibilityChanged = windowStatusBarVisible != visible
        val statusTopChanged = windowStatusBarTop != statusTop
        val cutoutChanged = displayCutoutTop != safeTop
        windowStatusBarVisible = visible
        windowStatusBarTop = statusTop
        displayCutoutTop = safeTop

        // Avoid re-laying out the drawer for unrelated inset events (e.g. IME).
        val needsInsetUpdate = if (isTablet) {
            cutoutChanged && !requestedStatusBarVisible
        } else {
            cutoutChanged || visibilityChanged || (visible && statusTopChanged)
        }
        if (needsInsetUpdate) {
            setInsets(mActivityContext.deviceProfile.insets)
            invalidateHeader()
        }
        return super.dispatchApplyWindowInsets(insets)
    }
}
