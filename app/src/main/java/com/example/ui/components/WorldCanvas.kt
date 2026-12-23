package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveVisualEffect
import com.example.model.BiomeType
import com.example.model.CreatureSpecies
import com.example.model.NaturalEventType
import com.example.model.StructureType
import com.example.model.ToolCategory
import com.example.model.WorldState
import com.example.model.WorldTile
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasSurfaceHigh
import com.example.ui.theme.CalmJade
import com.example.ui.theme.DeepPine
import com.example.ui.theme.DesertOchre
import com.example.ui.theme.EmberTerracotta
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MountainSlate
import com.example.ui.theme.OceanDepth
import com.example.ui.theme.PlainSage
import com.example.ui.theme.RiverAzure
import com.example.ui.theme.SnowPeak
import com.example.ui.theme.SunlitMeadow
import com.example.ui.theme.VerdantMoss
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun WorldCanvas(
    world: WorldState,
    selectedCategory: ToolCategory,
    effects: List<ActiveVisualEffect>,
    onTapGrid: (gridX: Float, gridY: Float) -> Unit,
    onPaintGrid: (gridX: Float, gridY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "world_life")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "anim_phase"
    )

    var zoom by remember(world.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(world.id) { mutableStateOf(Offset.Zero) }

    val civColorMap = remember(world.civilizations) {
        world.civilizations.associate { it.id to Color(it.bannerColorHex) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A2F38), Color(0xFF0C151B))
                )
            )
    ) {
        val boxW = constraints.maxWidth.toFloat()
        val boxH = constraints.maxHeight.toFloat()
        val horizontalPad = 24f
        val topPad = 20f
        val bottomToolbarReserve = with(androidx.compose.ui.platform.LocalDensity.current) { 126.dp.toPx() }
        val usableH = (boxH - topPad - bottomToolbarReserve).coerceAtLeast(120f)
        val baseTileSize = min(
            (boxW - horizontalPad * 2) / world.cols,
            usableH / world.rows
        ).coerceAtLeast(8f)

        val tileSize = baseTileSize * zoom
        val mapW = tileSize * world.cols
        val mapH = tileSize * world.rows
        val originX = (boxW - mapW) / 2f + panOffset.x
        val originY = topPad + (usableH - mapH) / 2f + panOffset.y

        fun screenToGrid(pos: Offset): Offset {
            return Offset(
                (pos.x - originX) / tileSize,
                (pos.y - originY) / tileSize
            )
        }

        val isTerrainPaintMode = selectedCategory == ToolCategory.TERRAIN

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("world_simulation_canvas")
                .pointerInput(world.id, isTerrainPaintMode, originX, originY, tileSize) {
                    detectTapGestures { offset ->
                        val g = screenToGrid(offset)
                        if (g.x in 0f..world.cols.toFloat() && g.y in 0f..world.rows.toFloat()) {
                            onTapGrid(g.x, g.y)
                        }
                    }
                }
                .pointerInput(world.id, isTerrainPaintMode, originX, originY, tileSize) {
                    if (isTerrainPaintMode) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val g = screenToGrid(change.position)
                            if (g.x in 0f..world.cols.toFloat() && g.y in 0f..world.rows.toFloat()) {
                                onPaintGrid(g.x, g.y)
                            }
                        }
                    } else {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(0.8f, 3.2f)
                            val maxPanX = (boxW * 0.65f) * zoom
                            val maxPanY = (boxH * 0.65f) * zoom
                            panOffset = Offset(
                                (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                            )
                        }
                    }
                }
        ) {
            val now = System.currentTimeMillis()
            val quakeEffect = effects.firstOrNull { it.type == NaturalEventType.EARTHQUAKE }
            val shakeOffset = if (quakeEffect != null) {
                val progress = ((now - quakeEffect.startedAtMs) / quakeEffect.durationMs.toFloat()).coerceIn(0f, 1f)
                val amp = (1f - progress) * 14f
                Offset(sin(now * 0.08f) * amp, cos(now * 0.11f) * amp)
            } else Offset.Zero

            val ox = originX + shakeOffset.x
            val oy = originY + shakeOffset.y

            // Outer cartographic halo & frame beneath the miniature world
            drawRoundRect(
                color = Color(0xFF070C10).copy(alpha = 0.65f),
                topLeft = Offset(ox - 10f, oy + 12f),
                size = Size(mapW + 20f, mapH + 14f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawRoundRect(
                color = AntiqueGold.copy(alpha = 0.28f),
                topLeft = Offset(ox - 4f, oy - 4f),
                size = Size(mapW + 8f, mapH + 8f),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 2.4f)
            )

            // 1. Draw base terrain tiles
            for (tile in world.tiles) {
                val tx = ox + tile.x * tileSize
                val ty = oy + tile.y * tileSize
                drawTerrainTile(tile, tx, ty, tileSize, animPhase)
            }

            // 2. Subtle territory washes & crisp faction borders
            for (tile in world.tiles) {
                val owner = tile.ownerCivId ?: continue
                val color = civColorMap[owner] ?: AntiqueGold
                val tx = ox + tile.x * tileSize
                val ty = oy + tile.y * tileSize
                drawRect(
                    color = color.copy(alpha = 0.20f),
                    topLeft = Offset(tx, ty),
                    size = Size(tileSize + 0.5f, tileSize + 0.5f)
                )
                val strokeW = (tileSize * 0.09f).coerceAtLeast(1.8f)
                if (world.tileAt(tile.x, tile.y - 1)?.ownerCivId != owner) {
                    drawLine(color.copy(alpha = 0.9f), Offset(tx, ty), Offset(tx + tileSize, ty), strokeW)
                }
                if (world.tileAt(tile.x, tile.y + 1)?.ownerCivId != owner) {
                    drawLine(color.copy(alpha = 0.9f), Offset(tx, ty + tileSize), Offset(tx + tileSize, ty + tileSize), strokeW)
                }
                if (world.tileAt(tile.x - 1, tile.y)?.ownerCivId != owner) {
                    drawLine(color.copy(alpha = 0.9f), Offset(tx, ty), Offset(tx, ty + tileSize), strokeW)
                }
                if (world.tileAt(tile.x + 1, tile.y)?.ownerCivId != owner) {
                    drawLine(color.copy(alpha = 0.9f), Offset(tx + tileSize, ty), Offset(tx + tileSize, ty + tileSize), strokeW)
                }
            }

            // 3. Mountains, snow peaks, forests, wildfires & structures
            for (tile in world.tiles) {
                val tx = ox + tile.x * tileSize
                val ty = oy + tile.y * tileSize
                val biome = tile.biomeType()
                when (biome) {
                    BiomeType.MOUNTAIN -> drawMountain(tx, ty, tileSize, snowCapped = false)
                    BiomeType.SNOW_PEAK -> drawMountain(tx, ty, tileSize, snowCapped = true)
                    BiomeType.FOREST -> if (tile.structureType() == StructureType.NONE) {
                        drawForest(tx, ty, tileSize, tile.treeDensity, animPhase, tile.x + tile.y)
                    }
                    else -> Unit
                }

                if (tile.burnTimer > 0f) {
                    val pulse = 0.65f + 0.35f * sin(animPhase * 4f + tile.x)
                    drawCircle(
                        color = Color(0xFFFF8A33).copy(alpha = 0.65f * pulse),
                        radius = tileSize * 0.42f * pulse,
                        center = Offset(tx + tileSize * 0.5f, ty + tileSize * 0.5f)
                    )
                    drawCircle(
                        color = Color(0xFFFFDD66).copy(alpha = 0.85f),
                        radius = tileSize * 0.16f,
                        center = Offset(tx + tileSize * 0.5f, ty + tileSize * 0.45f)
                    )
                }

                val st = tile.structureType()
                if (st != StructureType.NONE) {
                    val bannerColor = tile.ownerCivId?.let { civColorMap[it] } ?: AntiqueGold
                    drawStructure(st, tx, ty, tileSize, bannerColor, animPhase)
                }
            }

            // 4. Ground creatures (Deer, Wolves)
            for (c in world.creatures) {
                val sp = c.speciesType()
                if (sp == CreatureSpecies.EAGLE) continue
                val cx = ox + (c.x + 0.5f) * tileSize + sin(animPhase + c.age) * (tileSize * 0.05f)
                val cy = oy + (c.y + 0.5f) * tileSize + cos(animPhase * 0.8f + c.age) * (tileSize * 0.04f)
                if (sp == CreatureSpecies.DEER) {
                    // Warm golden-chestnut stag marker
                    drawCircle(Color(0x44000000), tileSize * 0.17f, Offset(cx, cy + tileSize * 0.06f))
                    drawCircle(Color(0xFFE0B478), tileSize * 0.15f, Offset(cx, cy))
                    drawCircle(IvoryParchment, tileSize * 0.06f, Offset(cx + tileSize * 0.08f, cy - tileSize * 0.08f))
                } else {
                    // Wolf pack prowler
                    drawCircle(Color(0x55000000), tileSize * 0.18f, Offset(cx, cy + tileSize * 0.06f))
                    drawCircle(Color(0xFF8EA1B0), tileSize * 0.16f, Offset(cx, cy))
                    drawCircle(Color(0xFF394752), tileSize * 0.07f, Offset(cx, cy - tileSize * 0.03f))
                }
            }

            // 5. Walking Humans with faction mantle & gentle golden halo
            for (h in world.humans) {
                val color = civColorMap[h.civId] ?: IvoryParchment
                val hx = ox + (h.x + 0.5f) * tileSize + sin(animPhase * 1.4f + h.age) * (tileSize * 0.06f)
                val hy = oy + (h.y + 0.5f) * tileSize + cos(animPhase * 1.2f + h.age) * (tileSize * 0.05f)
                if (h.devotion > 65f) {
                    drawCircle(AntiqueGold.copy(alpha = 0.25f), tileSize * 0.29f, Offset(hx, hy))
                }
                drawCircle(Color(0x66000000), tileSize * 0.17f, Offset(hx, hy + tileSize * 0.08f))
                drawCircle(color, tileSize * 0.16f, Offset(hx, hy))
                drawCircle(IvoryParchment, tileSize * 0.085f, Offset(hx, hy - tileSize * 0.11f))
            }

            // 6. Soaring Eagles above the landscape
            for (c in world.creatures) {
                if (c.speciesType() != CreatureSpecies.EAGLE) continue
                val ex = ox + (c.x + 0.5f) * tileSize + sin(animPhase * 0.9f + c.age) * tileSize * 0.65f
                val ey = oy + (c.y + 0.5f) * tileSize + cos(animPhase * 0.7f + c.age) * tileSize * 0.4f
                val wing = tileSize * 0.22f
                val flap = sin(animPhase * 4.5f + c.age) * tileSize * 0.08f
                // Soft ground shadow
                drawCircle(Color(0x33000000), tileSize * 0.12f, Offset(ex + 5f, ey + 9f))
                val bird = Path().apply {
                    moveTo(ex - wing, ey + flap)
                    quadraticTo(ex - wing * 0.35f, ey - tileSize * 0.13f, ex, ey)
                    quadraticTo(ex + wing * 0.35f, ey - tileSize * 0.13f, ex + wing, ey + flap)
                }
                drawPath(bird, color = AntiqueGold, style = Stroke(width = (tileSize * 0.09f).coerceAtLeast(2f)))
            }

            // 7. Active natural event visual effects
            for (fx in effects) {
                val progress = ((now - fx.startedAtMs) / fx.durationMs.toFloat()).coerceIn(0f, 1f)
                val alpha = (1f - progress).coerceIn(0f, 1f)
                val cx = ox + fx.centerX * tileSize
                val cy = oy + fx.centerY * tileSize
                when (fx.type) {
                    NaturalEventType.RAIN -> {
                        // Cloud shadow wash + falling silver raindrops
                        drawCircle(Color(0xFF1A3A4F).copy(alpha = 0.35f * alpha), tileSize * 4.5f, Offset(cx, cy))
                        for (i in 0..22) {
                            val rx = cx + sin(i * 19.3f) * tileSize * 4.1f
                            val ry = cy + cos(i * 7.7f) * tileSize * 3.8f + ((progress * 140f + i * 23f) % 60f) - 30f
                            drawLine(
                                color = Color(0xFFAADDF5).copy(alpha = 0.72f * alpha),
                                start = Offset(rx, ry),
                                end = Offset(rx - 6f, ry + 18f),
                                strokeWidth = 2.2f
                            )
                        }
                    }
                    NaturalEventType.BLESSING -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(AntiqueGold.copy(alpha = 0.6f * alpha), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = tileSize * (2f + progress * 4.5f)
                            ),
                            center = Offset(cx, cy),
                            radius = tileSize * (2f + progress * 4.5f)
                        )
                        drawCircle(
                            color = AntiqueGold.copy(alpha = 0.85f * alpha),
                            center = Offset(cx, cy),
                            radius = tileSize * (1f + progress * 4.8f),
                            style = Stroke(width = 4f * alpha)
                        )
                    }
                    NaturalEventType.EARTHQUAKE -> {
                        drawCircle(
                            color = EmberTerracotta.copy(alpha = 0.78f * alpha),
                            center = Offset(cx, cy),
                            radius = tileSize * (0.8f + progress * 3.8f),
                            style = Stroke(width = 5f * alpha)
                        )
                    }
                    NaturalEventType.METEOR -> {
                        drawCircle(
                            color = Color(0xFFFFD07A).copy(alpha = 0.85f * alpha),
                            center = Offset(cx, cy),
                            radius = tileSize * (0.5f + progress * 3.2f)
                        )
                        drawCircle(
                            color = EmberTerracotta.copy(alpha = 0.9f * alpha),
                            center = Offset(cx, cy),
                            radius = tileSize * (0.9f + progress * 4.4f),
                            style = Stroke(width = 6f * alpha)
                        )
                    }
                    NaturalEventType.WILDFIRE -> {
                        drawCircle(
                            color = Color(0xFFFF6D33).copy(alpha = 0.45f * alpha),
                            center = Offset(cx, cy),
                            radius = tileSize * (1.8f + progress * 2.5f)
                        )
                    }
                    NaturalEventType.PEACE_HARMONY -> {
                        drawCircle(
                            color = CalmJade.copy(alpha = 0.75f * alpha),
                            center = Offset(ox + mapW / 2f, oy + mapH / 2f),
                            radius = min(mapW, mapH) * (0.15f + progress * 0.75f),
                            style = Stroke(width = 5f * alpha)
                        )
                    }
                }
            }
        }

        // Recenter Map button when panned or zoomed
        if (zoom != 1f || panOffset != Offset.Zero) {
            SmallFloatingActionButton(
                onClick = {
                    zoom = 1f
                    panOffset = Offset.Zero
                },
                shape = CircleShape,
                containerColor = AtlasSurfaceHigh.copy(alpha = 0.92f),
                contentColor = AntiqueGold,
                elevation = FloatingActionButtonDefaults.elevation(2.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .testTag("recenter_map_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = stringResource(R.string.cd_recenter_map)
                )
            }
        }
    }
}

