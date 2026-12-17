# ContentFlow — Complete KMP (Android + Desktop + iOS) Interview & Study Guide

> **Project Path:** `/home/sunbeam/Documents/ContentFlow`
> **App Name:** ContentFlow (`com.contentflow.app`)
> **Platforms:** Android (`:androidApp`) + Desktop JVM (`desktopMain` — Linux/Windows/macOS) + iOS (`iosMain` — arm64 / simulatorArm64)
> **Core Stack:** Kotlin 2.5.0 • Compose Multiplatform 1.13.0 • Material 3 • MVVM + StateFlow • Koin 4.2.2 • Room KMP 2.8.5 • Navigation Compose 2.10.0 • WorkManager 2.10.1 • Firebase Firestore 25.1.1

---

## 1. Interview Madhe Project Kasa Explain Karaycha (2-Minute Pitch)

Jar interviewer ne vicharla: **"Tell me about your recent project"** — tar ha structured answer dya:

> *"I built **ContentFlow**, a production-style Content Creator Studio app using **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**, currently running on **Android** and **Desktop (JVM)** with **iOS** source sets ready.*
>
> *Creators use it to write scripts with an **800ms debounced auto-save**, track a **7-stage content workflow** (Idea → Draft → Ready to Record → Recorded → Editing → Scheduled → Published) with assigned video editors, plan shoots on a **monthly calendar** with missed-content tracking and **custom date/time reminder notifications**, manage reusable captions & hashtags with one-tap copy, capture notes/trending ideas and convert them directly into draft scripts, and **export/share formatted multi-page A4 PDFs** directly to their editors.*
>
> *Architecturally, I followed **MVVM + Repository pattern** in `commonMain` using **StateFlow**, **Koin** for multiplatform DI, **Room KMP** with `BundledSQLiteDriver` for offline-first persistence, **WorkManager** for background reminders on Android, and optional **Firebase Cloud Firestore** sync."*

---

## 2. Android-Only vs Kotlin Multiplatform (KMP) — Basic Concept

### A. Sadha Android Project vs KMP Project
| Point | Sadha Android-Only Project | KMP Project (ContentFlow) |
| :--- | :--- | :--- |
| **Modules / Folders** | Fakt ek `app/src/main/` | `:composeApp` (`commonMain`, `androidMain`, `desktopMain`, `iosMain`) + `:androidApp` |
| **UI** | Jetpack Compose (Android only) | Compose Multiplatform (`commonMain` madhe ekdach lihun Android + Desktop + iOS var run) |
| **DI** | **Hilt** (Dagger based, Android/JVM only) | **Koin** (`koin-core`, `koin-android`, `koin-compose-viewmodel` — pure Kotlin multiplatform) |
| **Local DB** | Android Room (`androidx.room`) | **Room KMP + BundledSQLiteDriver** (`commonMain` entities/DAOs + platform DB path builders) |
| **OS-Specific APIs** | Direct Android SDK calls | `expect` / `actual` किंवा `interface` + Koin platform module (`platformModule`) |

### B. `commonMain` (~90%) vs Platform Source Sets (~10%)
1. **`composeApp/src/commonMain/` (Shared Logic + UI — 100% Same Everywhere):**
   - **UI & Navigation:** `DashboardScreen`, `ScriptsScreen`, `ScriptEditorScreen`, `CalendarScreen`, `CaptionHashtagScreen`, `NotesScreen`, `StudioVaultScreen`, `ContentFlowNavHost`, `ContentFlowTheme`, `CreatorIcons`, `CreatorComponents`.
   - **ViewModels:** All 6 ViewModels (`DashboardViewModel`, `ScriptsViewModel`, `ScriptEditorViewModel`, `CalendarViewModel`, `CaptionHashtagViewModel`, `NotesViewModel`).
   - **Domain & Data:** `CreatorEnums`, `CreatorModels`, `CreatorEntities`, `CreatorDaos`, `ContentFlowDatabase`, `SeedDataInitializer`, `CreatorRepositoryImpl`.

