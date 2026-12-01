# Tic-Tac-Toe

A minimalist **Java 25 + JavaFX** Tic-Tac-Toe desktop application with a clean light interface, strict separation between pure-Java game rules and JavaFX presentation, **Minimax AI with Alpha-Beta pruning & Zobrist transposition tables**, **4 difficulty levels**, **Human vs AI & Human vs Human modes**, **customizable `3×3`–`7×7` boards**, **smart Undo/Redo**, and **synthesized audio cues**.

---

## Architecture & Features

- **Pure-Java Rules & AI (`model`, `engine`, `ai`, `config`)**:
  - 100% JavaFX-free domain and engine layers (verified by `ArchitectureBoundaryTest`).
  - **Minimax AI (`MinimaxAiEngine`)**: `Easy`, `Medium`, `Hard`, and `Unbeatable` (exact full-depth search on `3×3`; iterative-deepening Alpha-Beta + Zobrist Transposition Table on `4×4`–`7×7`).
  - **Smart Undo / Redo**: Steps 1 ply in Human vs Human or rewinds/replays complete Human + AI turn pairs in Human vs AI, cleanly rolling back terminal scores.
- **Minimalist Light UI (`760×620` + `F11` Fullscreen)**:
  - **Main Menu**: Direct **Play vs AI** and **Play vs Human** buttons, a concise summary of active game settings, and a dedicated **Settings** button.
  - **Settings Screen**: Configure board presets or custom `3×3`–`7×7` grid size and `3`–`N` win length, AI difficulty, `X`/`O` side selection, Player 1 & Player 2 names, and sound effects (saved in `~/.tictactoe/preferences.properties`).
  - **Game Screen**: Focused board, live Player X / Turn Status / Player O score strip, and `Undo`, `Redo`, and `New Round` controls.

---

## Build, Test & Run

### Prerequisites
- **JDK 25+** (`java -version`)
- **Maven 3.9+**

```bash
# Run the full JUnit 5 test suite
mvn clean test

# Launch the application
mvn clean javafx:run
```

### Portable App Packaging (`jpackage --type app-image`)

```bash
# macOS or Linux
./scripts/package-native.sh 1.0.0
```

```powershell
# Windows
.\scripts\package-native.ps1 -AppVersion 1.0.0
```

---

## Keyboard Shortcuts

| Context | Key | Action |
|---|---|---|
| **Global** | `F11` | Toggle Fullscreen |
| **Main Menu** | `Enter` / `S` | Play vs AI / Open Settings |
| **Settings** | `Enter` / `Esc` | Save & Back / Cancel |
| **In Match** | `U` / `Y` | Undo / Redo |
| **In Match** | `R` / `Esc` | New Round / Return to Main Menu |
