package com.dontpanicapps.mostlyconnected.game

/** Avatar del profilo, in tre famiglie. */
enum class Avatar(val family: Family) {
    CALM(Family.ED), HELLO(Family.ED), HAPPY(Family.ED), CURIOUS(Family.ED), SHY(Family.ED), GUIDE(Family.ED),
    CAT(Family.ANIMALS), FOX(Family.ANIMALS), OWL(Family.ANIMALS), OCTOPUS(Family.ANIMALS), BEE(Family.ANIMALS), SPIDER(Family.ANIMALS),
    HUB(Family.NETWORKS), RING(Family.NETWORKS), CLIQUE(Family.NETWORKS), BRANCH(Family.NETWORKS), TWINS(Family.NETWORKS), MATCH(Family.NETWORKS);

    enum class Family { ED, ANIMALS, NETWORKS }
}

/** Il nome resta sul telefono: nelle classifiche compare quello di Play Giochi. */
data class Profile(val name: String = "", val avatar: Avatar = Avatar.CALM) {
    companion object {
        const val MAX_NAME = 20
        fun clean(name: String) = name.replace(Regex("\\s+"), " ").trimStart().take(MAX_NAME)
    }
}

/**
 * Fasce della sfida del giorno. Chi è nella stessa fascia riceve lo stesso livello, così i punteggi
 * si possono confrontare. [world] è il mondo di partenza: la sfida usa solo le misure fino a lì.
 */
enum class DailyBand(val world: Int) {
    BEGINNERS(1), EXPLORERS(2), NAVIGATORS(5), STRATEGISTS(10), MASTERS(13), RESEARCHERS(19), PIONEERS(28);

    companion object {
        fun of(knownWorlds: Int) = entries.last { it == BEGINNERS || it.world <= knownWorlds }
    }
}

/** Da dove vengono i punti. Tutto si ricava dai progressi: rigiocare un livello facile non ne aggiunge. */
data class Breakdown(
    val stars: Int, val dailyWins: Int, val daily: Int, val series: Int, val awards: Int,
) {
    val journey get() = stars * Points.STAR
    val achievements get() = awards * Points.ACHIEVEMENT
    val total get() = journey + daily + series + achievements
}

object Points {
    const val STAR = 10
    /** Un livello della serie vale da 10 a 60 punti, 5 in più per ogni gradino di difficoltà. */
    const val SERIES = 10
    fun series(step: Int) = SERIES + 5 * step
    const val ACHIEVEMENT = 50
    const val DAILY_MAX = 100
    private const val DAILY_WIN = 40

    fun of(p: Progress) = Breakdown(p.totalStars, p.dailyWins, p.dailyPoints, p.seriesScore, p.achievements.size)

    /** 40 per la vittoria, fino a 40 per il tempo, fino a 20 per le verifiche. Chi si riscatta dopo una sconfitta ne prende 40. */
    fun daily(seconds: Int, attempts: Int, won: Boolean, retried: Boolean = false): Int = when {
        !won -> 0
        retried -> DAILY_WIN
        else -> DAILY_WIN + 40 * (Game.DAILY_LIMIT - seconds).coerceIn(0, Game.DAILY_LIMIT) / Game.DAILY_LIMIT + 10 * (Game.ATTEMPTS - attempts).coerceIn(0, 2)
    }

    /** Punti con cui inizia un livello del giocatore: 0, 100, 300, 600, 1000… */
    fun start(level: Int) = 50 * level * (level - 1)
    fun level(total: Int): Int = generateSequence(1) { it + 1 }.first { start(it + 1) > total }
}