2. **Platform-Specific (`androidMain`, `desktopMain`, `iosMain`):**
   Fakt je OS API var depend aste tech vegle lihile aahe:
   - **Clipboard:** Android `ClipboardManager` vs Desktop AWT `Toolkit.systemClipboard` vs iOS `UIPasteboard`
   - **Share / PDF:** Android `PdfDocument` + `StaticLayout` + `FileProvider` vs Desktop HTML brief export (`~/ContentFlowExports/`) vs iOS pasteboard/UIActivityViewController hook
   - **Reminders:** Android `WorkManager` (`ContentReminderWorker`) vs Desktop `java.util.Timer`
   - **Database Path:** Android `context.getDatabasePath("contentflow.db")` vs Desktop `~/.contentflow/contentflow.db` vs iOS `NSDocumentDirectory/contentflow.db`
   - **Time (`expect object PlatformTime`):** Android & Desktop `java.time` vs iOS Foundation `NSCalendar`/`NSDate`

> **Interview Key Takeaway:**
> *"In KMP, we share ~90% of the app—UI, ViewModels, Domain, and Room queries—inside `commonMain`. We only abstract the ~10% OS-specific capabilities using two Kotlin mechanisms: `expect`/`actual` for compile-time platform implementations (like `PlatformTime`, `platformModule`, `ContentFlowDatabaseConstructor`) and Interfaces bound via Koin (like `ClipboardHelper`, `ShareHelper`, `ReminderScheduler`, `CloudSyncService`)."*

---

## 3. Architecture & Code Flow (Step-by-Step)

### A. Startup & Dependency Injection Flow
1. **Android (`androidApp`):**
   - `ContentFlowApplication.onCreate()` creates notification channel `contentflow_reminders` and calls `startKoin { androidContext(...); modules(platformModule, commonModule) }`.
   - `MainActivity.onCreate()` configures light edge-to-edge system bars (`SystemBarStyle.light`), requests `POST_NOTIFICATIONS` on Android 13+, and renders `ContentFlowApp()`.
2. **Desktop (`desktopMain/Main.kt`):**
   - `main()` calls `startKoin { modules(platformModule, commonModule) }` and launches Compose `Window(width = 1040.dp, height = 780.dp) { ContentFlowApp() }`.
3. **iOS (`iosMain/MainViewController.kt`):**
   - `initKoinIos()` starts Koin and `MainViewController()` returns `ComposeUIViewController { ContentFlowApp() }`.

### B. Reactive MVVM Data Flow
```text
User Action ─▶ Composable Screen ─▶ ViewModel method
                                         │
                                         ▼
                              CreatorRepositoryImpl
                          ┌──────────────┼──────────────┐
                          ▼              ▼              ▼
                    Room KMP DAO   ReminderScheduler  CloudSyncService
                    (SQLite DB)     (WorkManager)    (Firestore async)
                          │
                          ▼
                   Flow<List<Entity>>
                          │
                          ▼
            ViewModel combine() + stateIn(WhileSubscribed(5000))
                          │
                          ▼
                 StateFlow<UiState> ─▶ Compose Recomposition
```

---

## 4. Real Engineering Bugs & Challenges We Solved (Interview Gold!)

Interviewers love hearing **real bugs you faced and how you fixed them**. Remember these 6 from `ContentFlow`:

1. **Delete Race Condition in `ScriptEditorViewModel`:**
   - *Problem:* Deleting a script from `ScriptEditorScreen` popped the back stack (`onBack()`), which triggered `DisposableEffect.onDispose { viewModel.saveImmediately() }`. Because `_uiState.value.script` still held the deleted script, `onDispose` immediately **re-inserted** it into Room!
   - *Fix:* Added `private var isDeleted = false`, cleared `_uiState.update { it.copy(script = null) }` immediately in `deleteCurrent()`, and guarded `updateScript`, `scheduleAutoSave`, `saveImmediately`, and `persistNow` with `if (isDeleted) return`. Also updated `SeedDataInitializer` to check that all 4 tables are empty before seeding so deleting all scripts doesn't re-seed sample data on restart.

