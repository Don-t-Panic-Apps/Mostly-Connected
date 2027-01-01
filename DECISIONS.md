# Decisioni

## Regole e metriche

- **Si validano i vincoli, mai la somiglianza con una soluzione.** Quasi ogni livello ammette molte soluzioni.
- **Centralità per componente.** Si calcolano e si confrontano dentro la componente del nodo o dell'arco. Si chiede il massimo o il minimo, con parità ammessa. Uniche eccezioni: closeness = 1 e betweenness = 0.
- **Almeno 3 nodi nella componente** per i vincoli di massimo e minimo. Altrimenti basterebbe isolare una coppia. Regola confermata dal committente.
- **Cammino minimo e cammino sono vincoli diversi.** Il secondo chiede che esista un cammino semplice di quella lunghezza, anche se ce n'è uno più corto.
- **Grafo non connesso:** eccentricità e diametro sono infiniti.
- **Fuori dal gioco:** triangoli e clustering nei bipartiti (sempre 0), closeness nei diretti e nei bipartiti (dipende dalla convenzione).
- **Una sconfitta nella serie azzera il conto, non la difficoltà:** scende di due gradini, così non si rifanno ogni volta i livelli facili e chi è in difficoltà trova comunque un po' di respiro. Vale anche per chi esce.
- **Ogni livello della serie vale da 10 a 60 punti** secondo il suo gradino di difficoltà, mostrati prima di giocarlo. Record e classifica contano i punti, non i livelli: una serie corta e difficile può superarne una lunga e facile.
- **La serie alterna le difficoltà** in un ritmo di quattro: respiro, normale, facile, impegnativo (−2, 0, −3, +1 rispetto al punto raggiunto). Il ritmo è fisso e non casuale: i record restano confrontabili.
- **Uscire da un livello della serie infinita la conclude.** Altrimenti si potrebbe uscire finché non capita un livello facile. Se è Android a chiudere l'app, la partita invece riprende.

- **Omofilia con l'indice di Newman.** Confronta la quota di archi tra simili con quella attesa dati i gradi. Prima il confronto era con la quota di coppie simili, che ignora i gradi.
- **Cammino = cammino semplice.** Nessun nodo ripetuto. Nei corsi si chiama anche self-avoiding path; la sequenza con ripetizioni è una passeggiata.
- **Componenti dopo i cammini.** Si definiscono con i cammini, quindi arrivano nel secondo mondo. Al loro posto, in Basi, c'è il grado medio.
- **Centralità armonica e PageRank si confrontano su tutta la rete,** le altre dentro la componente: sono definite anche se la rete non è connessa.
- **Sette mondi in coda al viaggio.** Comunità, modelli, contagi, opinioni, tempo, comunità nel tempo, ipergrafi. Stanno dopo i dieci esistenti: nessun livello cambia numero.
- **Processi senza caso.** Contagi e opinioni nei modelli originali sono casuali. Nel gioco il contagio è certo e chi parla lo sceglie il giocatore: così ogni livello ha una risposta controllabile. La scheda dichiara il modello originale.
- **Teoria standard, esercizi a parte.** Le schede riportano la definizione standard: modularità con il delta di Kronecker, conduttanza con il minore dei due volumi. Il conto degli esercizi sta nella sezione "Negli esercizi". La modularità per gruppi è esatta, solo più comoda a mano. La conduttanza divisa per i gradi del gruppo è una semplificazione: con due gruppi, come in tutti i livelli del viaggio, il valore più alto coincide con quello standard.
- **Girvan e Newman usa il traffico grezzo,** non quello normalizzato per componente: dopo il primo distacco si confrontano archi di componenti diverse.
- **Eventi tra comunità con soglia Jaccard 1/3.** È la più alta, tra le frazioni semplici, che riconosce unione e divisione anche tra gruppi di grandezza diversa. La letteratura usa soglie diverse.
- **Iperarchi disegnati come raggi da un centro.** Un contorno racchiuderebbe anche nodi che non ne fanno parte.
- **Due fasce nuove nella sfida del giorno,** Ricercatori e Pionieri: servono due classifiche in più.
- **Schede in `cards.json`.** Testi in italiano, disegni a forme e formule in un piccolo sottoinsieme di LaTeX. Ogni esempio dichiara cosa afferma e un test lo controlla.
- **Assortatività: solo il segno.** Il valore esatto è difficile da costruire a mano. Con gradi tutti uguali non è definita.
- **Forza di un legame:** vicini comuni divisi per tutti i vicini, esclusi i due estremi. Senza vicini comuni l'arco è un ponte locale.
- **Previsioni: si chiede cosa dice ogni misura,** non quale legame nascerà davvero. A parità di punteggio vale una qualsiasi delle coppie migliori.
- **Attacchi:** contano solo i nodi rimasti. Il commento finale confronta il risultato con la media di tutte le rimozioni casuali dello stesso numero di nodi.
- **Arrivi disegnati dal codice.** Ogni scena in `ui/arrival` è una funzione del solo tempo, su una penna che non conosce Android: niente video, pochi KB, e si può provare fuori dall'app. Parte quando si lascia il risultato, non prima: le stelle appena vinte si vedono comunque. Un tocco salta alla fine; con le animazioni spente nel telefono si vede solo l'ultima immagine.
- **Imprese con misura.** La serie si festeggia ogni cinque livelli di fila e si consola solo se ne aveva almeno tre: più spesso stancherebbe. Le sconfitte finiscono sempre con Ed che si rialza. Qui la scena viene prima del risultato, nei mondi nuovi dopo.

