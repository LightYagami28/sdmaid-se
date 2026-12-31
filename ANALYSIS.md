# Analisi del repository SD Maid 2/SE (copia standalone)

- Data: 2026-12-23
- Commit analizzato (base): `3de7b1223` (origin/main), worktree `wt-fix/sdmaid-analisi`
- Upstream di riferimento: `d4rken-org/sdmaid-se`, `upstream/main` = `066df15da` (2026-12-20)
- Licenza: GPL-3.0 (`LICENSE`, 553 righe)
- Ambito: sola lettura sul codice; in questa sessione sono state modificate solo documentazione e configurazione non-Kotlin.

## Metodo e limiti

Verificato con comandi reali:

- `git fetch upstream`, `git rev-list --count`, `git diff --stat`, `git log`, `git show`.
- Conteggi con ripgrep 16.0.0 su tutti i file Kotlin.
- Gradle wrapper: `gradlew.bat --version`, `gradlew.bat help`, `gradlew.bat projects`, `gradlew.bat :app:tasks --all`. Questi comandi girano **senza Android SDK** e sono serviti a validare il wrapper e la configurazione dei progetti.
- Lettura di manifest, workflow, build script, `buildSrc`, documentazione.

**NON eseguiti** (manca Android SDK in questo ambiente: `ANDROID_HOME`/`ANDROID_SDK_ROOT` vuoti):

- `assembleFossDebug`, `testFossDebugUnitTest`, `lintVitalFossRelease`, test strumentali, screenshot test.
- `gradlew dependencyUpdates` (plugin non presente nel progetto e comunque richiederebbe risoluzione completa delle dipendenze).

Tutto ciò che segue sui numeri di test è quindi **statico** (file e annotazioni), non una misura di esecuzione o copertura reale.

## 1. Struttura, moduli, version catalog e dipendenze

### Moduli Gradle

`settings.gradle` include **26 progetti** (confermato da `gradlew projects`):

- `app` (applicazione, flavor `foss` e `gplay`)
- 15 moduli `app-common-*` (`app-common`, `-root`, `-io`, `-pkgs`, `-shell`, `-adb`, `-data`, `-exclusion`, `-automation`, `-ui`, `-coil`, `-picker`, `-stats`, `-setup`, `-test`)
- 9 moduli `app-tool-*` (analyzer, appcleaner, appcontrol, corpsefinder, deduplicator, scheduler, squeezer, swiper, systemcleaner)
- `app-e2e` (test end-to-end)

