package com.example.game

import android.graphics.PointF
import kotlin.math.hypot

/**
 * High-level functional classification for Bubble Shooter powerups.
 */
enum class PowerUpCategory(val displayName: String) {
    EXPLOSIVE("Explosive Blast"),
    COLOR_MATCHER("Chromatic Matcher"),
    TACTICAL("Tactical Control")
}

/**
 * Defines the geometric and algorithmic behavior of each powerup on the hexagonal bubble grid.
 */
sealed class PowerUpEffectPattern {
    /**
     * Detonates in a circular radius around the impact cell, destroying all bubbles within range.
     */
    data class RadialBlast(
        val radiusMultiplier: Float = 4.5f,
        val baseScorePerBubble: Int = 130
    ) : PowerUpEffectPattern()

    /**
     * Launches a concentrated thermal beam that incinerates the target column and scorching adjacent slots.
     */
    data class ColumnInferno(
        val baseScorePerBubble: Int = 125
    ) : PowerUpEffectPattern()

    /**
     * Discharges a horizontal high-voltage arc across the impact row.
     */
    data class RowChainLightning(
        val baseScorePerBubble: Int = 125
    ) : PowerUpEffectPattern()

    /**
     * Universal wild-card color matcher: links with all adjacent bubble colors simultaneously
     * and pops every connected cluster of those colors.
     */
    data class ChromaticWildcard(
        val baseScorePerBubble: Int = 115,
        val multiColorBonus: Int = 250
    ) : PowerUpEffectPattern()

    /**
     * Harmonizes adjacent bubbles by transmuting them into the dominant neighboring color,
     * immediately triggering a cluster pop if 3+ matching bubbles are formed.
     */
    data class ChromaticConverter(
        val conversionScorePerBubble: Int = 60,
        val autoPopClusterThreshold: Int = 3
    ) : PowerUpEffectPattern()

    /**
     * Freezes the ceiling descent timer for a set number of shots and crystallizes the impact point.
     */
    data class CryoStasis(
        val freezeShots: Int = 3,
        val flatScoreBonus: Int = 350
    ) : PowerUpEffectPattern()
}

/**
 * Complete data specification for a powerup type, including visual tokens, economy cost,
 * surge charge threshold, and gameplay effect configuration.
 */
data class PowerUpSpec(
    val type: PowerUpType,
    val category: PowerUpCategory,
    val effectPattern: PowerUpEffectPattern,
    val tagline: String,
    val tacticalDescription: String,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val surgeChargeRequired: Int
)

/**
 * Immutable snapshot of the player's powerup inventory counts with helper operations.
 */
data class PowerUpInventoryState(
    val bombCount: Int = 3,
    val fireCount: Int = 2,
    val lightningCount: Int = 1,
    val rainbowCount: Int = 3,
    val freezeCount: Int = 2,
    val colorSwapCount: Int = 2
) {
    fun getCount(type: PowerUpType): Int = when (type) {
        PowerUpType.BOMB -> bombCount
        PowerUpType.FIRE -> fireCount
        PowerUpType.LIGHTNING -> lightningCount
        PowerUpType.RAINBOW -> rainbowCount
        PowerUpType.FREEZE -> freezeCount
        PowerUpType.COLOR_SWAP -> colorSwapCount
    }

    fun hasAvailable(type: PowerUpType): Boolean = getCount(type) > 0

    fun withDelta(type: PowerUpType, delta: Int): PowerUpInventoryState = when (type) {
        PowerUpType.BOMB -> copy(bombCount = (bombCount + delta).coerceAtLeast(0))
        PowerUpType.FIRE -> copy(fireCount = (fireCount + delta).coerceAtLeast(0))
        PowerUpType.LIGHTNING -> copy(lightningCount = (lightningCount + delta).coerceAtLeast(0))
        PowerUpType.RAINBOW -> copy(rainbowCount = (rainbowCount + delta).coerceAtLeast(0))
        PowerUpType.FREEZE -> copy(freezeCount = (freezeCount + delta).coerceAtLeast(0))
        PowerUpType.COLOR_SWAP -> copy(colorSwapCount = (colorSwapCount + delta).coerceAtLeast(0))
    }

    fun totalCount(): Int =
        bombCount + fireCount + lightningCount + rainbowCount + freezeCount + colorSwapCount
}