2. **800ms Debounced Auto-Save:**
   - *Implementation:* In `ScriptEditorViewModel`, every keystroke updates in-memory state immediately (`"Saving..."`), cancels the previous `autoSaveJob`, waits `delay(800L)`, and writes once to Room (`"Auto-saved • HH:mm"`). Exiting the screen calls `saveImmediately()` so nothing is lost even before 800ms elapses.

3. **Soft Keypad Overlapping Multiline Boxes & Infinite Box Growth:**
   - *Problem:* `heightIn(min = ...)` without an upper height limit made the script box grow infinitely, and nested `Scaffold` without `imePadding()` caused the soft keypad to cover lower fields.
   - *Fix:* Built `ScrollableEditorBox` with fixed heights (`260.dp` for Full Script, `120–140.dp` for Captions/Notes) so typing scrolls internally inside the box, and applied `.consumeWindowInsets(innerPadding).imePadding()` on the editor container.

4. **Nested `Scaffold` WindowInsets & Short Snackbar Vanishing:**
   - *Problem:* Placing a screen `Scaffold` inside `ContentFlowNavHost`'s `Scaffold` double-applied bottom insets, and `SnackbarDuration.Short` dismissed too quickly (or disappeared when navigating on Duplicate).
   - *Fix:* Set `contentWindowInsets = WindowInsets(0, 0, 0, 0)` on nested `Scaffold`s, added inline `✓ Copied!` button state (`2.5s`), implemented a coroutine-timed `3.5s` `SnackbarDuration.Indefinite` with an `OK` dismiss button, and passed `initialNotice` in `ScriptEditorRoute` for Duplicate confirmations.

5. **Multi-Page PDF Export Without Third-Party PDF Libraries:**
   - *Implementation:* `AndroidShareHelper.shareScriptPdf(script)` uses Android's built-in `PdfDocument` + `StaticLayout` (supports line-wrapping, pagination, and Marathi Unicode Devanagari), writes to `cacheDir/shared_scripts/`, and exposes a secure URI via `FileProvider` (`file_paths.xml`) for `Intent.ACTION_SEND` (`application/pdf`).

6. **KMP Dependency & Responsive Desktop Fixes:**
   - Removed `iosX64()` because Compose Multiplatform `1.13.0` / Lifecycle `2.11.0` / Navigation `2.10.0` only publish `iosArm64` and `iosSimulatorArm64`.
   - Configured AGP `9.4.1` `compileSdk { version = release(37) { minorApiLevel = 1 } }` and `com.android.kotlin.multiplatform.library`.
   - Made Desktop responsive: centered max `860.dp` workspace in `ContentFlowNavHost`, `BoxWithConstraints` spreading all 7 Workflow Pipeline stages evenly on Desktop (`>= 520.dp`) while keeping `LazyRow` on Mobile, and capped `MonthlyCalendarCard` at `460.dp` with `44.dp` day cells.

---

## 5. Top 20 Interview Questions & Model Answers

### Kotlin & Coroutines
1. **Why use `StateFlow` with `SharingStarted.WhileSubscribed(5_000)` instead of `Eagerly` or `LiveData`?**
   - `StateFlow` is Kotlin multiplatform (unlike Android-only `LiveData`), always holds a value (`initialValue`), and `WhileSubscribed(5_000)` keeps the upstream Room `Flow` alive for 5 seconds across configuration changes (like screen rotation) while stopping collection when the app goes to background.
2. **How do you handle multiple filters cleanly in `ScriptsViewModel`?**
   - Using `combine()` over Room's `observeAllScripts()` and individual `MutableStateFlow`s (`searchQuery`, `selectedCategory`, `selectedStatus`, `selectedPlatform`, `favoritesOnly`). Any filter change or DB update automatically recomputes `ScriptsUiState`.