`buildSrc` contiene la configurazione condivisa (`ProjectConfigPlugin`, `Dependencies`, `Versions`). Gli SDK sono definiti in `buildSrc/src/main/java/ProjectConfigPlugin.kt`: `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.

### Version catalog

**Non esiste `gradle/libs.versions.toml`.** Le versioni sono centralizzate in:

- `buildSrc/src/main/java/Versions.kt` (Kotlin, Dagger, AndroidX, Robolectric, screenshot)
- `buildSrc/src/main/java/Dependencies.kt` (coordinate delle librerie)
- versioni inline nei singoli `build.gradle.kts` (es. Room, Material, semver)

### Toolchain e plugin

| Componente | Versione locale | Upstream/main |
| --- | --- | --- |
| Gradle (wrapper) | **9.9.3** | 9.7.1 |
| AGP | **9.5.3** | 9.3.2 |
| Kotlin | 2.2.10 | 2.2.10 |
| KSP | 2.3.6 | 2.3.6 |
| Compose compiler plugin | 2.2.10 | 2.2.10 |
| Compose BOM | 2026.06.00 | 2026.06.00 |
| Hilt/Dagger | 2.59.2 | 2.59.2 |
| Kover | **0.9.11** | 0.9.8 |
| Compose screenshot plugin | 0.0.1-alpha15 | 0.0.1-alpha15 |
| Daemon JVM (toolchain) | 21 | 21 |

Librerie principali dichiarate: coroutines 1.10.2, serialization 1.8.1, Navigation 2.9.7, Navigation3 1.0.1, Media3 1.10.0, Glance 1.2.0-rc01, Coil 2.7.0, Okio 3.16.4, Retrofit 3.0.0, OkHttp logging 4.12.0, Room 2.8.4, WorkManager 2.11.0, DataStore 1.2.1, Material 1.13.0, desugar 2.1.5.

### Dipendenze outdated/vulnerabili

- **Non verificabile offline senza SDK** con `dependencyUpdates`; il plugin non è configurato.
- Confronto con upstream/main: `Versions.kt` e `Dependencies.kt` sono **identici** all'ultimo upstream, quindi nessuna dipendenza è "indietro" rispetto al progetto originale.
- La toolchain di build locale (Gradle, AGP, Kover) è **più nuova** di upstream, non più vecchia.
- Nessuno scan CVE è stato eseguito. Non sono presenti `gradle/verification-metadata.xml` né un controllo dipendenze in CI. Raccomandato: OSV-Scanner o dependency-check in CI quando sarà disponibile un ambiente di build.

## 2. Allineamento all'upstream

Comandi:

```
git fetch upstream
git rev-list --count HEAD..upstream/main   -> 63
git rev-list --count upstream/main..HEAD   -> 5
git rev-list --count HEAD..origin/main     -> 0
git rev-list --count origin/main..HEAD     -> 0
```

- Stato: **63 commit dietro** upstream/main, **5 commit avanti** (tutti locali, già su origin/main).
- Upstream: `066df15da` (2026-12-20). Locale: `3de7b1223` (2026-12-23).
- Differenza complessiva: **572 file, +16.417 / −2.828 righe** (`git diff --stat HEAD upstream/main`).
- Commit upstream nel range: 58 non-merge + 5 merge; autori: darken 53, Matthias Urhahn 9, releaser bot 1.

I 5 commit locali che upstream non ha:

1. `91d7f1e65` Fix lint and test regressions after Gradle upgrade (**upgrade Gradle 9.9.3 / AGP 9.5.3 / Kover 0.9.11** + fix a 19 file)
2. `9fcd8f537` docs: attribuzione dell'autore originale
3. `e4d0bc2d2` docs: documentazione completa
4. `7a07db333` docs: ARCHITECTURE, codice di condotta, template PR
5. `3de7b1223` ci: aggiorna le action pinnate all'ultima versione

Cosa manca dall'upstream (63 commit), per area:

- **Release**: `2.3.0-rc0` (locale: `2.2.3-rc0`); `VERSION` e `version.properties`.
- **AppCleaner** (la fetta più grossa): fallback su shell tree per il pulsante "Clear cache" (One UI, AOSP), verifica dei click shell, budget di miss, cover del secondo account WhatsApp, scroll della riga su Realme, pulsante impostazioni nella UI.
- **AppControl**: force-stop su ColorOS/Realme/OxygenOS, gestione dialoghi `oplus_force_stop`.
- **Analyzer**: continuazione delle cancellazioni dopo errori e risultato leggibile.
- **SystemCleaner**: esclusione di `.trash-storage`.
- **ADB/Shizuku**: suffix del process name accettato dai fork Shizuku.
- **UI**: impostazioni più compatte, barra tonale della dashboard, colori FAB, supporto Android TV (Ugoos), correzioni traduzioni (francese, ebraico, malese).
- **CI**: consolidamento in `d4rken-org/.github/actions/android-setup` (rimozione delle action locali `common-setup` e `robolectric-jars`).
- **Docs**: anchor ai titoli, correzioni firma F-Droid in SECURITY/FAQ.
- **Build**: wrapper Gradle con `distributionSha256Sum`, aggiornamenti `gradlew.bat`.

Rischi dell'allineamento:

- Conflitti probabili su `gradle/wrapper/gradle-wrapper.properties`, `build.gradle.kts`, `gradle.properties`, `version.properties`, `.github/workflows/*` (10 file `.github` differiscono) e i file toccati dall'upgrade locale.
- **Il merge non è stato fatto**: senza Android SDK non è possibile compilare né testare, e non è accettabile unire 63 commit alla cieca.

## 3. Qualità del codice

Numeri esatti su 2.366 file Kotlin:

| Metrica | Valore |
| --- | --- |
| File Kotlin | 2.366 |
| Righe Kotlin totali | ~286.500 |
| Righe codice principale | 168.768 |
| Righe test | 116.620 (~41%) |
| `TODO` | 36 |
| `FIXME` | 21 |
| `@Suppress` | 232 |
| `!!` (non-null assertion) | 779 in 225 file |
| `catch` vuoti | 9 file |
| Header SPDX | 0 |

`@Suppress` più frequenti: `DEPRECATION` 40, `UNCHECKED_CAST` 38, `UNCHECKED_CAST` + `LongParameterList` 20, `unused` 16, `NewApi` 14, `USELESS_CAST` 6.

I `TODO`/`FIXME` si concentrano in `app-tool-systemcleaner` (filtri custom) e nei moduli test; i `catch` vuoti sono in gran parte intenzionali (es. `InterruptedException`, chiusura `Cursor`), ma vanno triagati.

Tooling di qualità: lint AGP con `abortOnError = true` e `StopShip` fatale; nessun `detekt`, `ktlint`, `spotless` o `.editorconfig` nel repo.

## 4. Manifest e sicurezza

Permessi: **17** dichiarati (16 in `app/AndroidManifest.xml` + 1 Shizuku in `app-common-adb`). I più sensibili, tutti coerenti con un cleaner con accesso root/ADB:

`MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES`, `PACKAGE_USAGE_STATS`, `CLEAR_APP_CACHE`, `WRITE_SECURE_SETTINGS`, `REQUEST_DELETE_PACKAGES`, `INTERACT_ACROSS_USERS`, `GET_INSTALLED_APPS`, `FOREGROUND_SERVICE(_DATA_SYNC)`, `POST_NOTIFICATIONS`, permessi storage legacy.

Componenti esposti (`android:exported="true"`):

- `MainActivity` (launcher; `singleTask`)
- `ShortcutActivity` (action custom; protetta a runtime da impostazione `shortcutOneClickEnabled` e `OneTapRunGuard`)
- `SdmHomeWidgetReceiver` (necessario per l'app widget)
- `PorterShizukuApiProvider` (`app-common-adb`), protetto dal permesso di sistema `android.permission.INTERACT_ACROSS_USERS_FULL`

Tutti gli altri service/receiver/provider sono `exported="false"`. Il `FileProvider` è `exported="false"` con `grantUriPermissions="true"` (corretto). L'accessibility service è `exported="false"` con `BIND_ACCESSIBILITY_SERVICE` (corretto). Non c'è `usesCleartextTraffic` né `networkSecurityConfig`: con targetSdk 36 il traffico in chiaro è bloccato di default.

Rischi rilevati:

- **`android:allowBackup="true"` senza `dataExtractionRules`/`fullBackupContent`**: backup cloud/trasferimento dispositivo includono di default preferenze, database e log dell'app. Da decidere la politica (probabilmente escludere log e DB).
- **`largeHeap="true"`**: maschera problemi di memoria ma è scelta consapevole per scansioni di file.
- 14 punti di `Runtime.exec`/`ProcessBuilder` (per root/shell): un audit di sicurezza completo è fuori scope.
- Nessun segreto hardcoded trovato: le credenziali di firma arrivano da variabili d'ambiente o `~/.config/projects/...`; `.gitignore` copre `*.jks` e `local.properties`.

## 5. Test

- **691** file di test unitari (`src/test`), **6.306** annotazioni `@Test`; 24 moduli su 26 hanno test unitari.
- **17** file `androidTest` (34 `@Test`) nei moduli `app`, `app-common`, `app-common-io`, `app-common-pkgs`.
- **16** file `screenshotTest` (Compose screenshot).
- Framework: JUnit 4 + Jupiter 5.14.2, Kotest 5.9.1 (assertions/property), MockK 1.14.9, Robolectric 4.16.1, Compose UI Test, Glance testing.
- Copertura: Kover configurato a livello root (report aggregato HTML/XML). L'unico gate applicato è in `app-common`: copertura di riga ≥ 80% sul solo package `SharedResource` (commento nel build: ~86% attuale). Non esistono soglie globali.

Per eseguirli servono: JDK 21 (toolchain del daemon), Android SDK con platform 36 e build-tools, rete per i jar `android-all` di Robolectric. Comandi: `./gradlew testFossDebugUnitTest`, `testToolModules`, `testCommonModules`; strumentali: emulatore API 28 o 36 (`emulator.yml`). **Non eseguiti in questa sede: manca l'SDK.**

## 6. Docs, CI e licenze di terze parti

- **CI**: 8 workflow (`.github/workflows/`): `code-checks`, `emulator`, `gradle-wrapper-validation`, `pages`, `release-prepare`, `release-tag`, `test-reports`, `thumbnail-images`; 2 composite action locali (`common-setup`, `robolectric-jars`). Le action sono pinnate a commit SHA.
- **Docs**: sito Jekyll in `docs/` (`_config.yml`, Gemfile, layout), 238 file `.md`, inglese + 13 lingue tradotte (ar, de, es, fr, id, it, pl, pt-BR, ru, tr, uk, vi, zh-Hans); `CHANGELOG.md`, `PRIVACY_POLICY.md`, `SECURITY.md` sono pagine Jekyll (front matter) alla radice. Non modificati in questa sessione: sono oggetto di un lavoro separato sul branch `chore/ruby-moderno`.
- **Localizzazioni app**: 80 directory `values*` (default + 79 locale), 364 stringhe nella lingua base.
- **Licenze di terze parti**: nessun file NOTICE completo; la schermata in-app `AcknowledgementsScreen` elenca 12 voci (libRootJava, librootkotlinx, Shizuku, Porter, Material Design Icons, Lottie, Reorderable, ZoomImage, Kotlin, Dagger, Android). README esclude dalla GPL-3.0 icone, animazioni, documentazione, testi/immagini Play e traduzioni.

## 7. SPDX, licenza e crediti

- `LICENSE`: GNU GPL v3 (553 righe). Nessun header SPDX nei 2.366 file Kotlin (0).
- `README.md`: sezione "License" con le esclusioni e sezione "Crediti" (Matthias Urhahn/d4rken per l'originale, Light Yagami per la copia standalone).
- `VERSION` e `version.properties`: `2.2.3-rc0` / `20203000`.
- Raccomandazione: aggiungere `SPDX-License-Identifier: GPL-3.0-only` almeno ai file nuovi, e una pagina di licenze di terze parti generata (es. dal grafo delle dipendenze).

## 8. Modifiche applicate in questa sessione (stato "dopo")

Tutte verificate senza Android SDK, su branch `docs/analisi-sdmaid`:

| File | Modifica | Verifica |
| --- | --- | --- |
| `gradle/wrapper/gradle-wrapper.properties` | Aggiunto `distributionSha256Sum=4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b` per gradle-9.9.3-bin.zip | Hash ufficiale da services.gradle.org; il wrapper ha scaricato la distribuzione con verifica attiva e `gradlew --version`/`help`/`projects` hanno avuto successo |
| `README.md` | Requisito build corretto da "JDK 17" a "JDK 21" (toolchain daemon; target codice 17); link ad `ANALYSIS.md` | `gradle/gradle-daemon-jvm.properties` (`toolchainVersion=21`), CI `common-setup` usa JDK 21 |
| `ARCHITECTURE.md` | Stessa correzione JDK (in inglese, lingua del file) | Come sopra |
| `ANALYSIS.md` | Questo report | — |

**Nessun aggiornamento di versioni applicato.** Motivazione: non c'è un version catalog TOML da aggiornare; `Versions.kt`/`Dependencies.kt` sono già identici a upstream/main e la toolchain locale è più recente di upstream. Un bump di qualsiasi dipendenza non è verificabile senza build.

**Non applicato, proposto nel report** (serve SDK o è di altro owner):

- Merge dei 63 commit upstream (vedi §2 e roadmap).
- Correzioni upstream a `SECURITY.md`/`docs/faq.md` sulla firma F-Droid: file Jekyll, lavoro separato.
- Sync `fastlane/metadata/android/fr-FR` da upstream: contenuto di traduzione, non critico.
- Consolidamento workflow nella action condivisa `d4rken-org/.github/actions/android-setup`: non verificabile in CI qui.

## 9. Rischi principali e ROADMAP

### Rischi (in ordine)

1. **Divergenza da upstream**: 63 commit dietro, inclusa la release 2.3.0, con fix di robustezza su AppCleaner/AppControl. Le correzioni non arrivano da sole.
2. **Build non verificabile in questo ambiente**: qualunque modifica al codice o alle versioni è non provata finché non esiste un ambiente con SDK.
3. **Conflitti di merge** su wrapper, version.properties, workflow e build script per l'upgrade locale della toolchain.
4. **Backup dati** (`allowBackup=true` senza regole): possibile esposizione di log/DB in backup.
5. **Debito minore**: 57 TODO/FIXME, 779 `!!`, 232 soppressioni, 9 catch vuoti.

### Roadmap

**P0 — Allineamento upstream (BLOCCATO: serve Android SDK + rete per le dipendenze)**

1. Decidere la policy toolchain: mantenere Gradle 9.9.3 / AGP 9.5.3 / Kover 0.9.11 (locale) oppure tornare alle versioni upstream per ridurre i conflitti. Raccomandazione: mantenerle se compilano.
2. Branch dedicato da `docs/analisi-sdmaid`: `git merge upstream/main` e risoluzione dei conflitti su `gradle-wrapper.properties`, `version.properties`, `build.gradle.kts`, `gradle.properties`, `.github/workflows/*`.
3. `./gradlew assembleFossDebug testFossDebugUnitTest lintVitalFossRelease` e correzione delle regressioni.
4. Solo dopo: aggiornare `VERSION`/`version.properties` alla linea 2.3.0.

**P0/P1 — Fatibile ora (nessun SDK)**

1. Decidere la politica `allowBackup`/`dataExtractionRules` (documentarla; l'implementazione va testata).
2. Allineare le correzioni documentali upstream non-Jekyll (README, crediti) e passare le correzioni Jekyll all'owner di quel lavoro.
3. Aggiungere `SPDX-License-Identifier` ai file nuovi (opzionale, diff ampio se massivo).
4. Mantenere `distributionSha256Sum` e la wrapper-validation in CI (già presenti).

**P1 — Serve Android SDK**

1. `dependencyUpdates` + scan vulnerabilità (OSV/dependency-check) e bump mirati.
2. Triage di TODO/FIXME; riduzione di `!!` e dei catch vuoti con test a copertura.
3. Misurare la copertura Kover reale e valutare una soglia globale oltre quella di `SharedResource`.
4. Aggiungere `detekt`/`ktlint` (non presenti) se si vuole enforcement di stile.

**P2 — Serve device/emulatore**

 1. Eseguire i 34 test strumentali e i test e2e (`app-e2e`).
 2. Verificare AppCleaner/AppControl sulle ROM reali (One UI, MIUI/ColorOS) coperte dai fix upstream.
 3. Screenshot test (16 file) e validazione delle risorse localizzate (79 locale).

## Appendice: comandi di verifica principali

```
git fetch upstream && git rev-list --count HEAD..upstream/main   # 63
git rev-list --count upstream/main..HEAD                          # 5
git diff --stat HEAD upstream/main                                # 572 file, +16417 -2828
.\gradlew.bat --version       # Gradle 9.9.3, daemon JVM criteria 21
.\gradlew.bat help           # BUILD SUCCESSFUL senza Android SDK
.\gradlew.bat projects       # 26 progetti
.\gradlew.bat :app:tasks --all  # assembleFossDebug / testFossDebugUnitTest / lintVitalFossRelease esistono
rg --files -g "*.kt"            # 2366
```
