# AI Usage Log — cyber-kuro

**Role:** Developer 4 — Special Pieces, QA & Project Management

**Project:** Console Chess — Phase 1

**AI Tool:** OpenAI ChatGPT

### AI Assistance
I asked ChatGPT to help structure the framework of the project and breakdown my responsibilities and priorities. Later, I also asked for guidance on designing and implementing tests for my code.

ChatGPT explained the board's zero-based coordinate system and suggested implementations about QA tests.

The suggested testing framework uses assertion methods, tracks passing and failing assertions, and produces a test summary.

### Result
All six Pawn helper tests passed:

- White forward direction: PASS
- Black forward direction: PASS
- White starting row: PASS
- Black starting row: PASS
- White promotion row: PASS
- Black promotion row: PASS

**Total: 6 passed, 0 failed.**


## Milestone 2 — Testing and QA

### AI Assistance

I used ChatGPT to help structure the testing framework,
organize test scenarios for Pawn and King movement, and plan
the integration of the team's test suites.

### Work and Verification

I implemented and tested Pawn and King movement, including
normal moves, captures, blocking, and boundary conditions.

I also integrated the team's automated tests into the central
TestRunner and independently reviewed other developers' work.

### Result

- Pawn assertions: 34 passed
- King assertions: 15 passed
- Other piece assertions: 38 passed
- Player and ConsoleUI assertions: 28 passed
- Utils assertions: 22 passed

**Combined result: 137 passed, 0 failed.**

Additional Board QA smoke tests: 17 passed, 0 failed.


## Milestone 3 — Integration Testing and QA

### AI Assistance

I used ChatGPT to help design Board, Player, and Piece
integration tests, implement Pawn promotion and Castling,
organize regression testing.

I reviewed and executed the suggested code and tests
and verified their results locally.

### Implementation

- Added BoardIntegrationTest.java with 27 assertions.
- Tested board initialization and starting piece placement.
- Verified legal Pawn movement and rejected illegal moves.
- Tested piece positions, moved flags, and board-state preservation.
- Verified captures and board reinitialization.
- Implemented Pawn promotion to Queen, Rook, Bishop, and Knight.
- Implemented kingside and queenside Castling for both colors.
- Added AttackDetector.java to detect attacked squares.
- Integrated special moves into Player.makeMove().
- Added support for O-O, O-O-O, and E7 E8=Q notation.
- Added special-move tests and updated TestRunner.

### Peer Review and Integration QA

- Independently tested Dev 1's M3 PR #10: 150 assertions passed.
- Independently tested Dev 3's M3 PR #9: 173 assertions passed.
- Tested a temporary combined integration of PR #9 and PR #10:
  175 assertions passed.
- Reviewed and approved PR #10, which was merged into dev.
- Identified and reported PR #9's merge conflicts for Dev 3
  to resolve independently.

### Final Dev 4 M3 Verification

- Shared assertions: 315 passed
- Utils assertions: 28 passed
- Total: 343 passed, 0 failed
- Exit code: 0

All tests compiled using Java 17 with -Xlint:all.

### Scope and Limitations

The final 343-assertion result applies to my Dev 4
feature branch, which includes merged PR #10 but does
not yet include Dev 3's unmerged game-loop changes.

Pawn promotion and Castling are implemented and tested
through move parsing, Player, and Board.

Interactive game-loop integration and full King safety
validation have not yet been completed.


## Milestone 4 — Final QA and Documentation

### AI Assistance

I used ChatGPT to help investigate the Javadoc setup on
Windows, identify missing documentation.

I reviewed the changes and verified them locally.

### Work Completed

- Synchronized with the merged M3 game-loop implementation.
- Verified Castling and Pawn Promotion in the interactive game.
- Ran the complete regression suite successfully.
- Located the Javadoc tool in the Oracle JDK 25 installation.
- Resolved 29 Javadoc warnings across the Java source files.
- Generated API documentation using `-Xdoclint:all`.
- Opened and verified the generated HTML documentation.
- Updated README instructions for generating Javadocs.
- Updated the Phase 1 milestone completion checklist.

### Final Verification

- Shared assertions: 352 passed, 0 failed.
- Utils assertions: 28 passed, 0 failed.
- Total: 380 passed, 0 failed.
- Java compilation: successful with `--release 17 -Xlint:all`.
- Javadoc warnings: 0.
- Javadoc errors: 0.
- Javadoc exit code: 0.
- Regression exit code: 0.

