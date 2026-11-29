package ai;

import board.Board;
import board.Position;
import core.Move;
import gui.ChessFrame;
import gui.GUIController;
import gui.HistoryEntry;
import gui.board.BoardPanel;
import pieces.Bishop;
import pieces.Color;
import pieces.King;
import pieces.Knight;
import pieces.Pawn;
import pieces.Piece;
import pieces.Queen;
import pieces.Rook;
import test.TestUtils;

import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Comprehensive verification suite for Dev 1's Phase 3 Milestone 3 deliverables:
 * {@link EvaluationEngine}, {@link RandomAI}, {@link MinimaxAI}, {@link AITask},
 * {@link AIDifficulty}, {@link GameMode}, {@link GUIController} AI orchestration,
 * and {@link ChessFrame} Game menu controls.
 *
 * @author Dev 1 (Rayed)
 */
public final class Dev1M3Test {

    /** Prevents utility class instantiation. */
    private Dev1M3Test() { }

    /**
     * Executes all Milestone 3 AI and GUI integration tests.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        testEvaluationEngine();
        testRandomAiAndEnums();
        testMinimaxTacticsAndSafety();
        testMinimaxPreservesBoardAndPerformance();
        testAiTaskAndGuiControllerAsyncFlow();
        testAiPromotionHistoryAndUndo();
        testCheckedAiTurnRetainsCheckWarning();
        testChessFrameMenuIntegration();
    }

    /** Verifies material weights, PST incentives, symmetry, and invalid-input guards. */
    private static void testEvaluationEngine() {
        EvaluationEngine eval = new EvaluationEngine();

        Board initial = new Board();
        initial.initialize();
        TestUtils.assertEquals(0, eval.evaluate(initial, Color.WHITE),
                "Starting board evaluates symmetrically to 0 for White");
        TestUtils.assertEquals(0, eval.evaluate(initial, Color.BLACK),
                "Starting board evaluates symmetrically to 0 for Black");

        TestUtils.assertEquals(100, eval.getPieceValue(new Pawn(Color.WHITE, pos("E2"))),
                "Pawn weight is 100");
        TestUtils.assertEquals(320, eval.getPieceValue(new Knight(Color.WHITE, pos("G1"))),
                "Knight weight is 320");
        TestUtils.assertEquals(330, eval.getPieceValue(new Bishop(Color.WHITE, pos("F1"))),
                "Bishop weight is 330");
        TestUtils.assertEquals(500, eval.getPieceValue(new Rook(Color.WHITE, pos("A1"))),
                "Rook weight is 500");
        TestUtils.assertEquals(900, eval.getPieceValue(new Queen(Color.WHITE, pos("D1"))),
                "Queen weight is 900");
        TestUtils.assertEquals(20_000, eval.getPieceValue(new King(Color.WHITE, pos("E1"))),
                "King weight is 20000");

        // Material advantage polarity
        Board advantage = new Board();
        advantage.setPiece(pos("E1"), new King(Color.WHITE, pos("E1")));
        advantage.setPiece(pos("E8"), new King(Color.BLACK, pos("E8")));
        advantage.setPiece(pos("D4"), new Knight(Color.WHITE, pos("D4")));
        int whiteScore = eval.evaluate(advantage, Color.WHITE);
        int blackScore = eval.evaluate(advantage, Color.BLACK);
        TestUtils.assertEquals(true, whiteScore > 300, "Extra centralized Knight scores > 300 for White");
        TestUtils.assertEquals(-whiteScore, blackScore, "Evaluation is zero-sum between sides");

        // PST incentives: center knight beats rim knight
        Knight centerKnight = new Knight(Color.WHITE, pos("D4"));
        Knight rimKnight = new Knight(Color.WHITE, pos("A1"));
        TestUtils.assertEquals(true,
                eval.getPositionalBonus(centerKnight, pos("D4")) > eval.getPositionalBonus(rimKnight, pos("A1")),
                "Centralized Knight receives higher PST bonus than corner Knight");

        // Black PST mirrors vertically
        Pawn blackAdvanced = new Pawn(Color.BLACK, pos("E4"));
        Pawn blackHome = new Pawn(Color.BLACK, pos("E7"));
        TestUtils.assertEquals(true,
                eval.getPositionalBonus(blackAdvanced, pos("E4")) > eval.getPositionalBonus(blackHome, pos("E7")),
                "Black central advanced pawn beats home-rank pawn");

        TestUtils.assertEquals(0, eval.evaluate(null, Color.WHITE), "Null board evaluates to 0");
        TestUtils.assertEquals(0, eval.evaluate(initial, null), "Null perspective evaluates to 0");
        TestUtils.assertEquals(0, eval.getPieceValue(null), "Null piece value is 0");
    }

