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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nl8526.opuix.components.Icon as OpuixIcon
import com.nl8526.opuix.components.Text as OpuixText
import com.nl8526.opuix.components.TextField as OpuixTextField
import com.nl8526.opuix.icons.OpuixIcons
import com.nl8526.opuix.theme.OpuixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.shintokosei.opusetta.R
import io.github.shintokosei.opusetta.data.CoordSystem
import io.github.shintokosei.opusetta.data.MapCoords
import io.github.shintokosei.opusetta.data.MapPingState
import io.github.shintokosei.opusetta.data.MapProvider
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.data.PlaceSearchResult
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.RegionSpotRandomizer
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Full-height non-scrolling 4-map location picker (AMap / Baidu / Google / OSM) using HD 512px tiles
 * & continuous fractional zoom. Avoids LazyColumn nesting so pan & pinch-zoom never fight vertical scroll,
 * and avoids AndroidView/WebView completely so Android 16 LayerBackdrop blur stays 100% crash-free.
 */
@Composable
fun LocationTab(
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val engine = config.uiEngine
    val activeRegion = config.findRegion(config.activeRegionId)
    val provider = controller.mapProvider
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val zoomAnim = remember { Animatable(13f) }
    var centerLat by remember { mutableDoubleStateOf(activeRegion.lat) }
    var centerLon by remember { mutableDoubleStateOf(activeRegion.lon) }
    var pickedCity by remember { mutableStateOf(activeRegion.city) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }

    // Auto-select fastest reachable map API on initial entry when API preferred mode is enabled.
    LaunchedEffect(Unit) {
        if (controller.mapPings.isEmpty()) {
            controller.probeMapApis(applyFastest = controller.mapAutoPreferred, showToast = false)
        }
    }

    LaunchedEffect(provider) {
        val clamped = zoomAnim.value.coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat())
        if (clamped != zoomAnim.value) zoomAnim.snapTo(clamped)
    }

    LaunchedEffect(activeRegion.id, activeRegion.lat, activeRegion.lon) {
        centerLat = activeRegion.lat
        centerLon = activeRegion.lon
        pickedCity = activeRegion.city
    }

    fun animateZoomBy(delta: Float) {
        scope.launch {
            val target = (zoomAnim.value + delta).coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat())
            zoomAnim.animateTo(target, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }

    val searchState = rememberTextFieldState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val candidateListState = rememberLazyListState()
    var searchBusy by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var displayedResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var candidatesExpanded by remember { mutableStateOf(false) }
    val currentExpanded by rememberUpdatedState(candidatesExpanded)
    var showManualDialog by remember { mutableStateOf(false) }

    fun collapseCandidates() {
        if (candidatesExpanded) {
            candidatesExpanded = false
        }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    BackHandler(enabled = candidatesExpanded) {
        collapseCandidates()
    }

    fun buildPresetHits(q: String): List<PlaceSearchResult> = config.allRegions
        .filter { r ->
            r.labelZh.contains(q, true) || r.labelEn.contains(q, true) ||
                r.city.contains(q, true) || r.iso.equals(q, true)
        }
        .take(4)
        .map { r ->
            val base = config.baseRegion(r.id)
            val (rLat, rLon) = RegionSpotRandomizer.rollSpot(
                basePreset = base,
                previous = centerLat to centerLon,
                useSafeZone = !base.custom && !config.hasCustomCoordOverride(base.id),
            )
            PlaceSearchResult(
                displayName = "${r.displayLabel(s.isEn)} (${r.city})",
                shortName = r.city.ifBlank { r.displayLabel(s.isEn) },
                lat = rLat,
                lon = rLon,
                badge = Identifiers.flagEmoji(r.iso),
            )
        }

    // Live search as user types (empty query -> collapses; non-empty -> instant coord/preset + provider-aligned chain)
    val queryText = searchState.text.toString()
    LaunchedEffect(queryText, provider) {
        val q = queryText.trim()
        if (q.isEmpty()) {
            searchResults = emptyList()
            candidatesExpanded = false
            searchBusy = false
            return@LaunchedEffect
        }
        val coordHit = MapTileLoader.parseCoordinateQuery(q)
        val localHits = buildPresetHits(q)
        val immediate = MapTileLoader.mergeAndDeduplicateResults(coordHit, localHits, emptyList(), maxResults = 15)
        searchResults = immediate
        if (immediate.isNotEmpty()) {
            displayedResults = immediate
        }
        candidatesExpanded = true
        if (coordHit != null) {
            searchBusy = false
            return@LaunchedEffect
        }
        delay(320L)
        searchBusy = true
        val remote = withContext(Dispatchers.IO) {
            MapTileLoader.searchPlace(
                context = context,
                query = q,
                provider = provider,
                biasLat = centerLat,
                biasLon = centerLon,
                isEn = s.isEn,
                limit = 12,
            )
        }
        val merged = MapTileLoader.mergeAndDeduplicateResults(coordHit, localHits, remote, maxResults = 15)
        searchResults = merged
        if (merged.isNotEmpty()) {
            displayedResults = merged
            candidateListState.scrollToItem(0)
        }
        searchBusy = false
    }

    fun triggerSearch() {
        val q = searchState.text.toString().trim()
        if (q.isEmpty()) {
            searchResults = emptyList()
            collapseCandidates()
            return
        }
        val coordHit = MapTileLoader.parseCoordinateQuery(q)
        val presetHits = buildPresetHits(q)
        candidatesExpanded = true
        if (coordHit != null) {
            val merged = MapTileLoader.mergeAndDeduplicateResults(coordHit, presetHits, emptyList(), maxResults = 15)
            searchResults = merged
            if (merged.isNotEmpty()) displayedResults = merged
            return
        }
        searchBusy = true
        scope.launch {
            val remote = withContext(Dispatchers.IO) {
                MapTileLoader.searchPlace(
                    context = context,
                    query = q,
                    provider = provider,
                    biasLat = centerLat,
                    biasLon = centerLon,
                    isEn = s.isEn,
                    limit = 12,
                )
            }
            val merged = MapTileLoader.mergeAndDeduplicateResults(null, presetHits, remote, maxResults = 15)
            searchResults = merged
            if (merged.isNotEmpty()) {
                displayedResults = merged
                candidateListState.scrollToItem(0)
            } else {
                candidatesExpanded = false
                controller.onToast(s.mapSearchNotFound)
            }
            searchBusy = false
        }
    }

    val tileRevision = MapTileLoader.revision
    val gcjCoord = remember(centerLat, centerLon) { MapCoords.wgs84ToGcj02(centerLat, centerLon) }
    val bdCoord = remember(centerLat, centerLon) { MapCoords.wgs84ToBd09(centerLat, centerLon) }
    val quickPresets = remember(config.sortedRegions, config.pinnedRegionIds, config.activeRegionId) {
        val pinned = config.sortedRegions.filter { config.isRegionPinned(it.id) }
        (listOf(activeRegion) + pinned).distinctBy { it.id }.take(8)
    }

    val providerLabel = when (provider) {
        MapProvider.AMAP -> s.mapProviderAmap
        MapProvider.BAIDU -> s.mapProviderBaidu
        MapProvider.GOOGLE -> s.mapProviderGoogle
        MapProvider.OSM -> s.mapProviderOsm
    }

    val hPad = if (engine == UiEngine.MIUIX) 12.dp else 16.dp
    // 160.dp ≈ 480-560 physical px on 3x-3.5x displays -> ~1:1 native pixel sharpness for 512px HD tiles!
    val baseTilePx = with(density) { 160.dp.toPx() }
    val surfaceBg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.surfaceContainer else OpuixTheme.colors.surfaceAlt
    val skeletonBase = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.surfaceContainerHigh else OpuixTheme.colors.surfaceControl
    val skeletonHighlight = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.surface.copy(alpha = 0.72f) else OpuixTheme.colors.surfaceSheet.copy(alpha = 0.78f)
    val skeletonDetail = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.outline.copy(alpha = 0.14f) else OpuixTheme.colors.border.copy(alpha = 0.45f)
    val gridLineColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.outline.copy(alpha = 0.16f) else OpuixTheme.colors.borderSubtle.copy(alpha = 0.45f)
    val pinColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent
    val overlayBg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.surface.copy(alpha = 0.90f) else OpuixTheme.colors.surfaceSheet.copy(alpha = 0.94f)
    val overlayFg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onBackground else OpuixTheme.colors.textPrimary

    val curZoom = zoomAnim.value
    val fetchZoom = floor(curZoom).toInt().coerceIn(provider.minZoom, provider.maxZoom)
    val tileDrawPx = baseTilePx * 2f.pow(curZoom - fetchZoom)

    // Compute visible tiles center-outward so center tiles under pin always download first.
    val visibleTiles = remember(provider, fetchZoom, tileDrawPx, centerLat, centerLon, mapSize, tileRevision) {
        if (mapSize.width <= 0 || mapSize.height <= 0) {
            emptyList()
        } else {
            val halfW = mapSize.width / 2f
            val halfH = mapSize.height / 2f
            val (centerTx, centerTy) = MapCoords.wgs84ToWorldTileUnits(centerLat, centerLon, fetchZoom, provider)
            val minGx = floor(centerTx - halfW / tileDrawPx).toInt()
            val maxGx = ceil(centerTx + halfW / tileDrawPx).toInt() - 1
            val minGy = floor(centerTy - halfH / tileDrawPx).toInt()
            val maxGy = ceil(centerTy + halfH / tileDrawPx).toInt() - 1
            val gen = MapTileLoader.nextViewportGeneration()

            val coords = ArrayList<VisibleTileSlot>((maxGx - minGx + 1).coerceAtLeast(1) * (maxGy - minGy + 1).coerceAtLeast(1))
            for (gx in minGx..maxGx) {
                for (gy in minGy..maxGy) {
                    val dx = (gx + 0.5) - centerTx
                    val dy = (gy + 0.5) - centerTy
                    val distScore = ((dx * dx + dy * dy) * 100.0).roundToInt()
                    val leftPx = (halfW + (gx - centerTx) * tileDrawPx).roundToInt()
                    val topPx = (halfH + (gy - centerTy) * tileDrawPx).roundToInt()
                    coords.add(VisibleTileSlot(gx, gy, leftPx, topPx, distScore, null))
                }
            }
            coords.sortBy { it.distScore }
            val resolved = coords.map { slot ->
                slot.copy(
                    image = MapTileLoader.getOrFetch(
                        provider = provider,
                        z = fetchZoom,
                        x = slot.gx,
                        y = slot.gy,
                        priorityScore = slot.distScore,
                        generation = gen,
                    ),
                )
            }
            // Prefetch 1-tile ring around viewport at lower priority so small pans feel instant.
            val ringPrioBase = 10_000
            for (gx in (minGx - 1)..(maxGx + 1)) {
                MapTileLoader.getOrFetch(provider, fetchZoom, gx, minGy - 1, ringPrioBase, gen)
                MapTileLoader.getOrFetch(provider, fetchZoom, gx, maxGy + 1, ringPrioBase, gen)
            }
            for (gy in minGy..maxGy) {
                MapTileLoader.getOrFetch(provider, fetchZoom, minGx - 1, gy, ringPrioBase, gen)
                MapTileLoader.getOrFetch(provider, fetchZoom, maxGx + 1, gy, ringPrioBase, gen)
            }
            resolved
        }
    }

    val hasUnloadedTiles = visibleTiles.isEmpty() || visibleTiles.any { it.image == null }
    val shimmerPhase = if (hasUnloadedTiles) {
        val transition = rememberInfiniteTransition(label = "mapTileSkeleton")
        transition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "mapSkeletonPhase",
        ).value
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Spacer(Modifier.height(14.dp))

        val context = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(controller.pendingMapPick) {
            val pick = controller.pendingMapPick ?: return@LaunchedEffect
            centerLat = pick.first
            centerLon = pick.second
            pickedCity = pick.third
            controller.pendingMapPick = null
            zoomAnim.animateTo(14f.coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat()))
        }
        fun jumpToCurrentDeviceLocation() {
            val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
            val loc = runCatching {
                listOf(
                    android.location.LocationManager.GPS_PROVIDER,
                    android.location.LocationManager.NETWORK_PROVIDER,
                    android.location.LocationManager.PASSIVE_PROVIDER,
                ).mapNotNull { p -> runCatching { lm?.getLastKnownLocation(p) }.getOrNull() }
                    .maxByOrNull { it.time }
            }.getOrNull()
            if (loc != null) {
                centerLat = loc.latitude
                centerLon = loc.longitude
                pickedCity = if (s.isEn) "Current Location" else "当前位置"
                scope.launch {
                    zoomAnim.animateTo(15f.coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat()))
                }
            } else {
                controller.onToast(if (s.isEn) "Unable to acquire current location" else "暂未获取到当前位置")
            }
        }
        val locationPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
        ) { granted ->
            if (granted.values.any { it }) {
                jumpToCurrentDeviceLocation()
            } else {
                controller.onToast(if (s.isEn) "Location permission denied" else "未授予定位权限")
            }
        }

        // 1. Full-screen LSPosed search overlay is hosted in MainShell (ScopeAndLocationSearchOverlays)
        // 2. Immersive Interactive Map Viewport (fills remaining vertical space, ZERO vertical scroll conflict!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = hPad)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(if (engine == UiEngine.MIUIX) 20.dp else 24.dp))
                .background(surfaceBg),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { mapSize = it }
                    .pointerInput(provider) {
                        awaitEachGesture {
                            var zoom = 1f
                            var pan = Offset.Zero
                            var pastTouchSlop = false
                            val touchSlop = viewConfiguration.touchSlop

                            awaitFirstDown(requireUnconsumed = false)
                            if (currentExpanded) {
                                collapseCandidates()
                            }
                            do {
                                val event = awaitPointerEvent()
                                val canceled = event.changes.any { it.isConsumed }
                                if (!canceled) {
                                    val activeCount = event.changes.count { it.pressed }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()

                                    if (!pastTouchSlop) {
                                        zoom *= zoomChange
                                        pan += panChange
                                        val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                        val zoomMotion = abs(1f - zoom) * centroidSize
                                        val panMotion = pan.getDistance()
                                        // Lock immediately on 2+ fingers so HorizontalPager never hijacks
                                        // Finger #1 during symmetric pinch-zoom (where centroid pan ~ 0).
                                        if (activeCount >= 2 || zoomMotion > touchSlop * 0.5f || panMotion > touchSlop * 0.5f) {
                                            pastTouchSlop = true
                                        }
                                    }

                                    if (pastTouchSlop) {
                                        val centroid = event.calculateCentroid(useCurrent = false)
                                        if (zoomChange != 1f || panChange != Offset.Zero) {
                                            val zNow = zoomAnim.value
                                            val baseZ = floor(zNow).toInt().coerceIn(provider.minZoom, provider.maxZoom)
                                            val curScale = 2f.pow(zNow - baseZ)
                                            val curTilePx = baseTilePx * curScale

                                            val halfW = size.width / 2f
                                            val halfH = size.height / 2f

                                            // 1. Apply continuous pan
                                            var (tx, ty) = MapCoords.wgs84ToWorldTileUnits(centerLat, centerLon, baseZ, provider)
                                            if (panChange != Offset.Zero) {
                                                tx -= (panChange.x / curTilePx).toDouble()
                                                ty -= (panChange.y / curTilePx).toDouble()
                                            }

                                            // 2. Apply continuous smooth pinch zoom anchored around fingers' centroid
                                            if (zoomChange != 1f && zoomChange.isFinite() && zoomChange > 0f) {
                                                val deltaZoom = (ln(zoomChange.toDouble()) / ln(2.0)).toFloat()
                                                val nextZoom = (zNow + deltaZoom).coerceIn(
                                                    provider.minZoom.toFloat(),
                                                    provider.maxZoom.toFloat(),
                                                )
                                                val appliedFactor = 2.0.pow((nextZoom - zNow).toDouble())
                                                if (appliedFactor != 1.0) {
                                                    val dxPx = (centroid.x - halfW).toDouble()
                                                    val dyPx = (centroid.y - halfH).toDouble()
                                                    tx += (dxPx / curTilePx) * (1.0 - 1.0 / appliedFactor)
                                                    ty += (dyPx / curTilePx) * (1.0 - 1.0 / appliedFactor)
                                                    scope.launch { zoomAnim.snapTo(nextZoom) }
                                                }
                                            }

                                            val updated = MapCoords.worldTileUnitsToWgs84(tx, ty, baseZ, provider)
                                            centerLat = updated.lat
                                            centerLon = updated.lon
                                        }
                                        event.changes.forEach { change ->
                                            if (change.positionChanged() || activeCount >= 2) {
                                                change.consume()
                                            }
                                        }
                                    }
                                }
                            } while (!canceled && event.changes.any { it.pressed })
                        }
                    },
            ) {
                val halfW = size.width / 2f
                val halfH = size.height / 2f
                val dstDim = ceil(tileDrawPx).toInt() + 1

                // Viewport-synchronized diagonal shimmer brush so all unloaded tiles animate in one fluid wave.
                val shimmerBrush = if (hasUnloadedTiles) {
                    val diag = size.width + size.height
                    val band = diag * 0.28f
                    val pos = shimmerPhase * diag
                    Brush.linearGradient(
                        colors = listOf(skeletonBase, skeletonHighlight, skeletonBase),
                        start = Offset(pos - band, (pos - band) * 0.45f),
                        end = Offset(pos + band, (pos + band) * 0.45f),
                    )
                } else {
                    null
                }

                for (slot in visibleTiles) {
                    val img = slot.image
                    if (img != null) {
                        drawImage(
                            image = img,
                            dstOffset = IntOffset(slot.leftPx, slot.topPx),
                            dstSize = IntSize(dstDim, dstDim),
                            filterQuality = FilterQuality.High,
                        )
                    } else if (shimmerBrush != null) {
                        val tl = Offset(slot.leftPx.toFloat(), slot.topPx.toFloat())
                        val tileSz = Size(tileDrawPx, tileDrawPx)
                        drawRect(brush = shimmerBrush, topLeft = tl, size = tileSz)
                        // Subtle map-block skeleton placeholders inside unloaded tile
                        val pad = tileDrawPx * 0.14f
                        val cr = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        drawRoundRect(
                            color = skeletonDetail,
                            topLeft = Offset(tl.x + pad, tl.y + pad),
                            size = Size(tileDrawPx * 0.42f, tileDrawPx * 0.24f),
                            cornerRadius = cr,
                        )
                        drawRoundRect(
                            color = skeletonDetail,
                            topLeft = Offset(tl.x + tileDrawPx * 0.48f, tl.y + tileDrawPx * 0.56f),
                            size = Size(tileDrawPx * 0.38f, tileDrawPx * 0.26f),
                            cornerRadius = cr,
                        )
                        drawRect(
                            color = gridLineColor,
                            topLeft = tl,
                            size = tileSz,
                            style = Stroke(width = 0.8f),
                        )
                    }
                }

                // Center target shadow dot anchored exactly at picked coordinate
                val cx = halfW
                val cy = halfH
                drawCircle(color = Color.Black.copy(alpha = 0.24f), radius = 5.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = pinColor, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
            }

            // Font Awesome Solid location-dot vector pin anchored with tip dead-center on (cx, cy)
            Image(
                painter = painterResource(R.drawable.ic_map_pin),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-14.5).dp)
                    .size(40.dp),
            )
            Image(
                painter = painterResource(R.drawable.ic_map_pin),
                contentDescription = null,
                colorFilter = ColorFilter.tint(pinColor),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-14.5).dp)
                    .size(36.dp),
            )

            // Top-left provider + live zoom + CRS pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(overlayBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                val livePing = controller.mapPings[provider]
                val pingSuffix = when (livePing) {
                    is MapPingState.Ready -> " · ${livePing.latencyMs}ms"
                    MapPingState.Testing -> " · …"
                    else -> ""
                }
                val badgeTxt = String.format(Locale.ROOT, "%s%s · Z%.1f · %s", providerLabel, pingSuffix, zoomAnim.value, provider.crsTag())
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = badgeTxt,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = overlayFg,
                    )
                } else {
                    OpuixText(
                        text = badgeTxt,
                        style = OpuixTheme.typography.caption,
                        fontWeight = FontWeight.Medium,
                        tabularNums = true,
                        color = overlayFg,
                    )
                }
            }

            // Right-side floating smooth zoom & reset controls
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (currentExpanded) collapseCandidates()
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MapOverlayCircleButton(
                    engine = engine,
                    bg = overlayBg,
                    fg = overlayFg,
                    icon = if (engine == UiEngine.MIUIX) MiuixCompatIcons.Add else OpuixIcons.Add,
                    contentDescription = if (s.isEn) "Zoom In" else "放大地图",
                    onClick = { animateZoomBy(1f) },
                )
                MapOverlayCircleButton(
                    engine = engine,
                    bg = overlayBg,
                    fg = overlayFg,
                    icon = if (engine == UiEngine.MIUIX) MiuixCompatIcons.Remove else OpuixMinusIcon,
                    contentDescription = if (s.isEn) "Zoom Out" else "缩小地图",
                    onClick = { animateZoomBy(-1f) },
                )
                MapOverlayCircleButton(
                    engine = engine,
                    bg = overlayBg,
                    fg = overlayFg,
                    icon = if (engine == UiEngine.MIUIX) MiuixCompatIcons.MyLocation else OpuixIcons.PinFilled,
                    contentDescription = if (s.isEn) "Current Location" else "当前位置",
                    onClick = {
                        val fine = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        val coarse = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) {
                            jumpToCurrentDeviceLocation()
                        } else {
                            locationPermLauncher.launch(
                                arrayOf(
                                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                                ),
                            )
                        }
                    },
                )
                MapOverlayCircleButton(
                    engine = engine,
                    bg = overlayBg,
                    fg = overlayFg,
                    icon = if (engine == UiEngine.MIUIX) MiuixCompatIcons.Refresh else OpuixIcons.RefreshCw,
                    contentDescription = s.mapJumpActiveAction,
                    onClick = {
                        val base = config.baseRegion(activeRegion.id)
                        val (rLat, rLon) = RegionSpotRandomizer.rollSpot(
                            basePreset = base,
                            previous = centerLat to centerLon,
                            useSafeZone = !base.custom && !config.hasCustomCoordOverride(base.id),
                        )
                        centerLat = rLat
                        centerLon = rLon
                        pickedCity = base.city
                        scope.launch {
                            zoomAnim.animateTo(13f.coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat()))
                        }
                        controller.onToast("${s.mapJumpActiveAction}: ${base.city.ifBlank { base.displayLabel(s.isEn) }}")
                    },
                )
            }

            // Floating Multi-Candidate Search Overlay (smooth vertical slide+fade, visible capsule scrollbar)
            val showCandidates = candidatesExpanded && queryText.isNotBlank() && searchResults.isNotEmpty()
            val candidateCardBg = if (engine == UiEngine.MIUIX) {
                MiuixTheme.colorScheme.surface.copy(alpha = 0.96f)
            } else {
                OpuixTheme.colors.surfaceSheet.copy(alpha = 0.96f)
            }
            val candidateCardBorder = if (engine == UiEngine.MIUIX) {
                MiuixTheme.colorScheme.outline.copy(alpha = 0.12f)
            } else {
                OpuixTheme.colors.border
            }
            val candidateBadgeBg = if (engine == UiEngine.MIUIX) {
                MiuixTheme.colorScheme.surfaceContainerHigh
            } else {
                OpuixTheme.colors.surfaceControl
            }
            val candidatePrimaryInk = if (engine == UiEngine.MIUIX) {
                MiuixTheme.colorScheme.onSurface
            } else {
                OpuixTheme.colors.textPrimary
            }
            val candidateSecondaryInk = if (engine == UiEngine.MIUIX) {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            } else {
                OpuixTheme.colors.textSecondary
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showCandidates,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                enter = fadeIn(tween(180)) + expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 520f),
                ),
                exit = fadeOut(tween(150)) + shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = tween(210, easing = FastOutSlowInEasing),
                ),
            ) {
                val cardShape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 264.dp)
                        .shadow(elevation = 8.dp, shape = cardShape, clip = false)
                        .clip(cardShape)
                        .background(candidateCardBg)
                        .border(1.dp, candidateCardBorder, cardShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                ) {
                    LazyColumn(
                        state = candidateListState,
                        contentPadding = PaddingValues(start = 6.dp, top = 6.dp, end = 12.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .miuiCapsuleScrollbar(
                                listState = candidateListState,
                                thumbColor = candidatePrimaryInk,
                            ),
                    ) {
                        itemsIndexed(
                            items = displayedResults,
                            key = { idx, it -> "${idx}_${it.shortName}_${it.lat}_${it.lon}" },
                        ) { _, res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        centerLat = res.lat
                                        centerLon = res.lon
                                        pickedCity = res.shortName
                                        scope.launch {
                                            zoomAnim.animateTo(
                                                14f.coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat()),
                                            )
                                        }
                                        collapseCandidates()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    if (engine == UiEngine.MIUIX) {
                                        Text(
                                            text = res.shortName,
                                            style = MiuixTheme.textStyles.body2,
                                            fontWeight = FontWeight.SemiBold,
                                            color = candidatePrimaryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (res.displayName.isNotBlank() && res.displayName != res.shortName) {
                                            Text(
                                                text = res.displayName,
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = candidateSecondaryInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    } else {
                                        OpuixText(
                                            text = res.shortName,
                                            style = OpuixTheme.typography.bodyMediumEmphasized,
                                            fontWeight = FontWeight.SemiBold,
                                            color = candidatePrimaryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (res.displayName.isNotBlank() && res.displayName != res.shortName) {
                                            OpuixText(
                                                text = res.displayName,
                                                style = OpuixTheme.typography.bodySmall,
                                                color = candidateSecondaryInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (res.badge.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(candidateBadgeBg)
                                            .padding(horizontal = 7.dp, vertical = 3.dp),
                                    ) {
                                        if (containsTwemojiFlag(res.badge)) {
                                            DualInlineFlag(
                                                engine = engine,
                                                flagEmoji = res.badge,
                                                fontSizeSp = 13f,
                                            )
                                        } else if (engine == UiEngine.MIUIX) {
                                            Text(
                                                text = res.badge,
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = candidateSecondaryInk,
                                                maxLines = 1,
                                            )
                                        } else {
                                            OpuixText(
                                                text = res.badge,
                                                style = OpuixTheme.typography.caption,
                                                color = candidateSecondaryInk,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Compact Docked Coordinate Readout & Apply Card
        DualGroupCard(
            engine = engine,
            insideMargin = PaddingValues(12.dp),
            modifier = Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (currentExpanded) collapseCandidates()
                }
            },
        ) {
            val wgsStr = String.format(Locale.ROOT, "%.5f, %.5f", centerLat, centerLon)
            val gcjStr = String.format(Locale.ROOT, "%.4f, %.4f", gcjCoord.lat, gcjCoord.lon)
            val bdStr = String.format(Locale.ROOT, "%.4f, %.4f", bdCoord.lat, bdCoord.lon)

            DualMetricTile(
                engine = engine,
                label = s.mapCoordsReadout(gcjStr, bdStr),
                value = if (pickedCity.isNotBlank()) "$pickedCity · $wgsStr" else wgsStr,
                highlight = true,
                labelMaxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DualActionButton(
                    engine = engine,
                    text = s.mapManualShortAction,
                    primary = false,
                    modifier = Modifier.weight(0.85f),
                    onClick = { showManualDialog = true },
                )
                DualActionButton(
                    engine = engine,
                    text = s.mapApplyAction,
                    primary = true,
                    modifier = Modifier.weight(1.45f),
                    onClick = { controller.applyPickedLocation(centerLat, centerLon, pickedCity) },
                )
            }

            if (quickPresets.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickPresets.forEach { preset ->
                        val chipBg = if (engine == UiEngine.MIUIX) {
                            MiuixTheme.colorScheme.surfaceContainerHigh
                        } else {
                            OpuixTheme.colors.surfaceControl
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipBg)
                                .clickable {
                                    val base = config.baseRegion(preset.id)
                                    val (rLat, rLon) = RegionSpotRandomizer.rollSpot(
                                        basePreset = base,
                                        previous = centerLat to centerLon,
                                        useSafeZone = !base.custom && !config.hasCustomCoordOverride(base.id),
                                    )
                                    centerLat = rLat
                                    centerLon = rLon
                                    pickedCity = base.city
                                    scope.launch {
                                        zoomAnim.animateTo(13f.coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat()))
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                DualInlineFlag(
                                    engine = engine,
                                    flagEmoji = Identifiers.flagEmoji(preset.iso),
                                    fontSizeSp = 14f,
                                )
                                DualBodyText(
                                    engine = engine,
                                    text = preset.displayLabel(s.isEn),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    ManualCoordDialog(
        engine = engine,
        show = showManualDialog,
        initialLat = centerLat,
        initialLon = centerLon,
        s = s,
        onDismiss = { showManualDialog = false },
        onApply = { wgsLat, wgsLon ->
            centerLat = wgsLat
            centerLon = wgsLon
            scope.launch { zoomAnim.animateTo(14f.coerceIn(provider.minZoom.toFloat(), provider.maxZoom.toFloat())) }
            showManualDialog = false
        },
    )
}

private fun Modifier.miuiCapsuleScrollbar(
    listState: LazyListState,
    thumbColor: Color,
): Modifier = composed {
    val isScrollable = listState.canScrollForward || listState.canScrollBackward
    val targetAlpha = when {
        !isScrollable -> 0f
        listState.isScrollInProgress -> 0.62f
        else -> 0.28f
    }
    val thumbAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (listState.isScrollInProgress) 100 else 280),
        label = "miuiCapsuleScrollbarAlpha",
    )
    drawWithContent {
        drawContent()
        if (thumbAlpha <= 0.01f) return@drawWithContent
        val layoutInfo = listState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        val totalItems = layoutInfo.totalItemsCount
        if (totalItems <= 0 || visibleItems.isEmpty()) return@drawWithContent

        val avgItemPx = visibleItems.sumOf { it.size }.toFloat() / visibleItems.size
        if (avgItemPx <= 1f) return@drawWithContent
        val viewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat().coerceAtLeast(1f)
        val visibleFraction = (viewportPx / (totalItems * avgItemPx)).coerceIn(0.08f, 1f)
        if (visibleFraction >= 0.995f) return@drawWithContent

        val firstItem = visibleItems.first()
        val firstSize = firstItem.size.toFloat().coerceAtLeast(1f)
        val firstItemProgress = firstItem.index + ((-firstItem.offset).coerceAtLeast(0) / firstSize)
        val maxScrollItems = (totalItems - (viewportPx / avgItemPx)).coerceAtLeast(0.001f)
        val scrollProgress = (firstItemProgress / maxScrollItems).coerceIn(0f, 1f)

        val insetV = 8.dp.toPx()
        val trackHeight = (size.height - insetV * 2f).coerceAtLeast(1f)
        val thumbHeight = (trackHeight * visibleFraction).coerceIn(24.dp.toPx(), trackHeight)
        val thumbWidth = 3.dp.toPx()
        val thumbX = size.width - 4.dp.toPx() - thumbWidth
        val thumbTop = insetV + (trackHeight - thumbHeight) * scrollProgress
        val radius = 1.5.dp.toPx()

        drawRoundRect(
            color = thumbColor.copy(alpha = thumbAlpha),
            topLeft = Offset(thumbX, thumbTop),
            size = Size(thumbWidth, thumbHeight),
            cornerRadius = CornerRadius(radius, radius),
        )
    }
}

private data class VisibleTileSlot(
    val gx: Int,
    val gy: Int,
    val leftPx: Int,
    val topPx: Int,
    val distScore: Int,
    val image: ImageBitmap?,
)

@Composable
private fun MapOverlayCircleButton(
    engine: UiEngine,
    bg: Color,
    fg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (engine == UiEngine.MIUIX) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fg,
                modifier = Modifier.size(20.dp),
            )
        } else {
            OpuixIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fg,
                size = 20.dp,
            )
        }
    }
}

@Composable
private fun ManualCoordDialog(
    engine: UiEngine,
    show: Boolean,
    initialLat: Double,
    initialLon: Double,
    s: Strings,
    onDismiss: () -> Unit,
    onApply: (Double, Double) -> Unit,
) {
    var inputCrs by remember(show) { mutableStateOf(CoordSystem.WGS84) }
    var rawText by remember(show) {
        mutableStateOf(String.format(Locale.ROOT, "%.6f, %.6f", initialLat, initialLon))
    }

    val parsedPair = remember(rawText) {
        val parts = rawText.split(',', ' ', ';', '\t').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size >= 2) {
            val a = parts[0].toDoubleOrNull()
            val b = parts[1].toDoubleOrNull()
            if (a != null && b != null && a in -85.0..85.0 && b in -180.0..180.0) a to b else null
        } else null
    }

    DualModalDialog(
        engine = engine,
        show = show,
        title = s.mapManualInputAction,
        summary = s.mapManualInputSummary,
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    CoordSystem.WGS84 to "WGS-84",
                    CoordSystem.GCJ02 to "GCJ-02",
                    CoordSystem.BD09 to "BD-09",
                ).forEach { (crs, label) ->
                    DualActionButton(
                        engine = engine,
                        text = label,
                        primary = inputCrs == crs,
                        modifier = Modifier.weight(1f),
                        onClick = { inputCrs = crs },
                    )
                }
            }

            if (engine == UiEngine.MIUIX) {
                val st = rememberTextFieldState(initialText = rawText)
                LaunchedEffect(rawText) {
                    if (st.text.toString() != rawText) st.edit { replace(0, length, rawText) }
                }
                LaunchedEffect(st.text.toString()) {
                    val cur = st.text.toString()
                    if (cur != rawText) rawText = cur
                }
                GlassTextField(
                    state = st,
                    label = s.mapManualInputFieldHint,
                    useLabelAsPlaceholder = false,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OpuixTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = s.mapManualInputFieldShort,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.cancel,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss,
                )
                DualActionButton(
                    engine = engine,
                    text = s.confirm,
                    primary = true,
                    enabled = parsedPair != null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        parsedPair?.let { (lat, lon) ->
                            val wgs = MapCoords.toWgs84(lat, lon, inputCrs)
                            onApply(wgs.lat, wgs.lon)
                        }
                    },
                )
            }
        }
    }
}
