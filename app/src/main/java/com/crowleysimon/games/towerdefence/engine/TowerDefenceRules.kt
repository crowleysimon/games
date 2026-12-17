package com.crowleysimon.games.towerdefence.engine

import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class TowerType(
    val keyDigit: Int,
    val shortLabel: String,
    val cost: Int,
    val range: Float,
    val fireCooldown: Int,
    val baseDamage: Int,
    val splashRadius: Float,
    val slowTicks: Int,
) {
    ARCHER(
        keyDigit = 1,
        shortLabel = "A",
        cost = 20,
        range = 2.25f,
        fireCooldown = 2,
        baseDamage = 12,
        splashRadius = 0f,
        slowTicks = 0,
    ),
    FROST(
        keyDigit = 2,
        shortLabel = "F",
        cost = 30,
        range = 2.25f,
        fireCooldown = 3,
        baseDamage = 7,
        splashRadius = 0f,
        slowTicks = 6,
    ),
    CANNON(
        keyDigit = 3,
        shortLabel = "C",
        cost = 45,
        range = 2.65f,
        fireCooldown = 5,
        baseDamage = 24,
        splashRadius = 1.45f,
        slowTicks = 0,
    ),
}

@Serializable
data class Tower(
    val cell: Int,
    val type: TowerType,
    val level: Int = 1,
    val cooldown: Int = 0,
) {
    fun upgradeCost(): Int? = if (level >= TowerDefenceRules.MAX_TOWER_LEVEL) null else type.cost * level

    fun totalInvested(): Int = when (level) {
        1 -> type.cost
        2 -> type.cost * 2
        else -> type.cost * 4
    }

    fun sellValue(): Int = (totalInvested() * 7) / 10

    fun damage(): Int = when (level) {
        1 -> type.baseDamage
        2 -> (type.baseDamage * 16) / 10
        else -> (type.baseDamage * 24) / 10
    }

    fun range(): Float = type.range + if (level >= 3) 0.5f else 0f
}

@Serializable
enum class EnemyType(
    val moveInterval: Int,
    val baseHp: Int,
    val reward: Int,
    val lifeCost: Int,
) {
    WALKER(moveInterval = 2, baseHp = 32, reward = 5, lifeCost = 1),
    RUNNER(moveInterval = 1, baseHp = 22, reward = 6, lifeCost = 1),
    TANK(moveInterval = 3, baseHp = 80, reward = 11, lifeCost = 1),
    BOSS(moveInterval = 3, baseHp = 240, reward = 32, lifeCost = 3),
}

@Serializable
data class Enemy(
    val id: Int,
    val type: EnemyType,
    val pathIndex: Int = 0,
    val hp: Int,
    val maxHp: Int,
    val moveCooldown: Int = type.moveInterval,
    val slowTicks: Int = 0,
)

@Serializable
enum class WavePhase {
    PREP,
    WAVE,
}

data class ShotEffect(
    val fromCell: Int,
    val toCell: Int,
    val type: TowerType,
)

data class TowerDefenceLayout(
    val id: Int,
    val name: String,
    val path: List<Int>,
    val defaultCursor: Int,
) {
    val pathSet: Set<Int> = path.toHashSet()
    val startCell: Int = path.first()
    val baseCell: Int = path.last()
}

data class TowerDefenceBoard(
    val layoutId: Int = 0,
    val wave: Int = 0,
    val phase: WavePhase = WavePhase.PREP,
    val gold: Int = TowerDefenceRules.STARTING_GOLD,
    val lives: Int = TowerDefenceRules.STARTING_LIVES,
    val score: Int = 0,
    val kills: Int = 0,
    val towers: Map<Int, Tower> = emptyMap(),
    val enemies: List<Enemy> = emptyList(),
    val spawnQueue: List<EnemyType> = emptyList(),
    val spawnCooldown: Int = 0,
    val nextEnemyId: Int = 1,
    val lastShots: List<ShotEffect> = emptyList(),
    val gameOver: Boolean = false,
) {
    val layout: TowerDefenceLayout get() = TowerDefenceRules.layoutById(layoutId)
}