3. **Why did `CreatorRepositoryImpl` use `SupervisorJob() + Dispatchers.IO` for `syncScope`?**
   - A `SupervisorJob` ensures that if one background Firestore sync fails (e.g., offline or network timeout), it does not cancel the parent scope or affect future syncs. `Dispatchers.IO` keeps network/disk I/O off the Main thread.
4. **Why did `SeedDataInitializer` use a `Mutex`?**
   - Multiple tabs/ViewModels start observing Room simultaneously on launch. `Mutex.withLock` guarantees thread-safe, one-time checking and seeding without duplicate inserts.
5. **Explain `expect`/`actual` vs Interface + DI in KMP.**
   - `expect`/`actual` is resolved at compile time (ideal for static helpers or constructors like `PlatformTime` or `ContentFlowDatabaseConstructor`). Interfaces + Koin (`platformModule`) are resolved at runtime, making code easier to unit-test with mocks/fakes (e.g. `ClipboardHelper`, `ShareHelper`, `ReminderScheduler`).

### Jetpack Compose & UI
6. **What is State Hoisting and where is it used in ContentFlow?**
   - Moving state out of a Composable to its caller/ViewModel so UI is stateless and reusable. For example, `GlassScriptCard` and `MonthlyCalendarCard` take state + lambdas (`onClick`, `onSelectDay`) without holding repository references.
7. **Difference between `remember` and `rememberSaveable`?**
   - `remember` survives recomposition; `rememberSaveable` also survives configuration changes (like rotation) via `Bundle`/saved state (used in `StudioVaultScreen` for `selectedTab`).
8. **Difference between `LaunchedEffect` and `DisposableEffect`?**
   - `LaunchedEffect` runs a coroutine when keys change and cancels on leave (used for loading a script or auto-clearing `copiedItemId` after `2500ms`). `DisposableEffect` runs setup and guarantees an `onDispose` cleanup callback when the composable leaves composition (used in `ScriptEditorScreen` to flush `saveImmediately()`).
9. **Why are `key` parameters important in `LazyColumn` / `LazyRow`?**
   - Passing `key = { it.id }` helps Compose track item identity across insertions, deletions, and reordering instead of matching by list index—preventing wrong animations or lost item state.
10. **How did you solve soft keyboard overlap in Compose?**
    - Using `android:windowSoftInputMode="adjustResize"` in `AndroidManifest.xml`, `consumeWindowInsets(innerPadding)` inside nested `Scaffold`, and `.imePadding()` on the scrollable editor container.

### Dependency Injection (Koin) & Room KMP
11. **Why use Koin instead of Hilt in a KMP project?**
    - Hilt relies on Dagger annotation processing and Android framework components (`@HiltAndroidApp`, `@AndroidEntryPoint`), so it only works on Android. Koin is pure Kotlin multiplatform, supports `commonMain` module definitions + `koinViewModel()` in Compose Multiplatform, and initializes identically on Android, Desktop, and iOS.
12. **How does Room work in Kotlin Multiplatform (`2.8.5`)?**
    - Entities, `@Dao`s, and `@Database` live in `commonMain`, annotated with `@ConstructedBy(...)` + `expect object ...DatabaseConstructor`. `BundledSQLiteDriver()` provides the same SQLite engine across platforms, and KSP generates platform `actual` implementations (`kspAndroid`, `kspDesktop`, `kspIosArm64`, `kspIosSimulatorArm64`).
13. **Why map `ScriptEntity` to domain `Script` (`Mappers.kt`) instead of using `ScriptEntity` directly in UI?**
    - Decouples DB storage types (Room stores enums as `String`s) from clean domain types (`ScriptStatus`, `PlatformType`, computed `wordCount` & `estimatedMinutes`), so DB migrations don't break UI code.

### Android System, WorkManager & Firebase
14. **Why use `WorkManager` instead of `Handler` or `Coroutine` delay for reminders?**
    - `Handler`/coroutines die when the app process is killed or the phone reboots. `WorkManager` (`OneTimeWorkRequest` + `ExistingWorkPolicy.REPLACE`) persists scheduled work in SQLite and survives app termination and device restarts.