### Scope

This milestone focused on QA and documentation.
Ordinary-move king safety, checkmate, stalemate, and
en passant remain outside the implemented Phase 1 scope.

## Phase 2 Milestone 1 — GUI QA and Setup (2026-11-03)

### AI Assistance

I used ChatGPT to review the Phase 2 plan and existing Swing GUI classes, plan headless GUI tests, prepare cross-platform build scripts, and organize the screenshot checklist. I reviewed and tested the changes locally.

### Implementation

- Created `src/gui/KingCaptureHandler.java` to detect King captures and determine the winning player.
- Reused `DialogHelper.showEndgameDialog()` for displaying winner announcements.
- Implemented application termination after the dialog is dismissed.
- Prevented duplicate endgame announcements.
- Created `test/gui/KingCaptureHandlerTest.java` with 22 assertions.
- Registered the new test suite in `test/TestRunner.java`.
- Integrated the handler into `ChessFrame.java` using `GUIController.addCaptureListener()`.

### Integration and Debugging

- Synchronized my feature branch with the latest `dev`.
- Resolved the merge conflict in `TestRunner.java`.
- Preserved Dev 1's `CaptureAndTurnTest`, Dev 3's `MouseMovementTest`, and my `KingCaptureHandlerTest`.
- Integrated the King-capture handler with the existing mouse movement and capture functionality.
- Verified the changes without modifying the underlying chess movement rules.

### Automated Testing

- Shared assertions: **956 passed, 0 failed**.
- Utils assertions: **28 passed, 0 failed**.
- Total assertions: **984 passed, 0 failed**.
- Standalone King-capture tests: **22 passed, 0 failed**.
- Java 17-compatible compilation: **Successful**.
- Regression test exit code: **0**.

### Manual GUI Testing

**Test 1 — White Victory**
- Launched the Swing GUI.
- Moved the White Queen from D1 to E8 to capture the Black King.
- Verified that the correct White victory dialog appeared.
- Confirmed that the application terminated after clicking OK.

**Test 2 — Black Victory**
- Relaunched the Swing GUI.
- Moved the Black Queen from D8 to E1 to capture the White King.
- Verified that the correct Black victory dialog appeared.
- Confirmed that the application terminated after clicking OK.

### Final Result

All three assigned Dev 4 Phase 2 Milestone 2 responsibilities were implemented and verified:

- [x] Detect King captures.
- [x] Display the correct winner using a modal dialog.
- [x] Terminate the application after the dialog is dismissed.

## Phase 2 Milestone 3 — Game Controls

### AI Tool Used
OpenAI ChatGPT (GPT-6)

### AI Assistance

I used ChatGPT to review the Phase 2 M3 requirements, design the New Game, Save Game, and Load Game functionality, prepare automated tests, and integrate the implementation into the existing Swing GUI.

I reviewed the implementation and tested it locally.

### Implementation

- Implemented File and Game menu controls.
- Added New Game with confirmation before resetting.
- Added Save Game using a .chess file format.
- Added Load Game with file validation.
- Preserved board positions, captured pieces, active turn, piece movement flags, and move history.
- Integrated the functionality with GUIController and ChessFrame.
- Added GameFileServiceTest to the regression suite.
- Preserved the existing Settings and History Panel functionality.

### Verification

- Java 17-compatible compilation: PASS.
- Shared assertions: 1094 passed, 0 failed.
- Utils assertions: 28 passed, 0 failed.
- Total assertions: 1122 passed, 0 failed.
- Regression exit code: 0.

### GUI Verification

- Verified New Game, Save Game, and Load Game.
- Verified saving and restoring a game after moves and captures.
- Verified restoration of board state, captured pieces, turn, and move history.
- Verified that New Game resets the board and history.
- Verified file cancellation and invalid-file handling.

### Result

Completed and verified Dev 4's assigned M3 Game Controls functionality. Final pull request review and merge remain pending.

## Phase 2 Milestone 4 — Final QA and Documentation

### AI Assistance

I used ChatGPT to inspect the merged application structure and organize the required screenshots and final documentation. I reviewed the suggested instructions against the existing GUI, menu, save/load, history and Undo implementations.

### M4 Work Prepared

- Added Phase 2 desktop build, launch, headless test, Javadoc and console fallback instructions to `README.md` while keeping the Phase 1 documentation.
- Documented click/drag movement, captures, the King-capture popup, New/Save/Load, settings, move history, captured-piece rack and Undo.
regression testing and strict Javadoc audit reproducible.
- Prepared a screenshot list for the final Phase 2 PDF. Screenshots must be captured from the actual application before they can be marked complete.