object TowerDefenceRules {
    const val SIZE: Int = 9
    const val CELLS: Int = SIZE * SIZE
    const val MAX_TOWER_LEVEL: Int = 3
    const val STARTING_GOLD: Int = 65
    const val STARTING_LIVES: Int = 10

    private fun cell(row: Int, col: Int): Int = row * SIZE + col

    private fun segments(vararg points: Pair<Int, Int>): List<Int> {
        require(points.size >= 2)
        val result = ArrayList<Int>()
        for (i in 0 until points.lastIndex) {
            val (r1, c1) = points[i]
            val (r2, c2) = points[i + 1]
            val dr = (r2 - r1).coerceIn(-1, 1)
            val dc = (c2 - c1).coerceIn(-1, 1)
            require(dr == 0 || dc == 0) { "Non-orthogonal segment ($r1,$c1) -> ($r2,$c2)" }
            var r = r1
            var c = c1
            if (result.isEmpty()) result.add(cell(r, c))
            while (r != r2 || c != c2) {
                r += dr
                c += dc
                result.add(cell(r, c))
            }
        }
        return result
    }

    /** 12 distinct 9x9 layouts with varied entry/exit edges and buildable pockets. */
    val LAYOUTS: List<TowerDefenceLayout> = listOf(
        TowerDefenceLayout(
            id = 0,
            name = "Switchback",
            path = segments(1 to 0, 1 to 7, 3 to 7, 3 to 1, 5 to 1, 5 to 7, 7 to 7, 7 to 0),
            defaultCursor = cell(2, 3),
        ),
        TowerDefenceLayout(
            id = 1,
            name = "Serpent",
            path = segments(0 to 1, 7 to 1, 7 to 3, 1 to 3, 1 to 5, 7 to 5, 7 to 7, 0 to 7),
            defaultCursor = cell(4, 2),
        ),
        TowerDefenceLayout(
            id = 2,
            name = "Spiral",
            path = segments(1 to 0, 1 to 7, 7 to 7, 7 to 1, 3 to 1, 3 to 5, 5 to 5, 5 to 3, 4 to 3),
            defaultCursor = cell(2, 4),
        ),
        TowerDefenceLayout(
            id = 3,
            name = "Twin Loops",
            path = segments(0 to 1, 3 to 1, 3 to 3, 1 to 3, 1 to 7, 5 to 7, 5 to 1, 7 to 1, 7 to 7, 8 to 7),
            defaultCursor = cell(4, 4),
        ),
        TowerDefenceLayout(
            id = 4,
            name = "Canyon",
            path = segments(1 to 8, 1 to 1, 3 to 1, 3 to 5, 5 to 5, 5 to 1, 7 to 1, 7 to 8),
            defaultCursor = cell(2, 4),
        ),
        TowerDefenceLayout(
            id = 5,
            name = "Citadel",
            path = segments(8 to 1, 1 to 1, 1 to 7, 7 to 7, 7 to 3, 3 to 3, 3 to 5, 5 to 5),
            defaultCursor = cell(4, 4),
        ),
        TowerDefenceLayout(
            id = 6,
            name = "Hourglass",
            path = segments(0 to 0, 0 to 2, 2 to 2, 2 to 4, 1 to 4, 1 to 7, 4 to 7, 4 to 1, 7 to 1, 7 to 7, 8 to 7),
            defaultCursor = cell(3, 4),
        ),
        TowerDefenceLayout(
            id = 7,
            name = "Zigzag",
            path = segments(0 to 2, 1 to 2, 1 to 6, 3 to 6, 3 to 1, 5 to 1, 5 to 7, 7 to 7, 7 to 2, 8 to 2),
            defaultCursor = cell(2, 4),
        ),
        TowerDefenceLayout(
            id = 8,
            name = "Courtyard",
            path = segments(0 to 4, 1 to 4, 1 to 1, 7 to 1, 7 to 3, 3 to 3, 3 to 5, 1 to 5, 1 to 7, 7 to 7, 7 to 4, 8 to 4),
            defaultCursor = cell(4, 4),
        ),
        TowerDefenceLayout(
            id = 9,
            name = "Ramparts",
            path = segments(1 to 8, 1 to 7, 7 to 7, 7 to 5, 1 to 5, 1 to 3, 7 to 3, 7 to 1, 0 to 1),
            defaultCursor = cell(4, 4),
        ),
        TowerDefenceLayout(
            id = 10,
            name = "Gauntlet",
            path = segments(1 to 0, 1 to 7, 4 to 7, 4 to 1, 7 to 1, 7 to 8),
            defaultCursor = cell(2, 4),
        ),
        TowerDefenceLayout(
            id = 11,
            name = "Labyrinth",
            path = segments(8 to 7, 7 to 7, 7 to 1, 5 to 1, 5 to 7, 3 to 7, 3 to 1, 1 to 1, 1 to 7, 0 to 7),
            defaultCursor = cell(4, 4),
        ),
    )

