# Team Zero Chess — Phase 3 UML Class Diagrams

This directory contains the publication-grade **Master UML Class Diagram** and four **print-readable sectional UML Class Diagrams** for Phase 3 (Requirement 2 — 20%), generated directly from the verified production source tree (`src/`) on `dev` (`7626816`).

## Exported Artifacts

### 1. Print-Readable Sectional Diagrams (Recommended for Submission PDF Body)

Because scaling the 59-class master canvas down to a single 10" page compresses body text to ~1.7 pt, the complete architecture is partitioned into four high-legibility sectional diagrams (~5.4–5.6 pt body text at 10" printable width on US Letter Landscape pages, rasterized at **300 DPI** with `pHYs = 11811 px/m`):

| View | SVG (Vector) | PNG (300 DPI Raster) | Dimensions (px) | Scope |
| :--- | :--- | :--- | :--- | :--- |
| **View 1: Architecture & Bridge** | [Section1_Architecture_Bridge_UML.svg](Section1_Architecture_Bridge_UML.svg) | [Section1_Architecture_Bridge_UML.png](Section1_Architecture_Bridge_UML.png) | `4850 × 2900` | Layered presentation, `GUIController` EDT bridge, listeners, `AITask`, and domain entry points |
| **View 2: Domain & Core Rules** | [Section2_Domain_Core_UML.svg](Section2_Domain_Core_UML.svg) | [Section2_Domain_Core_UML.png](Section2_Domain_Core_UML.png) | `4800 × 2975` | `board` (`Board ..> Position`), `pieces` hierarchy (`Piece`, `Color`, `Pawn`–`King`), `core`, `utils`, `ui`, `Main` |
| **View 3: AI Chess Engine** | [Section3_AI_Engine_UML.svg](Section3_AI_Engine_UML.svg) | [Section3_AI_Engine_UML.png](Section3_AI_Engine_UML.png) | `4700 × 2650` | `ChessAI`, `MinimaxAI`, `EvaluationEngine`, `RandomAI`, `AIDifficulty`, `GameMode`, `ScoredMove`, `AITask` |
| **View 4: Swing Presentation GUI** | [Section4_Swing_GUI_UML.svg](Section4_Swing_GUI_UML.svg) | [Section4_Swing_GUI_UML.png](Section4_Swing_GUI_UML.png) | `4800 × 3050` | `gui` (`ChessFrame`, `HistoryPanel`, `GameMenuActions`, `GameFileService`), `gui.board`, `gui.dialogs`, `gui.pieces` |

> **PDF Embedding Guidance:** Embed Views 1–4 one per page (Landscape US Letter or full-width 10" content frames) in the main Phase 3 submission PDF, and link or attach the full Master diagram below as a zoomable architectural overview / digital appendix.

### 2. Full Master Overview Diagram (Digital Appendix / Vector Zoom)

- **[TeamZero_Phase3_UML_Class_Diagram.svg](TeamZero_Phase3_UML_Class_Diagram.svg)** — Complete single-canvas scalable vector SVG diagram covering all 46 top-level production files (59 compiled classes including nested listeners, records, enums, renderers, and exceptions) across all 10 packages (`pieces`, `board`, `core`, `ai`, `utils`, `ui`, `gui`, `gui.board`, `gui.pieces`, `gui.dialogs`, plus root `Main`).
- **[TeamZero_Phase3_UML_Class_Diagram.png](TeamZero_Phase3_UML_Class_Diagram.png)** — High-resolution **5880 × 4140 px @ 300 DPI** PNG export rasterized directly from the master SVG with explicit 300 DPI (`pHYs = 11811 px/m`) metadata.

## Architectural Bridge Overview

The diagrams explicitly separate the system into three architectural bands:

1. **Presentation Layer (Java Swing & Console UI):** `Main`, `ConsoleUI`, `ChessFrame`, `BoardPanel`, `SquarePanel`, `CapturedPiecesPanel`, `HistoryPanel`, `PieceIconManager`, `PieceView`, `PromotionDialog`, `SettingsDialog`, `DialogHelper`, `CheckmateHandler`, `KingCaptureHandler`, `GameMenuActions`, and theme/style/size enums (`BoardTheme`, `BoardSize`, `PieceStyle`). Renders board state and receives notifications solely on the Swing Event Dispatch Thread (EDT) without computing chess rules.
2. **Controller Mediator / Architectural Bridge:** `GUIController` serves as the strict EDT gatekeeper between Swing views and backend models, aggregating four Observer interfaces (`StatusListener`, `CaptureListener`, `HistoryListener`, `GameEndListener`), `BoardMouseHandler`, Memento `UndoEntry` rollback records, `GuiCastle` castling adapters, `HistoryEntry` / `GameFileService` `.chess` persistence, and `AITask` (`SwingWorker<Move, Void>`) for non-blocking background AI computation.
3. **Domain Model & AI Engine Layer (0% AWT/Swing Dependencies):** `Board`, `Position`, abstract `Piece` and concrete subclasses (`Pawn`, `Rook`, `Knight`, `Bishop`, `Queen`, `King`), `Color`, `AttackDetector`, `SpecialMoveHandler`, `Move`, `Player`, `Game`, `Utils`, `ChessAI`, `MinimaxAI`, `RandomAI`, `EvaluationEngine`, `AIDifficulty`, and `GameMode`. Verified to contain zero `java.awt` / `javax.swing` imports and tested completely in `-Djava.awt.headless=true`. (`Board` stores `Piece[][] squares` and references `Position` via `..>` coordinate dependency.)

## UML Notations & Relationships Included

- **Visibility:** `+` public, `-` private, `#` protected, `~` package-private
- **Relationships:** Inheritance (`--|>`), Realization (`..|>`), Composition (`*--`), Aggregation (`o--`), Association (`-->`), Dependency (`..>`)
- **Multiplicities:** Explicitly labeled (`1`, `0..1`, `2`, `64`, `0..16`, `0..32`, `0..*`), where `64` represents the `BoardPanel 1 o-- 64 SquarePanel` UI grid
