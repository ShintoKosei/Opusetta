/*
 * SPDX-License-Identifier: LicenseRef-SCNC-1.0
 *
 * Copyright (c) 2026 ShintoKosei (NL8526)
 *
 * Licensed under the Strong Copyleft + No Claude License, Version 1.0 (SCNC-1.0).
 * Derivatives must disclose Corresponding Source under SCNC-1.0.
 * Zero rights granted to Anthropic, PBC or Claude models/tools (Sections 2.1-2.6;
 * no personal-tool/IDE exception, and verbal author waivers are void; see LICENSE).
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
