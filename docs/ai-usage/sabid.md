# AI Usage Log: Sabid Mahmud (Dev 3)

Dates refer to the original work or log entry. Request summaries are paraphrases. Where the record establishes the work performed but lacks a task-by-task prompt history, the entry describes the technical scope and verification.

## Phase 1, Milestone 1 — Console move input

### October 13, 2026 · Parsing

**Task / Method:** `Utils.normalize`, `isValidMoveFormat`, `parsePosition`, and `parseMove`.

**Request summary:** Parser implementation, method documentation, and an explanation of how input becomes a move.

**Code / Idea Used:** The parser standardizes case and whitespace, validates coordinate pairs, and converts valid input into `Position` and `Move` objects.

**Result / Modification:** Sabid’s original entry records reviewing and implementing the methods with that assistance. The parser was committed in `cf556ce`.

### October 13, 2026 · Parser tests

**Task / Method:** Standalone tests for valid, malformed, and boundary inputs.

**Request summary:** Help writing parser tests and running them from VS Code.

**Code / Idea Used:** ChatGPT helped develop examples for a standalone Java test suite. Keeping the suite independent let Sabid exercise parsing before the game loop existed.

**Result / Modification:** All 22 checks passed under JDK 21. The tests were committed separately in `38e6e54`.

## Phase 1, Milestone 2 — Console interface and player moves

### October 19–20, 2026 · Console interaction and board integration

**Task / Method:** `ConsoleUI` and `Player.makeMove`.

**Integration sequence:** Console prompts and line input came first. Player validation depended on Abid’s board revision and was checked against it separately.

**Code / Idea Used:** ChatGPT helped with console messages, line-based input, and displaying `Board.render()`. Codex implemented the player checks for ownership, coordinates, same-square moves, and friendly captures before calling `Board.movePiece()`.

**Result / Modification:** Sabid’s first entry records manual JShell checks of the console prompts. Codex then added automated player and console tests. All 94 regression checks passed. Eight additional integration checks passed against Abid’s board revision `8ffa8ad`. The console and player changes are in `fbb9c4f` and `5c06f77`.

## Phase 1, Milestone 3 — Game loop

### October 21–23, 2026 · Turns, retries, and integration review

**Task / Method:** `Game.start`, `play`, `end`, and turn switching.

**Request summary:** For PR #9, Sabid supplied a file-by-file resolution plan: retain the team’s player logic and tests, register `GameTest` alongside the other suites, and preserve each developer’s completed items in the project plan.

**Code / Idea Used:** Codex implemented the loop so an accepted move advances the turn, a rejected move gives the same player another attempt, and quit or end-of-input ends play. When the branches overlapped, Codex retained the team’s player legality and special-move handling and integrated the game tests with it.

**Result / Modification:** The first implementation passed 173 checks and a scripted console game. After integration, the combined suite passed 380 checks, including castling through the game loop. See `c4ae49e` and `8d95d60`.

## Phase 1, Milestone 4 — Move notation and final checks

### October 23, 2026 · Notation, documentation, and console run

**Task / Method:** `Move.toString()`, build instructions, and Dev 3’s QA report.

**Verification scope:** Check the text produced for ordinary moves, castling, and promotion. Verify notation with focused tests, then check the documented build and exercise the console game end to end.

**Code / Idea Used:** Codex implemented display text for ordinary moves, castling, and promotion, added eight notation tests, and corrected source documentation.

**Result / Modification:** A clean build passed 388 checks and strict Javadoc validation. A scripted game exercised invalid input, alternating turns, castling, and quit. The QA report recorded remaining rule limitations, including ordinary-move king safety. See `45654d7`.

## Phase 2, Milestone 1 — GUI controller

### November 4, 2026 · Starting position and board replacement

**Task / Method:** Connect the board model, `BoardPanel`, and `ChessFrame` through `GUIController`.

**Request summary:** Sabid selected controller initialization and board setup as the first GUI milestone.

**Code / Idea Used:** Codex implemented controller initialization, refresh, reset, and board replacement. A new game places all 32 pieces, while a supplied board keeps its existing position. Swing updates run on the event dispatch thread.