    fun layoutById(id: Int): TowerDefenceLayout =
        LAYOUTS.getOrElse(id) { LAYOUTS.first() }

    fun pickRandomLayoutId(random: Random = Random.Default, excludeId: Int? = null): Int {
        if (LAYOUTS.size <= 1) return 0
        val candidates = if (excludeId != null) LAYOUTS.indices.filter { it != excludeId } else LAYOUTS.indices.toList()
        return candidates[random.nextInt(candidates.size)]
    }

    fun newBoard(layoutId: Int = 0): TowerDefenceBoard =
        TowerDefenceBoard(layoutId = layoutById(layoutId).id)

    fun newRandomBoard(random: Random = Random.Default, excludeLayoutId: Int? = null): TowerDefenceBoard =
        newBoard(pickRandomLayoutId(random, excludeLayoutId))

    fun isPathCell(board: TowerDefenceBoard, cell: Int): Boolean = cell in board.layout.pathSet

    fun isBuildable(board: TowerDefenceBoard, cell: Int): Boolean =
        cell in 0 until CELLS && cell !in board.layout.pathSet && cell !in board.towers

    fun distance(cellA: Int, cellB: Int): Float {
        val dr = (cellA / SIZE - cellB / SIZE).toDouble()
        val dc = (cellA % SIZE - cellB % SIZE).toDouble()
        return hypot(dr, dc).toFloat()
    }

    fun cellsInRange(originCell: Int, range: Float): Set<Int> {
        if (originCell !in 0 until CELLS) return emptySet()
        val result = HashSet<Int>()
        for (cell in 0 until CELLS) {
            if (cell != originCell && distance(originCell, cell) <= range) {
                result.add(cell)
            }
        }
        return result
    }

    fun buildTower(board: TowerDefenceBoard, cell: Int, type: TowerType): TowerDefenceBoard? {
        if (board.gameOver) return null
        if (!isBuildable(board, cell)) return null
        if (board.gold < type.cost) return null
        val tower = Tower(cell = cell, type = type, level = 1, cooldown = 0)
        return board.copy(
            gold = board.gold - type.cost,
            towers = board.towers + (cell to tower),
        )
    }

    fun upgradeTower(board: TowerDefenceBoard, cell: Int): TowerDefenceBoard? {
        if (board.gameOver) return null
        val tower = board.towers[cell] ?: return null
        val cost = tower.upgradeCost() ?: return null
        if (board.gold < cost) return null
        val upgraded = tower.copy(level = tower.level + 1)
        return board.copy(
            gold = board.gold - cost,
            towers = board.towers + (cell to upgraded),
        )
    }

    fun sellTower(board: TowerDefenceBoard, cell: Int): TowerDefenceBoard? {
        if (board.gameOver) return null
        val tower = board.towers[cell] ?: return null
        return board.copy(
            gold = board.gold + tower.sellValue(),
            towers = board.towers - cell,
        )
    }

