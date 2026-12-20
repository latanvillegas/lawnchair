package app.lawnchair.search

import android.view.View
import com.android.launcher3.allapps.ActivityAllAppsContainerView
import com.android.launcher3.allapps.search.AllAppsSearchUiDelegate

class LawnchairSearchUiDelegate(private val appsView: ActivityAllAppsContainerView<*>) : AllAppsSearchUiDelegate(appsView) {
    override fun inflateSearchBar(): View = DisabledSearchView(appsView.context)
}