## Livelli

- **Cicli e percorsi subito dopo Cammini,** le altre novità dopo Centralità: Resilienza e Previsioni usano ponti, gradi e triangoli.
- **Un mondo si apre a mondo finito.** Servono tutti i livelli del precedente, non più sette su dieci: così la mappa resta una sorpresa e l'arrivo è il premio. Niente salti: per i livelli duri ci sono suggerimenti e aiuti. Un mondo già iniziato resta aperto.
- **Progressi conservati.** I mondi inseriti hanno cambiato numero a quelli successivi: il salvataggio converte le stelle, e un mondo già iniziato resta aperto. Una partita lasciata a metà prima dell'aggiornamento si ricomincia.
- **Giochi nelle sfide.** Circa un terzo delle sfide del giorno e dei livelli della serie dal terzo in poi. Sonda assente in Traccia, dove non serve, e in Prossimo legame, dove darebbe la risposta.
- **Mai nominare una misura non ancora introdotta.** Vale per schede, vincoli, commenti, laboratorio, quaderno e livelli generati.
- **Sfida del giorno per fascia.** Prima usava tutte le misure, anche sconosciute. Ora usa solo quelle fino al mondo di partenza della fascia.
- **Livelli 1-9 e 1-10 semplificati** rispetto al prototipo: erano i più duri per il risolutore pur essendo nel primo mondo.
- **La difficoltà è stimata, non provata con persone.** Combina iterazioni del risolutore, nodi, metriche e margine di budget. Va ricalibrata con giocatori veri. L'app non registra ancora i dati necessari: tempi e tentativi per livello.
- **Ripasso di "grafo bipartito":** usa i livelli del viaggio e non il generatore, perché con i due insiemi già dati il vincolo sarebbe sempre vero.

### Venti mondi

- **Ordine dei mondi.** Le matrici vengono subito dopo i bipartiti: usano archi diretti, componenti e vicini comuni, e preparano il taglio spettrale. I modelli di rete precedono le comunità, perché la modularità è un confronto con il caso. Gli algoritmi seguono le comunità, le soglie variabili seguono i contagi.
- **Pareggi nella label propagation.** I nodi si aggiornano in ordine di numero. In parità ognuno tiene la propria etichetta, se è tra le più diffuse; altrimenti prende la prima in ordine alfabetico. Nella pratica si sceglie a caso: qui la regola fissa rende verificabile la risposta, e con l'aggiornamento simultaneo mostra il ping pong.
- **Lettura di una matrice senza calcoli.** Diretta o no, self-loop, nodi isolati, gradi più alti e più bassi: si risponde guardando simmetria, diagonale e righe piene. La rete non viene disegnata, altrimenti darebbe la risposta.
- **Taglio spettrale con autovettore già calcolato.** Il giocatore scrive il Laplaciano e divide secondo il segno; l'autovettore lo calcola il motore. Farlo a mano non insegnerebbe nulla di più.
- **Contagi, soglie e opinioni sono deterministici.** I modelli originali hanno probabilità: qui ogni contatto trasmette e ogni durata è fissa, altrimenti una risposta non sarebbe verificabile.
- **Bloccato non è vaccinato.** Un nodo bloccato non adotta mai ma conta tra i vicini di chi deve decidere: rende la soglia più difficile da superare. Un vaccinato è semplicemente fuori dal contagio.
- **Le modalità del laboratorio si aprono con i concetti chiave.** Quella chiusa dice in quale mondo si apre, senza nominare misure ancora sconosciute.
- **Katz a due passi,** con α = 1/2: metà del grado più un quarto dei gradi dei vicini, un conto che si fa a mente. La versione completa somma passeggiate di ogni lunghezza e chiede di risolvere un sistema. La scheda dice che è una semplificazione.
- **Rimasta fuori:** la centralità di autovettore, che non si calcola a mano.

