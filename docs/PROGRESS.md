# Progress

Status of the project as of 2026-12-02. Version `0.1.0` (first working prototype).

## Done

### Environment and repository
- Installed: GitHub CLI 2.106.0, Android Studio 2026.2.2, Android SDK Platform-Tools (adb 1.0.41).
- Public repository: https://github.com/NosovMihail/sudoku
- License: GPL-3.0-or-later (compatible with F-Droid).
- `.gitignore` excludes build output, `local.properties`, APK/AAB files and signing keys (`*.jks`, `*.keystore`, `keystore.properties`).
- Gradle wrapper (9.9.3) is committed, so the project builds without a separate Gradle install.

### Game logic (`app/src/main/java/io/github/nosovmihail/sudoku/game/`)
- `Solver.kt` - backtracking solver on bitmasks; picks the cell with the fewest candidates; can count solutions up to a limit.
- `Generator.kt` - builds a full random solution, then removes cells one by one while keeping the solution unique. Difficulty is the number of clues: Easy 40, Medium 34, Hard 29, Expert 25.
- `GameState.kt` - immutable game state: digit input, pencil notes, erase, undo, hints, mistake and hint counters, solved check. Placing a correct digit clears that digit from the notes of its row, column and box.

### App (`app/src/main/java/io/github/nosovmihail/sudoku/`)
- `GameViewModel.kt` - holds the state, generates puzzles off the main thread.
- `ui/SudokuScreen.kt` - Jetpack Compose UI: board, number pad (a digit is disabled once all 9 are placed), Undo / Erase / Notes / Hint buttons, new-game dialog with difficulty choice, win dialog.
- `ui/Theme.kt` - Material 3 with dynamic colors (Android 12+), light and dark themes.
- Localization: English and Russian.
- No permissions in the manifest: the app does not use the network. No ads, no trackers.

### Verification
- 5 unit tests (`SudokuLogicTest`) pass: valid solutions, unique solution for every difficulty, solver agrees with the generator, mistake counting, undo, hints solve the board.
- Debug APK builds (about 11.6 MB).
- Installed and launched on a Nothing Phone (1), Android 15. Checked by hand: board rendering, cell selection and highlighting, digit input, wrong-digit marking, mistake counter, Undo becoming active. No crashes in logcat.

## Not done yet

- Game is not saved: closing the app loses the current game.
- Not checked on a device: Notes mode, Hint, New game dialog, win dialog.
- Timer, statistics, settings (for example turning off mistake highlighting).
- Contrast: the selected cell and a wrong digit are both reddish and hard to tell apart.
- Layout leaves empty space at the bottom of tall screens.
- Real app icon (the current one is a simple white grid on blue).
- Release build: signing key, shrinking check, GitHub Release with APK, F-Droid metadata.
- UI tests and tests on other screen sizes (only one phone and no emulator so far).

## Known notes

- Compose BOM is pinned to `2026.09.00`. Version `2026.12.00` needs compileSdk 37.1, but only Platform 37.0 is installed. Install Platform 37.1 in the SDK Manager to update.
- Build with `./gradlew assembleDebug`, run tests with `./gradlew testDebugUnitTest`.
- `local.properties` (SDK path) is local to each machine and not committed.