/**
 * Structured outcome of executing a powerup on the hexagonal board.
 */
data class PowerUpResolutionResult(
    val powerUpType: PowerUpType,
    val originRow: Int,
    val originCol: Int,
    val cellsToPop: List<BubbleCell>,
    val convertedCells: List<Pair<BubbleCell, BubbleColor>> = emptyList(),
    val distinctColorsMatched: Set<BubbleColor> = emptySet(),
    val scoreAwarded: Int,
    val freezeTurnsGranted: Int = 0,
    val screenShakeIntensity: Float = 12f,
    val popupHeadline: String
)

/**
 * Core domain engine for Power-Up specifications, target area prediction,
 * explosive blast calculation, and rainbow color-matching resolution.
 */
object PowerUpEngine {

    private val specs: Map<PowerUpType, PowerUpSpec> = mapOf(
        PowerUpType.BOMB to PowerUpSpec(
            type = PowerUpType.BOMB,
            category = PowerUpCategory.EXPLOSIVE,
            effectPattern = PowerUpEffectPattern.RadialBlast(radiusMultiplier = 4.5f, baseScorePerBubble = 130),
            tagline = "2-Ring Radial Blast",
            tacticalDescription = "Detonates on impact, shattering all bubbles within a 2-ring blast radius.",
            primaryColorHex = 0xFFFF4D4D,
            accentColorHex = 0xFFFF9933,
            surgeChargeRequired = 100
        ),
        PowerUpType.FIRE to PowerUpSpec(
            type = PowerUpType.FIRE,
            category = PowerUpCategory.EXPLOSIVE,
            effectPattern = PowerUpEffectPattern.ColumnInferno(baseScorePerBubble = 125),
            tagline = "Vertical Column Burn",
            tacticalDescription = "Incinerates every bubble in the target column straight to the ceiling.",
            primaryColorHex = 0xFFFF6B00,
            accentColorHex = 0xFFFFD700,
            surgeChargeRequired = 100
        ),
        PowerUpType.LIGHTNING to PowerUpSpec(
            type = PowerUpType.LIGHTNING,
            category = PowerUpCategory.EXPLOSIVE,
            effectPattern = PowerUpEffectPattern.RowChainLightning(baseScorePerBubble = 125),
            tagline = "Horizontal Row Strike",
            tacticalDescription = "Releases a high-voltage shockwave that clears the entire impact row.",
            primaryColorHex = 0xFF56CCF2,
            accentColorHex = 0xFFFFEB3B,
            surgeChargeRequired = 100
        ),
        PowerUpType.RAINBOW to PowerUpSpec(
            type = PowerUpType.RAINBOW,
            category = PowerUpCategory.COLOR_MATCHER,
            effectPattern = PowerUpEffectPattern.ChromaticWildcard(baseScorePerBubble = 115, multiColorBonus = 250),
            tagline = "Universal Color-Matcher",
            tacticalDescription = "Matches every adjacent bubble color at once, popping all connected color clusters.",
            primaryColorHex = 0xFF00FFCC,
            accentColorHex = 0xFFFF66CC,
            surgeChargeRequired = 85
        ),
        PowerUpType.FREEZE to PowerUpSpec(
            type = PowerUpType.FREEZE,
            category = PowerUpCategory.TACTICAL,
            effectPattern = PowerUpEffectPattern.CryoStasis(freezeShots = 3, flatScoreBonus = 350),
            tagline = "3-Shot Ceiling Lock",
            tacticalDescription = "Locks roof descent for 3 shots and shatters immediately adjacent frost targets.",
            primaryColorHex = 0xFF8BE2FF,
            accentColorHex = 0xFFFFFFFF,
            surgeChargeRequired = 80
        ),
        PowerUpType.COLOR_SWAP to PowerUpSpec(
            type = PowerUpType.COLOR_SWAP,
            category = PowerUpCategory.COLOR_MATCHER,
            effectPattern = PowerUpEffectPattern.ChromaticConverter(conversionScorePerBubble = 60, autoPopClusterThreshold = 3),
            tagline = "Chromatic Cluster Shift",
            tacticalDescription = "Converts surrounding bubbles into a single dominant color to force a cluster pop.",
            primaryColorHex = 0xFFD479FF,
            accentColorHex = 0xFF56CCF2,
            surgeChargeRequired = 75
        )
    )

