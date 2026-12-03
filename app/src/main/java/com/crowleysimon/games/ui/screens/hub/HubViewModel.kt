package com.crowleysimon.games.ui.screens.hub

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.games.GameId
import com.crowleysimon.games.games.GameInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** One hub list row: the game's identity plus whether it can be resumed. */
data class HubGameRow(
    val id: GameId,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val inProgress: Boolean,
)

@HiltViewModel
class HubViewModel @Inject constructor(
    games: Set<@JvmSuppressWildcards GameInfo>,
) : ViewModel() {

    private val ordered = games.sortedBy { it.id.ordinal }

    val games: StateFlow<List<HubGameRow>> = if (ordered.isEmpty()) {
        MutableStateFlow(emptyList<HubGameRow>()).asStateFlow()
    } else {
        combine(
            ordered.map { info ->
                info.hasSavedGame
                    .catch { emit(false) }
                    .map { saved -> info.toRow(saved) }
            },
        ) { rows ->
            rows.toList()
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ordered.map { it.toRow(inProgress = false) },
        )
    }

    private fun GameInfo.toRow(inProgress: Boolean) = HubGameRow(
        id = id,
        titleRes = titleRes,
        subtitleRes = subtitleRes,
        inProgress = inProgress,
    )
}
