# Architecture

SD Maid 2/SE is a multi-module Android application written in Kotlin and built with Gradle.
The module list in [`settings.gradle`](settings.gradle) is authoritative.

## Modules

- `app`: application entry point (`App.kt`), flavor-specific code (`app/src/foss`, `app/src/gplay`), setup flow wiring, widgets and stats.
- `app-common-*`: shared infrastructure, split by concern (IO, packages, shell, ADB, data, exclusions, automation, UI, image loading, picker, stats, setup, root, test). Two modules carry non-obvious roles:
  - `app-common-data`: Room database and type converters.
  - `app-common-test`: JVM test utilities and base test classes, consumed by the tests of other modules.
- `app-common-adb`: ADB integration goes through Shizuku.
- `app-common-shell`: shell operations via the reactive `FlowShell`.
- `app-tool-*`: one module per cleaning tool (AppCleaner, CorpseFinder, SystemCleaner, Deduplicator, Analyzer, AppControl, Scheduler, Swiper, Squeezer).
- `app-e2e`: end-to-end tests.

## Cleaning tools

Each `app-tool-*` module follows the same pattern: core logic, task definitions, scanner/detector and UI components. Tools implement the `SDMTool` interface, tasks use Hilt injection, and long-running operations report progress and support cancellation.

## Path and access layer

File access is abstracted over `APath`/`RawPath`, with a gateway per access method: normal access, root, ADB (via Shizuku) and shell.

## UI

Compose screens use the layered MVVM hierarchy from `app-common-ui`:

- `ViewModel1`: debug logging on init/clear and the `tag` used for log identification.
- `ViewModel2`: adds `DispatcherProvider`, `vmScope`, `launch()` and `Flow<T>.launchInViewModel()`.
- `ViewModel4`: base for all Compose screens; adds error handling (`errorEvents`), navigation and `safeStateIn()` for collector-safe render state.

There is no `ViewModel3`: the responsibilities of the older `ViewModel3`/`ViewModel4` split are merged into `ViewModel4`.

## Build and test

Requirements: JDK 21 (daemon toolchain, see `gradle/gradle-daemon-jvm.properties`; the code targets Java 17), Android SDK and the included Gradle wrapper.

```bash
./gradlew assembleFossDebug        # build the FOSS debug APK
./gradlew testFossDebugUnitTest    # unit tests
./gradlew lintVitalFossRelease     # lint, as in CI
```

Two product flavors exist: `foss` (no Google Play dependencies) and `gplay`. The GitHub Actions workflows live in `.github/workflows/`.

## Documentation site

`docs/` is the Jekyll documentation site (English pages at the root, translations in language subdirectories, site labels in `docs/_data`). Heading anchor IDs are linked from the app and must not be changed.
