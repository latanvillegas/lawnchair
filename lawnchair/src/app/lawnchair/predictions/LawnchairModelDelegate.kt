package app.lawnchair.predictions

import android.content.Context
import androidx.annotation.WorkerThread
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.dagger.ApplicationContext
import com.android.launcher3.model.PredictedItemFactory
import com.android.launcher3.model.QuickstepModelDelegate
import com.android.launcher3.model.data.ItemInfo
import com.android.launcher3.model.data.PredictedContainerInfo
import com.android.launcher3.pm.UserCache
import com.android.launcher3.util.IntSparseArrayMap
import javax.inject.Inject
import javax.inject.Named

@Suppress("VisibleForTests")
class LawnchairModelDelegate @Inject constructor(
    @ApplicationContext context: Context,
    idp: InvariantDeviceProfile,
    userCache: UserCache,
    itemParserFactory: PredictedItemFactory.Factory,
    @Named("ICONS_DB") dbFileName: String?,
) : QuickstepModelDelegate(context, idp, userCache, itemParserFactory, dbFileName) {

    override fun loadAndAddExtraModelItems(outLoadedItems: IntSparseArrayMap<ItemInfo>) {
        listOf(mAllPredictionAppsState, mHotseatPredictionState, mWidgetsRecommendationState).forEach { state ->
            outLoadedItems.put(state.containerId, PredictedContainerInfo(state.containerId, emptyList()))
        }
    }

    @WorkerThread
    override fun recreatePredictors() = Unit
}
