package test.gui;

import board.Board;
import board.Position;
import gui.GUIController;
import gui.ChessFrame;
import gui.board.BoardPanel;
import gui.board.SquarePanel;
import pieces.Color;
import pieces.King;
import pieces.Rook;
import test.TestUtils;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicReference;

/** Tests persistent check warnings and their synchronization with game actions. */
public final class CheckHighlightTest {
    /** Utility class. */
    private CheckHighlightTest() { }

    /** @param args unused command-line arguments */
    public static void main(String[] args) {
        try {
            SwingUtilities.invokeAndWait(CheckHighlightTest::runChecks);
        } catch (Exception exception) {
            throw new IllegalStateException("Check highlight test failed", exception);
        }
    }

    /** Tests check, block, undo, selection, illegal move and board replacement. */
    private static void runChecks() {
        Board board = new Board();
        Position e1 = new Position(0, 4), e8 = new Position(7, 4);
        Position a2 = new Position(1, 0), e2 = new Position(1, 4);
        board.setPiece(e1, new King(Color.WHITE, e1));
        board.setPiece(e8, new Rook(Color.BLACK, e8));
        board.setPiece(a2, new Rook(Color.WHITE, a2));
        Position a8 = new Position(7, 0);
        board.setPiece(a8, new King(Color.BLACK, a8));
        BoardPanel panel = new BoardPanel(board);
        GUIController controller = new GUIController(board, panel);
        AtomicReference<String> status = new AtomicReference<>();
        controller.addStatusListener(status::set);
        controller.refreshBoard();
        SquarePanel kingSquare = panel.getSquarePanel(e1);
        TestUtils.assertEquals(true, kingSquare.isKingInCheck(), "Checked king is highlighted");
        TestUtils.assertEquals(true, controller.getStatusMessage().contains("Check! White King"),
                "White check appears in status");
        TestUtils.assertEquals(true, status.get().contains("Check! White King"),
                "Refresh broadcasts check status");
        TestUtils.assertEquals(true, glowChangesPaint(kingSquare), "Check glow is painted");
        controller.selectSquare(a2);
        controller.cancelSelection();
        TestUtils.assertEquals(true, kingSquare.isKingInCheck(), "Selection cancellation preserves check warning");
        controller.movePiece(a2, new Position(2, 0));
        TestUtils.assertEquals(true, status.get().contains("Check! White King"),
                "Illegal move feedback retains check warning");
        TestUtils.assertEquals(true, controller.movePiece(a2, e2), "Blocking check is legal");
        TestUtils.assertEquals(false, kingSquare.isKingInCheck(), "Blocking clears king warning");
        TestUtils.assertEquals(false, controller.getStatusMessage().contains("Check!"), "Status clears after block");
        TestUtils.assertEquals(true, controller.undoLastMove(), "Block can be undone");
        TestUtils.assertEquals(true, kingSquare.isKingInCheck(), "Undo restores king warning");
        TestUtils.assertEquals(true, controller.getStatusMessage().contains("Check! White King"), "Undo restores status");
        Position d1 = new Position(0, 3);
        TestUtils.assertEquals(true, controller.movePiece(e1, d1), "King can evade check");
        TestUtils.assertEquals(false, panel.getSquarePanel(d1).isKingInCheck(), "King escape clears warning");
        TestUtils.assertEquals(true, controller.undoLastMove(), "King escape can be undone");

        Board capture = new Board();
        Position blackKingCapture = new Position(6, 7);
        capture.setPiece(e1, new King(Color.WHITE, e1));
        capture.setPiece(e8, new Rook(Color.BLACK, e8));
        capture.setPiece(a8, new Rook(Color.WHITE, a8));
        capture.setPiece(blackKingCapture, new King(Color.BLACK, blackKingCapture));
        controller.setBoard(capture);
        TestUtils.assertEquals(true, controller.movePiece(a8, e8), "Checking piece can be captured");
        TestUtils.assertEquals(false, kingSquare.isKingInCheck(), "Capturing checker clears warning");
        controller.startNewGame();
        TestUtils.assertEquals(false, kingSquare.isKingInCheck(), "New game clears warning");

        Board directCapture = new Board();
        directCapture.setPiece(e1, new King(Color.WHITE, e1));
        directCapture.setPiece(e8, new Rook(Color.BLACK, e8));
        directCapture.setPiece(a8, new King(Color.BLACK, a8));
        controller.setBoard(directCapture);
        TestUtils.assertEquals(true, status.get().contains("Check!"), "Direct capture setup starts in check");
        controller.capturePiece(e8);
        TestUtils.assertEquals(false, kingSquare.isKingInCheck(), "Direct capture clears king warning");
        TestUtils.assertEquals(false, status.get().contains("Check!"), "Direct capture broadcasts cleared status");

        Board blackCheck = new Board();
        Position blackKing = new Position(7, 4), whiteRook = new Position(0, 4);
        blackCheck.setPiece(blackKing, new King(Color.BLACK, blackKing));
        blackCheck.setPiece(whiteRook, new Rook(Color.WHITE, whiteRook));
        controller.setBoard(blackCheck);
        controller.setCurrentTurn(Color.BLACK);
        TestUtils.assertEquals(true, panel.getSquarePanel(blackKing).isKingInCheck(), "Black king warning is displayed");
        TestUtils.assertEquals(true, controller.getStatusMessage().contains("Check! Black King"), "Black check appears in status");
        blackCheck.setPiece(whiteRook, null);
        controller.refreshBoard();
        TestUtils.assertEquals(false, panel.getSquarePanel(blackKing).isKingInCheck(), "Refresh removes stale warning");
        TestUtils.assertEquals(false, status.get().contains("Check!"), "Refresh broadcasts cleared status");
        testInitialFrameStatus();
    }

    /** Exercises status formatting and direct capture through a real frame when a display is available. */
    private static void testInitialFrameStatus() {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("SKIP: Initial check status formatting requires a display.");
            return;
        }
        Board board = new Board();
        Position e1 = new Position(0, 4), e8 = new Position(7, 4), a8 = new Position(7, 0);
        board.setPiece(e1, new King(Color.WHITE, e1));
        board.setPiece(e8, new Rook(Color.BLACK, e8));
        board.setPiece(a8, new King(Color.BLACK, a8));
        ChessFrame frame = new ChessFrame(board);
        try {
            TestUtils.assertEquals(true, frame.getStatusLabel().getText().contains("Check! White King"),
                    "Initial frame displays check warning");
            TestUtils.assertEquals(true, frame.getStatusLabel().getFont().isBold(),
                    "Initial check warning is bold");
            frame.refresh();
            frame.getController().capturePiece(e8);
            TestUtils.assertEquals(false, frame.getStatusLabel().getText().contains("Check!"),
                    "Direct capture clears frame status");
            TestUtils.assertEquals(false, frame.getStatusLabel().getFont().isBold(),
                    "Direct capture restores normal status font");
        } finally {
            frame.dispose();
        }
    }

    /** Tests that the warning changes actual rendered pixels. */
    private static boolean glowChangesPaint(SquarePanel square) {
        square.setSize(80, 80);
        square.doLayout();
        BufferedImage checked = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = checked.createGraphics();
        square.paint(graphics);
        graphics.dispose();
        square.setKingInCheck(false);
        BufferedImage plain = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
        graphics = plain.createGraphics();
        square.paint(graphics);
        graphics.dispose();
        square.setKingInCheck(true);
        for (int y = 0; y < 80; y++) {
            for (int x = 0; x < 80; x++) {
                if (checked.getRGB(x, y) != plain.getRGB(x, y)) return true;
            }
        }
        return false;
    }
}
