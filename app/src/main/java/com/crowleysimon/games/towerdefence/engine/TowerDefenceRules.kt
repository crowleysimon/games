package com.crowleysimon.games.towerdefence.engine

import kotlin.math.hypot
import kotlin.math.roundToInt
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
    WALKER(moveInterval = 2, baseHp = 28, reward = 6, lifeCost = 1),
    RUNNER(moveInterval = 1, baseHp = 18, reward = 7, lifeCost = 1),
    TANK(moveInterval = 3, baseHp = 68, reward = 12, lifeCost = 1),
    BOSS(moveInterval = 3, baseHp = 190, reward = 35, lifeCost = 3),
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

data class TowerDefenceBoard(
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
    val won: Boolean = false,
)

object TowerDefenceRules {
    const val SIZE: Int = 9
    const val CELLS: Int = SIZE * SIZE
    const val MAX_WAVES: Int = 15
    const val MAX_TOWER_LEVEL: Int = 3
    const val STARTING_GOLD: Int = 80
    const val STARTING_LIVES: Int = 10

    /**
     * Winding 33-tile path across the 9x9 grid from (1,0) to (7,0), leaving
     * three central pockets (rows 2, 4, 6) flanked by two lanes each.
     */
    val PATH: List<Int> = listOf(
        // Row 1: left to right (1,0) -> (1,7)
        9, 10, 11, 12, 13, 14, 15, 16,
        // Col 7: down (2,7) -> (3,7)
        25, 34,
        // Row 3: right to left (3,6) -> (3,1)
        33, 32, 31, 30, 29, 28,
        // Col 1: down (4,1) -> (5,1)
        37, 46,
        // Row 5: left to right (5,2) -> (5,7)
        47, 48, 49, 50, 51, 52,
        // Col 7: down (6,7) -> (7,7)
        61, 70,
        // Row 7: right to left (7,6) -> (7,0)
        69, 68, 67, 66, 65, 64, 63,
    )

    val PATH_SET: Set<Int> = PATH.toHashSet()
    val START_CELL: Int = PATH.first()
    val BASE_CELL: Int = PATH.last()

    /** Default cursor sits in the prime row-2 pocket between lanes 1 and 3. */
    const val DEFAULT_CURSOR: Int = 2 * SIZE + 3

    fun newBoard(): TowerDefenceBoard = TowerDefenceBoard()

    fun isPathCell(cell: Int): Boolean = cell in PATH_SET

    fun isBuildable(board: TowerDefenceBoard, cell: Int): Boolean =
        cell in 0 until CELLS && cell !in PATH_SET && cell !in board.towers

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

    fun waveRoster(wave: Int): List<EnemyType> {
        val w = wave.coerceIn(1, MAX_WAVES)
        return buildList {
            when (w) {
                1 -> repeat(6) { add(EnemyType.WALKER) }
                2 -> repeat(8) { add(EnemyType.WALKER) }
                3 -> {
                    repeat(5) { add(EnemyType.WALKER) }
                    repeat(4) { add(EnemyType.RUNNER) }
                }
                4 -> {
                    repeat(4) { add(EnemyType.WALKER) }
                    repeat(2) { add(EnemyType.TANK) }
                    repeat(4) { add(EnemyType.WALKER) }
                }
                5 -> {
                    repeat(4) { add(EnemyType.WALKER) }
                    repeat(3) { add(EnemyType.RUNNER) }
                    add(EnemyType.BOSS)
                }
                else -> {
                    val walkers = 4 + w / 2
                    val runners = 2 + w / 3
                    val tanks = 1 + w / 4
                    repeat(walkers) { add(EnemyType.WALKER) }
                    repeat(runners) { add(EnemyType.RUNNER) }
                    repeat(tanks) { add(EnemyType.TANK) }
                    if (w % 5 == 0) {
                        add(EnemyType.BOSS)
                    }
                }
            }
        }
    }

    fun scaledHp(type: EnemyType, wave: Int): Int {
        val multiplier = 1.0 + (wave.coerceAtLeast(1) - 1) * 0.16
        return (type.baseHp * multiplier).roundToInt().coerceAtLeast(type.baseHp)
    }

    fun startNextWave(board: TowerDefenceBoard): TowerDefenceBoard {
        if (board.gameOver || board.phase == WavePhase.WAVE) return board
        val nextWave = board.wave + 1
        if (nextWave > MAX_WAVES) return board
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

        var spawnQueue = board.spawnQueue
        var spawnCooldown = board.spawnCooldown
        var nextEnemyId = board.nextEnemyId
        val activeEnemies = board.enemies.toMutableList()

        // 1. Spawn next enemy if ready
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
                spawnCooldown = if (type == EnemyType.TANK || type == EnemyType.BOSS) 3 else 2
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
                if (nextIndex >= PATH.size) {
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
                won = false,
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
                    currentHp > 0 && distance(tower.cell, PATH[enemy.pathIndex]) <= range
                }
                .maxWithOrNull(compareBy<Enemy> { it.pathIndex }.thenByDescending { -it.hp })

            if (target == null) {
                updatedTowers[tower.cell] = tower
                continue
            }

            val targetCell = PATH[target.pathIndex]
            shots.add(ShotEffect(fromCell = tower.cell, toCell = targetCell, type = tower.type))
            updatedTowers[tower.cell] = tower.copy(cooldown = tower.type.fireCooldown)

            val dmg = tower.damage()
            if (tower.type.splashRadius > 0f) {
                for (enemy in movedEnemies) {
                    val enemyCell = PATH[enemy.pathIndex]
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

        // 5. Check wave completion
        val waveCleared = spawnQueue.isEmpty() && survivingEnemies.isEmpty()
        if (waveCleared) {
            gold += 15 + board.wave * 3
            score += board.wave * 25
            val clearedTowers = updatedTowers.mapValues { (_, t) -> t.copy(cooldown = 0) }
            if (board.wave >= MAX_WAVES) {
                return board.copy(
                    gold = gold,
                    lives = lives,
                    score = score,
                    kills = kills,
                    towers = clearedTowers,
                    enemies = emptyList(),
                    spawnQueue = emptyList(),
                    spawnCooldown = 0,
                    nextEnemyId = nextEnemyId,
                    lastShots = shots,
                    gameOver = true,
                    won = true,
                )
            }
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
