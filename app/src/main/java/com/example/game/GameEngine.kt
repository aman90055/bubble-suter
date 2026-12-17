package com.example.game

import android.graphics.PointF
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.*
import kotlin.random.Random

enum class BubbleColor(val value: Char, val displayName: String, val hexColor: Long) {
    RED('R', "Flaming Red", 0xFFFF3E3E),
    BLUE('B', "Ocean Blue", 0xFF2F80ED),
    GREEN('G', "Forest Green", 0xFF27AE60),
    YELLOW('Y', "Sunny Yellow", 0xFFF2C94C),
    PURPLE('P', "Royal Purple", 0xFF9B51E0),
    ORANGE('O', "Neon Orange", 0xFFF2994A);

    companion object {
        fun fromChar(char: Char): BubbleColor? = entries.find { it.value == char }
        fun random(random: Random = Random): BubbleColor = entries.random(random)
    }
}

enum class PowerUpType(val code: Char, val displayName: String, val icon: String, val costCoins: Int) {
    BOMB('X', "Bomb Bubble", "💣", 150),
    FIRE('F', "Fire Bubble", "🔥", 200),
    LIGHTNING('L', "Lightning Strike", "⚡", 250),
    RAINBOW('W', "Rainbow Bubble", "🌈", 180),
    FREEZE('I', "Freeze Frost", "❄️", 150),
    COLOR_SWAP('S', "Color Swap", "🔄", 120);

    val spec: PowerUpSpec
        get() = PowerUpEngine.getSpec(this)

    val category: PowerUpCategory
        get() = spec.category

    companion object {
        fun fromChar(char: Char): PowerUpType? = entries.find { it.code == char }
    }
}

data class BubbleCell(
    val row: Int,
    val col: Int,
    var color: BubbleColor? = null,
    var powerUp: PowerUpType? = null,
    var isPopping: Boolean = false,
    var popScale: Float = 1.0f,
    var isFalling: Boolean = false,
    var fallY: Float = 0.0f,
    var fallX: Float = 0.0f,
    var z: Float = 0.0f,
    var vz: Float = 0.0f,
    var rotationAngle: Float = 0.0f,
    var fallVX: Float = 0.0f,
    val id: String = "${row}_${col}_${Random.nextInt(1000000)}"
)

data class Particle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val color: Long,
    var size: Float,
    var alpha: Float = 1.0f,
    var life: Int = 30 // Frames to live
)

data class ScorePopup(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Long,
    var age: Int = 0,
    val maxAge: Int = 45
)