    fun getSpec(type: PowerUpType): PowerUpSpec = specs.getValue(type)

    fun getAllSpecs(): List<PowerUpSpec> = PowerUpType.entries.map { getSpec(it) }

    /**
     * Predicts the exact coordinates `(row, col)` of existing grid cells that will be affected
     * if [powerUp] lands at `(targetRow, targetCol)`. Used for real-time aiming HUD preview.
     */
    fun predictAffectedCells(
        powerUp: PowerUpType,
        targetRow: Int,
        targetCol: Int,
        grid: Map<String, BubbleCell>,
        getCellCenter: (Int, Int) -> PointF,
        getNeighbors: (Int, Int) -> List<Pair<Int, Int>>,
        findConnectedCluster: (Int, Int, BubbleColor) -> List<BubbleCell>,
        bubbleRadius: Float
    ): Set<Pair<Int, Int>> {
        val affected = mutableSetOf<Pair<Int, Int>>()
        affected.add(Pair(targetRow, targetCol))

        when (val pattern = getSpec(powerUp).effectPattern) {
            is PowerUpEffectPattern.RadialBlast -> {
                val originCenter = getCellCenter(targetRow, targetCol)
                val maxDist = bubbleRadius * pattern.radiusMultiplier
                for (cell in grid.values) {
                    if (cell.color != null || cell.powerUp != null) {
                        val c = getCellCenter(cell.row, cell.col)
                        if (hypot((c.x - originCenter.x).toDouble(), (c.y - originCenter.y).toDouble()) < maxDist) {
                            affected.add(Pair(cell.row, cell.col))
                        }
                    }
                }
            }
            is PowerUpEffectPattern.ColumnInferno -> {
                for (cell in grid.values) {
                    if ((cell.color != null || cell.powerUp != null) && cell.col == targetCol) {
                        affected.add(Pair(cell.row, cell.col))
                    }
                }
            }
            is PowerUpEffectPattern.RowChainLightning -> {
                for (cell in grid.values) {
                    if ((cell.color != null || cell.powerUp != null) && cell.row == targetRow) {
                        affected.add(Pair(cell.row, cell.col))
                    }
                }
            }
            is PowerUpEffectPattern.ChromaticWildcard -> {
                val neighbors = getNeighbors(targetRow, targetCol)
                val adjacentColors = neighbors.mapNotNull { (nr, nc) ->
                    grid["${nr}_${nc}"]?.color
                }.toSet()

                for (color in adjacentColors) {
                    val cluster = findConnectedCluster(targetRow, targetCol, color)
                    cluster.forEach { affected.add(Pair(it.row, it.col)) }
                }
                // Also include any directly adjacent powerup bubbles
                neighbors.forEach { (nr, nc) ->
                    val cell = grid["${nr}_${nc}"]
                    if (cell?.powerUp != null) {
                        affected.add(Pair(nr, nc))
                    }
                }
            }
            is PowerUpEffectPattern.ChromaticConverter -> {
                val neighbors = getNeighbors(targetRow, targetCol)
                neighbors.forEach { (nr, nc) ->
                    val cell = grid["${nr}_${nc}"]
                    if (cell != null && (cell.color != null || cell.powerUp != null)) {
                        affected.add(Pair(nr, nc))
                    }
                }
            }
            is PowerUpEffectPattern.CryoStasis -> {
                val neighbors = getNeighbors(targetRow, targetCol)
                neighbors.forEach { (nr, nc) ->
                    val cell = grid["${nr}_${nc}"]
                    if (cell != null && (cell.color != null || cell.powerUp != null)) {
                        affected.add(Pair(nr, nc))
                    }
                }
            }
        }
        return affected
    }

