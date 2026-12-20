package app.lawnchair.search

import android.content.Context
import android.view.View
import com.android.launcher3.ExtendedEditText
import com.android.launcher3.R
import com.android.launcher3.allapps.ActivityAllAppsContainerView
import com.android.launcher3.allapps.SearchUiManager

/** Non-interactive structural view required by the All Apps layout. No search engine is created. */
class DisabledSearchView(context: Context) : View(context), SearchUiManager {
    init {
        id = R.id.search_container_all_apps
        visibility = GONE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isFocusable = false
    }

    override fun initializeSearch(containerView: ActivityAllAppsContainerView<*>) = Unit
    override fun resetSearch() = Unit
    override fun getEditText(): ExtendedEditText? = null
}