private fun DrawScope.drawTerrainTile(
    tile: WorldTile,
    tx: Float,
    ty: Float,
    s: Float,
    phase: Float
) {
    val biome = tile.biomeType()
    val baseColor = when (biome) {
        BiomeType.DEEP_WATER -> OceanDepth
        BiomeType.RIVER -> RiverAzure
        BiomeType.PLAINS -> if (tile.moisture > 0.55f) Color(0xFF81B26D) else PlainSage
        BiomeType.FERTILE_MEADOW -> SunlitMeadow
        BiomeType.FOREST -> Color(0xFF478C5D)
        BiomeType.DESERT -> DesertOchre
        BiomeType.MOUNTAIN -> Color(0xFF6B7D86)
        BiomeType.SNOW_PEAK -> Color(0xFF8C9FA9)
    }

    drawRect(
        color = baseColor,
        topLeft = Offset(tx, ty),
        size = Size(s + 0.6f, s + 0.6f)
    )

    // Subtle organic surface detail
    when (biome) {
        BiomeType.RIVER, BiomeType.DEEP_WATER -> {
            val shimmer = sin(phase + tile.x * 0.9f + tile.y * 0.7f) * 0.5f + 0.5f
            if (shimmer > 0.58f) {
                drawLine(
                    color = Color.White.copy(alpha = if (biome == BiomeType.RIVER) 0.35f else 0.16f),
                    start = Offset(tx + s * 0.18f, ty + s * 0.5f),
                    end = Offset(tx + s * 0.78f, ty + s * 0.5f),
                    strokeWidth = (s * 0.08f).coerceAtLeast(1.2f)
                )
            }
        }
        BiomeType.DESERT -> {
            drawLine(
                color = Color(0xFFC09352).copy(alpha = 0.5f),
                start = Offset(tx + s * 0.15f, ty + s * 0.62f),
                end = Offset(tx + s * 0.85f, ty + s * 0.45f),
                strokeWidth = (s * 0.06f).coerceAtLeast(1f)
            )
        }
        BiomeType.FERTILE_MEADOW -> {
            drawCircle(
                color = Color(0xFF9CD47E).copy(alpha = 0.45f),
                radius = s * 0.14f,
                center = Offset(tx + s * 0.32f, ty + s * 0.36f)
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawMountain(tx: Float, ty: Float, s: Float, snowCapped: Boolean) {
    // Shadow base
    val path = Path().apply {
        moveTo(tx + s * 0.08f, ty + s * 0.92f)
        lineTo(tx + s * 0.5f, ty + s * 0.12f)
        lineTo(tx + s * 0.92f, ty + s * 0.92f)
        close()
    }
    drawPath(path, color = if (snowCapped) Color(0xFF5D707B) else MountainSlate)

    // Shaded eastern slope
    val slope = Path().apply {
        moveTo(tx + s * 0.5f, ty + s * 0.12f)
        lineTo(tx + s * 0.92f, ty + s * 0.92f)
        lineTo(tx + s * 0.54f, ty + s * 0.92f)
        close()
    }
    drawPath(slope, color = Color(0xFF3F4E57).copy(alpha = 0.55f))

    if (snowCapped) {
        val cap = Path().apply {
            moveTo(tx + s * 0.5f, ty + s * 0.12f)
            lineTo(tx + s * 0.31f, ty + s * 0.46f)
            lineTo(tx + s * 0.48f, ty + s * 0.39f)
            lineTo(tx + s * 0.69f, ty + s * 0.46f)
            close()
        }
        drawPath(cap, color = SnowPeak)
    }
}

private fun DrawScope.drawForest(tx: Float, ty: Float, s: Float, density: Float, phase: Float, seed: Int) {
    val sway = sin(phase * 0.7f + seed * 0.8f) * (s * 0.03f)
    drawCircle(DeepPine, radius = s * 0.25f, center = Offset(tx + s * 0.32f + sway, ty + s * 0.6f))
    drawCircle(VerdantMoss, radius = s * 0.23f, center = Offset(tx + s * 0.67f + sway, ty + s * 0.55f))
    if (density > 0.55f) {
        drawCircle(Color(0xFF215235), radius = s * 0.26f, center = Offset(tx + s * 0.5f + sway, ty + s * 0.36f))
        drawCircle(Color(0xFF5FC47A).copy(alpha = 0.75f), radius = s * 0.12f, center = Offset(tx + s * 0.45f + sway, ty + s * 0.3f))
    }
}

private fun DrawScope.drawStructure(
    type: StructureType,
    tx: Float,
    ty: Float,
    s: Float,
    bannerColor: Color,
    phase: Float
) {
    when (type) {
        StructureType.FARM -> {
            drawRoundRect(
                color = Color(0xFFD8BA66),
                topLeft = Offset(tx + s * 0.16f, ty + s * 0.22f),
                size = Size(s * 0.68f, s * 0.56f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            for (i in 1..2) {
                val ly = ty + s * (0.22f + i * 0.18f)
                drawLine(Color(0xFF9E7B34), Offset(tx + s * 0.2f, ly), Offset(tx + s * 0.8f, ly), 1.6f)
            }
        }
        StructureType.VILLAGE -> {
            drawRect(IvoryParchment, Offset(tx + s * 0.24f, ty + s * 0.44f), Size(s * 0.52f, s * 0.4f))
            val roof = Path().apply {
                moveTo(tx + s * 0.16f, ty + s * 0.46f)
                lineTo(tx + s * 0.5f, ty + s * 0.2f)
                lineTo(tx + s * 0.84f, ty + s * 0.46f)
                close()
            }
            drawPath(roof, bannerColor)
            drawCircle(Color(0xFFFFD875), s * 0.08f, Offset(tx + s * 0.5f, ty + s * 0.66f))
        }
        StructureType.TOWN -> {
            drawRect(IvoryParchment, Offset(tx + s * 0.16f, ty + s * 0.38f), Size(s * 0.68f, s * 0.48f))
            drawRect(bannerColor, Offset(tx + s * 0.38f, ty + s * 0.18f), Size(s * 0.24f, s * 0.48f))
            drawCircle(Color(0xFFFFDF88), s * 0.09f, Offset(tx + s * 0.5f, ty + s * 0.68f))
        }
        StructureType.CITADEL -> {
            drawRect(IvoryParchment, Offset(tx + s * 0.14f, ty + s * 0.34f), Size(s * 0.72f, s * 0.54f))
            val spire = Path().apply {
                moveTo(tx + s * 0.3f, ty + s * 0.34f)
                lineTo(tx + s * 0.5f, ty + s * 0.06f)
                lineTo(tx + s * 0.7f, ty + s * 0.34f)
                close()
            }
            drawPath(spire, bannerColor)
            drawCircle(AntiqueGold, s * 0.09f, Offset(tx + s * 0.5f, ty + s * 0.12f))
        }
        StructureType.SHRINE -> {
            val glow = 0.22f + 0.18f * sin(phase * 1.8f)
            drawCircle(AntiqueGold.copy(alpha = glow), s * 0.52f, Offset(tx + s * 0.5f, ty + s * 0.5f))
            drawCircle(AntiqueGold, s * 0.28f, Offset(tx + s * 0.5f, ty + s * 0.52f))
            drawCircle(IvoryParchment, s * 0.13f, Offset(tx + s * 0.5f, ty + s * 0.45f))
        }
        StructureType.NONE -> Unit
    }
}
