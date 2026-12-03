# Progress

Status of the project as of 2026-12-03. Version `0.1.0` (first working prototype).

## Done

### Environment and repository
- Installed: GitHub CLI 2.106.0, Android Studio 2026.2.2, Android SDK Platform-Tools (adb 1.0.41).
- Public repository: https://github.com/NosovMihail/sudoku
- License: GPL-3.0-or-later (compatible with F-Droid).
- `.gitignore` excludes build output, `local.properties`, APK/AAB files and signing keys (`*.jks`, `*.keystore`, `keystore.properties`).
- Gradle wrapper (9.9.3) is committed, so the project builds without a separate Gradle install.

### Game logic (`app/src/main/java/io/github/nosovmihail/sudoku/game/`)
- `Solver.kt` - backtracking solver on bitmasks; picks the cell with the fewest candidates; can count solutions up to a limit.
- `Grader.kt` - rates a puzzle by the hardest human technique needed. Tier 1: naked/hidden singles. Tier 2: locked candidates, naked pairs/triples, hidden pairs. Tier 3: X-Wing, Swordfish, XY-Wing, hidden triples. Tier 4: none of these is enough (chains or guessing needed).
- `Generator.kt` - builds a full random solution, then removes cells while the solution stays unique and the grade does not exceed the level's maximum tier; retries until the grade reaches the level's minimum tier. Levels: Easy (40 clues, tier 1), Medium (34, tier 1), Hard (28, tier 2), Expert (tier 3), Master (tier 4, i.e. beyond the techniques the grader knows). Expert and Master clue counts are whatever the grading allows (about 22-26). Generation takes a few tens of ms on a PC.
- `GameState.kt` - immutable game state: digit input, pencil notes, erase, undo, hints, mistake and hint counters, solved check. Placing a correct digit clears that digit from the notes of its row, column and box.
  - Obviously wrong notes are rejected: a digit that already stands (correctly placed) in the cell's row, column or box cannot be noted (`canNote`). A rejected note does not create an undo step.
  - Quick notes (`quickNotes`) fill every empty cell with its candidates, replacing existing notes, as one Undo step. Candidates are computed only from correctly placed digits, so a wrong digit from the player never hides a real candidate.

### App (`app/src/main/java/io/github/nosovmihail/sudoku/`)
- `GameViewModel.kt` - holds the state, generates puzzles off the main thread.
- `ui/SudokuScreen.kt` - Jetpack Compose UI: board, number pad (a digit is disabled once all 9 are placed), one row of icon buttons (Undo, Erase, Hint, Notes, Quick notes; icons are drawn from path data in `ui/Icons.kt`, no icon library), new-game dialog with difficulty choice, win dialog.
  - Portrait: everything stacked in a scrolling column. Landscape: the board takes the full height on the left; title, mistakes, tool buttons and a 3x3 digit pad sit in a column on the right, so the whole game fits without scrolling.
  - Selecting a cell with a digit highlights the same digit on the board and inside the pencil notes of other cells.
  - Number pad shows how many of each digit are still left to place. In notes mode the pad changes look (tertiary colours, outline, smaller digit, pencil badge).
- `game/GameStateCodec.kt` - plain-text save format; `GameViewModel` writes the game to `filesDir/game.txt` on every change and restores it on start (a finished or corrupt save starts a new game).
- `ui/Theme.kt` - Material 3 with dynamic colors (Android 12+), light and dark themes.
- Localization: English and Russian.
- No permissions in the manifest: the app does not use the network. No ads, no trackers.

### Verification
- 13 unit tests (`SudokuLogicTest`) pass: valid solutions, unique solution for every difficulty, solver agrees with the generator, mistake counting, undo, hints solve the board, every level needs exactly its technique tier and levels get harder in order, wrong notes are rejected, notes can be added and removed, Quick notes fill all candidates and add one undo step only, a saved game round-trips exactly, corrupt saves are rejected.
- Debug APK builds (about 11.6 MB).
- Installed and launched on a Nothing Phone (1), Android 15. Checked by hand: landscape layout (board and all buttons fit), portrait unchanged, the new-game dialog lists five levels and a Master game generates instantly; board rendering, cell selection and highlighting, digit input, wrong-digit marking, mistake counter, Undo becoming active, Notes mode (note digits and cell digits are vertically centered), Quick notes, blocked wrong notes (impossible digits are dimmed on the number pad), note highlighting, icons, remaining-digit counters, game restored after a restart. No crashes in logcat.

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