**Result / Modification:** Tests checked the starting squares, reset after capture, replacement models, and incorrect thread use. The suite passed 825 headless and 835 desktop checks. Strict Javadoc passed. See `49e5fb3`.

## Phase 2, Milestone 2 — Mouse movement

### November 6, 2026 · Clicks, dragging, and cancellation

**Task / Method:** `GUIController`, `BoardMouseHandler`, and `MouseMovementTest`.

**Integration sequence:** Review the controller first, then connect mouse events to its move operation.

**Code / Idea Used:** Codex implemented click-to-move and drag-and-drop from either a square or a piece label. The handler translates pointer coordinates after resizing and clears a drag on Escape, an outside drop, reset, or board replacement. Movement followed the Phase 2 free-movement rules.

**Result / Modification:** Codex added 29 component-event checks. The suite passed 884 headless and 894 desktop checks, and strict Javadoc passed. Sabid also confirmed the GUI worked manually. See `d578c61`.

## Phase 2, Milestone 3 — Move history

### November 8, 2026 · Record and display accepted moves

**Task / Method:** Controller history and the read-only `HistoryPanel`.

**Integration question:** When should the history panel receive a move, particularly if a capture also opens the endgame dialog?

**Code / Idea Used:** Codex implemented immutable history entries, controller notifications, and a scrollable table. An accepted move creates one row, including any capture. Publishing the row before the capture callback lets the winning move appear before the endgame dialog.

**Result / Modification:** Tests covered rejected moves, resets, ordering, scrolling, and board-size settings. The suite passed 1,088 headless and 1,149 desktop checks, and strict Javadoc passed. See `583a69c`.

## Phase 2, Milestone 4 — Event-handling QA

### November 9–10, 2026 · Interrupted gestures and loaded games

**Task / Method:** Dev 3’s standalone `SabidM4EventTest`.

**Test scope:** Interrupted gestures and repeated Undo, followed by a separate round for loading a game during a gesture.

**Code / Idea Used:** Codex added 128 checks covering rapid clicks, repeated Undo, drops beyond each edge, and stale mouse releases after cancellation. After Save/Load integration, Codex added 14 checks for restoring a session during a gesture.

**Result / Modification:** All 142 focused checks passed in both modes. The shared suite passed 1,170 headless and 1,240 desktop checks. The restore fixture still shared a mutable board, which limited what those checks established. See `efc4994` and the review correction below.

### November 11, 2026 · Independent saved-board regression

**Task / Method:** Correct the restore fixture reviewed in PR #31.

**Review finding:** In PR #31, cyber-kuro identified a fixture that retained the live board. It could pass even if loading failed to restore the saved position.

**Code / Idea Used:** Codex changed the test to save to a temporary chess file, change the live position, and reload an independent board. It then checked the restored pieces, moved flags, captures, stale releases, and Undo.

**Result / Modification:** The revised fixture passed 172 focused checks in each mode, and the shared suite passed again. The correction was confined to tests and documentation. See `f8fcb4d`.

## Phase 3, Milestone 1 — Legal GUI movement

### November 22, 2026 · Move validation and mouse tests

**Task / Method:** Validate GUI moves before changing board state, turn, or history.

**Request summary:** Update the existing mouse movement test for Phase 3, exercise the controller’s legal-move guard, and run the tests.

**Code / Idea Used:** Codex traced the GUI path, proposed reusing `Board.getLegalMoves`, and implemented the guard and status feedback. Codex updated the tests to reject E2–E5, accept E2–E4 and D7–D5, and capture on D5. The tests check both the visible board and the turn and history after rejection.

**Result / Modification:** Six scoped suites passed 486 headless and 500 desktop checks. The full runner still failed on older fixtures that assumed unrestricted movement, including a history test that tried to read a row after a rejected move. See `1c89367` and `ad6438a`.

### November 24–25, 2026 · PR #38 review and retest

**Task / Method:** Repair the shared regression fixtures and the status-listener Javadoc.

