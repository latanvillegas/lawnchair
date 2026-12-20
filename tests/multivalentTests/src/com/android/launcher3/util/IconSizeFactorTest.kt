package com.android.launcher3.util

import android.graphics.Point
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import app.lawnchair.util.IconSizeFactor
import com.android.launcher3.deviceprofile.AllAppsProfile
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class IconSizeFactorTest {
    @Test
    fun scalesThroughFullPreferenceRange() {
        assertThat(IconSizeFactor.scale(64, 0.5f)).isEqualTo(32)
        assertThat(IconSizeFactor.scale(64, 1f)).isEqualTo(64)
        assertThat(IconSizeFactor.scale(64, 1.5f)).isEqualTo(96)
        assertThat(IconSizeFactor.scale(64, 2f)).isEqualTo(128)
        assertThat(IconSizeFactor.scale(64, 2.6f)).isEqualTo(166)
    }

    @Test
    fun clampsRestoredInvalidValues() {
        assertThat(IconSizeFactor.normalize(0f)).isEqualTo(0.5f)
        assertThat(IconSizeFactor.normalize(3f)).isEqualTo(2.6f)
        assertThat(IconSizeFactor.normalize(Float.NaN)).isEqualTo(1f)
        assertThat(IconSizeFactor.normalize(Float.POSITIVE_INFINITY)).isEqualTo(1f)
    }

    @Test
    fun fittingDrawerIconPreservesOtherDimensions() {
        val profile = AllAppsProfile(Point(4, 4), 160, 128, 14f, 8, 1, 144)
        assertThat(profile.fitIconWithinColumn(144)).isSameInstanceAs(profile)
        assertThat(profile.fitIconWithinColumn(100)).isEqualTo(profile.copy(iconSizePx = 100))
        assertThat(profile.fitIconWithinColumn(0).iconSizePx).isEqualTo(1)
    }

    @Test
    fun tabletInsetsAllowActual200PercentWhenSpaceExists() {
        val desired = IconSizeFactor.scale(80, 2f)
        val fitted = IconSizeFactor.fitDrawerInsets(1200, 6, desired, 200, 80, 80)
        val column = (1200 - 2 * fitted.margin - fitted.left - fitted.right) / 6
        assertThat(column).isAtLeast(desired)
        assertThat(fitted.margin).isEqualTo(40)
        assertThat(IconSizeFactor.fitDrawerInsets(1200, 6, 120, 20, 40, 40))
            .isEqualTo(IconSizeFactor.DrawerInsets(20, 40, 40))
    }

    @Test
    fun tabletCanFit260PercentWithoutOverlap() {
        val desired = IconSizeFactor.scale(80, 2.6f)
        val fitted = IconSizeFactor.fitDrawerInsets(1600, 6, desired, 200, 80, 80)
        val column = (1600 - 2 * fitted.margin - fitted.left - fitted.right) / 6
        assertThat(desired).isEqualTo(208)
        assertThat(column).isAtLeast(desired)
        assertThat(IconSizeFactor.fitWorkspaceIcon(desired, 240, 260, 30)).isEqualTo(desired)
    }

    @Test
    fun onlyPhysicalLimitsReduceEnlargedIcons() {
        assertThat(IconSizeFactor.fitWorkspaceIcon(160, 180, 200, 20)).isEqualTo(160)
        assertThat(IconSizeFactor.fitWorkspaceIcon(160, 140, 200, 20)).isEqualTo(140)
        assertThat(IconSizeFactor.fitWorkspaceIcon(160, 180, 150, 20)).isEqualTo(130)
        assertThat(IconSizeFactor.fitDrawerInsets(600, 6, 160, 40, 30, 30))
            .isEqualTo(IconSizeFactor.DrawerInsets(0, 0, 0))
    }

    @Test
    fun widerDrawerCanRecoverRequestedSizeAndExpandRow() {
        val profile = AllAppsProfile(Point(4, 4), 100, 80, 14f, 8, 1, 100)
        val expanded = profile.fitIconWithinColumn(160, 128)
        assertThat(expanded.iconSizePx).isEqualTo(128)
        assertThat(expanded.cellHeightPx).isGreaterThan(128)
        assertThat(expanded.iconTextSizePx).isEqualTo(profile.iconTextSizePx)
        assertThat(profile.fitIconWithinColumn(100, 128).iconSizePx).isEqualTo(100)
    }
}
