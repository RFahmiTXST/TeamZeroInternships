package test.gui;

import board.Board;
import board.Position;
import core.Move;
import core.SpecialMoveHandler;
import gui.GUIController;
import gui.GameFileService;
import gui.board.BoardPanel;
import pieces.Color;
import pieces.King;
import pieces.Pawn;
import pieces.Piece;
import pieces.Rook;
import test.TestUtils;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;

/** Regression checks for promotion and castling feedback. */
public final class PromotionTest {
    /** Utility class. */
    private PromotionTest() { }
    /** @param args unused */
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(PromotionTest::runChecks);
    }
    /** Checks promotion, capture, undo, saved history and the castling marker. */
    private static void runChecks() {
        try {
            for (char choice : new char[] {'Q', 'R', 'B', 'N'}) checkPromotion(choice);
            checkCancelAndBlackPromotion();
            checkPromotionMate();
            checkCastlingFeedback();
            checkPromotionThenCastleUndo();
            checkDialog();
        } catch (Exception exception) {
            throw new IllegalStateException("Promotion test failed", exception);
        }
    }
    /** Checks that promotion and castling undo entries coexist in one game. */
    private static void checkPromotionThenCastleUndo() {
        Board board = new Board();
        Position a7 = new Position(6, 0), a8 = new Position(7, 0);
        Position e1 = new Position(0, 4), e8 = new Position(7, 4);
        Position h8 = new Position(7, 7), f8 = new Position(7, 5), g8 = new Position(7, 6);
        Pawn pawn = new Pawn(Color.WHITE, a7);
        Rook rook = new Rook(Color.BLACK, h8);
        board.setPiece(a7, pawn); board.setPiece(e1, new King(Color.WHITE, e1));
        board.setPiece(e8, new King(Color.BLACK, e8)); board.setPiece(h8, rook);
        BoardPanel panel = new BoardPanel(board);
        GUIController controller = new GUIController(board, panel);
        controller.setPromotionChooser(color -> 'N');
        TestUtils.assertEquals(true, controller.movePiece(a7, a8), "Promote before opposing castle");
        TestUtils.assertEquals(true, controller.movePiece(e8, g8), "Opponent castles after promotion");
        TestUtils.assertEquals(true, panel.getSquarePanel(f8).isCastlingRook(), "Castle highlights rook after promotion");
        TestUtils.assertEquals(true, controller.undoLastMove(), "Undo castle after promotion");
        TestUtils.assertEquals(rook, board.getPiece(h8), "Castle undo restores rook after promotion");
        TestUtils.assertEquals(true, controller.undoLastMove(), "Undo promotion after castle undo");
        TestUtils.assertEquals(pawn, board.getPiece(a7), "Promotion undo restores pawn after castle undo");
        TestUtils.assertEquals(0, controller.getHistory().size(), "Combined undo clears both history entries");
    }
    /** Checks that promotion metadata survives a checkmate and save/load. */
    private static void checkPromotionMate() throws Exception {
        Board board = new Board();
        Position whiteKing = new Position(6, 2), pawnFrom = new Position(6, 6);
        Position pawnTo = new Position(7, 6), blackKing = new Position(7, 0), blackPawn = new Position(6, 0);
        board.setPiece(whiteKing, new King(Color.WHITE, whiteKing));
        board.setPiece(pawnFrom, new Pawn(Color.WHITE, pawnFrom));
        board.setPiece(blackKing, new King(Color.BLACK, blackKing));
        board.setPiece(blackPawn, new Pawn(Color.BLACK, blackPawn));
        GUIController controller = new GUIController(board, new BoardPanel(board));
        controller.setPromotionChooser(color -> 'Q');
        TestUtils.assertEquals(true, controller.movePiece(pawnFrom, pawnTo), "Promotion checkmate move succeeds");
        TestUtils.assertEquals(GUIController.GameOutcome.CHECKMATE, controller.getGameOutcome(), "Promotion can deliver mate");
        TestUtils.assertEquals("g8=Q#", controller.getHistory().get(0).notation(), "Mate notation retains promotion choice");
        Path file = Files.createTempFile("teamzero-promotion-mate", ".chess");
        try {
            GameFileService.save(file, GameFileService.snapshot(controller));
            TestUtils.assertEquals("g8=Q#", GameFileService.load(file).history().get(0).notation(),
                    "Promotion mate notation survives save and load");
        } finally { Files.deleteIfExists(file); }
    }
    /** Checks a promotion capture, its notation, persistence and undo. */
    private static void checkPromotion(char choice) throws Exception {
        Board board = new Board();
        Position a7 = new Position(6, 0), b8 = new Position(7, 1);
        Position e1 = new Position(0, 4), h7 = new Position(6, 7);
        Pawn pawn = new Pawn(Color.WHITE, a7);
        Rook captured = new Rook(Color.BLACK, b8);
        board.setPiece(a7, pawn); board.setPiece(b8, captured);
        board.setPiece(e1, new King(Color.WHITE, e1));
        board.setPiece(h7, new King(Color.BLACK, h7));
        BoardPanel panel = new BoardPanel(board);
        GUIController controller = new GUIController(board, panel);
        controller.setPromotionChooser(color -> choice);
        TestUtils.assertEquals(true, controller.movePiece(a7, b8), "Promotion capture " + choice + " succeeds");
        Piece promoted = board.getPiece(b8);
        String expected = switch (choice) { case 'Q' -> "Queen"; case 'R' -> "Rook"; case 'B' -> "Bishop"; default -> "Knight"; };
        TestUtils.assertEquals(expected, promoted.getClass().getSimpleName(), "Selected promotion " + choice + " appears");
        TestUtils.assertEquals(true, promoted.hasMoved(), "Promoted " + choice + " has moved");
        TestUtils.assertEquals(promoted, panel.getSquarePanel(b8).getPiece(), "Promoted piece appears in view");
        TestUtils.assertEquals(true, controller.getHistory().get(0).notation().contains("=" + choice), "Promotion notation includes choice");
        TestUtils.assertEquals(captured, board.getCapturedPieces().get(0), "Promotion capture recorded");
        Path file = Files.createTempFile("teamzero-promotion", ".chess");
        try {
            GameFileService.save(file, GameFileService.snapshot(controller));
            GameFileService.GameState saved = GameFileService.load(file);
            TestUtils.assertEquals(choice, saved.history().get(0).promotion(), "Promotion survives save and load");
            TestUtils.assertEquals(expected, saved.board().getPiece(b8).getClass().getSimpleName(), "Promoted piece survives save and load");
        } finally { Files.deleteIfExists(file); }
        TestUtils.assertEquals(true, controller.undoLastMove(), "Promotion can be undone");
        TestUtils.assertEquals(pawn, board.getPiece(a7), "Undo restores original pawn");
        TestUtils.assertEquals(false, pawn.hasMoved(), "Undo restores pawn movement state");
        TestUtils.assertEquals(captured, board.getPiece(b8), "Undo restores captured piece");
        TestUtils.assertEquals(0, board.getCapturedPieces().size(), "Undo clears captured rack entry");
    }
    /** Checks cancellation and a black pawn promotion. */
    private static void checkCancelAndBlackPromotion() {
        Board board = new Board();
        Position a2 = new Position(1, 0), a1 = new Position(0, 0);
        Position e8 = new Position(7, 4), h2 = new Position(1, 7);
        Pawn pawn = new Pawn(Color.BLACK, a2);
        board.setPiece(a2, pawn); board.setPiece(e8, new King(Color.BLACK, e8));
        board.setPiece(h2, new King(Color.WHITE, h2));
        GUIController controller = new GUIController(board, new BoardPanel(board));
        controller.setCurrentTurn(Color.BLACK);
        controller.setPromotionChooser(color -> null);
        TestUtils.assertEquals(false, controller.movePiece(a2, a1), "Closing selector cancels promotion");
        TestUtils.assertEquals(pawn, board.getPiece(a2), "Cancellation preserves pawn");
        TestUtils.assertEquals(Color.BLACK, controller.getCurrentTurn(), "Cancellation preserves turn");
        TestUtils.assertEquals(0, controller.getHistory().size(), "Cancellation does not add history");
        controller.setPromotionChooser(color -> 'N');
        TestUtils.assertEquals(true, controller.movePiece(a2, a1), "Black promotion succeeds");
        TestUtils.assertEquals("Knight", board.getPiece(a1).getClass().getSimpleName(), "Black promotes to knight");
    }
    /** Tests that the view recognizes both castling rook destinations. */
    private static void checkCastlingFeedback() {
        for (boolean kingSide : new boolean[] {true, false}) {
            Board board = new Board();
            Position kingFrom = new Position(0, 4);
            Position rookFrom = new Position(0, kingSide ? 7 : 0), rookTo = new Position(0, kingSide ? 5 : 3);
            board.setPiece(kingFrom, new King(Color.WHITE, kingFrom));
            board.setPiece(rookFrom, new Rook(Color.WHITE, rookFrom));
            BoardPanel panel = new BoardPanel(board);
            TestUtils.assertEquals(true, SpecialMoveHandler.executeCastling(
                    board, Move.castle(kingSide), Color.WHITE), "Castle succeeds before visual refresh");
            panel.updateFromBoard();
            TestUtils.assertEquals(true, panel.getSquarePanel(rookTo).isCastlingRook(), "Castling rook destination is highlighted");
        }
    }
    /** Opens the real modal dialog and chooses a knight when a display is available. */
    private static void checkDialog() {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("SKIP: Promotion dialog test requires a display.");
            return;
        }
        Timer timer = new Timer(200, event -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof JDialog && window.isShowing()) {
                    JButton button = findButton((Container) window, "Knight");
                    if (button != null) { ((Timer) event.getSource()).stop(); button.doClick(); }
                }
            }
        });
        timer.start();
        try {
            Board board = new Board();
            Position from = new Position(6, 0), to = new Position(7, 0);
            Position whiteKing = new Position(0, 4), blackKing = new Position(6, 7);
            board.setPiece(from, new Pawn(Color.WHITE, from));
            board.setPiece(whiteKing, new King(Color.WHITE, whiteKing));
            board.setPiece(blackKing, new King(Color.BLACK, blackKing));
            GUIController controller = new GUIController(board, new BoardPanel(board));
            TestUtils.assertEquals(true, controller.movePiece(from, to), "Promotion dialog completes the move");
            TestUtils.assertEquals("Knight", board.getPiece(to).getClass().getSimpleName(),
                    "Promotion dialog applies selected knight");
        } finally { timer.stop(); }
    }
    /** Finds a button within the dialog hierarchy. */
    private static JButton findButton(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button && text.equals(button.getText())) return button;
            if (component instanceof Container child) {
                JButton found = findButton(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
