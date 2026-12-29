# Decisioni

## Regole e metriche

- **Si validano i vincoli, mai la somiglianza con una soluzione.** Quasi ogni livello ammette molte soluzioni.
- **Centralità per componente.** Si calcolano e si confrontano dentro la componente del nodo o dell'arco. Si chiede il massimo o il minimo, con parità ammessa. Uniche eccezioni: closeness = 1 e betweenness = 0.
- **Almeno 3 nodi nella componente** per i vincoli di massimo e minimo. Altrimenti basterebbe isolare una coppia. Regola confermata dal committente.
- **Cammino minimo e cammino sono vincoli diversi.** Il secondo chiede che esista un cammino semplice di quella lunghezza, anche se ce n'è uno più corto.
- **Grafo non connesso:** eccentricità e diametro sono infiniti.
- **Fuori dal gioco:** triangoli e clustering nei bipartiti (sempre 0), closeness nei diretti e nei bipartiti (dipende dalla convenzione).
- **Uscire da un livello della serie infinita la conclude.** Altrimenti si potrebbe uscire finché non capita un livello facile. Se è Android a chiudere l'app, la partita invece riprende.

## Livelli

- **Mai nominare una misura non ancora introdotta.** Vale per schede, vincoli, commenti, laboratorio, quaderno e livelli generati.
- **Sfida del giorno per mondo raggiunto.** Prima usava tutte le misure, anche sconosciute. Ora chi ha raggiunto lo stesso mondo riceve lo stesso livello.
- **Livelli 1-9 e 1-10 semplificati** rispetto al prototipo: erano i più duri per il risolutore pur essendo nel primo mondo.
- **La difficoltà è stimata, non provata con persone.** Combina iterazioni del risolutore, nodi, metriche e margine di budget. Va ricalibrata con giocatori veri. L'app non registra ancora i dati necessari: tempi e tentativi per livello.
- **Ripasso di "grafo bipartito":** usa il livello 6-2 e non il generatore, perché con i due insiemi già dati il vincolo sarebbe sempre vero.

## Interfaccia

Tre direzioni valutate a parole, senza bozzetti:

1. **Nodi ed elastici:** **scelta.** Rende fisico il gesto principale, tendere un arco, senza rubare spazio al grafo. È anche la direzione del prototipo web già provato.
2. **Mappa della metropolitana:** molto leggibile, ma suggerisce percorsi e orari, non reti qualsiasi.
3. **Costellazioni:** suggestiva, ma scura per natura e con poco contrasto per i valori sulla tavola.

- **Palette calda e sobria.** La prima versione aveva un colore acceso per mondo: il committente l'ha trovata infantile e faticosa. La seconda, grigia e blu, era un po' fredda. Ora il fondo è avorio, il colore principale verde petrolio, l'accento mattone segnala solo errori ed evidenze. L'albicocca è riservata a Edgar, al livello scelto e alle novità.
- **Contrasti dei colori di testo e controlli:** almeno 5:1 nel tema chiaro e 7:1 in quello scuro, oltre il 4,5:1 di WCAG AA.
- **Logo:** una griglia 3×3 da sudoku in cui un cammino visita tutti i nodi una volta sola e disegna una G. Il nodo centrale è Edgar.
- **Edgar** (da *edge*) reagisce a ciò che succede: saluta, indica, pensa, si dispiace, festeggia. È disegnato in codice, senza file esterni. È muto per TalkBack e si può nascondere.
- **Apertura animata** di circa due secondi, solo all'avvio a freddo. Si salta con un tocco e non compare se c'è una partita da riprendere o se le animazioni di sistema sono disattivate.
- **Pagina iniziale:** un'azione principale, il viaggio, poi le altre modalità spiegate in una riga ciascuna. Quelle bloccate dicono come si aprono.
- **Viaggio, un mondo per pagina.** La mappa unica era confusa e non reggeva l'aggiunta di mondi. Toccare un livello mostra cosa aspettarsi prima di entrarci.
- **Trascinare collega, tenere premuto sposta.** Nel prototipo il trascinamento spostava i nodi. Collegare è il gesto più frequente e merita quello più diretto.
- **Schede dei vincoli compatte:** con 7 vincoli e 10 nodi tutto sta in 360×640 dp. La frase completa compare sotto la tavola quando tocchi il vincolo.
- **I vincoli non diventano verdi in tempo reale.** Serve una verifica, oppure la Sonda, che ha un costo.

## Tecnica

- **JSON letto e scritto a mano** nel salvataggio, senza plugin: il formato è piccolo, con versione, e tollera campi sconosciuti.
- **Generatore deterministico:** PRNG proprio, limiti in iterazioni, `StrictMath`. Un test ne fissa l'impronta: se cambia, cambia anche la sfida del giorno.
- **Nessuna libreria di navigazione né di icone:** poche schermate, icone disegnate per l'app.

## Pubblicità: predisposta e spenta

`AdsGateway` ha una sola implementazione, `NoAds`, che non fa nulla. `BuildConfig.ADS_ENABLED` è `false` in tutte le varianti. Il flusso di compilazione fallisce se l'APK chiede il permesso `INTERNET`.

L'unico punto di chiamata è tra un livello vinto e il successivo, con almeno 6 livelli risolti. Un test lo verifica.

Per attivarla serviranno:

1. un SDK pubblicitario e un'implementazione di `AdsGateway`, scelta in `GraphSudokuApp`;
2. i permessi di rete e la rimozione del controllo nella CI;
3. la raccolta del consenso richiesta dal GDPR prima di qualsiasi annuncio;
4. l'aggiornamento della dichiarazione sulla sicurezza dei dati nel Play Store, della privacy sul sito e del testo nelle impostazioni;
5. la scelta del pubblico: se include minorenni, valgono le norme del Play Store per le famiglie.

## Da confermare

- **Identificativo del pacchetto:** `com.dontpanicapps.graphsudoku`. Dopo la prima pubblicazione non si può più cambiare.
- **Licenza del codice e autore nei crediti.**
- **Firma di rilascio:** oggi la CI produce solo l'APK di debug.

## Non ancora verificato

- Prove su telefoni reali: prestazioni, vibrazione, suoni, TalkBack.
- TalkBack ascoltato da una persona: etichette e azioni ci sono e i test le usano, ma l'esperienza va provata.
- Equilibrio della difficoltà e dei tempi con giocatori veri.
