package com.crowleysimon.games.towerdefence.engine

import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TowerDefenceRulesTest {

    @Test
    fun `all 12 layouts are contiguous, unique, in bounds, and have buildable cursors`() {
        val layouts = TowerDefenceRules.LAYOUTS
        assertTrue("Expected at least 10 layouts", layouts.size >= 12)
        assertEquals(layouts.size, layouts.map { it.name }.toSet().size)
        assertEquals(layouts.size, layouts.map { it.path }.toSet().size)

        for (layout in layouts) {
            val path = layout.path
            assertTrue("${layout.name} path too short: ${path.size}", path.size >= 25)
            assertEquals("${layout.name} has duplicate path cells", path.size, path.toSet().size)
            for (cell in path) {
                assertTrue("${layout.name} cell out of bounds: $cell", cell in 0 until TowerDefenceRules.CELLS)
            }
            for (i in 1 until path.size) {
                val prev = path[i - 1]
                val curr = path[i]
                val dist = abs(prev / TowerDefenceRules.SIZE - curr / TowerDefenceRules.SIZE) +
                    abs(prev % TowerDefenceRules.SIZE - curr % TowerDefenceRules.SIZE)
                assertEquals("${layout.name} step $i should be adjacent", 1, dist)
            }
            assertTrue("${layout.name} cursor out of bounds", layout.defaultCursor in 0 until TowerDefenceRules.CELLS)
            assertFalse("${layout.name} cursor must not be on path", layout.defaultCursor in layout.pathSet)
        }
    }

    @Test
    fun `random layout selection excludes current layout`() {
        val rng = Random(42)
        for (currentId in TowerDefenceRules.LAYOUTS.indices) {
            val picked = TowerDefenceRules.pickRandomLayoutId(rng, excludeId = currentId)
            assertNotEquals(currentId, picked)
            assertTrue(picked in TowerDefenceRules.LAYOUTS.indices)
        }
    }

    @Test
    fun `build, upgrade, and sell towers update gold and board`() {
        val board = TowerDefenceRules.newBoard(layoutId = 0).copy(gold = 80)
        val buildCell = board.layout.defaultCursor
        assertFalse(TowerDefenceRules.isPathCell(board, buildCell))

        // Cannot build on path
        assertNull(TowerDefenceRules.buildTower(board, board.layout.startCell, TowerType.ARCHER))

        // Build Archer (20g)
        val withArcher = TowerDefenceRules.buildTower(board, buildCell, TowerType.ARCHER)
        assertNotNull(withArcher)
        assertEquals(60, withArcher!!.gold)
        assertEquals(1, withArcher.towers[buildCell]?.level)

        // Upgrade to Lv2 (20g) and Lv3 (40g)
        val lv2 = TowerDefenceRules.upgradeTower(withArcher, buildCell)
        assertNotNull(lv2)
        assertEquals(2, lv2!!.towers[buildCell]?.level)
        assertEquals(40, lv2.gold)

        val lv3 = TowerDefenceRules.upgradeTower(lv2, buildCell)
        assertNotNull(lv3)
        assertEquals(3, lv3!!.towers[buildCell]?.level)
        assertEquals(0, lv3.gold)

        // Max level cannot upgrade further
        assertNull(TowerDefenceRules.upgradeTower(lv3, buildCell))

        // Sell refunds 70% of 80g = 56g
        val sold = TowerDefenceRules.sellTower(lv3, buildCell)
        assertNotNull(sold)
        assertTrue(sold!!.towers.isEmpty())
        assertEquals(56, sold.gold)
    }

    @Test
    fun `towers defeat wave 1 and return to prep with bonus gold`() {
        var board = TowerDefenceRules.newBoard(layoutId = 0)
        // Place 3 archers in the prime row-2 pocket (60g of 65g starting gold)
        board = TowerDefenceRules.buildTower(board, 2 * 9 + 2, TowerType.ARCHER)!!
        board = TowerDefenceRules.buildTower(board, 2 * 9 + 4, TowerType.ARCHER)!!
        board = TowerDefenceRules.buildTower(board, 2 * 9 + 6, TowerType.ARCHER)!!
        val goldBeforeWave = board.gold

        board = TowerDefenceRules.startNextWave(board)
        assertEquals(1, board.wave)
        assertEquals(WavePhase.WAVE, board.phase)

        var ticks = 0
        while (board.phase == WavePhase.WAVE && !board.gameOver && ticks < 300) {
            board = TowerDefenceRules.step(board)
            ticks++
        }

        assertFalse(board.gameOver)
        assertEquals(WavePhase.PREP, board.phase)
        assertEquals(TowerDefenceRules.STARTING_LIVES, board.lives)
        assertEquals(7, board.kills)
        assertTrue(board.gold > goldBeforeWave)
        assertTrue(board.score > 0)
    }

    @Test
    fun `frost tower slows enemies and cannon tower deals splash damage`() {
        var board = TowerDefenceRules.newBoard(layoutId = 0).copy(gold = 200)
        board = TowerDefenceRules.buildTower(board, 2 * 9 + 2, TowerType.FROST)!!
        board = TowerDefenceRules.startNextWave(board)

        var sawSlowed = false
        repeat(40) {
            board = TowerDefenceRules.step(board)
            if (board.enemies.any { it.slowTicks > 0 }) {
                sawSlowed = true
            }
        }
        assertTrue("Frost tower should slow enemies", sawSlowed)

        val cannonCell = 2 * 9 + 2
        val cannonBoard = TowerDefenceBoard(
            layoutId = 0,
            wave = 1,
            phase = WavePhase.WAVE,
            towers = mapOf(cannonCell to Tower(cell = cannonCell, type = TowerType.CANNON)),
            enemies = listOf(
                Enemy(id = 1, type = EnemyType.TANK, pathIndex = 2, hp = 60, maxHp = 60, moveCooldown = 5),
                Enemy(id = 2, type = EnemyType.TANK, pathIndex = 3, hp = 60, maxHp = 60, moveCooldown = 5),
            ),
        )
        val afterCannon = TowerDefenceRules.step(cannonBoard)
        assertEquals(2, afterCannon.enemies.size)
        assertTrue("Both adjacent enemies should take splash damage", afterCannon.enemies.all { it.hp < 60 })
    }

    @Test
    fun `uncontested enemies leak and end the game`() {
        var board = TowerDefenceRules.newBoard(layoutId = 0).copy(lives = 2)
        board = TowerDefenceRules.startNextWave(board)
        var ticks = 0
        while (!board.gameOver && ticks < 400) {
            board = TowerDefenceRules.step(board)
            ticks++
        }
        assertTrue(board.gameOver)
        assertEquals(0, board.lives)
    }

    @Test
    fun `waves continue endlessly past wave 15 with steeper HP scaling`() {
        val wave15Board = TowerDefenceBoard(
            layoutId = 0,
            wave = 15,
            phase = WavePhase.WAVE,
            towers = mapOf(2 * 9 + 2 to Tower(cell = 2 * 9 + 2, type = TowerType.CANNON, level = 3)),
            enemies = listOf(
                Enemy(id = 1, type = EnemyType.WALKER, pathIndex = 2, hp = 10, maxHp = 100, moveCooldown = 5),
            ),
            spawnQueue = emptyList(),
        )
        val cleared = TowerDefenceRules.step(wave15Board)
        assertFalse(cleared.gameOver)
        assertEquals(WavePhase.PREP, cleared.phase)

        val wave16 = TowerDefenceRules.startNextWave(cleared)
        assertEquals(16, wave16.wave)
        assertEquals(WavePhase.WAVE, wave16.phase)
        assertTrue(wave16.spawnQueue.isNotEmpty())

        assertTrue(
            TowerDefenceRules.scaledHp(EnemyType.BOSS, 20) > TowerDefenceRules.scaledHp(EnemyType.BOSS, 10),
        )
        assertTrue(TowerDefenceRules.waveRoster(20).contains(EnemyType.BOSS))
    }
}
