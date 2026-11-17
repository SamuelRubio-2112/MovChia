package com.movchia.app

import com.movchia.app.ui.screens.memory_game.MemoryGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MemoryGameTest {

    private fun game(pairs: Int = 4) = MemoryGame.start(pairs = pairs, random = Random(7))

    /** Índice de la otra ficha con el mismo elemento que [index]. */
    private fun MemoryGame.partnerOf(index: Int): Int =
        cards.indexOfFirst { it.item.key == cards[index].item.key && it.id != cards[index].id }

    private fun MemoryGame.mismatchOf(index: Int): Int =
        cards.indexOfFirst { it.item.key != cards[index].item.key }

    @Test
    fun `el tablero tiene dos fichas por elemento y todas boca abajo`() {
        val g = game(pairs = 5)
        assertEquals(10, g.cards.size)
        assertEquals(5, g.cards.groupBy { it.item.key }.size)
        assertTrue(g.cards.groupBy { it.item.key }.values.all { it.size == 2 })
        assertTrue(g.cards.indices.none(g::isFaceUp))
        assertFalse(g.finished)
    }

    @Test
    fun `pareja correcta queda emparejada y cuenta un intento`() {
        val g = game()
        val after = g.flip(0).flip(g.partnerOf(0))
        assertEquals(1, after.moves)
        assertEquals(1, after.pairsFound)
        assertTrue(after.isFaceUp(0))
        assertTrue(after.faceUp.isEmpty())
    }

    @Test
    fun `pareja incorrecta bloquea el tablero hasta resolver`() {
        val g = game()
        val wrong = g.mismatchOf(0)
        val after = g.flip(0).flip(wrong)
        assertTrue(after.awaitingResolve)
        assertEquals(1, after.moves)
        // Mientras está bloqueado no se puede destapar otra ficha.
        val third = after.cards.indices.first { it != 0 && it != wrong }
        assertSame(after, after.flip(third))
        val resolved = after.resolve()
        assertFalse(resolved.isFaceUp(0))
        assertFalse(resolved.isFaceUp(wrong))
        assertEquals(0, resolved.pairsFound)
    }

    @Test
    fun `tocar una ficha ya destapada o fuera de rango no cambia nada`() {
        val g = game().flip(2)
        assertSame(g, g.flip(2))
        assertSame(g, g.flip(99))
        assertSame(g, g.flip(-1))
    }

    @Test
    fun `partida perfecta termina con tres estrellas y puntos`() {
        var g = game(pairs = 4)
        while (!g.finished) {
            val first = g.cards.indices.first { !g.isFaceUp(it) }
            g = g.flip(first).flip(g.partnerOf(first))
        }
        assertTrue(g.finished)
        assertEquals(4, g.moves)
        assertEquals(3, g.stars)
        assertEquals(30, g.pointsEarned)
    }

    @Test
    fun `muchos intentos bajan a una estrella pero nunca a cero`() {
        var g = game(pairs = 4)
        repeat(9) {
            val wrong = g.mismatchOf(0)
            g = g.flip(0).flip(wrong).resolve()
        }
        assertEquals(9, g.moves)
        assertEquals(1, g.stars)
        assertEquals(10, g.pointsEarned)
    }
}