### Final Verification (record actual results after running)

- Java compiler/version: Pending M4 audit.
- Java 17-targeted compilation: Pending M4 audit.
- Complete headless test suite: Pending M4 audit.
- Strict Javadoc (`-private -Xdoclint:all -Werror`): Pending M4 audit.
- Javadoc HTML inspection: Pending manual inspection.
- GUI build and README launch check: Pending manual inspection.
- Final screenshots and team submission PDF: Pending actual evidence.

### Scope and Collaboration

This M4 contribution focuses on Dev 4's QA and documentation responsibilities. Dev 1 owns architectural review and the final `dev` to `main` release. GUI screenshots, the submission PDF, and peer evaluations are team-wide responsibilities. Verification results and checklist items must be updated only after the corresponding tests are run.

## Phase 3 Milestone 1 — Legal Movement and Turn Enforcement QA

### AI Assistance
Used ChatGPT to review the Phase 3 plan, identify existing
interfaces, and design regression tests without modifying
teammates' production code.

### Implementation
- Added Dev4M1RulesTest.java with 54 movement assertions.
- Added Dev4M1TurnTest.java with 34 GUI assertions.
- Registered core rules coverage through LegalMoveTest.java.
- Tested Rook, Bishop, Queen, Knight, and Pawn movement.
- Tested obstacle blocking, captures, and piece ownership.
- Tested invalid moves, turn switching, history preservation,
  and Undo-state preservation.

### Verification
- Core rules: 54 passed, 0 failed.
- GUI turn tests: 34 assertions executed.
- GUI turn tests returned exit code 1 against the current dev.
- Failures identify missing Phase 3 GUI move restrictions.
- Full successful GUI verification depends on Dev 3 PR #38.

### Result
Completed Dev 4's M1 regression test implementation.

## Phase 3 Milestone 2 — Checkmate, Stalemate, and Endgame Integration

### Task
Implement Dev 4's assigned Phase 3 M2 responsibilities, including checkmate detection, stalemate detection, and the replacement of the Phase 2 King-capture endgame with a proper checkmate and stalemate system.

### AI Assistance
I used ChatGPT to review the Phase 3 Milestone 2 requirements, understand the existing project architecture, and develop the checkmate and stalemate implementation.

I reviewed the proposed changes and executed the verification scripts locally.

### Implementation
- Implemented `Board.isCheckmate(Color)` to detect when a player is in check and has no legal moves.
- Implemented `Board.isStalemate(Color)` to detect when a player is not in check but has no legal moves.
- Added `CheckmateHandler.java` for checkmate victory and stalemate draw notifications.
- Integrated completed-game tracking into `GUIController`.
- Prevented additional moves after checkmate or stalemate.
- Preserved New Game, Save Game, and game-review functionality.
- Replaced the active King-capture endgame flow with the new endgame handler.
- Added checkmate notation (`#`) to the final move in the history.
- Updated game persistence to support checkmate notation and completed positions.
- Added `Dev4M2EndgameRulesTest.java` for board-level testing.
- Added `Dev4M2EndgameTest.java` for GUI and endgame testing.

### Issues Encountered and Resolved
During implementation, compilation initially failed because the new `CheckmateHandler` and GUI tests depended on controller methods that had not yet been integrated.

ChatGPT helped identify these issues and prepare corrected integration scripts. After applying the corrections, the project compiled and all executed test suites passed.

### Verification
- Java 17 compilation: PASS.
- M2 board regression tests: PASS.
- M2 GUI regression tests: PASS.
- Shared TestRunner: 1,321 passed, 0 failed.
- UtilsTest: 28 passed, 0 failed.
- Combined shared and utility assertions: 1,349 passed, 0 failed.
- Final regression exit code: 0.

### Result
Completed Dev 4's Phase 3 Milestone 2 implementation and local verification.

The checkmate and stalemate engine, GUI endgame handling, movement restrictions, history notation, and Save/Load compatibility passed the automated tests.

Final integration with the other developers' Phase 3 M2 contributions remains subject to team review and combined regression testing.

### AI Assistance

I used ChatGPT to review the Phase 3 Milestone 3 requirements, examine the existing castling implementation, and develop additional regression tests.

I reviewed the test implementation and executed the verification commands locally.

