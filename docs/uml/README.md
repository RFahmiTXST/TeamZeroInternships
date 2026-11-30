# Team Zero Chess — Phase 3 Master UML Class Diagram

This directory contains the publication-grade **Master UML Class Diagram** for Phase 3 (Requirement 2 — 20%), generated directly from the verified production source tree (`src/`) on `dev` (`7626816`).

## Exported Artifacts

- **[TeamZero_Phase3_UML_Class_Diagram.svg](TeamZero_Phase3_UML_Class_Diagram.svg)** — Scalable vector SVG diagram covering all 46 top-level production files (59 compiled classes including nested listeners, records, enums, renderers, and exceptions) across all 10 packages (`pieces`, `board`, `core`, `ai`, `utils`, `ui`, `gui`, `gui.board`, `gui.pieces`, `gui.dialogs`, plus root `Main`).
- **[TeamZero_Phase3_UML_Class_Diagram.png](TeamZero_Phase3_UML_Class_Diagram.png)** — High-resolution **5880 × 4140 px @ 300 DPI** PNG export rasterized directly from the master SVG with explicit 300 DPI (`pHYs = 11811 px/m`) metadata for direct embedding in the Phase 3 submission PDF.

## Architectural Bridge Overview

The diagram explicitly separates the system into three architectural bands:

1. **Presentation Layer (Java Swing & Console UI):** `Main`, `ConsoleUI`, `ChessFrame`, `BoardPanel`, `SquarePanel`, `CapturedPiecesPanel`, `HistoryPanel`, `PieceIconManager`, `PieceView`, `PromotionDialog`, `SettingsDialog`, `DialogHelper`, `CheckmateHandler`, `KingCaptureHandler`, `GameMenuActions`, and theme/style/size enums (`BoardTheme`, `BoardSize`, `PieceStyle`). Renders board state and receives notifications solely on the Swing Event Dispatch Thread (EDT) without computing chess rules.
2. **Controller Mediator / Architectural Bridge:** `GUIController` serves as the strict EDT gatekeeper between Swing views and backend models, aggregating four Observer interfaces (`StatusListener`, `CaptureListener`, `HistoryListener`, `GameEndListener`), `BoardMouseHandler`, Memento `UndoEntry` rollback records, `GuiCastle` castling adapters, `HistoryEntry` / `GameFileService` `.chess` persistence, and `AITask` (`SwingWorker<Move, Void>`) for non-blocking background AI computation.
3. **Domain Model & AI Engine Layer (0% AWT/Swing Dependencies):** `Board`, `Position`, abstract `Piece` and concrete subclasses (`Pawn`, `Rook`, `Knight`, `Bishop`, `Queen`, `King`), `Color`, `AttackDetector`, `SpecialMoveHandler`, `Move`, `Player`, `Game`, `Utils`, `ChessAI`, `MinimaxAI`, `RandomAI`, `EvaluationEngine`, `AIDifficulty`, and `GameMode`. Verified to contain zero `java.awt` / `javax.swing` imports and tested completely in `-Djava.awt.headless=true`.

## UML Notations & Relationships Included

- **Visibility:** `+` public, `-` private, `#` protected, `~` package-private
- **Relationships:** Inheritance (`--|>`), Realization (`..|>`), Composition (`*--`), Aggregation (`o--`), Association (`-->`), Dependency (`..>`)
- **Multiplicities:** Explicitly labeled (`1`, `0..1`, `2`, `64`, `0..16`, `0..32`, `0..*`)
