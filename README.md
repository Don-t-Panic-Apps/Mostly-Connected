<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/immagini/testata-dark.svg">
  <img src="docs/immagini/testata-light.svg" width="100%" alt="Mostly Connected. A mostly harmless journey through Network Science. Ed, un nodo arancione con un asciugamano, sta al centro di una M fatta di nodi.">
</picture>

# Mostly Connected

Un gioco per Android per imparare la network science giocando: costruisci reti che rispettano le regole, trova comunità, ferma contagi, leggi matrici. Ogni partita insegna una misura usandola.

> 10 nodi, massimo 15 archi. Due componenti. Clustering di 2 = 2/3. Il nodo 7 ha la closeness massima.

**28 mondi · 280 livelli · 122 misure · 137 schede · italiano e inglese.** Senza rete, senza account, senza raccogliere dati.

<p align="center">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/chiaro-home.png" width="23%" alt="Pagina iniziale con Ed">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/mondo-5.png" width="23%" alt="Il mondo Centralità">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/chiaro-verifica.png" width="23%" alt="Un livello dopo la verifica">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/giochi-traccia.png" width="23%" alt="Traccia: un percorso che visita ogni nodo una volta sola">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/mondo-15-3-gioco.png" width="23%" alt="Lettura: domande su una matrice di adiacenza">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/mondo-19-3-gioco.png" width="23%" alt="Due comunità k-clique che condividono un nodo">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/mondo-21-7-inizio.png" width="23%" alt="Soglie: un nodo bloccato">
  <img src="https://github.com/Don-t-Panic-Apps/Mostly-Connected/raw/schermate/lab-CONTAGION.png" width="23%" alt="Laboratorio: un contagio passo dopo passo">
</p>

## Il viaggio

| Tappa | Mondi |
|---|---|
| **Le basi** | Basi · Cammini · Cicli e percorsi · Struttura |
| **Chi conta, chi si lega, cosa regge** | Centralità · Affinità e legami · Amici e nemici · Resilienza · Nuclei e crolli · Previsioni |
| **Altre forme di rete** | Diretti · Motivi · Bipartiti · Colori e flussi · Reti e matrici · Modelli di rete · Vista da vicino |
| **Gruppi** | Comunità · Algoritmi di comunità |
| **Cosa succede sulle reti** | Contagi · Soglie variabili · Opinioni · Folle e piattaforme |
| **Oltre la rete statica** | Reti nel tempo · Comunità nel tempo · Reti a strati · Ipergrafi · Facce e buchi |

## Cosa contiene