### Implementation

#### Castling Rules QA

Added `test/core/Dev4M3CastlingQATest.java`.

The tests verify:

- White and Black kingside castling.
- White and Black queenside castling.
- Correct King and Rook destinations.
- Rejection when the King or Rook previously moved.
- Rejection when pieces block the castling path.
- Rejection when the King is already in check.
- Rejection when the King crosses an attacked square.
- Rejection when the King would land in check.
- Correct detection of Pawn-controlled squares.
- Preservation of piece positions, movement flags, and captured-piece records after rejected castling attempts.

#### AI Stress QA

Added `test/ai/AITest.java`.

The test evaluates Dev 1's AI implementation using two scenarios:

1. Novice Minimax playing Black against RandomAI playing White.
2. Intermediate Minimax playing White against a heuristic opponent playing Black.

Each scenario executes 50 individual moves (plies), for a total of 100 plies.

The stress test checks:

- AI-generated moves are legal.
- No unexpected exceptions occur.
- AI decisions do not unintentionally modify the input board.
- Move generation completes within the specified two-second decision limit.
- Test scenarios can continue after terminal positions through controlled resets.

### Verification Results

#### Castling QA

- Test: `core.Dev4M3CastlingQATest`
- Assertions passed: 3,095
- Assertions failed: 0
- Exit code: 0

#### AI Stress QA

- Test: `ai.AITest`
- Tested against Dev 1's PR #45 feature branch.
- Scenario 1: 50 legal plies completed.
- Scenario 2: 50 legal plies completed.
- Total: 100 legal plies.
- Assertions passed: 1,005.
- Assertions failed: 0.
- Worst observed AI decision time: 5 ms.
- Exit code: 0.

### Result

Completed Dev 4's M3 castling verification with 3,095 passing assertions.

Implemented and successfully tested the AI stress suite against Dev 1's feature branch with 100 legal plies and 1,005 passing assertions.

Final AI integration verification completed.

## Phase 3 Milestone 4 — Final QA, Documentation, and Submission (2026-11-30)

### Role

Developer 4 — Quality Assurance and Project Management

### AI Tool Used

OpenAI ChatGPT

### AI Assistance

I used ChatGPT to help organize the final Phase 3 verification workflow, review the M4 documentation requirements, troubleshoot Javadoc execution on Windows.

I reviewed the suggestions, executed the verification commands locally, and checked the resulting documentation.

### Automated Quality Assurance

I ran the following regression suites:

1. `TestRunner`
2. `core.Dev4M3CastlingQATest`
3. `ai.AITest`
4. `board.Dev4M2EndgameRulesTest`
5. `test.gui.Dev4M2EndgameTest`
6. `test.gui.SabidM4EventTest`
7. `test.gui.CheckHighlightTest`
8. `test.gui.MoveHintTest`
9. `test.gui.MouseMovementTest`
10. `pieces.PawnPromotionTest`

All ten suites completed successfully.

The tests covered core gameplay, castling, endgame handling, AI behavior, GUI events, check highlighting, legal move hints, mouse movement, and pawn promotion.

### Strict Javadoc Verification

I generated the project's API documentation using the JDK 25 Javadoc tool with the following strict options:

`-private -Xdoclint:all -Werror`

The initial command failed because `javadoc` was not available through the Windows PATH.

I resolved this by executing the installed Javadoc executable directly:

`C:\Program Files\Java\jdk-25\bin\javadoc.exe`

The strict Javadoc generation then completed successfully.

Verification results:

- Javadoc warnings: 0
- Javadoc errors: 0
- Javadoc exit code: 0
- HTML documentation generated successfully
- `out/javadoc/index.html` opened and inspected in a browser

The generated documentation includes the chess engine, board classes, piece hierarchy, controller, GUI, and AI components.

### Phase 3 Submission PDF

I assembled and reviewed the final Phase 3 documentation PDF.

The report contains:

- An overview of the completed application.
- An explanation of the system architecture.
- Core chess rules and special-move functionality.
- AI opponent implementation details.
- Automated testing and verification evidence.
- Actual GUI screenshots demonstrating Check, Checkmate, AI play, and move hints.
- Sectional UML diagrams and the master system diagram.

### Result

- Automated regression suites: 10 passed
- Strict Javadoc: PASS
- Javadoc warnings: 0
- Javadoc errors: 0
- Final PDF: completed and reviewed
- UML documentation: included in the submission report
