package com.crowleysimon.games.towerdefence.engine

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TowerDefenceRulesTest {

    @Test
    fun `path is contiguous, unique, and within grid bounds`() {
        val path = TowerDefenceRules.PATH
        assertTrue(path.size >= 25)
        assertEquals(path.size, path.toSet().size)
        for (cell in path) {
            assertTrue(cell in 0 until TowerDefenceRules.CELLS)
        }
        for (i in 1 until path.size) {
            val prev = path[i - 1]
            val curr = path[i]
            val dist = abs(prev / TowerDefenceRules.SIZE - curr / TowerDefenceRules.SIZE) +
                abs(prev % TowerDefenceRules.SIZE - curr % TowerDefenceRules.SIZE)
            assertEquals("Step $i should be adjacent", 1, dist)
        }
    }

    @Test
    fun `build, upgrade, and sell towers update gold and board`() {
        val board = TowerDefenceRules.newBoard()
        val buildCell = TowerDefenceRules.DEFAULT_CURSOR
        assertFalse(TowerDefenceRules.isPathCell(buildCell))

        // Cannot build on path
        assertNull(TowerDefenceRules.buildTower(board, TowerDefenceRules.START_CELL, TowerType.ARCHER))

        // Build Archer (20g)
        val withArcher = TowerDefenceRules.buildTower(board, buildCell, TowerType.ARCHER)
        assertNotNull(withArcher)
        assertEquals(TowerDefenceRules.STARTING_GOLD - 20, withArcher!!.gold)
        assertEquals(1, withArcher.towers[buildCell]?.level)

        // Upgrade to Lv2 (20g) and Lv3 (40g)
        val lv2 = TowerDefenceRules.upgradeTower(withArcher, buildCell)
        assertNotNull(lv2)
        assertEquals(2, lv2!!.towers[buildCell]?.level)
        assertEquals(TowerDefenceRules.STARTING_GOLD - 40, lv2.gold)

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
        var board = TowerDefenceRules.newBoard()
        // Place 3 archers in the prime row-2 pocket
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
        assertEquals(6, board.kills)
        assertTrue(board.gold > goldBeforeWave)
        assertTrue(board.score > 0)
    }

    @Test
    fun `frost tower slows enemies and cannon tower deals splash damage`() {
        var board = TowerDefenceRules.newBoard().copy(gold = 200)
        // Row 2 col 2 is right beside (1,2) on the path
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

        // Cannon splash test: place two enemies at adjacent path indices near cannon
        val cannonCell = 2 * 9 + 2
        val cannonBoard = TowerDefenceBoard(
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
        var board = TowerDefenceRules.newBoard().copy(lives = 2)
        board = TowerDefenceRules.startNextWave(board)
        var ticks = 0
        while (!board.gameOver && ticks < 400) {
            board = TowerDefenceRules.step(board)
            ticks++
        }
        assertTrue(board.gameOver)
        assertFalse(board.won)
        assertEquals(0, board.lives)
    }

    @Test
    fun `clearing final wave marks victory`() {
        val finalWaveBoard = TowerDefenceBoard(
            wave = TowerDefenceRules.MAX_WAVES,
            phase = WavePhase.WAVE,
            towers = mapOf(2 * 9 + 2 to Tower(cell = 2 * 9 + 2, type = TowerType.CANNON, level = 3)),
            enemies = listOf(
                Enemy(id = 1, type = EnemyType.WALKER, pathIndex = 2, hp = 10, maxHp = 28, moveCooldown = 5),
            ),
            spawnQueue = emptyList(),
        )
        val after = TowerDefenceRules.step(finalWaveBoard)
        assertTrue(after.gameOver)
        assertTrue(after.won)
        assertEquals(1, after.kills)
    }
}