    /** Endless wave composition with interleaved enemy mixes and periodic bosses. */
    fun waveRoster(wave: Int): List<EnemyType> {
        val w = wave.coerceAtLeast(1)
        return buildList {
            when (w) {
                1 -> repeat(7) { add(EnemyType.WALKER) }
                2 -> {
                    repeat(5) { add(EnemyType.WALKER) }
                    repeat(3) { add(EnemyType.RUNNER) }
                    repeat(2) { add(EnemyType.WALKER) }
                }
                3 -> {
                    repeat(4) { add(EnemyType.WALKER) }
                    add(EnemyType.TANK)
                    repeat(4) { add(EnemyType.RUNNER) }
                    add(EnemyType.TANK)
                }
                4 -> {
                    repeat(3) {
                        add(EnemyType.TANK)
                        add(EnemyType.RUNNER)
                        add(EnemyType.WALKER)
                        add(EnemyType.RUNNER)
                    }
                }
                5 -> {
                    add(EnemyType.TANK)
                    repeat(4) { add(EnemyType.RUNNER) }
                    add(EnemyType.BOSS)
                    repeat(4) { add(EnemyType.WALKER) }
                }
                else -> {
                    val walkers = 4 + (w / 2).coerceAtMost(10)
                    val runners = 3 + (w / 3).coerceAtMost(9)
                    val tanks = 1 + (w / 3).coerceAtMost(8)
                    val bosses = if (w % 5 == 0) (1 + (w - 5) / 10).coerceAtMost(4) else 0
                    val maxGroups = maxOf(walkers, runners, tanks)
                    for (i in 0 until maxGroups) {
                        if (i < tanks) add(EnemyType.TANK)
                        if (i < walkers) add(EnemyType.WALKER)
                        if (i < runners) add(EnemyType.RUNNER)
                    }
                    repeat(bosses) { add(EnemyType.BOSS) }
                }
            }
        }
    }

    /** Steeper endless HP curve so later waves require upgrades and synergy. */
    fun scaledHp(type: EnemyType, wave: Int): Int {
        val delta = (wave.coerceAtLeast(1) - 1).toDouble()
        val multiplier = 1.0 + delta * 0.22 + delta * delta * 0.015
        return (type.baseHp * multiplier).roundToInt().coerceAtLeast(type.baseHp)
    }

    fun startNextWave(board: TowerDefenceBoard): TowerDefenceBoard {
        if (board.gameOver || board.phase == WavePhase.WAVE) return board
        val nextWave = board.wave + 1
        return board.copy(
            wave = nextWave,
            phase = WavePhase.WAVE,
            spawnQueue = waveRoster(nextWave),
            spawnCooldown = 0,
            lastShots = emptyList(),
        )
    }