**Review sequence:** Towsif’s first round on PR #38 identified fixtures that still assumed Phase 2 movement rules. The follow-up covered the status-listener Javadoc and test totals in the PR description.

**Code / Idea Used:** Codex replaced illegal fixture moves in the board-view, capture, Undo, and save/load tests. The attempted king-capture test now checks that rejection preserves the position and game state. Codex also corrected a Javadoc parameter tag.

**Result / Modification:** The full suite passed 1,295 headless and 1,366 desktop checks. The two additional Dev 4 suites passed 54 and 34 checks per mode, and Sabid’s event suite passed 172 per mode. Strict Javadoc passed after the tag fix. See `423f476` and `8ad5b8f`.

## Phase 3, Milestone 2 — Responding to check and recording it

### November 25, 2026 · Restrict selection during check

**Task / Method:** Piece selection, legal destination hints, and drag previews.

**Integration context:** PR #38 had merged. The first controller change concerned which pieces a player could select or drag while their king was in check.

**Code / Idea Used:** Codex found that the board already filtered out replies that left the king in check, but the GUI still allowed a player to select and start dragging a piece with no legal reply. Codex reused the legal-destination list for selection and hints, and made the drag preview depend on successful selection.

**Result / Modification:** Mouse-event tests covered an unrelated pawn, a king escape, blocking the line of attack, capturing the attacker, and Undo. The suite passed 1,368 headless and 1,439 desktop checks at this step.

### November 25, 2026 · Preserve check notation in history

**Task / Method:** History display and save/load of a checking move.

**Verification scope:** Follow a checking move from its history entry through save and reload, including the reply that blocks the check.

**Code / Idea Used:** Codex recorded whether an accepted move gave check and added the `+` marker to the displayed move. Optional saved-history metadata preserves the marker when reloading a game and keeps older saves readable.

