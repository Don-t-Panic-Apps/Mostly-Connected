# Attivare le classifiche

L'app contiene già tutto il codice per Google Play Giochi, spento. Si accende quando `app/src/main/res/values/play_games.xml` contiene tutti gli identificativi.

## 1. Play Console

1. Crea l'app con il pacchetto `com.dontpanicapps.mostlyconnected`. Dopo la prima pubblicazione il nome non si cambia.
2. Attiva la firma dell'app di Google Play e carica un primo pacchetto firmato in un test interno.
3. In **Play Giochi: configurazione e gestione** crea il progetto di gioco e collega un progetto Google Cloud.
4. Crea la credenziale Android con il pacchetto e l'impronta SHA-1 della **chiave di firma dell'app**, non quella di caricamento. Per provare anche APK installati a mano serve una seconda credenziale, con pacchetto e impronta di quella versione. L'APK di debug ha il pacchetto `com.dontpanicapps.mostlyconnected.debug`.
5. Aggiungi gli account di chi prova l'app tra i tester.

## 2. Le nove classifiche

Tutte numeriche, intere, con ordine "più alto è meglio" e protezione dalle manomissioni attiva. I limiti fanno scartare i punteggi impossibili.

| Nome | Stringa | Minimo | Massimo |
|---|---|---|---|
| Punti totali | `board_id_points` | 1 | 100000 |
| Serie infinita, in punti | `board_id_series` | 10 | 100000 |
| Sfida, Esordienti | `board_id_daily_beginners` | 40 | 100 |
| Sfida, Esploratori | `board_id_daily_explorers` | 40 | 100 |
| Sfida, Navigatori | `board_id_daily_navigators` | 40 | 100 |
| Sfida, Strateghi | `board_id_daily_strategists` | 40 | 100 |
| Sfida, Maestri | `board_id_daily_masters` | 40 | 100 |
| Sfida, Ricercatori | `board_id_daily_researchers` | 40 | 100 |
| Sfida, Pionieri | `board_id_daily_pioneers` | 40 | 100 |

Le versioni di oggi, della settimana e di sempre le crea Google.

## 3. App

1. Copia in `play_games.xml` l'identificativo del progetto (`play_games_app_id`, solo cifre) e i nove delle classifiche. Non sono segreti.
2. Prova accesso, invio e lettura su un telefono vero, da test interno. Questa parte non è mai stata provata con i server di Google: i test automatici usano un servizio finto.
3. L'avvio automatico dell'SDK (`PlayGamesInitProvider`) è tolto dal manifesto, così nulla parte prima del consenso. Verifica in particolare che l'accesso funzioni con il solo avvio esplicito, e anche riaprendo l'app.

## 4. Privacy, prima di pubblicare

- **Sicurezza dei dati** nel Play Store: dichiara i dati raccolti dall'SDK, secondo la pagina [data-collection](https://developer.android.com/games/pgs/data-collection) di Google.
- **`site/privacy.html`:** la sezione sull'app dice che non trasmette dati. Va sostituita con: "Se scegli di partecipare alle classifiche, l'app invia i tuoi punteggi a Google Play Giochi. Gli altri giocatori vedono il nome e l'immagine del tuo profilo Play Giochi, secondo le tue impostazioni di visibilità. Puoi smettere dalla pagina Classifiche e cancellare i dati di gioco dal tuo profilo Play Giochi. Il nome scelto nell'app resta sul telefono; se non ne hai scelto uno, l'app ti propone quello di Play Giochi."
- **Sito:** aggiorna anche la domanda "Raccoglie dati?" in `site/index.html`.
- **Pubblico:** se l'app è rivolta soprattutto a bambini, l'accesso con account Google non va usato. Se è per tutti, deve restare facoltativo, come adesso.
- Il testo nelle impostazioni dell'app cambia da solo.
