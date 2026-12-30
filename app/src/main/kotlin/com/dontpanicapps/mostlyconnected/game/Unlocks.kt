package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Metric

/** Qualcosa che il giocatore può usare da adesso. [key] lo ricorda finché non lo ha visto. */
sealed interface Unlock {
    val key: String

    data class World(val world: Int) : Unlock { override val key get() = "$WORLD$world" }
    data class Card(val metric: Metric) : Unlock { override val key get() = "$CARD${metric.key}" }
    data class Tool(val tool: LabTool) : Unlock { override val key get() = "$TOOL${tool.name}" }
    data object Daily : Unlock { override val key get() = "${MODE}daily" }
    data object Series : Unlock { override val key get() = "${MODE}series" }
    data class Look(val look: NodeLook) : Unlock { override val key get() = "$STYLE${look.name}" }
    data class Board(val board: BoardStyle) : Unlock { override val key get() = "${STYLE}board-${board.name}" }
    /** I traguardi ottenuti fuori da una partita: quelli di una partita stanno già nel risultato. */
    data class Award(val achievement: Achievement) : Unlock { override val key get() = "$AWARD${achievement.name}" }

    companion object {
        const val WORLD = "world:"
        const val CARD = "card:"
        const val TOOL = "tool:"
        const val MODE = "mode:"
        const val STYLE = "style:"
        const val AWARD = "award:"

        /** Cosa si è aperto passando da [a] a [b], dalla cosa più importante. */
        fun between(a: Progress, b: Progress): List<Unlock> {
            // Lo sblocco completo delle versioni di prova non è una conquista.
            if (a.unlockAll || b.unlockAll) return emptyList()
            return buildList {
                for (w in Content.worlds.indices.map { it + 1 }) if (b.isWorldOpen(w) && !a.isWorldOpen(w)) add(World(w))
                for (t in LabTool.entries) if (t.isOpen(b) && !t.isOpen(a)) add(Tool(t))
                if (b.dailyOpen && !a.dailyOpen) add(Daily)
                if (b.seriesOpen && !a.seriesOpen) add(Series)
                for (m in Metric.entries) if (m in b.pool && m !in a.pool) add(Card(m))
                for (x in b.achievements - a.achievements) add(Award(x))
                for (l in NodeLook.entries) if (b.has(l) && !a.has(l)) add(Look(l))
                for (s in BoardStyle.entries) if (b.has(s) && !a.has(s)) add(Board(s))
            }
        }
    }
}