    fun step(board: TowerDefenceBoard): TowerDefenceBoard {
        if (board.gameOver || board.phase != WavePhase.WAVE) return board

        val path = board.layout.path
        var spawnQueue = board.spawnQueue
        var spawnCooldown = board.spawnCooldown
        var nextEnemyId = board.nextEnemyId
        val activeEnemies = board.enemies.toMutableList()

        // 1. Spawn next enemy if ready (tightens slightly on higher waves)
        if (spawnQueue.isNotEmpty()) {
            if (spawnCooldown <= 0) {
                val type = spawnQueue.first()
                spawnQueue = spawnQueue.drop(1)
                val hp = scaledHp(type, board.wave)
                activeEnemies.add(
                    Enemy(
                        id = nextEnemyId++,
                        type = type,
                        pathIndex = 0,
                        hp = hp,
                        maxHp = hp,
                        moveCooldown = type.moveInterval,
                        slowTicks = 0,
                    ),
                )
                spawnCooldown = when {
                    type == EnemyType.TANK || type == EnemyType.BOSS -> if (board.wave >= 15) 2 else 3
                    board.wave >= 10 -> 1
                    else -> 2
                }
            } else {
                spawnCooldown -= 1
            }
        }

        // 2. Move enemies & check leaks
        var lives = board.lives
        val movedEnemies = ArrayList<Enemy>(activeEnemies.size)
        for (enemy in activeEnemies) {
            val nextSlow = (enemy.slowTicks - 1).coerceAtLeast(0)
            val nextMoveCooldown = enemy.moveCooldown - 1
            if (nextMoveCooldown <= 0) {
                val nextIndex = enemy.pathIndex + 1
                if (nextIndex >= path.size) {
                    lives = (lives - enemy.type.lifeCost).coerceAtLeast(0)
                } else {
                    val resetInterval = enemy.type.moveInterval + if (enemy.slowTicks > 0) 1 else 0
                    movedEnemies.add(
                        enemy.copy(
                            pathIndex = nextIndex,
                            moveCooldown = resetInterval,
                            slowTicks = nextSlow,
                        ),
                    )
                }
            } else {
                movedEnemies.add(
                    enemy.copy(
                        moveCooldown = nextMoveCooldown,
                        slowTicks = nextSlow,
                    ),
                )
            }
        }

        if (lives <= 0) {
            return board.copy(
                lives = 0,
                enemies = movedEnemies,
                spawnQueue = spawnQueue,
                spawnCooldown = spawnCooldown,
                nextEnemyId = nextEnemyId,
                lastShots = emptyList(),
                gameOver = true,
            )
        }

        // 3. Towers acquire targets and fire
        val updatedTowers = LinkedHashMap<Int, Tower>(board.towers.size)
        val shots = ArrayList<ShotEffect>()
        val damageById = HashMap<Int, Int>()
        val slowById = HashMap<Int, Int>()

        val sortedTowers = board.towers.values.sortedBy { it.cell }
        for (tower in sortedTowers) {
            if (tower.cooldown > 0) {
                updatedTowers[tower.cell] = tower.copy(cooldown = tower.cooldown - 1)
                continue
            }
            val range = tower.range()
            val target = movedEnemies
                .asSequence()
                .filter { enemy ->
                    val currentHp = enemy.hp - (damageById[enemy.id] ?: 0)
                    currentHp > 0 && distance(tower.cell, path[enemy.pathIndex]) <= range
                }
                .maxWithOrNull(compareBy<Enemy> { it.pathIndex }.thenByDescending { -it.hp })

            if (target == null) {
                updatedTowers[tower.cell] = tower
                continue
            }

            val targetCell = path[target.pathIndex]
            shots.add(ShotEffect(fromCell = tower.cell, toCell = targetCell, type = tower.type))
            updatedTowers[tower.cell] = tower.copy(cooldown = tower.type.fireCooldown)

            val dmg = tower.damage()
            if (tower.type.splashRadius > 0f) {
                for (enemy in movedEnemies) {
                    val enemyCell = path[enemy.pathIndex]
                    if (distance(targetCell, enemyCell) <= tower.type.splashRadius) {
                        damageById[enemy.id] = (damageById[enemy.id] ?: 0) + dmg
                    }
                }
            } else {
                damageById[target.id] = (damageById[target.id] ?: 0) + dmg
                if (tower.type.slowTicks > 0) {
                    slowById[target.id] = maxOf(slowById[target.id] ?: 0, tower.type.slowTicks)
                }
            }
        }

        // 4. Resolve damage and kills
        var gold = board.gold
        var score = board.score
        var kills = board.kills
        val survivingEnemies = ArrayList<Enemy>(movedEnemies.size)
        for (enemy in movedEnemies) {
            val dmg = damageById[enemy.id] ?: 0
            val newHp = enemy.hp - dmg
            if (newHp <= 0) {
                gold += enemy.type.reward
                score += enemy.type.reward * 2
                kills += 1
            } else {
                val slow = maxOf(enemy.slowTicks, slowById[enemy.id] ?: 0)
                survivingEnemies.add(enemy.copy(hp = newHp, slowTicks = slow))
            }
        }

        // 5. Check wave completion (endless: always returns to PREP for next wave)
        val waveCleared = spawnQueue.isEmpty() && survivingEnemies.isEmpty()
        if (waveCleared) {
            gold += 12 + (board.wave * 2).coerceAtMost(40)
            score += board.wave * 25
            val clearedTowers = updatedTowers.mapValues { (_, t) -> t.copy(cooldown = 0) }
            return board.copy(
                phase = WavePhase.PREP,
                gold = gold,
                lives = lives,
                score = score,
                kills = kills,
                towers = clearedTowers,
                enemies = emptyList(),
                spawnQueue = emptyList(),
                spawnCooldown = 0,
                nextEnemyId = nextEnemyId,
                lastShots = emptyList(),
            )
        }

        return board.copy(
            gold = gold,
            lives = lives,
            score = score,
            kills = kills,
            towers = updatedTowers,
            enemies = survivingEnemies,
            spawnQueue = spawnQueue,
            spawnCooldown = spawnCooldown,
            nextEnemyId = nextEnemyId,
            lastShots = shots,
        )
    }
}
