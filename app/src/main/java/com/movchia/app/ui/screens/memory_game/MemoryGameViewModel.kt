package com.movchia.app.ui.screens.memory_game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movchia.app.data.local.PointsLocalStore
import com.movchia.app.data.model.AgeGroup
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** "Parejas Viales": estado del tablero y suma de puntos al terminar. */
class MemoryGameViewModel(
    private val pointsStore: PointsLocalStore,
) : ViewModel() {

    private val _game = MutableStateFlow(MemoryGame.start())
    val game: StateFlow<MemoryGame> = _game.asStateFlow()

    val totalPoints: StateFlow<Int> = pointsStore.points(AgeGroup.KIDS)

    private var resolveJob: Job? = null
    private var pointsAwarded = false

    fun flip(index: Int) {
        val next = _game.value.flip(index)
        if (next === _game.value) return
        _game.value = next
        if (next.awaitingResolve) {
            // Dejar ver las dos fichas antes de taparlas de nuevo.
            resolveJob?.cancel()
            resolveJob = viewModelScope.launch {
                delay(MISMATCH_DELAY_MS)
                _game.update { it.resolve() }
            }
        }
        if (next.finished && !pointsAwarded) {
            pointsAwarded = true
            pointsStore.add(AgeGroup.KIDS, next.pointsEarned)
        }
    }

    fun restart() {
        resolveJob?.cancel()
        pointsAwarded = false
        _game.value = MemoryGame.start()
    }

    private companion object {
        const val MISMATCH_DELAY_MS = 900L
    }
}