**Result / Modification:** Regression tests exercised `Qh5+`, a blocking reply, and `Qxg6+`, including Undo and save/load. The suite passed 1,375 headless and 1,446 desktop checks. The Java 17 build retained seven existing warnings and strict Javadoc passed. Both Milestone 2 changes were published together in commit `28ed54c` and [PR #41](https://github.com/RFahmiTXST/TeamZeroInternships/pull/41).

## Phase 3, Milestone 3 — Castling and en passant in the GUI

**Task / Method:** Dev 3's mouse controls for castling and en passant.

**Implementation scope:** Connect castling and en passant to the existing click and drag controls. Exercise both gestures and verify the board after Undo.

**Code / Idea Used:** Codex traced clicks and drags to the same controller and identified the existing castling handler and chronological move history as inputs for the two gestures.

Codex wired both gestures through the controller. Castling uses the existing rule handler, and Undo restores both pieces and their moved flags. En passant uses the previous move to establish eligibility and checks king safety with the captured pawn removed. The controller reuses saved history when restoring a session.

**Result / Modification:** On November 28, 2026, Codex tested the changes against dev at `54cc19f`. Real mouse events covered queenside castling by click, kingside castling by drag, and en passant. The regressions also covered Undo, expired and pinned en passant, both pawn colors, an attacked castling transit square, and saving and loading a position whose only legal reply was en passant. The full runner passed 1,492 headless and 1,567 desktop checks. The separate event and endgame suites also passed. The Java 17 build reported seven existing Swing warnings. Strict Javadoc passed after two comments in the new castling adapter were clarified.

### November 29, 2026 · PR #44 integration with dev

PR #44 overlapped with the AI promotion and Undo changes on dev. Codex resolved the controller conflict with dev at `be90cd1` by retaining AI promotion and turn handling and reversing castling and en passant inside the shared single-move Undo operation. The integrated runner passed 1,605 headless and 1,688 desktop checks. The standalone castling suite passed 3,095 assertions and the AI stress suite passed 1,005 assertions over 100 legal plies. Strict Javadoc passed.

## Phase 3, Milestone 4 — Peer review and personal AI log

### November 29, 2026 · Promotion and Undo after the Milestone 3 merge

**Request summary:** Recheck human and AI promotion and Undo on the integrated revision of [AJV’s PR #46](https://github.com/RFahmiTXST/TeamZeroInternships/pull/46). Sabid authorized approval and merge if the tests passed.

**Code / Idea Used:** Codex checked revision `c76a1e7` after it incorporated dev at `45d1dac` (PR #44). The review followed human promotion selection and cancellation, AI promotion without a dialog, and the move history used to reverse promotion, castling, and en passant.

**Result / Modification:** The integrated runner passed 1,685 assertions headless and 1,770 on the desktop. The separate AI and castling checks also passed. Codex submitted the approval and merged the PR into dev at `7626816`.

### November 29, 2026 · Final documentation review

**Review scope:** The team plan assigns Dev 3 personal log verification and cross-peer review. The first diagram check compared the UML ownership claim with the fields in `Board.java`.

**Code / Idea Used:** Codex checked the milestone coverage in this log, inspected the four personal log files on dev, and compared the diagram in [Rayed’s PR #48](https://github.com/RFahmiTXST/TeamZeroInternships/pull/48) at `8de1201` with the production source. The diagram describes Board as owning 64 Position objects. In `src/board/Board.java`, the board stores an 8×8 array of piece references. Position values identify coordinates and are created as needed. The diagram should distinguish the 64 squares from the lifetime of Position objects and update both exports.

**Result / Modification:** Codex recorded the review finding here for follow-up. The headless regression run on dev at `7626816` passed 1,657 shared assertions and 28 utility assertions. Compilation targeting Java 17 on JDK 21 reported seven Swing warnings. The team’s final documentation and release checks remain open.

### November 29, 2026 · Follow-up on the exported diagram and peer audit

**Review sequence:** Request the relationship correction on PR #48, then inspect the revised diagram and its PNG export.

**Code / Idea Used:** Codex [submitted the review](https://github.com/RFahmiTXST/TeamZeroInternships/pull/48#pullrequestreview-6105850355) and compared the original diagram with Rayed’s revision `007935b`. The SVG replaces the composition diamond and multiplicities with a dashed dependency and corrects the legend. The regenerated master PNG measures 5,880 × 4,140 pixels at 300 DPI. At native resolution its class boxes cover the ends of the “uses coordinates” label. The UML specification in the team plan also retains the old ownership wording.

**Result / Modification:** PR #48 was already merged into dev at `72133b7`. Codex also inspected [AJV’s PR #49](https://github.com/RFahmiTXST/TeamZeroInternships/pull/49) at `9778b57`: the diff adds his audit trail and an individual progress note, keeps the shared completion boxes open, and passes the whitespace check. Both reviews cover documentation. The Java source and tests on dev are unchanged since the recorded regression run. Final PDF readability still needs verification during assembly.

### Final verification of the Board–Position correction

**Follow-up scope:** Verify that the full label is visible in the regenerated PNG and that the plan describes the same relationship as the diagram.

**Code / Idea Used:** Codex compared the SVG, exported PNG, and plan in Rayed’s [follow-up PR #50](https://github.com/RFahmiTXST/TeamZeroInternships/pull/50) at `ce7f3db` with dev at `72133b7`. A native-resolution crop of the new 5,880 × 4,140, 300 DPI PNG showed the entire “uses coordinates” label between the class boxes. The plan now lists the piece grid under composition and the use of Position values under dependency.

**Result / Modification:** All three items from [Sabid’s follow-up comment](https://github.com/RFahmiTXST/TeamZeroInternships/pull/48#issuecomment-7269433748) were addressed on the reviewed branch. The diff changed only documentation and passed the whitespace check. This completes Sabid’s personal log and peer-review work for the current milestone revisions. Integration of the follow-up and the final PDF audit are separate team steps.

### Final review of Dev 2’s milestone audit

The review of [AJV’s PR #49](https://github.com/RFahmiTXST/TeamZeroInternships/pull/49) covered the audit log and milestone plan. Codex checked the two Markdown files at `9778b57` against the PR #48 history and verified that the plan kept shared team tasks open. The whitespace check passed. Codex approved the PR and verified the merge on dev at `cc181b4`. This documentation-only review did not require another Java test run.
