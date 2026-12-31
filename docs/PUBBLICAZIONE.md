# Pubblicare sul Play Store

La chiave non sta nel repository. Google conserva quella definitiva (firma dell'app di Google Play); tu usi la **chiave di caricamento**, che dimostra che il pacchetto viene da te.

## 1. Creare la chiave (una volta sola)

```bash
keytool -genkeypair -v -storetype PKCS12 \
  -keystore ~/mostly-connected-caricamento.p12 \
  -alias caricamento -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Don't Panic Apps, C=IT"
```

`keytool` è incluso in Java e in Android Studio. Chiede la password due volte. Conserva file e password in due posti sicuri: se li perdi puoi chiedere a Google di sostituirli, ma servono giorni.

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
2. **Test interno** → nuova versione → carica `app-release.aab` e accetta la firma dell'app di Google Play.
3. Provala dal telefono con il link per i tester.
4. **Contenuti dell'app:** norme sulla privacy (l'indirizzo di `privacy.html` sul sito), Sicurezza dei dati (nessun dato raccolto), nessun annuncio, classificazione, pubblico.
5. **Scheda del negozio:** testi in italiano e inglese, icona 512 × 512, immagine 1024 × 500, almeno due schermate. Quelle nel ramo `schermate` (`sito-it-*`, `sito-en-*`) vanno bene.
6. **Account personale creato dopo il 13 novembre 2023:** prima della produzione serve un test chiuso con almeno 12 tester iscritti per 14 giorni di fila ([regole](https://support.google.com/googleplay/android-developer/answer/14151465)).

`versionName`, quello che vedono le persone, si cambia in `app/build.gradle.kts`.
