/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.launcher3.views

import android.animation.ArgbEvaluator
import android.animation.TypeEvaluator
import app.lawnchair.theme.color.WorkspaceBackgroundMath

/** TypeEvaluator that interpolates between [ScrimColors]. */
object ScrimColorsEvaluator : TypeEvaluator<ScrimColors> {

    private val argbEvaluator = ArgbEvaluator()

    override fun evaluate(
        fraction: Float,
        startValue: ScrimColors,
        endValue: ScrimColors,
    ): ScrimColors =
        ScrimColors(
            backgroundColor = evaluateBackground(
                fraction,
                startValue.backgroundColor,
                endValue.backgroundColor,
            ),
            foregroundColor =
                argbEvaluator.evaluate(
                    fraction,
                    startValue.foregroundColor,
                    endValue.foregroundColor,
                ) as Int,
        )

    private fun evaluateBackground(fraction: Float, start: Int, end: Int): Int =
        if (WorkspaceBackgroundMath.isPureScrimFade(start, end)) {
            WorkspaceBackgroundMath.interpolatePureScrimFade(start, end, fraction)
        } else {
            argbEvaluator.evaluate(fraction, start, end) as Int
        }
}
