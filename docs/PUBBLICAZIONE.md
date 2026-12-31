# Pubblicare sul Play Store

La chiave non sta nel repository. La stessa chiave firma l'APK che si scarica dal sito e i pacchetti per il Play Store.

**Attenzione:** Android accetta un aggiornamento solo se ha la stessa firma della versione installata. Se perdi la chiave, chi ha scaricato l'app dal sito non può più aggiornarla.

## 1. Creare la chiave (una volta sola)

```bash
keytool -genkeypair -v -storetype PKCS12 \
  -keystore ~/mostly-connected-caricamento.p12 \
  -alias caricamento -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Don't Panic Apps, C=IT"
```

`keytool` è incluso in Java e in Android Studio. Chiede la password due volte. Conserva file e password in due posti sicuri.

## 2a. Costruire con GitHub

```bash
R=Don-t-Panic-Apps/Mostly-Connected
base64 < ~/mostly-connected-caricamento.p12 | tr -d '\n' | gh secret set FIRMA_KEYSTORE -R $R
gh secret set FIRMA_PASSWORD -R $R          # chiede la password, non la mostra
gh workflow run rilascio.yml -R $R
gh run watch -R $R                          # scegli l'esecuzione "Rilascio"
gh run download -R $R -n mostly-connected-play-store
```

Senza `gh`: Settings → Secrets and variables → Actions, poi Actions → **Rilascio** → Run workflow.

Il flusso firma il pacchetto, controlla i permessi e prova la versione ridotta su un telefono simulato. Il numero di versione cresce da solo.

Alla fine pubblica l'APK nelle [release](https://github.com/Don-t-Panic-Apps/Mostly-Connected/releases), da cui lo prende il pulsante del sito. Per costruire il pacchetto senza pubblicare: `gh workflow run rilascio.yml -R $R -f pubblica=false`.

## 2b. Oppure sul tuo computer

Crea `firma.properties` nella cartella del progetto (è già in `.gitignore`):

```properties
file=/percorso/completo/mostly-connected-caricamento.p12
password=la-tua-password
```

```bash
./gradlew :app:bundleRelease -PversionCode=2     # più alto dell'ultimo caricato
```

Il pacchetto è in `app/build/outputs/bundle/release/app-release.aab`. Usa sempre lo stesso metodo, o i numeri di versione si scontrano.

## 3. Play Console

1. **Crea app**: nome Mostly Connected, gioco, gratuita. Il pacchetto `com.dontpanicapps.mostlyconnected` diventa definitivo con il primo caricamento.
2. **Test interno** → nuova versione → **prima di caricare** cambia la chiave di firma dell'app: scegli di fornire una copia della tua, non quella generata da Google. La Console ti dà lo strumento (PEPK) e il comando per cifrarla. Poi carica `app-release.aab`.

   È l'unico momento in cui si può scegliere. Così resta valida anche l'impronta in `.well-known/assetlinks.json`, che fa aprire i link delle raccolte direttamente nell'app. Con la chiave di Google le firme sarebbero diverse, e chi ha l'app dal sito dovrebbe disinstallarla, perdendo i progressi, per passare a quella del Play Store.
3. Provala dal telefono con il link per i tester.
4. **Contenuti dell'app:** norme sulla privacy (l'indirizzo di `privacy.html` sul sito), Sicurezza dei dati (nessun dato raccolto), nessun annuncio, classificazione, pubblico.
5. **Scheda del negozio:** testi in italiano e inglese, icona 512 × 512, immagine 1024 × 500, almeno due schermate. Quelle nel ramo `schermate` (`sito-it-*`, `sito-en-*`) vanno bene.
6. **Account personale creato dopo il 13 novembre 2023:** prima della produzione serve un test chiuso con almeno 12 tester iscritti per 14 giorni di fila ([regole](https://support.google.com/googleplay/android-developer/answer/14151465)).

## 4. Quando l'app è sul Play Store

Nel sito il pulsante "Scarica l'app" va cambiato con il link al Play Store, insieme alla domanda "Come si installa?", e i rilasci si fanno con `-f pubblica=false`.

`versionName`, quello che vedono le persone, si cambia in `app/build.gradle.kts`.
