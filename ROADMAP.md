---
repo: LightYagami28/sdmaid-se
tags: [roadmap]
---
# Roadmap

## Obiettivo

Copia standalone di SD Maid 2/SE, lo strumento Android di pulizia e manutenzione, mantenuta da Light senza pubblicare build proprie.

## Fatto recente

- Copia standalone alla versione `2.2.3-rc0` (20203000), da `VERSION` e `version.properties`.
- README della copia con attribuzione all'autore originale, requisiti di build e comandi; documentazione in `ARCHITECTURE.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md` e `SECURITY.md`.
- I workflow GitHub dell'upstream sono rimasti in `.github/workflows/`.

## In corso

- Nessuna PR aperta e nessun lavoro iniziato su questa copia.

## Prossimi passi

1. Decidere a cosa serve questa copia: build di sviluppo e test, oppure solo riferimento dell'upstream.
2. Verificare che compili e passi i test: `./gradlew assembleFossDebug`, `./gradlew testFossDebugUnitTest`, `./gradlew lintVitalFossRelease`.
3. Allineare la copia all'upstream quando esce una nuova versione.
4. Controllare le dipendenze datate: da definire con un controllo aggiornato.

## Problemi noti

- L'upstream non è ancora completo a livello di funzioni (dichiarato nel README).
- Molti TODO ereditati dall'upstream nel codice Kotlin.
- Questa copia non pubblica build: download, supporto e traduzioni puntano all'upstream.

## Blocchi

- Build Android: servono JDK 17 e Android SDK (da verificare su questa macchina).
- Decisione di Light sull'utilità della copia.
- Licenza GPL-3.0: qualsiasi build distribuita deve rispettarla.
