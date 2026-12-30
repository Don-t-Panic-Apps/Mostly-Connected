package com.dontpanicapps.mostlyconnected.ads

/**
 * Punto di aggancio per un'eventuale pubblicità. Oggi non esiste alcun SDK né permesso di rete:
 * l'unica implementazione non fa nulla. Cosa serve per attivarla è descritto in DECISIONS.md.
 */
interface AdsGateway {
    /** Vero se il giocatore ha pagato per rimuoverla. */
    val removed: Boolean

    /** Unico momento ammesso: tra un livello vinto e il successivo, dal sesto livello risolto in poi. */
    fun betweenLevels()

    companion object {
        const val FIRST_LEVEL = 6
    }
}

object NoAds : AdsGateway {
    override val removed = false
    override fun betweenLevels() = Unit
}
