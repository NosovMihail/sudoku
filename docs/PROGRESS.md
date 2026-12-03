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
  - Obviously wrong notes are rejected: a digit that already stands (correctly placed) in the cell's row, column or box cannot be noted (`canNote`). A rejected note does not create an undo step.
  - Quick notes (`quickNotes`) fill every empty cell with its candidates, replacing existing notes, as one Undo step. Candidates are computed only from correctly placed digits, so a wrong digit from the player never hides a real candidate.

### App (`app/src/main/java/io/github/nosovmihail/sudoku/`)
- `GameViewModel.kt` - holds the state, generates puzzles off the main thread.
- `ui/SudokuScreen.kt` - Jetpack Compose UI: board, number pad (a digit is disabled once all 9 are placed), one row of icon buttons (Undo, Erase, Hint, Notes, Quick notes; icons are drawn from path data in `ui/Icons.kt`, no icon library), new-game dialog with difficulty choice, win dialog.
  - Selecting a cell with a digit highlights the same digit on the board and inside the pencil notes of other cells.
  - Number pad shows how many of each digit are still left to place. In notes mode the pad changes look (tertiary colours, outline, smaller digit, pencil badge).
- `game/GameStateCodec.kt` - plain-text save format; `GameViewModel` writes the game to `filesDir/game.txt` on every change and restores it on start (a finished or corrupt save starts a new game).
- `ui/Theme.kt` - Material 3 with dynamic colors (Android 12+), light and dark themes.
- Localization: English and Russian.
- No permissions in the manifest: the app does not use the network. No ads, no trackers.

### Verification
- 11 unit tests (`SudokuLogicTest`) pass: valid solutions, unique solution for every difficulty, solver agrees with the generator, mistake counting, undo, hints solve the board, wrong notes are rejected, notes can be added and removed, Quick notes fill all candidates and add one undo step only, a saved game round-trips exactly, corrupt saves are rejected.
- Debug APK builds (about 11.6 MB).
- Installed and launched on a Nothing Phone (1), Android 15. Checked by hand: board rendering, cell selection and highlighting, digit input, wrong-digit marking, mistake counter, Undo becoming active, Notes mode (note digits and cell digits are vertically centered), Quick notes, blocked wrong notes (impossible digits are dimmed on the number pad), note highlighting, icons, remaining-digit counters, game restored after a restart. No crashes in logcat.

## Not done yet

- Not checked on a device: Hint, New game dialog, win dialog.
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