    /** Verifies RandomAI legal move selection, difficulty presets, and GameMode turn helpers. */
    private static void testRandomAiAndEnums() {
        Board board = new Board();
        board.initialize();
        RandomAI randomAi = new RandomAI(new Random(42L));

        Move chosen = randomAi.decideMove(board, Color.WHITE);
        TestUtils.assertEquals(true, chosen != null, "RandomAI picks a move from starting position");
        TestUtils.assertEquals(true,
                board.getLegalMoves(chosen.getFrom(), Color.WHITE).contains(chosen.getTo()),
                "RandomAI returns strictly legal move");
        TestUtils.assertEquals(null, randomAi.decideMove(null, Color.WHITE), "RandomAI handles null board");
        TestUtils.assertEquals(null, randomAi.decideMove(new Board(), Color.WHITE),
                "RandomAI returns null when no legal moves exist");

        TestUtils.assertEquals(1, AIDifficulty.NOVICE.getSearchDepth(), "Novice depth is 1");
        TestUtils.assertEquals(2, AIDifficulty.INTERMEDIATE.getSearchDepth(), "Intermediate depth is 2");
        TestUtils.assertEquals(4, AIDifficulty.ADVANCED.getSearchDepth(), "Advanced depth is 4");

        TestUtils.assertEquals(false, GameMode.PLAYER_VS_PLAYER.isAiTurn(Color.WHITE),
                "PvP never assigns AI turn to White");
        TestUtils.assertEquals(false, GameMode.PLAYER_VS_PLAYER.isAiTurn(Color.BLACK),
                "PvP never assigns AI turn to Black");
        TestUtils.assertEquals(true, GameMode.PLAY_VS_AI_BLACK.isAiTurn(Color.BLACK),
                "Play vs AI (Black) assigns Black turn to AI");
        TestUtils.assertEquals(false, GameMode.PLAY_VS_AI_BLACK.isAiTurn(Color.WHITE),
                "Play vs AI (Black) keeps White for human");
        TestUtils.assertEquals(true, GameMode.PLAY_VS_AI_WHITE.isAiTurn(Color.WHITE),
                "Play vs AI (White) assigns White turn to AI");
    }

    /** Verifies mate-in-1 detection, free captures, trap avoidance, and terminal boards. */
    private static void testMinimaxTacticsAndSafety() {
        // 1. Back-rank mate-in-1 found at every difficulty
        Board mateBoard = new Board();
        mateBoard.setPiece(pos("G1"), new King(Color.WHITE, pos("G1")));
        mateBoard.setPiece(pos("G8"), new King(Color.BLACK, pos("G8")));
        mateBoard.setPiece(pos("F7"), new Pawn(Color.BLACK, pos("F7")));
        mateBoard.setPiece(pos("G7"), new Pawn(Color.BLACK, pos("G7")));
        mateBoard.setPiece(pos("H7"), new Pawn(Color.BLACK, pos("H7")));
        mateBoard.setPiece(pos("D1"), new Rook(Color.WHITE, pos("D1")));

        for (AIDifficulty diff : AIDifficulty.values()) {
            MinimaxAI ai = new MinimaxAI(diff, new Random(7L));
            Move mateMove = ai.decideMove(mateBoard, Color.WHITE);
            TestUtils.assertEquals(pos("D1"), mateMove.getFrom(), diff + " finds back-rank mate origin D1");
            TestUtils.assertEquals(pos("D8"), mateMove.getTo(), diff + " plays Rd8# mate-in-1");
        }

        // 2. Trap avoidance at Intermediate (2-ply): Queen won't take pawn defended by Rook
        Board trapBoard = new Board();
        trapBoard.setPiece(pos("G1"), new King(Color.WHITE, pos("G1")));
        trapBoard.setPiece(pos("G8"), new King(Color.BLACK, pos("G8")));
        trapBoard.setPiece(pos("D1"), new Queen(Color.WHITE, pos("D1")));
        trapBoard.setPiece(pos("D5"), new Pawn(Color.BLACK, pos("D5")));
        trapBoard.setPiece(pos("D8"), new Rook(Color.BLACK, pos("D8")));
        trapBoard.setPiece(pos("A2"), new Pawn(Color.WHITE, pos("A2")));

        Move safeMove = new MinimaxAI(AIDifficulty.INTERMEDIATE, new Random(1L))
                .decideMove(trapBoard, Color.WHITE);
        TestUtils.assertEquals(false,
                pos("D1").equals(safeMove.getFrom()) && pos("D5").equals(safeMove.getTo()),
                "Intermediate AI avoids trading Queen for Rook-defended Pawn on D5");

        // 3. Free Queen capture: White Rook takes undefended Black Queen on A5
        Board captureBoard = new Board();
        captureBoard.setPiece(pos("E1"), new King(Color.WHITE, pos("E1")));
        captureBoard.setPiece(pos("E8"), new King(Color.BLACK, pos("E8")));
        captureBoard.setPiece(pos("A1"), new Rook(Color.WHITE, pos("A1")));
        captureBoard.setPiece(pos("A5"), new Queen(Color.BLACK, pos("A5")));

        Move capMove = new MinimaxAI(AIDifficulty.INTERMEDIATE, new Random(1L))
                .decideMove(captureBoard, Color.WHITE);
        TestUtils.assertEquals(pos("A1"), capMove.getFrom(), "AI moves A1 Rook");
        TestUtils.assertEquals(pos("A5"), capMove.getTo(), "AI captures hanging Black Queen on A5");

        // 4. Stalemate returns null cleanly
        Board stalemate = new Board();
        stalemate.setPiece(pos("A8"), new King(Color.BLACK, pos("A8")));
        stalemate.setPiece(pos("C6"), new King(Color.WHITE, pos("C6")));
        stalemate.setPiece(pos("B6"), new Queen(Color.WHITE, pos("B6")));
        TestUtils.assertEquals(null, new MinimaxAI(AIDifficulty.INTERMEDIATE).decideMove(stalemate, Color.BLACK),
                "MinimaxAI returns null when side has no legal moves");
    }

