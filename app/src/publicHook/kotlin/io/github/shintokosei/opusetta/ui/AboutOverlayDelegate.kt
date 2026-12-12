/*
 * Opusetta - An Xposed/LSPosed module for Android region & device integrity.
 * Copyright (C) 2026 ShintoKosei
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Additional permission under GNU GPL version 3 section 7:
 * If you modify this Program, or any covered work, by linking or combining it
 * with the proprietary `core-private` module (and its native libraries) maintained
 * by ShintoKosei, containing parts covered by separate terms, the licensors of
 * this Program grant you additional permission to convey the resulting work.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.shintokosei.opusetta.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

internal interface AboutOverlayHandle {
    fun paletteOverride(isDark: Boolean): BgEffectPaletteConfig?
    fun onPrimaryTap()
    fun onSecondaryTap()

    @Composable
    fun BoxScope.Render(
        isDark: Boolean,
        s: Strings,
        controller: AppController,
    )
}

private object NoOpAboutOverlayHandle : AboutOverlayHandle {
    override fun paletteOverride(isDark: Boolean): BgEffectPaletteConfig? = null
    override fun onPrimaryTap() = Unit
    override fun onSecondaryTap() = Unit

    @Composable
    override fun BoxScope.Render(
        isDark: Boolean,
        s: Strings,
        controller: AppController,
    ) = Unit
}

@Composable
internal fun rememberAboutOverlayHandle(): AboutOverlayHandle = remember { NoOpAboutOverlayHandle }