class GameEngine(
    val gameId: String,
    val requiredScore: Int,
    val initialMap: String,
    val onGameCompleted: (score: Int, stars: Int, coinsEarned: Int) -> Unit,
    val onGameOver: (finalScore: Int) -> Unit,
    val levelId: Int = 1,
    val difficulty: String = "Easy",
    val onPowerUpEarned: ((PowerUpType) -> Unit)? = null
) {
    companion object {
        const val BOARD_WIDTH = 340f
        const val BOARD_HEIGHT = 440f
        const val BUBBLE_RADIUS = 18f
        const val ROW_HEIGHT = 31f // 18 * sqrt(3) ~= 31.1f for hexagonal stacking
        const val MAX_ROWS = 10
        const val LAUNCHER_X = 170f
        const val LAUNCHER_Y = 410f
    }

    // Grid representing values
    var grid = mutableStateMapOf<String, BubbleCell>()

    // Drag, Aim and Screen Shake states
    var isDraggingToAim = mutableStateOf(false)
    var shakeIntensity = mutableStateOf(0f)

    fun triggerScreenShake(intensity: Float = 12f) {
        shakeIntensity.value = intensity
    }

    // Grid descent properties for dynamic arcade difficulty scaling
    var descentTimerMillis = mutableStateOf(0f)
    val maxDescentCooldownMillis: Float
        get() {
            // Level 1: 30s. Decreases by 0.3s per level, down to 10s minimum.
            val seconds = (30f - levelId * 0.3f).coerceAtLeast(10f)
            return seconds * 1000f
        }
    var descentProgressFraction = mutableStateOf(1f) // value from 0f to 1f for the progress bar

    // Current projectile bubble
    var projectileColor = mutableStateOf<BubbleColor?>(BubbleColor.random())
    var projectilePowerUp = mutableStateOf<PowerUpType?>(null)
    var nextProjectileColor = mutableStateOf(BubbleColor.random())
    var nextProjectilePowerUp = mutableStateOf<PowerUpType?>(null)

    // Ball firing coordinates and state
    var isBallFlying = mutableStateOf(false)
    var ballX = mutableStateOf(LAUNCHER_X)
    var ballY = mutableStateOf(LAUNCHER_Y)
    var ballVX = mutableStateOf(0f)
    var ballVY = mutableStateOf(0f)
    var ballZ = mutableStateOf(0f)
    var ballFlightTicks = mutableStateOf(0f)

    // Aim Line prediction coordinates
    var aimAngle = mutableStateOf(-PI.toFloat() / 2) // default pointing up
    var predictionPoints = mutableStateOf<List<PointF>>(emptyList())
    var predictionTargetCell = mutableStateOf<Pair<Int, Int>?>(null)
    var predictedPowerUpCells = mutableStateOf<Set<Pair<Int, Int>>>(emptySet())

    // Particle and Popup indicators
    var particles = mutableStateListOf<Particle>()
    var scorePopups = mutableStateListOf<ScorePopup>()

    // Score counters & Power Surge charge state
    var currentScore = mutableStateOf(0)
    var remainingBalls = mutableStateOf(30)
    var movesMade = mutableStateOf(0)
    var comboCount = mutableStateOf(0)
    var activeFreezeTurns = mutableStateOf(0)
    var powerSurgeCharge = mutableStateOf(0f) // 0f to 100f charge bar for earning dynamic powerups

    var bubblesPoppedInSession = mutableStateOf(0)
    var rapidComboMultiplier = mutableStateOf(1)
    var rapidComboTimer = mutableStateOf(0f)

    init {
        loadMap(initialMap)
        recalculatePrediction()
    }

    fun loadMap(mapStr: String) {
        grid.clear()
        // Format of mapStr is up to 10 * 8 = 80 characters.
        // Row 0, 2, 4... have 8 columns
        // Row 1, 3, 5... have 7 columns (we leave column 7 empty but still kept in cell data array)
        var charIdx = 0
        for (row in 0 until MAX_ROWS) {
            val colsCount = if (row % 2 == 0) 8 else 7
            for (col in 0 until colsCount) {
                if (charIdx < mapStr.length) {
                    val code = mapStr[charIdx]
                    val bubbleCell = BubbleCell(row, col)
                    val color = BubbleColor.fromChar(code)
                    if (color != null) {
                        bubbleCell.color = color
                    } else {
                        val power = PowerUpType.fromChar(code)
                        if (power != null) {
                            bubbleCell.powerUp = power
                        }
                    }
                    grid["${row}_${col}"] = bubbleCell
                    charIdx++
                }
            }
            // Skip characters for col 7 if odd row (should not occur if map is built correctly)
            if (row % 2 == 1 && charIdx < mapStr.length && charIdx % 8 == 7) {
                charIdx++
            }
        }
    }

    fun serializeGrid(): String {
        val sb = StringBuilder()
        for (row in 0 until MAX_ROWS) {
            val colsCount = if (row % 2 == 0) 8 else 7
            for (col in 0 until colsCount) {
                val cell = grid["${row}_${col}"]
                val charCode = when {
                    cell == null -> '.'
                    cell.color != null -> cell.color!!.value
                    cell.powerUp != null -> cell.powerUp!!.code
                    else -> '.'
                }
                sb.append(charCode)
            }
        }
        return sb.toString()
    }

    fun getCellCenter(row: Int, col: Int): PointF {
        val y = row * ROW_HEIGHT + BUBBLE_RADIUS + 15f
        val x = if (row % 2 == 0) {
            col * 2 * BUBBLE_RADIUS + BUBBLE_RADIUS + 10f
        } else {
            col * 2 * BUBBLE_RADIUS + 2 * BUBBLE_RADIUS + 10f
        }
        return PointF(x, y)
    }

    // Set aim angle based on user tap/drag
    fun setAimTarget(tx: Float, ty: Float) {
        if (isBallFlying.value) return
        val dx = tx - LAUNCHER_X
        val dy = ty - LAUNCHER_Y
        var angle = atan2(dy, dx)
        // Clamp launcher angle to prevent shooting downwards/horizontally
        angle = angle.coerceIn(-PI.toFloat() + 0.2f, -0.2f)
        aimAngle.value = angle
        recalculatePrediction()
    }

    // Trigger bubble firing
    fun fireBubble() {
        if (isBallFlying.value || remainingBalls.value <= 0) return
        val speed = 15f
        ballVX.value = cos(aimAngle.value) * speed
        ballVY.value = sin(aimAngle.value) * speed
        ballX.value = LAUNCHER_X
        ballY.value = LAUNCHER_Y
        ballZ.value = 0f
        ballFlightTicks.value = 0f
        isBallFlying.value = true
        remainingBalls.value--
        movesMade.value++
        if (activeFreezeTurns.value > 0) {
            activeFreezeTurns.value--
        }
    }

    // Set a Power Up as the currently loaded bubble
    fun equipPowerUp(powerUpType: PowerUpType) {
        if (isBallFlying.value) return
        projectilePowerUp.value = powerUpType
        projectileColor.value = null
        recalculatePrediction()
    }

    // Unequip an armed Power Up and restore a standard colored projectile
    fun clearEquippedPowerUp() {
        if (isBallFlying.value) return
        projectilePowerUp.value = null
        if (projectileColor.value == null) {
            projectileColor.value = BubbleColor.random()
        }
        recalculatePrediction()
    }

    // Swapping current with next projectile
    fun swapProjectiles() {
        if (isBallFlying.value) return
        val tempColor = projectileColor.value
        val tempPower = projectilePowerUp.value

        projectileColor.value = nextProjectileColor.value
        projectilePowerUp.value = nextProjectilePowerUp.value

        nextProjectileColor.value = tempColor ?: BubbleColor.random()
        nextProjectilePowerUp.value = tempPower
        recalculatePrediction()
    }

    // Step gameplay system (run 60 times a second inside game loop)
    fun update() {
        // 1. Update Flying bubble
        if (isBallFlying.value) {
            ballX.value += ballVX.value
            ballY.value += ballVY.value
            ballFlightTicks.value += 1.0f
            // True 3D arc flight path: starts flat, arches towards screen (Z increases), then settles down
            ballZ.value = sin(ballFlightTicks.value * 0.14f) * 20f

            // Trailing sparks and fire trails for realistic arcade game physics
            val isFire = projectilePowerUp.value == com.example.game.PowerUpType.FIRE
            val isLightning = projectilePowerUp.value == com.example.game.PowerUpType.LIGHTNING
            val isRainbow = projectilePowerUp.value == com.example.game.PowerUpType.RAINBOW
            val isBomb = projectilePowerUp.value == com.example.game.PowerUpType.BOMB

            val spawnChance = if (isFire || isBomb) 100 else 75
            val particlesToSpawn = if (isFire) 6 else if (isBomb) 4 else if (isLightning || isRainbow) 3 else 1

            for (i in 0 until particlesToSpawn) {
                if (kotlin.random.Random.nextInt(100) < spawnChance) {
                    val pColor = when {
                        isFire -> {
                            val rInt = kotlin.random.Random.nextInt(3)
                            if (rInt == 0) 0xFFFF4500 else if (rInt == 1) 0xFFFFD700 else 0xFFFF0000 // Deep orange, vibrant gold, fiery red
                        }
                        isBomb -> {
                            if (kotlin.random.Random.nextBoolean()) 0xFF666666 else 0xFFFF5522 // Smoke grey and bright warning orange
                        }
                        isLightning -> {
                            if (kotlin.random.Random.nextBoolean()) 0xFF00FFFF else 0xFFBD00FF // Cyber cyan and electric purple
                        }
                        isRainbow -> {
                            val rainbowColors = listOf(0xFFFF3333, 0xFFFF8833, 0xFFFFFF33, 0xFF33FF33, 0xFF3333FF, 0xFF8A2BE2)
                            rainbowColors.random()
                        }
                        else -> projectileColor.value?.hexColor ?: 0xFFFFFFFF
                    }
                    particles.add(
                        Particle(
                            x = ballX.value + (kotlin.random.Random.nextFloat() * 12f - 6f),
                            y = ballY.value + (kotlin.random.Random.nextFloat() * 12f - 6f),
                            vx = -ballVX.value * (0.15f + kotlin.random.Random.nextFloat() * 0.15f) + (kotlin.random.Random.nextFloat() * 1.5f - 0.75f),
                            vy = -ballVY.value * (0.15f + kotlin.random.Random.nextFloat() * 0.15f) + (kotlin.random.Random.nextFloat() * 1.5f - 0.75f),
                            color = pColor,
                            size = (kotlin.random.Random.nextFloat() * 4.0f + 1.5f) * (if (isFire || isBomb) 2.2f else 1.0f),
                            life = if (isFire) 25 else 18
                        )
                    )
                }
            }

            // Wall bounce
            if (ballX.value - BUBBLE_RADIUS <= 0f) {
                ballX.value = BUBBLE_RADIUS
                ballVX.value = -ballVX.value
                triggerWallBounceFX(ballX.value, ballY.value)
            } else if (ballX.value + BUBBLE_RADIUS >= BOARD_WIDTH) {
                ballX.value = BOARD_WIDTH - BUBBLE_RADIUS
                ballVX.value = -ballVX.value
                triggerWallBounceFX(ballX.value, ballY.value)
            }

            // Ceiling collision
            if (ballY.value - BUBBLE_RADIUS <= 15f) {
                // Hit roof
                snapToGrid(ballX.value, 15f + BUBBLE_RADIUS)
            } else {
                // Check bubble grid collisions
                val collisionCell = checkGridCollision(ballX.value, ballY.value)
                if (collisionCell != null) {
                    snapToGrid(ballX.value, ballY.value)
                }
            }
        }

        // 2. Update animations (popping scale, falling positions etc.)
        updateAnimationStates()

        // 3. Update particles
        updateParticles()

        // 4. Update score texts
        updatePopups()

        // 5. Update Grid Descent (if not frozen)
        if (activeFreezeTurns.value > 0) {
            // Keep frozen turns tracking (decremented per shot inside fire bubble)
        } else {
            descentTimerMillis.value += 16.67f
            if (descentTimerMillis.value >= maxDescentCooldownMillis) {
                descentTimerMillis.value = 0f
                descendGrid()
            }
            descentProgressFraction.value = (1f - (descentTimerMillis.value / maxDescentCooldownMillis)).coerceIn(0f, 1f)
        }

        // Support Screen Shake decay
        if (shakeIntensity.value > 0f) {
            shakeIntensity.value = (shakeIntensity.value - 0.7f).coerceAtLeast(0f)
        }

        // Decay rapid combo timer
        if (rapidComboTimer.value > 0f) {
            rapidComboTimer.value = (rapidComboTimer.value - 16.67f).coerceAtLeast(0f)
            if (rapidComboTimer.value <= 0f) {
                rapidComboMultiplier.value = 1
            }
        }
    }

    private fun checkGridCollision(x: Float, y: Float): BubbleCell? {
        // Check surrounding cells
        for (cell in grid.values) {
            if (cell.color != null || cell.powerUp != null) {
                val center = getCellCenter(cell.row, cell.col)
                val distance = dist(x, y, center.x, center.y)
                if (distance < BUBBLE_RADIUS * 1.8f) { // Overlap threshold
                    return cell
                }
            }
        }
        return null
    }

    private fun snapToGrid(x: Float, y: Float) {
        var closestCell: BubbleCell? = null
        var closestDist = Float.MAX_VALUE

        // Match against all theoretical slots
        for (row in 0 until MAX_ROWS) {
            val colsCount = if (row % 2 == 0) 8 else 7
            for (col in 0 until colsCount) {
                val key = "${row}_${col}"
                val currentInCell = grid[key]
                if (currentInCell == null || (currentInCell.color == null && currentInCell.powerUp == null)) {
                    val center = getCellCenter(row, col)
                    val d = dist(x, y, center.x, center.y)
                    if (d < closestDist) {
                        closestDist = d
                        closestCell = currentInCell ?: BubbleCell(row, col)
                    }
                }
            }
        }

        if (closestCell != null) {
            val key = "${closestCell.row}_${closestCell.col}"
            val colorToPlace = projectileColor.value
            val powerToPlace = projectilePowerUp.value

            val placedCell = BubbleCell(closestCell.row, closestCell.col, colorToPlace, powerToPlace)
            grid[key] = placedCell

            isBallFlying.value = false
            projectileColor.value = nextProjectileColor.value
            projectilePowerUp.value = nextProjectilePowerUp.value
            nextProjectileColor.value = BubbleColor.random()
            nextProjectilePowerUp.value = null

            // Handle Popping and Combos
            handleBubbleResolution(placedCell)

            // Play collision click audio
            AudioManager.playBounce()

            // Dynamic progression checking
            checkGameConditions()
        } else {
            // Revert shot if failed
            isBallFlying.value = false
        }
    }

    // Grid processing, popping matching clusters and dropping disconnected clusters
    private fun handleBubbleResolution(placedCell: BubbleCell) {
        val rootRow = placedCell.row
        val rootCol = placedCell.col

        // Power-ups trigger first
        val activePower = placedCell.powerUp
        if (activePower != null) {
            placedCell.powerUp = null // consume
            executePowerUp(activePower, rootRow, rootCol)
            dropDisconnectedBubbles()
            return
        }

        val placedColor = placedCell.color ?: return

        // 1. Classic Match-3 Matching Recursive DFS (identifies connected groups recursively)
        val matches = findConnectedMatchingBubblesRecursive(rootRow, rootCol, placedColor)
        if (matches.size >= 3) {
            comboCount.value++
            
            // Rapid succession combo multiplier system
            if (rapidComboTimer.value > 0f) {
                rapidComboMultiplier.value += 1
            } else {
                rapidComboMultiplier.value = 1
            }
            rapidComboTimer.value = 8000f // 8 seconds window to chain pops

            val scoreAdded = matches.size * 100 * comboCount.value * rapidComboMultiplier.value
            addScore(scoreAdded, placedCell)

            // Trigger immersive screen shake proportional to pop size!
            if (matches.size >= 4) {
                triggerScreenShake((matches.size * 1.8f).coerceAtMost(20f))
            }

            for (cell in matches) {
                popBubbleCell(cell)
            }

            // Drop standard floating clusters
            dropDisconnectedBubbles()
        } else {
            comboCount.value = 0 // reset combo
        }
        recalculatePrediction()
    }

    private fun executePowerUp(power: PowerUpType, row: Int, col: Int) {
        val result = PowerUpEngine.resolvePowerUpImpact(
            powerUp = power,
            row = row,
            col = col,
            grid = grid,
            getCellCenter = ::getCellCenter,
            getNeighbors = ::getNeighbors,
            findConnectedCluster = ::findConnectedMatchingBubblesRecursive,
            bubbleRadius = BUBBLE_RADIUS
        )

        val originCenter = getCellCenter(row, col)
        addPopupText(result.popupHeadline, originCenter.x, originCenter.y, power.spec.primaryColorHex)

        if (result.freezeTurnsGranted > 0) {
            activeFreezeTurns.value += result.freezeTurnsGranted
        }

        result.convertedCells.forEach { (cell, newColor) ->
            val cellCenter = getCellCenter(cell.row, cell.col)
            triggerBubblePopFX(cellCenter.x, cellCenter.y, newColor.hexColor)
        }

        if (result.scoreAwarded > 0) {
            addScore(result.scoreAwarded, BubbleCell(row, col))
        }

        result.cellsToPop.forEach { popBubbleCell(it) }

        when (power) {
            PowerUpType.BOMB -> triggerExplosionFX(originCenter.x, originCenter.y, 42)
            PowerUpType.FIRE -> triggerFireFX(getCellCenter(0, col).x, LAUNCHER_Y)
            PowerUpType.LIGHTNING -> triggerLightningFX(row)
            PowerUpType.RAINBOW -> triggerRainbowFX(originCenter.x, originCenter.y)
            PowerUpType.FREEZE -> triggerFreezeFX()
            PowerUpType.COLOR_SWAP -> triggerRainbowFX(originCenter.x, originCenter.y)
        }
        triggerScreenShake(result.screenShakeIntensity)
    }

    private fun placedCell(r: Int, c: Int): BubbleCell {
        return grid["${r}_${c}"] ?: BubbleCell(r, c)
    }

    // Recursive function to identify connected groups of three or more matching bubbles on the game board
    fun findConnectedMatchingBubblesRecursive(startRow: Int, startCol: Int, matchColor: BubbleColor): List<BubbleCell> {
        val visited = mutableSetOf<String>()
        val matches = mutableListOf<BubbleCell>()

        fun dfs(r: Int, c: Int) {
            val key = "${r}_${c}"
            if (visited.contains(key)) return
            visited.add(key)

            val cell = grid[key] ?: return
            if (cell.color == matchColor || cell.powerUp == PowerUpType.RAINBOW) {
                matches.add(cell)
                for (neighbor in getNeighbors(r, c)) {
                    val nKey = "${neighbor.first}_${neighbor.second}"
                    if (!visited.contains(nKey)) {
                        val nCell = grid[nKey]
                        if (nCell != null && (nCell.color == matchColor || nCell.powerUp == PowerUpType.RAINBOW)) {
                            dfs(neighbor.first, neighbor.second)
                        }
                    }
                }
            }
        }

        dfs(startRow, startCol)
        return matches
    }

    private fun findConnectedMatchingBubbles(startRow: Int, startCol: Int, matchColor: BubbleColor): List<BubbleCell> {
        return findConnectedMatchingBubblesRecursive(startRow, startCol, matchColor)
    }

    private fun getNeighbors(row: Int, col: Int): List<Pair<Int, Int>> {
        val neighbors = mutableListOf<Pair<Int, Int>>()
        val isRowEven = row % 2 == 0

        val offsets = if (isRowEven) {
            // Even row offsets
            listOf(
                Pair(-1, -1), Pair(-1, 0),
                Pair(0, -1),               Pair(0, 1),
                Pair(1, -1),  Pair(1, 0)
            )
        } else {
            // Odd row offsets
            listOf(
                Pair(-1, 0),  Pair(-1, 1),
                Pair(0, -1),               Pair(0, 1),
                Pair(1, 0),   Pair(1, 1)
            )
        }

        for (offset in offsets) {
            val nr = row + offset.first
            val nc = col + offset.second
            if (nr in 0 until MAX_ROWS) {
                val maxCols = if (nr % 2 == 0) 8 else 7
                if (nc in 0 until maxCols) {
                    neighbors.add(Pair(nr, nc))
                }
            }
        }
        return neighbors
    }

    private fun dropDisconnectedBubbles() {
        val connectedToCeiling = mutableSetOf<String>()
        val queue = ArrayDeque<Pair<Int, Int>>()

        // Initialize queue with all bubbles in row 0
        for (col in 0 until 8) {
            val key = "0_$col"
            val cell = grid[key]
            if (cell != null && (cell.color != null || cell.powerUp != null)) {
                queue.add(Pair(0, col))
                connectedToCeiling.add(key)
            }
        }

        // BFS path check
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            for (neighbor in getNeighbors(r, c)) {
                val nKey = "${neighbor.first}_${neighbor.second}"
                if (!connectedToCeiling.contains(nKey)) {
                    val nCell = grid[nKey]
                    if (nCell != null && (nCell.color != null || nCell.powerUp != null)) {
                        connectedToCeiling.add(nKey)
                        queue.add(neighbor)
                    }
                }
            }
        }

        // Drop those that aren't connected with pseudo-3D velocity push
        var dropCount = 0
        for (cell in grid.values) {
            val key = "${cell.row}_${cell.col}"
            if ((cell.color != null || cell.powerUp != null) && !connectedToCeiling.contains(key) && !cell.isPopping && !cell.isFalling) {
                cell.isFalling = true
                bubblesPoppedInSession.value++
                cell.fallY = getCellCenter(cell.row, cell.col).y
                cell.fallX = getCellCenter(cell.row, cell.col).x
                cell.z = 0.0f
                cell.vz = Random.nextFloat() * 5.0f + 3.0f // Initial heavy 3D pop outward push
                cell.fallVX = Random.nextFloat() * 5.0f - 2.5f // Add nice floating momentum
                cell.rotationAngle = Random.nextFloat() * 360f
                dropCount++
            }
        }

        if (dropCount > 0) {
            val bonus = dropCount * 150 * comboCount.value.coerceAtLeast(1)
            addScore(bonus, BubbleCell(4, 3)) // popup at visual center
            addPopupText("Combo drop! +$bonus", BOARD_WIDTH / 2, BOARD_HEIGHT / 2 - 30f, 0xFFF2C94C)
            triggerScreenShake((dropCount * 1.5f).coerceAtMost(16f)) // Nice mechanical rumble for combo drops
            advancePowerSurge(dropCount * 6.5f)
        }
    }

    private fun advancePowerSurge(amount: Float) {
        if (amount <= 0f) return
        val nextCharge = powerSurgeCharge.value + amount
        if (nextCharge >= 100f) {
            powerSurgeCharge.value = (nextCharge - 100f).coerceIn(0f, 99f)
            val earnedPowerUp = PowerUpEngine.rollSurgeRewardPowerUp(levelId)
            if (onPowerUpEarned != null) {
                onPowerUpEarned.invoke(earnedPowerUp)
            } else if (nextProjectilePowerUp.value == null) {
                nextProjectilePowerUp.value = earnedPowerUp
            }
            addPopupText(
                "⚡ SURGE: +1 ${earnedPowerUp.displayName.uppercase()} ${earnedPowerUp.icon}",
                BOARD_WIDTH / 2f,
                BOARD_HEIGHT / 2f + 15f,
                earnedPowerUp.spec.primaryColorHex
            )
        } else {
            powerSurgeCharge.value = nextCharge
        }
    }

    private fun popBubbleCell(cell: BubbleCell) {
        if (!cell.isPopping) {
            cell.isPopping = true
            bubblesPoppedInSession.value++
            advancePowerSurge(5.5f * comboCount.value.coerceAtLeast(1).coerceAtMost(3))
        }
        cell.popScale = 1.0f
        cell.z = 0.0f
        cell.vz = 9.0f // Heavy pop outward velocity
        cell.rotationAngle = Random.nextFloat() * 360f
        val center = getCellCenter(cell.row, cell.col)
        triggerBubblePopFX(center.x, center.y, cell.color?.hexColor ?: 0xFFFFFFFF)
        AudioManager.playPop()

        // POP CASCADE: If this bubble contains an active powerup on the grid, trigger its effect
        val power = cell.powerUp
        if (power != null) {
            cell.powerUp = null // consume to prevent infinite popping feedback loops
            executePowerUp(power, cell.row, cell.col)
        }
    }

    private fun checkGameConditions() {
        // Count active bubbles remaining
        var activeBubbles = 0
        var reachedBottom = false
        for (cell in grid.values) {
            if (cell.color != null || cell.powerUp != null) {
                activeBubbles++
                if (cell.row >= 9) { // reached the danger threshold at row 9
                    reachedBottom = true
                }
            }
        }

        if (activeBubbles == 0) {
            // Level win! Calculate outstanding rewards
            val starsEarned = when {
                currentScore.value >= requiredScore * 2 -> 3
                currentScore.value >= requiredScore * 1.3f -> 2
                else -> 1
            }
            val coinsEarned = 100 + starsEarned * 50 + remainingBalls.value * 10
            AudioManager.playGameComplete()
            onGameCompleted(currentScore.value, starsEarned, coinsEarned)
        } else if (remainingBalls.value <= 0 && !isBallFlying.value) {
            // Run final check to ensure no pops are outstanding before declaring gameover
            AudioManager.playGameOver()
            onGameOver(currentScore.value)
        } else if (reachedBottom) {
            // Bottom line hit
            AudioManager.playGameOver()
            onGameOver(currentScore.value)
        }
    }

    // Aim Prediction line calculation
    fun recalculatePrediction() {
        val pointsList = ArrayList<PointF>()
        predictionTargetCell.value = null

        // Trace simulated trajectory
        var px = LAUNCHER_X
        var py = LAUNCHER_Y
        var pvx = cos(aimAngle.value) * 12f
        var pvy = sin(aimAngle.value) * 12f

        pointsList.add(PointF(px, py))

        var collided = false
        var steps = 0

        val thresholdSq = (BUBBLE_RADIUS * 1.8f) * (BUBBLE_RADIUS * 1.8f)

        while (!collided && steps < 120) {
            px += pvx
            py += pvy
            steps++

            if (px - BUBBLE_RADIUS <= 0f) {
                px = BUBBLE_RADIUS
                pvx = -pvx
                pointsList.add(PointF(px, py))
            } else if (px + BUBBLE_RADIUS >= BOARD_WIDTH) {
                px = BOARD_WIDTH - BUBBLE_RADIUS
                pvx = -pvx
                pointsList.add(PointF(px, py))
            }

            // Ceiling intercept
            if (py - BUBBLE_RADIUS <= 15f) {
                pointsList.add(PointF(px, py))
                findTargetSlot(px, py)
                collided = true
            } else {
                // Highly optimized local grid hit checks (only check adjacent rows)
                val approxRow = ((py - 15f - BUBBLE_RADIUS) / ROW_HEIGHT).toInt()
                val minRow = (approxRow - 1).coerceAtLeast(0)
                val maxRow = (approxRow + 1).coerceAtMost(MAX_ROWS - 1)

                for (row in minRow..maxRow) {
                    val colsCount = if (row % 2 == 0) 8 else 7
                    for (col in 0 until colsCount) {
                        val cellKey = "${row}_${col}"
                        val cell = grid[cellKey]
                        if (cell != null && (cell.color != null || cell.powerUp != null)) {
                            val center = getCellCenter(row, col)
                            val dx = px - center.x
                            val dy = py - center.y
                            if (dx * dx + dy * dy < thresholdSq) {
                                pointsList.add(PointF(px, py))
                                findTargetSlot(px, py)
                                collided = true
                                break
                            }
                        }
                    }
                    if (collided) break
                }
            }
        }
        predictionPoints.value = pointsList
    }

    private fun findTargetSlot(x: Float, y: Float) {
        var closestCell: Pair<Int, Int>? = null
        var closestDistSq = Float.MAX_VALUE

        for (row in 0 until MAX_ROWS) {
            val colsCount = if (row % 2 == 0) 8 else 7
            for (col in 0 until colsCount) {
                val cell = grid["${row}_${col}"]
                if (cell == null || (cell.color == null && cell.powerUp == null)) {
                    val center = getCellCenter(row, col)
                    val dx = x - center.x
                    val dy = y - center.y
                    val dSq = dx * dx + dy * dy
                    if (dSq < closestDistSq) {
                        closestDistSq = dSq
                        closestCell = Pair(row, col)
                    }
                }
            }
        }
        predictionTargetCell.value = closestCell
        val activePower = projectilePowerUp.value
        if (closestCell != null && activePower != null) {
            predictedPowerUpCells.value = PowerUpEngine.predictAffectedCells(
                powerUp = activePower,
                targetRow = closestCell.first,
                targetCol = closestCell.second,
                grid = grid,
                getCellCenter = ::getCellCenter,
                getNeighbors = ::getNeighbors,
                findConnectedCluster = ::findConnectedMatchingBubblesRecursive,
                bubbleRadius = BUBBLE_RADIUS
            )
        } else {
            predictedPowerUpCells.value = emptySet()
        }
    }

    private fun addScore(amount: Int, cell: BubbleCell) {
        currentScore.value += amount
        val center = getCellCenter(cell.row, cell.col)
        addPopupText("+$amount", center.x, center.y, cell.color?.hexColor ?: 0xFFFFFFFF)
    }

    private fun addPopupText(text: String, x: Float, y: Float, color: Long) {
        scorePopups.add(ScorePopup(text, x, y, color))
    }

    // Animation frames updates
    private fun updateAnimationStates() {
        val keysToRemove = mutableListOf<String>()

        for (cell in grid.values) {
            if (cell.isPopping) {
                cell.z += cell.vz
                cell.vz -= 1.0f // Simulated Z friction
                cell.popScale -= 0.08f // Soft pop scaling fade
                cell.rotationAngle += 5f
                if (cell.popScale <= 0f) {
                    keysToRemove.add("${cell.row}_${cell.col}")
                }
            } else if (cell.isFalling) {
                cell.fallY += 7.5f
                cell.fallX += cell.fallVX
                cell.z += cell.vz
                cell.vz -= 0.35f // Gravity curve for the 3D depth axis
                cell.rotationAngle += 6f
                if (cell.fallY > BOARD_HEIGHT + 30f) {
                    keysToRemove.add("${cell.row}_${cell.col}")
                }
            }
        }

        for (key in keysToRemove) {
            grid[key] = BubbleCell(
                row = key.split("_")[0].toInt(),
                col = key.split("_")[1].toInt()
            )
        }
    }

    fun descendGrid() {
        // Shift every row down. We iterate backwards from MAX_ROWS - 2 down to 0, shifting row r to r + 1.
        for (r in (MAX_ROWS - 2) downTo 0) {
            val colsCount = 8
            for (c in 0 until colsCount) {
                val currentKey = "${r}_${c}"
                val nextKey = "${r+1}_${c}"
                val currentCell = grid[currentKey]
                val nextCell = grid[nextKey] ?: BubbleCell(r + 1, c)

                if (currentCell != null) {
                    nextCell.color = currentCell.color
                    nextCell.powerUp = currentCell.powerUp
                    nextCell.isFalling = currentCell.isFalling
                    nextCell.fallX = currentCell.fallX
                    nextCell.fallY = currentCell.fallY
                    nextCell.isPopping = currentCell.isPopping
                    nextCell.popScale = currentCell.popScale
                    nextCell.z = currentCell.z
                    nextCell.vz = currentCell.vz
                    nextCell.rotationAngle = currentCell.rotationAngle
                } else {
                    nextCell.color = null
                    nextCell.powerUp = null
                    nextCell.isFalling = false
                    nextCell.isPopping = false
                }
                grid[nextKey] = nextCell
            }
        }

        // Now row 0 is left. Fill row 0 with new random bubbles based on level difficulty colors
        val colorsList = BubbleColor.entries
        val activeColorsCount = when {
            levelId <= 10 -> 3 // Red, Blue, Green
            levelId <= 20 -> 4 // + Yellow (RED, BLUE, GREEN, YELLOW)
            levelId <= 40 -> 5 // + Purple
            else -> 6 // + Orange
        }
        val availableColors = colorsList.take(activeColorsCount)

        for (c in 0 until 8) {
            val key = "0_${c}"
            val cell = grid[key] ?: BubbleCell(0, c)
            if (kotlin.random.Random.nextFloat() < 0.85f) { // 85% chance of filling with bubble
                cell.color = availableColors.random()
                cell.powerUp = null
                cell.isFalling = false
                cell.isPopping = false
                // Small chance of a powerUp
                if (kotlin.random.Random.nextFloat() < 0.08f) {
                    cell.powerUp = listOf(PowerUpType.BOMB, PowerUpType.FREEZE, PowerUpType.LIGHTNING).random()
                    cell.color = null
                }
            } else {
                cell.color = null
                cell.powerUp = null
                cell.isFalling = false
                cell.isPopping = false
            }
            grid[key] = cell
        }

        // Recalculate prediction lines
        recalculatePrediction()

        // Trigger high-fidelity tactile vibration feedback
        AudioManager.playBounce()

        // Check if any bubble has passed row 9 to trigger GameOver
        checkGameConditions()
    }

    // Particle updater
    private fun updateParticles() {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x += p.vx
            p.y += p.vy
            p.life--
            p.alpha = (p.life.toFloat() / 30f).coerceIn(0f, 1f)
            p.size *= 0.95f
            if (p.life <= 0 || p.size <= 0.5f) {
                iterator.remove()
            }
        }
    }

    // Popup updater
    private fun updatePopups() {
        val iterator = scorePopups.iterator()
        while (iterator.hasNext()) {
            val popup = iterator.next()
            popup.age++
            if (popup.age >= popup.maxAge) {
                iterator.remove()
            }
        }
    }

    // Visual Juice Particles Trigger
    private fun triggerBubblePopFX(x: Float, y: Float, color: Long) {
        for (i in 0 until 12) {
            val angle = Random.nextFloat() * PI * 2
            val speed = Random.nextFloat() * 4f + 2f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle).toFloat() * speed,
                    vy = sin(angle).toFloat() * speed,
                    color = color,
                    size = Random.nextFloat() * 5f + 4f
                )
            )
        }
    }

    private fun triggerWallBounceFX(x: Float, y: Float) {
        AudioManager.playBounce()
        for (i in 0 until 5) {
            val angle = Random.nextFloat() * PI - PI/2
            val speed = Random.nextFloat() * 2f + 1f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle).toFloat() * speed,
                    vy = sin(angle).toFloat() * speed,
                    color = 0xAAFFFFFF,
                    size = Random.nextFloat() * 3f + 2f
                )
            )
        }
    }

    private fun triggerExplosionFX(x: Float, y: Float, count: Int) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * PI * 2
            val speed = Random.nextFloat() * 8f + 1f
            val color = listOf(0xFFFF4D4D, 0xFFFF9933, 0xFFFFCC00).random()
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle).toFloat() * speed,
                    vy = sin(angle).toFloat() * speed,
                    color = color,
                    size = Random.nextFloat() * 8f + 5f
                )
            )
        }
    }

    private fun triggerFireFX(x: Float, startY: Float) {
        for (y in startY.toInt() downTo 0 step 15) {
            for (i in 0 until 3) {
                particles.add(
                    Particle(
                        x = x + Random.nextInt(-15, 15),
                        y = y.toFloat(),
                        vx = (Random.nextFloat() * 2f - 1f),
                        vy = -Random.nextFloat() * 3f,
                        color = 0xFFFF5500,
                        size = Random.nextFloat() * 6f + 3f
                    )
                )
            }
        }
    }

    private fun triggerLightningFX(row: Int) {
        // Flash in row coordinates
        val y = row * ROW_HEIGHT + BUBBLE_RADIUS + 15f
        for (x in 0 until BOARD_WIDTH.toInt() step 5) {
            particles.add(
                Particle(
                    x = x.toFloat(),
                    y = y + Random.nextInt(-10, 10).toFloat(),
                    vx = 0f,
                    vy = (Random.nextFloat() * 2f - 1f),
                    color = 0xFF56CCF2,
                    size = Random.nextFloat() * 4f + 2f,
                    life = 15
                )
            )
        }
    }

    private fun triggerRainbowFX(x: Float, y: Float) {
        val colors = listOf(0xFFFF1111, 0xFFFFEE11, 0xFF11FF11, 0xFF11EEFF, 0xFFB011FF)
        for (i in 0 until 35) {
            val angle = Random.nextFloat() * PI * 2
            val speed = Random.nextFloat() * 5f + 1.5f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle).toFloat() * speed,
                    vy = sin(angle).toFloat() * speed,
                    color = colors.random(),
                    size = Random.nextFloat() * 6f + 3f
                )
            )
        }
    }

    private fun triggerFreezeFX() {
        for (i in 0 until 50) {
            particles.add(
                Particle(
                    x = Random.nextFloat() * BOARD_WIDTH,
                    y = Random.nextFloat() * BOARD_HEIGHT / 2,
                    vx = 0f,
                    vy = Random.nextFloat() * 1.5f + 0.5f,
                    color = 0xFF8BE2FF,
                    size = Random.nextFloat() * 5f + 2f,
                    life = 45
                )
            )
        }
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2))
    }
}