    /**
     * Resolves the gameplay effect of [powerUp] at `(row, col)` on [grid], returning a
     * deterministic [PowerUpResolutionResult] with all cells to pop, color conversions,
     * score bonuses, and visual feedback intensity.
     */
    fun resolvePowerUpImpact(
        powerUp: PowerUpType,
        row: Int,
        col: Int,
        grid: Map<String, BubbleCell>,
        getCellCenter: (Int, Int) -> PointF,
        getNeighbors: (Int, Int) -> List<Pair<Int, Int>>,
        findConnectedCluster: (Int, Int, BubbleColor) -> List<BubbleCell>,
        bubbleRadius: Float
    ): PowerUpResolutionResult {
        val spec = getSpec(powerUp)
        val originCell = grid["${row}_${col}"] ?: BubbleCell(row, col)

        return when (val pattern = spec.effectPattern) {
            is PowerUpEffectPattern.RadialBlast -> {
                val targetCenter = getCellCenter(row, col)
                val maxDist = bubbleRadius * pattern.radiusMultiplier
                val cellsToPop = mutableListOf<BubbleCell>()

                for (cell in grid.values) {
                    if (cell.color != null || cell.powerUp != null) {
                        val center = getCellCenter(cell.row, cell.col)
                        if (hypot((center.x - targetCenter.x).toDouble(), (center.y - targetCenter.y).toDouble()) < maxDist) {
                            cellsToPop.add(cell)
                        }
                    }
                }
                if (cellsToPop.none { it.row == row && it.col == col }) {
                    cellsToPop.add(originCell)
                }
                val uniqueCells = cellsToPop.distinctBy { "${it.row}_${it.col}" }
                PowerUpResolutionResult(
                    powerUpType = powerUp,
                    originRow = row,
                    originCol = col,
                    cellsToPop = uniqueCells,
                    scoreAwarded = uniqueCells.size * pattern.baseScorePerBubble,
                    screenShakeIntensity = 18f,
                    popupHeadline = "💥 MEGA BLAST! (${uniqueCells.size})"
                )
            }

            is PowerUpEffectPattern.ColumnInferno -> {
                val cellsToPop = mutableListOf<BubbleCell>()
                for (cell in grid.values) {
                    if ((cell.color != null || cell.powerUp != null) && cell.col == col) {
                        cellsToPop.add(cell)
                    }
                }
                if (cellsToPop.none { it.row == row && it.col == col }) {
                    cellsToPop.add(originCell)
                }
                val uniqueCells = cellsToPop.distinctBy { "${it.row}_${it.col}" }
                PowerUpResolutionResult(
                    powerUpType = powerUp,
                    originRow = row,
                    originCol = col,
                    cellsToPop = uniqueCells,
                    scoreAwarded = uniqueCells.size * pattern.baseScorePerBubble,
                    screenShakeIntensity = 14f,
                    popupHeadline = "🔥 INFERNO COLUMN! (${uniqueCells.size})"
                )
            }

            is PowerUpEffectPattern.RowChainLightning -> {
                val cellsToPop = mutableListOf<BubbleCell>()
                for (cell in grid.values) {
                    if ((cell.color != null || cell.powerUp != null) && cell.row == row) {
                        cellsToPop.add(cell)
                    }
                }
                if (cellsToPop.none { it.row == row && it.col == col }) {
                    cellsToPop.add(originCell)
                }
                val uniqueCells = cellsToPop.distinctBy { "${it.row}_${it.col}" }
                PowerUpResolutionResult(
                    powerUpType = powerUp,
                    originRow = row,
                    originCol = col,
                    cellsToPop = uniqueCells,
                    scoreAwarded = uniqueCells.size * pattern.baseScorePerBubble,
                    screenShakeIntensity = 15f,
                    popupHeadline = "⚡ LIGHTNING ARC! (${uniqueCells.size})"
                )
            }

            is PowerUpEffectPattern.ChromaticWildcard -> {
                val neighbors = getNeighbors(row, col)
                val adjacentCells = neighbors.mapNotNull { grid["${it.first}_${it.second}"] }
                val matchedColors = adjacentCells.mapNotNull { it.color }.toSet()
                val cellsToPop = mutableListOf<BubbleCell>()
                cellsToPop.add(originCell)

                // Temporarily treat the origin cell as matching each neighboring color to traverse clusters
                for (color in matchedColors) {
                    val prevColor = originCell.color
                    originCell.color = color
                    val cluster = findConnectedCluster(row, col, color)
                    cellsToPop.addAll(cluster)
                    originCell.color = prevColor
                }

                // Also pop any directly adjacent special bubbles
                adjacentCells.filter { it.powerUp != null }.forEach { cellsToPop.add(it) }

                val uniqueCells = cellsToPop.distinctBy { "${it.row}_${it.col}" }
                val multiColorBonus = if (matchedColors.size >= 2) matchedColors.size * pattern.multiColorBonus else 0
                val totalScore = uniqueCells.size * pattern.baseScorePerBubble + multiColorBonus

                PowerUpResolutionResult(
                    powerUpType = powerUp,
                    originRow = row,
                    originCol = col,
                    cellsToPop = uniqueCells,
                    distinctColorsMatched = matchedColors,
                    scoreAwarded = totalScore,
                    screenShakeIntensity = 13f,
                    popupHeadline = if (matchedColors.size >= 2) {
                        "🌈 PRISM MATCH x${matchedColors.size} COLORS!"
                    } else {
                        "🌈 RAINBOW MATCH!"
                    }
                )
            }

            is PowerUpEffectPattern.ChromaticConverter -> {
                val neighbors = getNeighbors(row, col)
                val adjacentCells = neighbors.mapNotNull { grid["${it.first}_${it.second}"] }
                // Pick the most frequent color among neighbors so the conversion maximizes cluster size
                val dominantColor = adjacentCells
                    .mapNotNull { it.color }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: BubbleColor.random()

                val conversions = mutableListOf<Pair<BubbleCell, BubbleColor>>()
                adjacentCells.forEach { cell ->
                    if (cell.color != null) {
                        cell.color = dominantColor
                        conversions.add(Pair(cell, dominantColor))
                    }
                }
                originCell.color = dominantColor

                val cluster = findConnectedCluster(row, col, dominantColor).distinctBy { "${it.row}_${it.col}" }
                val cellsToPop = if (cluster.size >= pattern.autoPopClusterThreshold) {
                    cluster
                } else {
                    listOf(originCell)
                }

                val score = conversions.size * pattern.conversionScorePerBubble + cellsToPop.size * 90
                PowerUpResolutionResult(
                    powerUpType = powerUp,
                    originRow = row,
                    originCol = col,
                    cellsToPop = cellsToPop,
                    convertedCells = conversions,
                    distinctColorsMatched = setOf(dominantColor),
                    scoreAwarded = score,
                    screenShakeIntensity = 11f,
                    popupHeadline = "🔄 COLOR SHIFT: ${dominantColor.displayName.uppercase()}!"
                )
            }

            is PowerUpEffectPattern.CryoStasis -> {
                // Frost crystallizes the impact bubble and any directly adjacent bubbles in row >= 7 (danger zone relief)
                val neighbors = getNeighbors(row, col)
                val frostPopped = mutableListOf(originCell)
                neighbors.mapNotNull { grid["${it.first}_${it.second}"] }
                    .filter { (it.color != null || it.powerUp != null) && it.row >= 6 }
                    .forEach { frostPopped.add(it) }

                val uniqueCells = frostPopped.distinctBy { "${it.row}_${it.col}" }
                PowerUpResolutionResult(
                    powerUpType = powerUp,
                    originRow = row,
                    originCol = col,
                    cellsToPop = uniqueCells,
                    scoreAwarded = pattern.flatScoreBonus + (uniqueCells.size - 1) * 100,
                    freezeTurnsGranted = pattern.freezeShots,
                    screenShakeIntensity = 9f,
                    popupHeadline = "❄️ CRYO LOCK (+${pattern.freezeShots} SHOTS)"
                )
            }
        }
    }

    /**
     * Selects a weighted reward powerup when the player fills the in-game Power Surge bar
     * through consecutive pops and combo drops.
     */
    fun rollSurgeRewardPowerUp(levelId: Int, random: kotlin.random.Random = kotlin.random.Random): PowerUpType {
        // Favor Explosive Bubbles and Rainbow Color-Matchers as core gameplay enhancers
        val pool = if (levelId >= 5) {
            listOf(
                PowerUpType.BOMB,
                PowerUpType.RAINBOW,
                PowerUpType.BOMB,
                PowerUpType.RAINBOW,
                PowerUpType.FIRE,
                PowerUpType.LIGHTNING,
                PowerUpType.COLOR_SWAP,
                PowerUpType.FREEZE
            )
        } else {
            listOf(
                PowerUpType.BOMB,
                PowerUpType.RAINBOW,
                PowerUpType.COLOR_SWAP,
                PowerUpType.FIRE
            )
        }
        return pool.random(random)
    }
}