15. **What is `FileProvider` and why is it required to share a PDF on Android?**
    - Since Android 7.0 (`StrictMode`), sharing `file://` URIs across apps throws `FileUriExposedException`. `FileProvider` maps `cacheDir/shared_scripts/` (declared in `file_paths.xml`) to a secure `content://` URI and grants temporary read permission (`FLAG_GRANT_READ_URI_PERMISSION`).
16. **Why did you check `FirebaseApp.getApps(context).isNotEmpty()` in `AndroidCloudSyncService`?**
    - So the app works 100% offline with Room even if `google-services.json` is not configured yet, and automatically activates Firestore sync once `google-services.json` is added.
17. **What permission is needed for notifications on Android 13+ (API 33+)?**
    - `android.permission.POST_NOTIFICATIONS` declared in `AndroidManifest.xml` and requested at runtime via `ActivityResultContracts.RequestPermission()` in `MainActivity`.
18. **What happens if `compileSdk` is lower than a dependency's `minCompileSdk`?**
    - Android Gradle Plugin's `checkDebugAarMetadata` fails (as we saw when Compose `1.13.0` required `37.1` while `compileSdk` was `36`). Updating `compileSdk` lets you compile against newer APIs without changing `minSdk` (26) or `targetSdk` (36).
19. **Why couldn't we build a Windows `.msi` directly from Ubuntu Linux?**
    - Compose Desktop uses `jpackage` + platform-specific Skiko & SQLite native libraries, which must be built on the target OS (or via a CI runner like GitHub Actions on Windows).
20. **How does `ContentFlow` support iOS right now?**
    - All UI, ViewModels, Room database, and Koin bindings compile for `iosArm64` and `iosSimulatorArm64`, with `MainViewController.kt` exposing `ComposeUIViewController { ContentFlowApp() }` ready to host inside an Xcode SwiftUI `UIViewControllerRepresentable` on macOS.

---

## 6. 7-Day Interview Preparation Plan (Kasa Study Karaycha)

| Day | Focus Area | Files in `ContentFlow` to Trace & Practice |
| :--- | :--- | :--- |
| **Day 1** | **KMP Structure & Gradle** | Read `settings.gradle.kts`, `gradle/libs.versions.toml`, `composeApp/build.gradle.kts`, `androidApp/build.gradle.kts`. Explain `commonMain` vs `androidMain` vs `desktopMain` vs `iosMain`. |
| **Day 2** | **Koin DI & Startup Flow** | Trace `ContentFlowApplication.kt` → `KoinModules.kt` → `PlatformModule.android.kt` → `Main.kt` (Desktop). Practice answering *"Why Koin over Hilt?"* |
| **Day 3** | **Room KMP & Repository** | Trace `CreatorEntities.kt` → `CreatorDaos.kt` → `ContentFlowDatabase.kt` → `Mappers.kt` → `CreatorRepositoryImpl.kt`. Understand `Flow`, `Mutex`, and `BundledSQLiteDriver`. |
| **Day 4** | **MVVM, StateFlow & Auto-Save** | Read `ScriptsViewModel.kt` (`combine`) and `ScriptEditorViewModel.kt` (`800ms` debounce + `isDeleted` guard). Practice drawing the unidirectional data flow diagram. |
| **Day 5** | **Jetpack Compose & Responsive UI** | Trace `ContentFlowTheme.kt`, `ContentFlowNavHost.kt`, `DashboardScreen.kt` (`BoxWithConstraints`), `CalendarScreen.kt`, `ScriptEditorScreen.kt` (`imePadding`, `DisposableEffect`). |
| **Day 6** | **Android Native Features** | Read `AndroidPlatformServices.kt`, `AndroidManifest.xml`, `file_paths.xml`, `MainActivity.kt`. Explain `WorkManager`, `FileProvider`, `PdfDocument`, `POST_NOTIFICATIONS`, and Firestore optional sync. |
| **Day 7** | **Mock Interview Practice** | Practice your 2-minute project pitch aloud + answer all 20 questions above without looking at notes! |