### Ventotto mondi

- **Dove entrano i mondi nuovi.** Ognuno segue le idee che usa. Amici e nemici dopo i legami deboli; Nuclei e crolli dopo gli attacchi; Motivi dopo le frecce; Colori e flussi dopo i bipartiti, che sono le reti a due colori; Vista da vicino dopo i modelli di rete; Folle e piattaforme dopo le opinioni; Reti a strati prima degli ipergrafi; Facce e buchi alla fine.
- **Schede senza gioco.** Quindici argomenti (legge di potenza, R0, Infomap, LFR…) hanno solo la scheda: in una rete da dieci nodi non si vedono, o richiedono molte simulazioni. Si aprono con la misura a cui sono più vicini.
- **Guasti a cascata semplificati.** Il carico di chi cade si divide in parti uguali tra i vicini in piedi. Nel modello di Motter e Lai dipende dai cammini minimi e va ricalcolato a ogni passo: a mano non è fattibile. La scheda lo dice.
- **Q-voter, gregge, bias algoritmico e rete che si adatta sono deterministici,** come contagi e opinioni. Dove il modello estrae a caso, qui decide una regola fissa o il giocatore. Ogni scheda dichiara la differenza.
- **Navigazione golosa sull'anello,** con pareggi risolti dal numero più basso: una sola strada possibile, quindi una risposta verificabile.
- **Buchi:** si contano solo quelli tra archi e triangoli (β₁), con coefficienti modulo 2.
- **Configuration model senza archi doppi né self-loop:** la tavola non li disegna. La scheda dice che il modello originale li ammette.

## Punti e classifiche

