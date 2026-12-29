# GraphSudoku

Un gioco per Android in cui costruisci un grafo che rispetti tutti i vincoli del livello. Ogni partita insegna una metrica della network science usandola.

> 10 nodi, massimo 15 archi. Due componenti. Clustering di 2 = 2/3. Il nodo 7 ha la closeness massima.

<p>
  <img src="https://github.com/Don-t-Panic-Apps/GraphSudoku/raw/schermate/inizio-mappa.png" width="200" alt="Mappa della campagna">
  <img src="https://github.com/Don-t-Panic-Apps/GraphSudoku/raw/schermate/chiaro-verifica.png" width="200" alt="Un livello dopo la verifica">
  <img src="https://github.com/Don-t-Panic-Apps/GraphSudoku/raw/schermate/chiaro-scheda.png" width="200" alt="Scheda interattiva della betweenness">
  <img src="https://github.com/Don-t-Panic-Apps/GraphSudoku/raw/schermate/tipi-bipartito.png" width="200" alt="Un livello con un grafo bipartito">
</p>

## Cosa contiene

- **Campagna:** 60 livelli in 6 mondi, dai gradi alle centralità, ai grafi diretti e bipartiti.
- **25 schede interattive:** nessuna metrica compare in un livello prima di essere spiegata.
- **Sfide:** sfida del giorno uguale per tutti, serie infinita, ripasso delle metriche deboli.
- **Laboratorio:** tavola libera con le metriche dal vivo.
- **Quaderno:** glossario, padronanza per metrica e traguardi.

Funziona senza rete, senza account e senza raccogliere dati.

## Compilare

Servono JDK 17 o successivo e l'SDK Android 36.

```bash
./gradlew :app:assembleDebug      # APK in app/build/outputs/apk/debug
./gradlew test                    # tutti i test
./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest'   # schermate in app/build/schermate
```

Ogni modifica all'app produce un APK di prova, scaricabile dagli allegati del flusso **App Android** nella scheda Actions.

## Struttura

| Percorso | Contenuto |
|---|---|
| `engine/` | Kotlin puro: grafo, metriche, vincoli, validazione, risolutore, generatore |
| `content/` | Livelli e schede in JSON, con il loro lettore |
| `app/` | App Compose: `game` (regole, senza Android), `data`, `ui`, `audio`, `ads` |
| `site/` | Sito web e versione giocabile nel browser |

I tre flussi di GitHub Actions sono indipendenti:

| Flusso | Si avvia quando cambiano |
|---|---|
| `android.yml` | `app/`, `engine/`, `content/`, configurazione Gradle |
| `schermate.yml` | `app/src/`: ridisegna le schermate nel ramo `schermate` |
| `site.yml` | `site/` |

Modificare questo README non avvia nulla.

## Aggiungere un livello

1. Aggiungi una voce in `content/src/main/resources/campaign.json`. I nomi dei vincoli (`t`) sono in `ConstraintType`.
2. Indica in `solution` una soluzione qualsiasi: serve a dimostrare che il livello è risolvibile, mai a giudicare il giocatore.
3. Esegui `./gradlew :content:test`: controlla soluzione, budget, ordine delle metriche e livelli banali.

## Aggiungere una metrica

1. Calcolala in `Metrics` e aggiungi `Metric` e `ConstraintType`.
2. Gestiscila in `Checker` (valore, lettura, evidenza) e in `Generator.candidate`.
3. Aggiungi la scheda in `tutorials.json`, i testi in `strings_content.xml` e `ContentTexts.kt`, l'icona in `Components.kt`.
4. Aggiungi i valori di riferimento a `golden_metrics.json`, calcolati con networkx.
5. Se cambiano i livelli generati, aumenta `Generator.VERSION` e aggiorna l'impronta nel test.

Le scelte di progetto e le convenzioni sulle metriche sono in [DECISIONS.md](DECISIONS.md).

## Licenze

Il carattere [Figtree](third_party/FIGTREE_OFL.txt) è distribuito con licenza SIL Open Font 1.1. Per il codice non è stata ancora scelta una licenza.
