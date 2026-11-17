package com.movchia.app.ui.screens.memory_game

import kotlin.random.Random

/** Elemento vial que aparece en una pareja de fichas. */
data class MemoryItem(val key: String, val emoji: String, val label: String)

/** Ficha del tablero. Dos fichas con el mismo [item] forman una pareja. */
data class MemoryCard(val id: Int, val item: MemoryItem)

/**
 * Lógica pura del juego "Parejas Viales" (niños): tablero de fichas boca
 * abajo, se destapan de dos en dos y se buscan las parejas iguales.
 *
 * - [faceUp]: índices de las fichas destapadas que aún no se resolvieron (0, 1 o 2).
 * - [matched]: ids de las fichas ya emparejadas (quedan destapadas para siempre).
 * - Cuando hay dos fichas destapadas distintas, el tablero queda "bloqueado"
 *   hasta que la pantalla llame a [resolve] (tras una pausa para que el niño las vea).
 */
data class MemoryGame(
    val cards: List<MemoryCard>,
    val faceUp: List<Int> = emptyList(),
    val matched: Set<Int> = emptySet(),
    val moves: Int = 0,
) {
    val pairs: Int get() = cards.size / 2
    val pairsFound: Int get() = matched.size / 2
    val finished: Boolean get() = cards.isNotEmpty() && matched.size == cards.size

    /** Hay dos fichas destapadas que no coinciden: hay que esperar a [resolve]. */
    val awaitingResolve: Boolean get() = faceUp.size == 2

    fun isFaceUp(index: Int): Boolean = index in faceUp || cards[index].id in matched

    /** Destapa la ficha [index]. Si no se puede (bloqueado, ya destapada), devuelve el mismo estado. */
    fun flip(index: Int): MemoryGame {
        if (index !in cards.indices || awaitingResolve || isFaceUp(index)) return this
        val up = faceUp + index
        if (up.size < 2) return copy(faceUp = up)
        val (a, b) = up
        val isPair = cards[a].item.key == cards[b].item.key
        return if (isPair) {
            copy(faceUp = emptyList(), matched = matched + cards[a].id + cards[b].id, moves = moves + 1)
        } else {
            copy(faceUp = up, moves = moves + 1)
        }
    }

    /** Vuelve a tapar las dos fichas que no coincidieron. */
    fun resolve(): MemoryGame = if (awaitingResolve) copy(faceUp = emptyList()) else this

    /**
     * Estrellas según la cantidad de intentos: 3 si casi no falló, 2 si falló
     * algo, 1 si terminó con muchos intentos. Nunca 0: el niño siempre gana algo.
     */
    val stars: Int
        get() = when {
            moves <= pairs + 2 -> 3
            moves <= pairs * 2 -> 2
            else -> 1
        }

    val pointsEarned: Int get() = stars * POINTS_PER_STAR

    companion object {
        const val POINTS_PER_STAR = 10
        const val DEFAULT_PAIRS = 6

        /** Catálogo de elementos viales. Se eligen [DEFAULT_PAIRS] al azar en cada partida. */
        val catalog: List<MemoryItem> = listOf(
            MemoryItem("semaforo", "🚦", "Semáforo"),
            MemoryItem("pare", "🛑", "Pare"),
            MemoryItem("peaton", "🚶", "Peatón"),
            MemoryItem("cebra", "🚸", "Paso cebra"),
            MemoryItem("bicicleta", "🚲", "Bicicleta"),
            MemoryItem("casco", "⛑️", "Casco"),
            MemoryItem("bus", "🚌", "Bus escolar"),
            MemoryItem("agente", "👮", "Agente de tránsito"),
            MemoryItem("obras", "🚧", "Obras en la vía"),
            MemoryItem("cinturon", "💺", "Cinturón"),
        )

        fun start(
            pairs: Int = DEFAULT_PAIRS,
            items: List<MemoryItem> = catalog,
            random: Random = Random.Default,
        ): MemoryGame {
            val chosen = items.shuffled(random).take(pairs.coerceIn(1, items.size))
            val cards = chosen.flatMap { listOf(it, it) }
                .shuffled(random)
                .mapIndexed { i, item -> MemoryCard(id = i, item = item) }
            return MemoryGame(cards = cards)
        }
    }
}