- **Ed:** un nodo con braccia elastiche che presenta le misure e commenta le partite. Si può nascondere.
- **Viaggio:** 280 livelli in 28 mondi, da cosa è un arco ai complessi simpliciali, uno per pagina, ciascuno con una forma che ne racconta il tema.
- **Dieci modi di risolvere:** costruire una rete; **Gruppi**, dividerla in comunità; **Scelta**, trovare i nodi giusti da infettare, vaccinare o informare; **Sequenza**, decidere l’ordine di tagli, conversazioni e contatti; **Ipergrafo**, decidere chi sta in ogni iperarco; **Traccia**, percorrerla passando una volta sola da ogni arco o da ogni nodo; **Attacco**, spezzarla con poche rimozioni; **Prossimo legame**, dire quale arco prevede ogni misura; **Matrice**, riempirla o riordinarla a blocchi; **Lettura**, rispondere a domande guardando solo la matrice.
- **122 lezioni interattive:** nessun testo nomina una misura prima di averla presentata. Lo controlla `ProgressionTest`. Ogni simbolo delle formule è spiegato nella scheda.
- **Sfide:** sfida del giorno, uguale per chi è nella stessa fascia, serie infinita, ripasso delle metriche deboli. Usano tutti i giochi, solo con misure già incontrate.
- **Laboratorio:** tavola libera in undici modalità: misure, algoritmi passo passo, matrici, comunità, contagi, opinioni, tempo, amici e nemici, guasti, strati e ipergrafi. Ognuna si apre quando i suoi concetti chiave sono stati presentati.
- **Raccolte:** livelli del viaggio o creati nel laboratorio, da mandare come QR in un'immagine o come link. Chi le riceve può rimandare il risultato. Tutto sta nel link: non c'è un server.
- **Prova d'esame:** 3 o 6 esercizi misti con un tempo unico, senza aiuti, corretti alla consegna in trentesimi.
- **Promemoria:** al massimo una notifica al giorno, senza suono e spenta finché non la si chiede, per la sfida non ancora giocata o le schede in scadenza. A chi non apre l'app arriva sempre più di rado, e dopo due settimane più.
- **Arrivi:** ogni mondo che si apre ha la sua animazione a schermo pieno, con Ed che ci arriva: un ponte di triangoli, un passo nel vuoto, un lazo che prende più nodi. Si rivedono dal viaggio. Anche la serie infinita, ogni cinque livelli di fila, e la sfida del giorno hanno le loro scene, nelle vittorie e nelle sconfitte.
- **Widget:** Ed sulla schermata Home, con sfida di oggi, schede da ripassare e prossimo livello. Tre misure ridimensionabili, trasparenza e colori a scelta.
- **Profilo:** nome, avatar, livello e dettaglio dei punti.
- **Classifiche:** punti, sfida del giorno e serie, con Google Play Giochi. Pronte ma spente: per accenderle vedi [docs/CLASSIFICHE.md](docs/CLASSIFICHE.md).
- **137 schede:** disegno, definizione formale, formula con ogni simbolo spiegato, parole semplici ed esempio verificato dal motore. Si raccolgono giocando; 15 approfondimenti si aggiungono insieme alla misura che li introduce.
- **Quiz delle schede:** risposte multiple o schede da girare, dieci nuove al giorno. Quando ripresentarle lo decide [FSRS-6](https://github.com/open-spaced-repetition/py-fsrs), un modello della memoria.
- **Calcolatrice:** compare nei livelli che chiedono un conto, con la formula in vista e risultati in frazioni. Si spiega la prima volta.
- **Suggerimenti:** 3 al giorno per ogni mondo, e 3 per sfida, serie e ripasso insieme.
- **Due lingue:** italiano e inglese. Si segue quella del telefono, e l’inglese se non è tradotta; nelle impostazioni si può scegliere.
- **Quaderno:** glossario, padronanza per metrica e 39 traguardi.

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
| `app/` | App Compose: `game` (regole, senza Android), `data`, `ui`, `audio`, `online` (classifiche), `ads` |
| `strumenti/` | Script per tarare la difficoltà e creare immagini e suoni |
| `site/` | Sito web, con qualche rompicapo di prova |
| `docs/` | Guide a pubblicazione e classifiche, immagini del README |

I flussi di GitHub Actions sono indipendenti:

| Flusso | Si avvia quando cambiano |
|---|---|
| `android.yml` | `app/`, `engine/`, `content/`, configurazione Gradle |
| `schermate.yml` | `app/src/`: ridisegna le schermate nel ramo `schermate` (`schermate-anteprima` per le pull request) |
| `site.yml` | `site/` |
| `rilascio.yml` | a mano: pacchetto firmato per il Play Store, vedi [docs/PUBBLICAZIONE.md](docs/PUBBLICAZIONE.md) |

Modificare questo README non avvia nulla.

## Livelli con il grafo dato

`Scenarios` contiene una ricetta per ogni misura che non si costruisce arco per arco: cerca un grafo adatto, calcola il risultato migliore possibile e lo usa come obiettivo. Le stesse ricette danno i livelli del viaggio, della serie, della sfida e del ripasso. Le regole sono in `Arena`.

## Raccolte e link

`Share` scrive una raccolta in pochi byte: numeri del viaggio, oppure rete e regole dei livelli creati. Il testo finisce dopo il `#` del link `…/apri/`, che il browser non manda al sito; la pagina lo passa all'app. L'app apre anche immagini e messaggi condivisi con lei.

Un livello che arriva da fuori si rifiuta se è troppo grande, ha regole ignote o la sua soluzione non funziona. Se i livelli del viaggio cambiano numero, aumenta `CAMPAIGN` in `Share`.

L'indirizzo è in `Share.BASE` e nel manifesto: vanno cambiati insieme se il sito si sposta. Chi ha l'app installata apre i link direttamente, senza passare dal browser: Android lo permette perché il repository `Don-t-Panic-Apps.github.io` contiene `.well-known/assetlinks.json`, con l'impronta della chiave di firma. Se la chiave cambia, va aggiunta lì.

## Tarare la difficoltà

Da Impostazioni → Dati di gioco si esporta un file con com'è andata ogni partita, senza nomi. Con i file di più persone:

```bash
python3 strumenti/tara-difficolta.py *.csv
```

segnala i livelli troppo duri, troppo facili o con poco tempo, e dice se i gradini della serie corrispondono a ciò che succede davvero.

## Aggiungere una scheda

Le schede sono in `content/src/main/resources/cards.json`: definizione, formula, parole semplici, esempio e disegno. L'esempio dichiara cosa afferma, in `checks` o con un livello già risolto, e un test lo verifica.

Le parole in inglese stanno in `cards_en.json`; la formula compare solo se contiene parole o decimali.

Ogni formula ha una `legend`: un significato per ogni simbolo. `ContentTest` si ferma se una lettera o un segno resta senza spiegazione.

## Testi e lingue

`values/` è in inglese, perché Android la usa per tutte le lingue non tradotte. `values-it/` è in italiano. Ogni testo nuovo va in tutte e due: `LanguageTest` controlla che esista e abbia gli stessi segnaposto, `ProgressionTest` applica alle due lingue la regola delle parole non ancora introdotte.

Il sito segue la stessa regola: le pagine italiane passano a `site/en/` se il dispositivo non è in italiano e non si è scelta una lingua. Si modifica solo la pagina italiana, con la traduzione in `site/inglese.mjs`; `node site/genera-contenuti.mjs` riscrive quella inglese e si ferma se manca un testo.

## Aggiungere un livello

1. Aggiungi una voce in `content/src/main/resources/campaign.json`. I nomi dei vincoli (`t`) sono in `ConstraintType`.
2. Indica in `solution` una soluzione qualsiasi: serve a dimostrare che il livello è risolvibile, mai a giudicare il giocatore.
3. Esegui `./gradlew :content:test`: controlla soluzione, budget, ordine delle metriche e livelli banali.

Per un livello con il grafo dato aggiungi `play` (`trace`, `attack`, `predict`), `given` e `answer` al posto di `solution`.

## Aggiungere un mondo

1. Aggiungi il mondo e i suoi livelli in `campaign.json`, e le nuove misure come descritto sotto.
2. Aggiungi nome e descrizione in `strings.xml` e nelle liste `worldName` e `worldAbout`.
3. Se il mondo non è l'ultimo, i successivi cambiano numero: aumenta `Codec.VERSION` e converti i progressi in `migrate`.
4. Facoltativo: disegna la sua forma in `Shapes`, in `JourneyScreen.kt`. Senza, usa quella predefinita.

## Aggiornare il sito

Il sito presenta l'app, non la sostituisce: nella pagina ci sono tre rompicapi, una rete da misurare e cinque schede. `node site/genera-contenuti.mjs` prende dall'app i numeri (mondi, livelli, schede, traguardi, strumenti), i nomi dei mondi e le schede di esempio, e riscrive le pagine in inglese. Va eseguito dopo ogni modifica ai contenuti: il flusso del sito si ferma se non sono allineati.

Le immagini in `site/immagini` sono schermate vere: nascono in `ScreenshotTest` come `sito-it-*` e `sito-en-*`, e `python3 strumenti/immagini-sito.py` le copia dal ramo `schermate`. L'immagine per i social nasce da `python3 strumenti/immagine-social.py`. Per vedere il sito in locale basta `python3 -m http.server 8000 --directory site`. Un mondo nuovo va assegnato a una delle tappe di `index.html` (`data-da`, `data-a`, `data-mondi`).

## Aggiungere una metrica

1. Calcolala in `Metrics` e aggiungi `Metric` e `ConstraintType`.
2. Gestiscila in `Checker` (valore, lettura, evidenza) e in `Generator.candidate`.
3. Aggiungi la scheda in `tutorials.json`, i testi in `strings_content.xml` e `ContentTexts.kt`, l'icona in `Components.kt`.
4. Aggiungi i valori di riferimento a `golden_metrics.json` o `golden_new_metrics.json`, calcolati con networkx.
5. Se cambiano i livelli generati, aumenta `Generator.VERSION` e aggiorna l'impronta nel test.

Le scelte di progetto e le convenzioni sulle metriche sono in [DECISIONS.md](DECISIONS.md).

## Licenze

Il carattere [Figtree](third_party/FIGTREE_OFL.txt) è distribuito con licenza SIL Open Font 1.1. Per il codice non è stata ancora scelta una licenza.
