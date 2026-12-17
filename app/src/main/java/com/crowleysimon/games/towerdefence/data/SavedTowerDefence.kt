package com.crowleysimon.games.towerdefence.data

import com.crowleysimon.games.towerdefence.engine.Enemy
import com.crowleysimon.games.towerdefence.engine.EnemyType
import com.crowleysimon.games.towerdefence.engine.Tower
import com.crowleysimon.games.towerdefence.engine.TowerDefenceRules
import com.crowleysimon.games.towerdefence.engine.TowerType
import com.crowleysimon.games.towerdefence.engine.WavePhase
import kotlinx.serialization.Serializable

@Serializable
data class SavedTowerDefence(
    val layoutId: Int = 0,
    val wave: Int = 0,
    val phase: WavePhase = WavePhase.PREP,
    val gold: Int = TowerDefenceRules.STARTING_GOLD,
    val lives: Int = TowerDefenceRules.STARTING_LIVES,
    val score: Int = 0,
    val kills: Int = 0,
    val towers: List<Tower> = emptyList(),
    val enemies: List<Enemy> = emptyList(),
    val spawnQueue: List<EnemyType> = emptyList(),
    val spawnCooldown: Int = 0,
    val nextEnemyId: Int = 1,
    val cursor: Int = TowerDefenceRules.layoutById(0).defaultCursor,
    val selectedTowerType: TowerType = TowerType.ARCHER,
    val fastForward: Boolean = false,
    val gameOver: Boolean = false,
)

@Serializable
data class StatsTowerDefence(
    val highScore: Int = 0,
    val bestWave: Int = 0,
    val gamesPlayed: Int = 0,
    val totalKills: Int = 0,
)