    /** Ensures MinimaxAI preserves caller board state and completes within timeout on full board. */
    private static void testMinimaxPreservesBoardAndPerformance() {
        Board board = new Board();
        board.initialize();
        // Advance into a lively 4-ply opening structure
        board.movePiece(pos("E2"), pos("E4"));
        board.movePiece(pos("E7"), pos("E5"));
        board.movePiece(pos("G1"), pos("F3"));
        board.movePiece(pos("B8"), pos("C6"));

        Piece e4Pawn = board.getPiece(pos("E4"));
        int whiteCountBefore = board.getPieces(Color.WHITE).size();
        int blackCountBefore = board.getPieces(Color.BLACK).size();
        int capturedBefore = board.getCapturedPieces().size();

        long startMs = System.currentTimeMillis();
        Move reply = new MinimaxAI(AIDifficulty.ADVANCED, new Random(123L))
                .decideMove(board, Color.WHITE);
        long elapsedMs = System.currentTimeMillis() - startMs;

        TestUtils.assertEquals(true, reply != null, "Advanced AI returns opening move");
        TestUtils.assertEquals(true,
                board.getLegalMoves(reply.getFrom(), Color.WHITE).contains(reply.getTo()),
                "Advanced AI reply is strictly legal");
        TestUtils.assertEquals(true, elapsedMs < 2000L,
                "Advanced AI decision completes within 2000ms (actual: " + elapsedMs + "ms)");

        TestUtils.assertEquals(e4Pawn, board.getPiece(pos("E4")), "Caller board E4 piece unchanged");
        TestUtils.assertEquals(pos("E4"), e4Pawn.getPosition(), "Caller piece position unchanged");
        TestUtils.assertEquals(whiteCountBefore, board.getPieces(Color.WHITE).size(),
                "Caller White piece count preserved");
        TestUtils.assertEquals(blackCountBefore, board.getPieces(Color.BLACK).size(),
                "Caller Black piece count preserved");
        TestUtils.assertEquals(capturedBefore, board.getCapturedPieces().size(),
                "Caller captured list preserved");
    }