- **I punti si ricavano dai progressi:** 10 per stella, i punti della serie migliore, 50 per traguardo, fino a 100 per sfida. Rigiocare un livello già perfetto non dà nulla: si premia imparare, non ripetere.
- **Sfida: 40 punti per la vittoria, fino a 40 per il tempo, fino a 20 per le verifiche.** Chi vince dopo una sconfitta conosce già il livello e ne prende 40.
- **Nella sfida il tempo non si ferma mai,** nemmeno uscendo, aprendo una lezione o chiudendo l'app: altrimenti si potrebbe fotografare il livello e risolverlo su carta. Chi rientra ritrova rete, verifiche usate e tempo rimasto. Per questo si avvisa prima di partire.
- **Sette fasce per la sfida** (all'inizio cinque, sui primi dieci mondi). Prima il livello dipendeva dal mondo esatto: con dieci mondi i giocatori confrontabili sarebbero stati troppo pochi. In cambio, chi sta in mezzo a una fascia gioca senza le misure più recenti.
- **Il giorno cambia alle 0:00 UTC−7,** cioè alle 8 in Italia d'inverno e alle 9 d'estate: è l'ora in cui Play Giochi azzera le classifiche giornaliere.
- **Partecipare è una scelta.** Senza consenso l'SDK di Play Giochi non viene avviato. Il nome del profilo non esce dal telefono.
- **I punteggi si possono falsificare** modificando l'app: Play Giochi applica solo limiti e protezioni proprie. Un server che ricontrolla le soluzioni con `engine` è possibile, ma non c'è.
- **Azzerare i progressi non abbassa la classifica:** Play Giochi conserva il risultato migliore.

## Interfaccia

Tre direzioni valutate a parole, senza bozzetti:

1. **Nodi ed elastici:** **scelta.** Rende fisico il gesto principale, tendere un arco, senza rubare spazio al grafo. È anche la direzione del prototipo web già provato.
2. **Mappa della metropolitana:** molto leggibile, ma suggerisce percorsi e orari, non reti qualsiasi.
3. **Costellazioni:** suggestiva, ma scura per natura e con poco contrasto per i valori sulla tavola.

- **Palette calda e sobria.** La prima versione aveva un colore acceso per mondo: il committente l'ha trovata infantile e faticosa. La seconda, grigia e blu, era un po' fredda. Ora il fondo è avorio, il colore principale verde petrolio, l'accento mattone segnala solo errori ed evidenze. L'albicocca è riservata a Ed, al livello scelto e alle novità.
- **Contrasti dei colori di testo e controlli:** almeno 5:1 nel tema chiaro e 7:1 in quello scuro, oltre il 4,5:1 di WCAG AA.
- **Logo:** in una griglia 3×3 sette nodi collegati disegnano una M e due restano fuori: una rete quasi tutta connessa, come il nome. Il nodo centrale è Ed.
- **Un widget, non un'icona che cambia.** L'umore di Ed sta nel widget. Cambiare l'icona su Android può toglierla dalla schermata Home o chiudere l'app.
- **Promemoria senza sensi di colpa.** Una notifica al giorno al massimo, senza suono, mai se la sfida è già stata aperta. Chi manca da più di tre giorni riceve solo gli avvisi del quinto, settimo e quattordicesimo giorno. Nessun testo parla di serie perse o di Ed triste.
- **Il sito non è una seconda app.** La versione web con 60 livelli è stata tolta: raccontava una parte del gioco e andava tenuta allineata. Restano tre rompicapi di assaggio.
- **Nome:** prima GraphSudoku, anche per il repository. *Mostly Connected* non promette numeri e griglie, e il motto resta in inglese perché richiama la *Guida galattica* come il nome dell'organizzazione.
- **Ed** (da *edge*) reagisce a ciò che succede: saluta, indica, pensa, si dispiace, festeggia. È disegnato in codice, senza file esterni. È muto per TalkBack e si può nascondere.
- **Apertura animata** di circa due secondi, solo all'avvio a freddo. Si salta con un tocco e non compare se c'è una partita da riprendere o se le animazioni di sistema sono disattivate.
- **Pagina iniziale:** un'azione principale, il viaggio, poi le altre modalità spiegate in una riga ciascuna. Quelle bloccate dicono come si aprono.
- **Viaggio, un mondo per pagina.** La mappa unica era confusa e non reggeva l'aggiunta di mondi. Toccare un livello mostra cosa aspettarsi prima di entrarci.
- **Trascinare collega, tenere premuto sposta.** Nel prototipo il trascinamento spostava i nodi. Collegare è il gesto più frequente e merita quello più diretto.
- **Schede dei vincoli compatte:** con 7 vincoli e 10 nodi tutto sta in 360×640 dp. La frase completa compare sotto la tavola quando tocchi il vincolo.
- **I vincoli non diventano verdi in tempo reale.** Serve una verifica, oppure la Sonda, che ha un costo.

## Sblocchi e notazione

- **Ciò che è chiuso non si vede.** Mondi, schede e modalità del laboratorio compaiono quando si aprono. Nel viaggio resta una sola pagina in più, senza titolo, che dice quanti livelli mancano al prossimo mondo.
- **Ogni sblocco si annuncia una volta:** nel risultato se arriva da una partita, altrimenti con un avviso dall'alto che non copre mai una lezione. Un punto resta dove si trova la novità finché non la si guarda.
- **Nessun simbolo senza spiegazione.** Sotto ogni formula c'è il significato di ogni lettera e di ogni segno. Le formule delle prime schede non usano più la matrice di adiacenza, che arriva nel mondo 15.

## Quiz e ripasso

- **FSRS-6 con i 21 parametri predefiniti,** ricordo desiderato 90%. `StudyTest` confronta 120 storie di ripassi con la libreria ufficiale in Python.
- **Granularità a giorni.** I passi in minuti dell'originale non hanno senso in un gioco che si apre una volta al giorno. Una scheda sbagliata torna in fondo alla stessa sessione. Le date non hanno la variazione casuale opzionale.
- **Dieci schede nuove al giorno,** nell'ordine del percorso, dopo quelle in scadenza. Chi vuole può continuare.
- **Nel quiz sbagliare vale "Non la so".** Se la risposta è giusta il giocatore dice quanto è stato facile, perché a scelta multipla si può indovinare.
- **Risposte sbagliate credibili:** vengono dalle schede già aperte più vicine nel percorso. Si chiedono solo simboli con un nome, non somme e segni di insieme.

## Raccolte e livelli condivisi

- **Una sola app per tutti.** Una raccolta è un compito per un docente e una sfida per un amico. Il risultato si manda solo se chi l'ha creata lo chiede, e lo invia chi gioca.
- **Senza server.** La raccolta intera sta nel link o nel QR, con una somma di controllo. I risultati si possono contraffare studiando l'app: lo si dice a chi li riceve.
- **Il QR si manda come immagine,** su fondo bianco e con moduli interi, perché resti leggibile dopo la compressione delle chat. Un test lo rimpicciolisce, lo comprime e lo rilegge.
- **Fotocamera dentro l'app** con una libreria libera, invece di quella di Google: quest'ultima non chiede permessi, ma invia statistiche d'uso e avrebbe smentito la pagina sulla privacy.
- **Le regole di un livello creato si scelgono, non si scrivono:** l'app propone solo quelle vere per la rete disegnata. Così ogni livello è risolvibile per costruzione. Avvisa se è banale, ma lascia decidere.
- **Provare un proprio livello non dà punti né padronanza.** Giocare una raccolta non fa avanzare il viaggio.
- **Le lezioni mancanti si mostrano prima del livello,** come nel viaggio.

## Prova d'esame e algoritmi

- **Il voto conta le regole rispettate,** con esercizi di peso uguale. La lode solo per la prova intera senza errori.
- **Durante la prova niente schede:** sarebbero un aiuto. Uscendo il tempo si ferma: non c'è classifica da proteggere.
- **Passo passo sei algoritmi,** quelli in cui l'ordine delle mosse spiega il risultato. PageRank mostra le iterazioni, ma chi è in testa si decide sul valore esatto.

## Dati di gioco

- **Registro locale:** livello, esito, tempo, verifiche e aiuti. Niente nomi, date o identificativi. Fuori dal backup, cancellato con i progressi, esportato solo a mano.

## Aiuti

- **Quota di suggerimenti:** 3 al giorno per mondo, 3 per tutti gli altri modi insieme (`Progress.HINTS_A_DAY`). Si rinnovano ogni giorno, così nessuno resta bloccato. Conta ogni richiesta, anche quelle senza costo in stelle; "tutto a posto" non conta. Lezioni, sonda e soluzione dopo una sconfitta restano libere.
- **Calcolatrice solo dove serve** (`Calculator.helps`): dove basta contare non compare. Lavora con frazioni esatte, prende il posto dei comandi e non della rete, e non costa stelle. Non ha i logaritmi, quindi non compare per Adamic-Adar e per l'informazione mutua.

## Tecnica

- **Lingua scelta nell'app,** senza passare dalle impostazioni di Android: funziona anche prima di Android 13. Il motto resta in inglese in tutte e due le lingue.
- **Nessuna divisione per lingua nell'app bundle:** altrimenti il Play Store installerebbe solo la lingua del telefono e la scelta nelle impostazioni non troverebbe i testi.
- **JSON letto e scritto a mano** nel salvataggio, senza plugin: il formato è piccolo, con versione, e tollera campi sconosciuti.
- **Generatore deterministico:** PRNG proprio, limiti in iterazioni, `StrictMath`. Un test ne fissa l'impronta: se cambia, cambia anche la sfida del giorno.
- **Nessuna libreria di navigazione né di icone:** poche schermate, icone disegnate per l'app.

## Pubblicità: predisposta e spenta

`AdsGateway` ha una sola implementazione, `NoAds`, che non fa nulla. `BuildConfig.ADS_ENABLED` è `false` in tutte le varianti. Il flusso di compilazione fallisce se l'APK chiede il permesso `INTERNET`.

L'unico punto di chiamata è tra un livello vinto e il successivo, con almeno 6 livelli risolti. Un test lo verifica.

Per attivarla serviranno:

1. un SDK pubblicitario e un'implementazione di `AdsGateway`, scelta in `MostlyConnectedApp`;
2. i permessi di rete e la rimozione del controllo nella CI;
3. la raccolta del consenso richiesta dal GDPR prima di qualsiasi annuncio;
4. l'aggiornamento della dichiarazione sulla sicurezza dei dati nel Play Store, della privacy sul sito e del testo nelle impostazioni;
5. la scelta del pubblico: se include minorenni, valgono le norme del Play Store per le famiglie.

## Da confermare

- **Identificativo del pacchetto:** `com.dontpanicapps.mostlyconnected`. Dopo la prima pubblicazione non si può più cambiare.
- **Licenza del codice e autore nei crediti.**

## Non ancora verificato

- Prove su telefoni reali: prestazioni, vibrazione, suoni, TalkBack.
- TalkBack ascoltato da una persona: etichette e azioni ci sono e i test le usano, ma l'esperienza va provata.
- Equilibrio della difficoltà e dei tempi con giocatori veri.