    /** Verifies async AITask execution, status updates, lock guards, cancellation, and undo in GUIController. */
    private static void testAiTaskAndGuiControllerAsyncFlow() {
        AtomicReference<GUIController> ref = new AtomicReference<>();
        AtomicReference<String> seenThinkingStatus = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                Board board = new Board();
                board.initialize();
                GUIController controller = new GUIController(board, new BoardPanel(board));
                ref.set(controller);
                controller.addStatusListener(msg -> {
                    if (msg != null && msg.startsWith("AI is thinking")) {
                        seenThinkingStatus.compareAndSet(null, msg);
                    }
                });

                controller.setAiDifficulty(AIDifficulty.INTERMEDIATE);
                controller.setGameMode(GameMode.PLAY_VS_AI_BLACK);
                TestUtils.assertEquals(false, controller.isAiThinking(),
                        "AI does not start on White turn in Play vs AI (Black)");

                boolean moved = controller.movePiece(pos("E2"), pos("E4"));
                TestUtils.assertEquals(true, moved, "Human plays 1. e4");
                TestUtils.assertEquals(true, controller.isAiThinking(),
                        "AI immediately enters thinking state on Black turn");
                TestUtils.assertEquals(true, controller.getStatusMessage().startsWith("AI is thinking"),
                        "Status message shows AI is thinking...");

                // Human input & Undo must be ignored while AI is thinking
                controller.clickSquare(pos("D2"));
                TestUtils.assertEquals(null, controller.getSelected(),
                        "Human cannot select pieces while AI is thinking");
                TestUtils.assertEquals(false, controller.movePiece(pos("D2"), pos("D4")),
                        "Human cannot move while AI is thinking");
                TestUtils.assertEquals(false, controller.canUndo(),
                        "Undo disabled while AI is thinking");
            });

            // Wait off-EDT for background SwingWorker to complete AI reply cleanly
            GUIController controller = ref.get();
            long deadline = System.currentTimeMillis() + 5000L;
            boolean done = false;
            while (System.currentTimeMillis() < deadline) {
                boolean[] snapshot = new boolean[1];
                SwingUtilities.invokeAndWait(() -> snapshot[0] = !controller.isAiThinking()
                        && controller.getHistory().size() == 2);
                if (snapshot[0]) {
                    done = true;
                    break;
                }
                Thread.sleep(20L);
            }
            TestUtils.assertEquals(true, done, "Black AI completed automatic move via SwingWorker");
            TestUtils.assertEquals(true, seenThinkingStatus.get() != null,
                    "Status listener observed 'AI is thinking...' notification");

            SwingUtilities.invokeAndWait(() -> {
                TestUtils.assertEquals(Color.WHITE, controller.getCurrentTurn(),
                        "Turn returns to White after Black AI replies");
                TestUtils.assertEquals(2, controller.getHistory().size(),
                        "History contains both White human and Black AI moves");
                TestUtils.assertEquals(true, controller.canUndo(), "Undo enabled on White turn");
                TestUtils.assertEquals(true, controller.undoLastMove(),
                        "Undo in Vs AI mode reverts back through AI reply to human turn");
                TestUtils.assertEquals(Color.WHITE, controller.getCurrentTurn(),
                        "Turn after Vs-AI undo returns to White");
                TestUtils.assertEquals(0, controller.getHistory().size(),
                        "Both AI and human moves undone cleanly");

                // Verify cancellation prevents stale delayed AI move after reset
                CountDownLatch started = new CountDownLatch(1);
                controller.setAiEngine((b, c) -> {
                    started.countDown();
                    try {
                        Thread.sleep(250L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                    List<Position> e7 = b.getLegalMoves(pos("E7"), c);
                    return e7.isEmpty() ? null : new Move(pos("E7"), e7.get(0));
                });
                controller.movePiece(pos("E2"), pos("E4"));
                TestUtils.assertEquals(true, controller.isAiThinking(),
                        "Delayed AI engine begins thinking");
                controller.startNewGame();
                controller.setGameMode(GameMode.PLAYER_VS_PLAYER);
                TestUtils.assertEquals(false, controller.isAiThinking(),
                        "Reset immediately clears thinking flag");
            });

            Thread.sleep(320L);
            SwingUtilities.invokeAndWait(() -> {
                TestUtils.assertEquals(0, controller.getHistory().size(),
                        "Cancelled AI task does not mutate board after New Game reset");
                TestUtils.assertEquals(Color.WHITE, controller.getCurrentTurn(),
                        "Cancelled AI preserves White turn on reset board");
            });

            // Verify PLAY_VS_AI_WHITE starts White AI automatically
            SwingUtilities.invokeAndWait(() -> {
                controller.startNewGame();
                controller.setAiEngine(new MinimaxAI(AIDifficulty.NOVICE, new Random(9L)));
                controller.setGameMode(GameMode.PLAY_VS_AI_WHITE);
                TestUtils.assertEquals(true, controller.isAiThinking(),
                        "Play vs AI (White) immediately triggers White AI opening move");
            });
            long whiteDeadline = System.currentTimeMillis() + 5000L;
            boolean whiteMoved = false;
            while (System.currentTimeMillis() < whiteDeadline) {
                boolean[] flag = new boolean[1];
                SwingUtilities.invokeAndWait(() -> flag[0] = !controller.isAiThinking()
                        && controller.getHistory().size() == 1);
                if (flag[0]) {
                    whiteMoved = true;
                    break;
                }
                Thread.sleep(20L);
            }
            TestUtils.assertEquals(true, whiteMoved, "White AI executed opening move automatically");
            SwingUtilities.invokeAndWait(() -> {
                TestUtils.assertEquals(Color.BLACK, controller.getCurrentTurn(),
                        "Turn passes to Black human after White AI move");
                controller.cancelPendingAi();
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Dev1M3Test interrupted", e);
        } catch (InvocationTargetException e) {
            throw new AssertionError("Dev1M3Test failed", e.getCause());
        }
    }

    /** Verifies AI pawn promotion (A7-A8=Q and underpromotion capture), history, and undo restoration. */
    private static void testAiPromotionHistoryAndUndo() {
        AtomicReference<GUIController> ref = new AtomicReference<>();
        AtomicReference<BoardPanel> panelRef = new AtomicReference<>();
        AtomicReference<Pawn> whitePawnRef = new AtomicReference<>();
        try {
            // 1. Live MinimaxAI promotion A7-A8=Q+ in PLAY_VS_AI_WHITE
            SwingUtilities.invokeAndWait(() -> {
                Board promoBoard = new Board();
                promoBoard.setPiece(pos("H1"), new King(Color.WHITE, pos("H1")));
                promoBoard.setPiece(pos("E8"), new King(Color.BLACK, pos("E8")));
                Pawn whitePawn = new Pawn(Color.WHITE, pos("A7"));
                whitePawn.move(pos("A7"));
                promoBoard.setPiece(pos("A7"), whitePawn);
                whitePawnRef.set(whitePawn);

                BoardPanel panel = new BoardPanel(promoBoard);
                GUIController controller = new GUIController(promoBoard, panel);
                controller.setPromotionChooser(color -> {
                    throw new AssertionError("AI promotion must not display the human promotion selector");
                });
                controller.setAiEngine(new MinimaxAI(AIDifficulty.INTERMEDIATE, new Random(7L)));
                ref.set(controller);
                panelRef.set(panel);
                controller.setGameMode(GameMode.PLAY_VS_AI_WHITE);
            });

            GUIController controller = ref.get();
            awaitAiMoveCount(controller, 1);

            SwingUtilities.invokeAndWait(() -> {
                Board board = controller.getBoard();
                BoardPanel panel = panelRef.get();
                Piece promoted = board.getPiece(pos("A8"));
                TestUtils.assertEquals(true, promoted instanceof Queen,
                        "Live AI move A7-A8=Q places a Queen on A8");
                TestUtils.assertEquals(Color.WHITE, promoted.getColor(),
                        "Promoted Queen on A8 is White");
                TestUtils.assertEquals(promoted, panel.getSquarePanel(pos("A8")).getPiece(),
                        "BoardPanel view renders the promoted Queen on A8");
                TestUtils.assertEquals(null, board.getPiece(pos("A7")),
                        "Source square A7 is vacated after promotion");
                TestUtils.assertEquals(true, board.isCheck(Color.BLACK),
                        "Promoted White Queen on A8 delivers check to Black King on E8");

                TestUtils.assertEquals(1, controller.getHistory().size(),
                        "Promotion recorded in move history");
                HistoryEntry promoEntry = controller.getHistory().get(0);
                TestUtils.assertEquals("Pawn", promoEntry.piece(),
                        "Promotion history retains moving Pawn type");
                TestUtils.assertEquals("A7", promoEntry.from(), "Promotion history records A7");
                TestUtils.assertEquals("A8", promoEntry.to(), "Promotion history records A8");
                TestUtils.assertEquals(true, promoEntry.givesCheck(),
                        "Promotion history marks check from newly promoted Queen");
                TestUtils.assertEquals('Q', promoEntry.promotion(), "AI promotion choice is recorded");
                TestUtils.assertEquals("a8=Q+", promoEntry.notation(), "AI promotion and check appear in notation");

                // Rejected undo when source A7 is externally occupied must leave A8 Queen intact
                Piece blocker = new Rook(Color.BLACK, pos("A7"));
                board.setPiece(pos("A7"), blocker);
                boolean undoRejected = false;
                try {
                    controller.undoLastMove();
                } catch (IllegalStateException expected) {
                    undoRejected = true;
                }
                TestUtils.assertEquals(true, undoRejected,
                        "Undo throws IllegalStateException when promotion source square A7 is occupied");
                TestUtils.assertEquals(promoted, board.getPiece(pos("A8")),
                        "Rejected undo preserves promoted Queen on A8");
                TestUtils.assertEquals(true, board.getPiece(pos("A8")) instanceof Queen,
                        "Rejected undo keeps A8 as a Queen rather than reverting to Pawn");
                TestUtils.assertEquals(blocker, board.getPiece(pos("A7")),
                        "Rejected undo preserves external blocker on A7");
                TestUtils.assertEquals(promoted, panel.getSquarePanel(pos("A8")).getPiece(),
                        "Rejected undo preserves BoardPanel Queen view on A8");
                TestUtils.assertEquals(1, controller.getHistory().size(),
                        "Rejected undo preserves history entry count");
                TestUtils.assertEquals(Color.BLACK, controller.getCurrentTurn(),
                        "Rejected undo preserves active turn");
                board.setPiece(pos("A7"), null);

                TestUtils.assertEquals(true, controller.undoLastMove(),
                        "Undo reverses AI promotion move cleanly once preconditions match");
                controller.setGameMode(GameMode.PLAYER_VS_PLAYER);
                TestUtils.assertEquals(null, board.getPiece(pos("A8")),
                        "Undo clears promoted Queen from A8");
                TestUtils.assertEquals(whitePawnRef.get(), board.getPiece(pos("A7")),
                        "Undo restores original Pawn to A7");
                TestUtils.assertEquals(true, whitePawnRef.get().hasMoved(),
                        "Undo preserves prior moved flag of promoted Pawn");
                TestUtils.assertEquals(0, controller.getHistory().size(),
                        "Undo removes promotion entry from history");
                TestUtils.assertEquals(null, panel.getSquarePanel(pos("A8")).getPiece(),
                        "BoardPanel removes promoted Queen icon after undo");
            });

            // 2. Capture-underpromotion (A2xB1=N) and Vs-AI double-undo in PLAY_VS_AI_BLACK
            AtomicReference<Rook> capturedRookRef = new AtomicReference<>();
            AtomicReference<Pawn> blackPawnRef = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                Board underBoard = new Board();
                underBoard.setPiece(pos("H1"), new King(Color.WHITE, pos("H1")));
                underBoard.setPiece(pos("G8"), new King(Color.BLACK, pos("G8")));
                underBoard.setPiece(pos("H2"), new Pawn(Color.WHITE, pos("H2")));
                Rook whiteRook = new Rook(Color.WHITE, pos("B1"));
                underBoard.setPiece(pos("B1"), whiteRook);
                Pawn blackPawn = new Pawn(Color.BLACK, pos("A2"));
                blackPawn.move(pos("A2"));
                underBoard.setPiece(pos("A2"), blackPawn);
                capturedRookRef.set(whiteRook);
                blackPawnRef.set(blackPawn);

                controller.setBoard(underBoard);
                controller.setAiEngine((b, c) -> new Move(pos("A2"), pos("B1"), 'N'));
                controller.setGameMode(GameMode.PLAY_VS_AI_BLACK);
                TestUtils.assertEquals(true, controller.movePiece(pos("H2"), pos("H3")),
                        "Human plays quiet move before AI capture-underpromotion");
            });

            awaitAiMoveCount(controller, 2);

            SwingUtilities.invokeAndWait(() -> {
                Board board = controller.getBoard();
                Piece promotedKnight = board.getPiece(pos("B1"));
                TestUtils.assertEquals(true, promotedKnight instanceof Knight,
                        "AI capture-underpromotion places Knight on B1");
                TestUtils.assertEquals(Color.BLACK, promotedKnight.getColor(),
                        "Underpromoted Knight belongs to Black");
                TestUtils.assertEquals(1, board.getCapturedPieces().size(),
                        "Captured White Rook recorded");
                TestUtils.assertEquals(2, controller.getHistory().size(),
                        "Human and AI underpromotion both recorded in history");
                TestUtils.assertEquals('N', controller.getHistory().get(1).promotion(),
                        "AI underpromotion choice is recorded");

                TestUtils.assertEquals(true, controller.undoLastMove(),
                        "Vs-AI undo reverts AI underpromotion and human move");
                TestUtils.assertEquals(capturedRookRef.get(), board.getPiece(pos("B1")),
                        "Undo restores captured White Rook onto B1");
                TestUtils.assertEquals(blackPawnRef.get(), board.getPiece(pos("A2")),
                        "Undo restores original Black Pawn onto A2");
                TestUtils.assertEquals(true, board.getPiece(pos("H2")) instanceof Pawn,
                        "Undo restores human White Pawn onto H2");
                TestUtils.assertEquals(0, board.getCapturedPieces().size(),
                        "Undo removes captured Rook from captured pieces");
                TestUtils.assertEquals(0, controller.getHistory().size(),
                        "Undo clears both moves from history");
                TestUtils.assertEquals(Color.WHITE, controller.getCurrentTurn(),
                        "Undo returns active turn to White");
                controller.cancelPendingAi();
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("AI promotion regression test interrupted", e);
        } catch (InvocationTargetException e) {
            throw new AssertionError("AI promotion regression test failed", e.getCause());
        }
    }

    /** Verifies getStatusMessage retains the check warning alongside AI thinking animation. */
    private static void testCheckedAiTurnRetainsCheckWarning() {
        AtomicReference<GUIController> ref = new AtomicReference<>();
        AtomicReference<BoardPanel> panelRef = new AtomicReference<>();
        AtomicReference<String> observedCheckedThinking = new AtomicReference<>();
        CountDownLatch enteredSearch = new CountDownLatch(1);
        CountDownLatch releaseSearch = new CountDownLatch(1);
        try {
            SwingUtilities.invokeAndWait(() -> {
                Board board = new Board();
                board.setPiece(pos("E1"), new King(Color.WHITE, pos("E1")));
                board.setPiece(pos("D2"), new Rook(Color.WHITE, pos("D2")));
                board.setPiece(pos("E8"), new King(Color.BLACK, pos("E8")));

                BoardPanel panel = new BoardPanel(board);
                GUIController controller = new GUIController(board, panel);
                ref.set(controller);
                panelRef.set(panel);
                controller.addStatusListener(msg -> {
                    if (controller.isAiThinking() && msg != null
                            && msg.contains("Check! Black King is under attack!")
                            && msg.contains("AI is thinking")) {
                        observedCheckedThinking.compareAndSet(null, msg);
                    }
                });
                controller.setAiEngine((b, c) -> {
                    enteredSearch.countDown();
                    try {
                        releaseSearch.await(5L, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                    List<Position> escapes = b.getLegalMoves(pos("E8"), c);
                    return escapes.isEmpty() ? null : new Move(pos("E8"), escapes.get(0));
                });
                controller.setGameMode(GameMode.PLAY_VS_AI_BLACK);
                TestUtils.assertEquals(true, controller.movePiece(pos("D2"), pos("E2")),
                        "White delivers check on E2 and triggers Black AI turn");
            });

            TestUtils.assertEquals(true, enteredSearch.await(5L, TimeUnit.SECONDS),
                    "Checked AI search began on background thread");

            SwingUtilities.invokeAndWait(() -> {
                GUIController controller = ref.get();
                TestUtils.assertEquals(true, controller.isAiThinking(),
                        "AI is actively thinking while in check");
                TestUtils.assertEquals(true, controller.getBoard().isCheck(Color.BLACK),
                        "Black King is in check during AI search");
                TestUtils.assertEquals(true, panelRef.get().getSquarePanel(pos("E8")).isKingInCheck(),
                        "Checked King square highlights red while AI thinks");
                String statusWhileThinking = controller.getStatusMessage();
                TestUtils.assertEquals(true,
                        statusWhileThinking.contains("Check! Black King is under attack!"),
                        "Thinking status retains check warning: " + statusWhileThinking);
                TestUtils.assertEquals(true, statusWhileThinking.contains("AI is thinking"),
                        "Thinking status retains AI thinking text: " + statusWhileThinking);
            });

            releaseSearch.countDown();
            GUIController controller = ref.get();
            awaitAiMoveCount(controller, 2);

            SwingUtilities.invokeAndWait(() -> {
                TestUtils.assertEquals(true, observedCheckedThinking.get() != null,
                        "StatusListener received combined Check + AI thinking message");
                TestUtils.assertEquals(false, controller.isAiThinking(),
                        "AI thinking clears after check evasion completes");
                TestUtils.assertEquals(false, controller.getBoard().isCheck(Color.BLACK),
                        "Black AI escaped check legally");
                TestUtils.assertEquals(Color.WHITE, controller.getCurrentTurn(),
                        "Turn returns to White after checked AI move");
                controller.cancelPendingAi();
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Checked AI status test interrupted", e);
        } catch (InvocationTargetException e) {
            throw new AssertionError("Checked AI status test failed", e.getCause());
        }
    }

    /** Polls the EDT up to 5 seconds until AI thinking completes and history reaches expectedCount. */
    private static void awaitAiMoveCount(GUIController controller, int expectedCount)
            throws InterruptedException, InvocationTargetException {
        long deadline = System.currentTimeMillis() + 5000L;
        while (System.currentTimeMillis() < deadline) {
            boolean[] ready = new boolean[1];
            SwingUtilities.invokeAndWait(() -> ready[0] = !controller.isAiThinking()
                    && controller.getHistory().size() == expectedCount);
            if (ready[0]) {
                return;
            }
            Thread.sleep(20L);
        }
        throw new AssertionError("Timed out waiting for AI move count " + expectedCount);
    }

    /** Verifies Game menu AI mode and difficulty controls on ChessFrame when display is available. */
    private static void testChessFrameMenuIntegration() {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("PASS: (Headless) ChessFrame AI menu UI test skipped in headless mode.");
            return;
        }
        try {
            SwingUtilities.invokeAndWait(() -> {
                ChessFrame frame = new ChessFrame();
                try {
                    JMenuBar menuBar = frame.getJMenuBar();
                    JMenu gameMenu = null;
                    for (int i = 0; i < menuBar.getMenuCount(); i++) {
                        JMenu menu = menuBar.getMenu(i);
                        if (menu != null && "Game".equals(menu.getText())) {
                            gameMenu = menu;
                            break;
                        }
                    }
                    TestUtils.assertEquals(true, gameMenu != null, "ChessFrame has Game menu");

                    JMenuItem vsAiBlack = findMenuItem(gameMenu, "Play vs AI (Black)");
                    JMenuItem vsAiWhite = findMenuItem(gameMenu, "Play vs AI (White)");
                    JMenuItem pvp = findMenuItem(gameMenu, "Player vs Player");
                    JMenuItem advanced = findMenuItem(gameMenu, "Advanced (Level 3)");

                    TestUtils.assertEquals(true, pvp != null, "Game menu has Player vs Player item");
                    TestUtils.assertEquals(true, vsAiBlack != null, "Game menu has Play vs AI (Black) item");
                    TestUtils.assertEquals(true, vsAiWhite != null, "Game menu has Play vs AI (White) item");
                    TestUtils.assertEquals(true, advanced != null, "Game menu has Advanced difficulty item");

                    vsAiBlack.doClick();
                    TestUtils.assertEquals(GameMode.PLAY_VS_AI_BLACK, frame.getController().getGameMode(),
                            "Clicking Play vs AI (Black) updates controller GameMode");

                    advanced.doClick();
                    TestUtils.assertEquals(AIDifficulty.ADVANCED, frame.getController().getAiDifficulty(),
                            "Clicking Advanced updates controller AIDifficulty");

                    pvp.doClick();
                    TestUtils.assertEquals(GameMode.PLAYER_VS_PLAYER, frame.getController().getGameMode(),
                            "Clicking Player vs Player restores PvP mode");
                } finally {
                    frame.dispose();
                }
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("ChessFrame AI menu test interrupted", e);
        } catch (InvocationTargetException e) {
            throw new AssertionError("ChessFrame AI menu test failed", e.getCause());
        }
    }

    /** Recursively locates a menu item by exact text label. */
    private static JMenuItem findMenuItem(JMenu menu, String label) {
        if (menu == null || label == null) {
            return null;
        }
        for (int i = 0; i < menu.getItemCount(); i++) {
            JMenuItem item = menu.getItem(i);
            if (item == null) {
                continue;
            }
            if (label.equals(item.getText())) {
                return item;
            }
            if (item instanceof JMenu subMenu) {
                JMenuItem found = findMenuItem(subMenu, label);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** Converts algebraic square name (e.g., "E4") into a {@link Position}. */
    private static Position pos(String square) {
        return new Position(square.charAt(1) - '1', square.charAt(0) - 'A');
    }
}
