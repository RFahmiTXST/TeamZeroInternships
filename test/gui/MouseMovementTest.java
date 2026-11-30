package test.gui;

import board.Board;
import board.Position;
import gui.GUIController;
import gui.board.BoardPanel;
import pieces.King;
import pieces.Pawn;
import pieces.Rook;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.event.MouseEvent;
import javax.swing.JRootPane;
import javax.swing.JLayeredPane;
import javax.swing.SwingUtilities;
import test.TestUtils;
import pieces.Color;

/** Regression tests for real mouse events, legal movement and cancellation. */
public final class MouseMovementTest {
    private MouseMovementTest() { }
    public static void main(String[] args) {
        try { SwingUtilities.invokeAndWait(MouseMovementTest::run); }
        catch (Exception e) { throw new AssertionError(e); }
    }
    private static void run() {
        checkEvasion();
        specialMoveGestures();
        onlyEnPassantReply();
        Board board = new Board();
        board.initialize();
        BoardPanel panel = new BoardPanel(board);
        GUIController controller = new GUIController(board, panel);
        java.util.List<String> status = new java.util.ArrayList<>();
        controller.addStatusListener(status::add);
        JRootPane root = new JRootPane();
        root.setContentPane(panel);
        root.setSize(820, 700);
        layout(root);
        Position e2 = new Position(1,4), e5 = new Position(4,4);
        Object pawn = board.getPiece(e2);
        click(panel, e2);
        check(true, panel.getSquarePanel(e2).isSelected(), "Label click selects source");
        click(panel, e5);
        check("Illegal move. " + controller.getTurnStatusText(), status.get(status.size()-1), "Illegal click reports reason and turn");
        check(pawn, board.getPiece(e2), "Illegal click keeps pawn on E2");
        check(null, panel.getSquarePanel(e5).getPiece(), "Illegal destination stays empty");
        check(Color.WHITE, controller.getCurrentTurn(), "Illegal click preserves turn");
        check(0, controller.getHistory().size(), "Illegal click preserves history");

        Position e4 = new Position(3,4), d7 = new Position(6,3), d5 = new Position(4,3);
        click(panel, e2);
        click(panel, e4);
        check(null, panel.getSquarePanel(e2).getPiece(), "Source icon cleared");
        check(pawn, panel.getSquarePanel(e4).getPiece(), "Destination icon refreshed");
        check(e4, board.getPiece(e4).getPosition(), "Model coordinates updated");
        check(Color.BLACK, controller.getCurrentTurn(), "Legal click passes turn to Black");

        Object blackPawn = board.getPiece(d7);
        Component label = panel.getSquarePanel(d7).getComponent(0);
        Point start = new Point(label.getWidth()/2, label.getHeight()/2);
        Point illegalEnd = SwingUtilities.convertPoint(panel.getSquarePanel(new Position(3,3)), 20, 20, label);
        send(label, MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1);
        send(label, MouseEvent.MOUSE_DRAGGED, illegalEnd, MouseEvent.NOBUTTON);
        send(label, MouseEvent.MOUSE_RELEASED, illegalEnd, MouseEvent.BUTTON1);
        check("Illegal move. " + controller.getTurnStatusText(), status.get(status.size()-1), "Illegal drag reports reason and turn");
        check(blackPawn, board.getPiece(d7), "Illegal drag preserves source");
        check(Color.BLACK, controller.getCurrentTurn(), "Illegal drag preserves turn");
        check(1, controller.getHistory().size(), "Illegal drag preserves history");

        Point end = SwingUtilities.convertPoint(panel.getSquarePanel(d5), 20, 20, label);
        send(label, MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1);
        send(label, MouseEvent.MOUSE_DRAGGED, end, MouseEvent.NOBUTTON);
        check(1, root.getLayeredPane().getComponentsInLayer(JLayeredPane.DRAG_LAYER).length, "Drag ghost shown");
        check(blackPawn, board.getPiece(d7), "Drag does not mutate before drop");
        send(label, MouseEvent.MOUSE_RELEASED, end, MouseEvent.BUTTON1);
        check(blackPawn, board.getPiece(d5), "Drag from child label maps to legal target");
        check(Color.WHITE, controller.getCurrentTurn(), "Legal drag passes turn to White");
        check(0, root.getLayeredPane().getComponentsInLayer(JLayeredPane.DRAG_LAYER).length, "Ghost removed on drop");
        Position e7 = new Position(6,4);
        check(false, controller.movePiece(e7, e5), "Wrong turn rejected");
        check(false, controller.movePiece(e4, e4), "Same square rejected");
        check(false, controller.movePiece(new Position(0,0), new Position(1,0)), "Friendly capture rejected");
        check(false, controller.movePiece(e2, e4), "Empty source rejected");
        check(false, controller.movePiece(e4, new Position(9,4)), "Offboard rejected");
        check(false, controller.movePiece(null, e4), "Null source rejected");
        click(panel, e4); click(panel, d5);
        check(pawn, board.getPiece(d5), "Diagonal pawn capture replaces captured piece");
        check(15, board.getPieces(Color.BLACK).size(), "Captured opponent removed");
        check(3, controller.getHistory().size(), "Only completed moves enter history");
        Object remainingPawn = board.getPiece(e7);
        root.setSize(1000, 550); layout(root);
        click(panel, e7);
        check(true, panel.getSquarePanel(e7).isSelected(), "Black pawn selectable after capture");
        click(panel, e7);
        check(false, panel.getSquarePanel(e7).isSelected(), "Repeat click deselects at resized layout");
        click(panel, new Position(3,3));
        check(false, panel.getSquarePanel(e7).isSelected(), "Empty click leaves no selection");
        label = panel.getSquarePanel(e7).getComponent(0);
        start = new Point(10,10);
        end = SwingUtilities.convertPoint(panel, -30, -30, label);
        send(label, MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1);
        send(label, MouseEvent.MOUSE_DRAGGED, end, MouseEvent.NOBUTTON);
        send(label, MouseEvent.MOUSE_RELEASED, end, MouseEvent.BUTTON1);
        check(remainingPawn, board.getPiece(e7), "Offboard drop preserves piece");
        check(0, root.getLayeredPane().getComponentsInLayer(JLayeredPane.DRAG_LAYER).length, "Offboard drop cleans ghost");
        click(panel, e7);
        Component empty = panel.getSquarePanel(e2).getComponent(0);
        Point target = SwingUtilities.convertPoint(panel.getSquarePanel(new Position(5,4)), 10,10,empty);
        send(empty, MouseEvent.MOUSE_PRESSED, new Point(10,10), MouseEvent.BUTTON1);
        send(empty, MouseEvent.MOUSE_DRAGGED, target, MouseEvent.NOBUTTON);
        send(empty, MouseEvent.MOUSE_RELEASED, target, MouseEvent.BUTTON1);
        check(remainingPawn, board.getPiece(e7), "Empty-origin drag cannot move previous selection");
        send(label, MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1);
        send(label, MouseEvent.MOUSE_DRAGGED, end, MouseEvent.NOBUTTON);
        panel.getActionMap().get("cancelMove").actionPerformed(null);
        send(label, MouseEvent.MOUSE_RELEASED, end, MouseEvent.BUTTON1);
        check(remainingPawn, board.getPiece(e7), "Escape cancels pending gesture");
        check(0, root.getLayeredPane().getComponentsInLayer(JLayeredPane.DRAG_LAYER).length, "Escape removes ghost");
        send(label, MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1);
        controller.startNewGame();
        send(label, MouseEvent.MOUSE_RELEASED, start, MouseEvent.BUTTON1);
        check(false, panel.getSquarePanel(e7).isSelected(), "Reset cancels pending press");
        check(16, board.getPieces(pieces.Color.WHITE).size(), "Reset restores pieces");
        label = panel.getSquarePanel(e2).getComponent(0);
        send(label, MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON3);
        send(label, MouseEvent.MOUSE_RELEASED, start, MouseEvent.BUTTON3);
        check(false, panel.getSquarePanel(e2).isSelected(), "Right click ignored");
        send(label, MouseEvent.MOUSE_PRESSED, start, MouseEvent.BUTTON1);
        Board replacement = new Board(); replacement.initialize();
        controller.setBoard(replacement);
        send(label, MouseEvent.MOUSE_RELEASED, start, MouseEvent.BUTTON1);
        check(false, panel.getSquarePanel(e2).isSelected(), "Replacement cancels pending gesture");
    }
    private static void specialMoveGestures() {
        Position e1 = new Position(0, 4), e8 = new Position(7, 4);
        Position a1 = new Position(0, 0), h8 = new Position(7, 7);
        Position c1 = new Position(0, 2), d1 = new Position(0, 3);
        Position f8 = new Position(7, 5), g8 = new Position(7, 6);
        Board board = new Board();
        King whiteKing = new King(Color.WHITE, e1);
        King blackKing = new King(Color.BLACK, e8);
        Rook whiteRook = new Rook(Color.WHITE, a1);
        Rook blackRook = new Rook(Color.BLACK, h8);
        board.setPiece(e1, whiteKing);
        board.setPiece(e8, blackKing);
        board.setPiece(a1, whiteRook);
        board.setPiece(h8, blackRook);
        BoardPanel panel = new BoardPanel(board);
        GUIController controller = new GUIController(board, panel);
        JRootPane root = new JRootPane();
        root.setContentPane(panel);
        root.setSize(820, 700);
        layout(root);
        click(panel, e1);
        check(true, controller.isLegalMoveForSelected(c1), "Queenside castle is hinted");
        check(false, whiteRook.hasMoved(), "Hint preserves rook rights");
        click(panel, c1);
        check(true, panel.getSquarePanel(d1).isCastlingRook(), "Queenside castling highlights rook destination");
        check(whiteKing, panel.getSquarePanel(c1).getPiece(), "Castle click moves king");
        check(whiteRook, panel.getSquarePanel(d1).getPiece(), "Castle click moves rook");
        check(null, board.getPiece(a1), "Castle vacates rook corner");
        drag(panel, e8, g8);
        check(blackKing, board.getPiece(g8), "Castle drag moves black king");
        check(blackRook, panel.getSquarePanel(f8).getPiece(), "Castle drag refreshes black rook");
        check(true, panel.getSquarePanel(f8).isCastlingRook(), "Kingside castling highlights rook destination");
        check(2, controller.getHistory().size(), "Each castle adds one entry");
        check(true, controller.undoLastMove(), "Undo kingside castle");
        check(false, panel.getSquarePanel(f8).isCastlingRook(), "Undo clears rook destination highlight");
        check(blackRook, board.getPiece(h8), "Undo restores rook square");
        check(false, blackRook.hasMoved(), "Undo restores rook rights");
        check(false, blackKing.hasMoved(), "Undo restores king rights");
        check(true, controller.undoLastMove(), "Undo queenside castle");
        Position d8 = new Position(7, 3);
        board.setPiece(d8, new Rook(Color.BLACK, d8));
        click(panel, e1);
        check(false, controller.isLegalMoveForSelected(c1), "No castle hint through attack");
        click(panel, c1);
        check(whiteKing, board.getPiece(e1), "Rejected castle keeps king");
        check(0, controller.getHistory().size(), "Rejected castle keeps history");

        board = new Board();
        Position e5 = new Position(4, 4), d7 = new Position(6, 3);
        Position d5 = new Position(4, 3), d6 = new Position(5, 3);
        Pawn white = new Pawn(Color.WHITE, e5), black = new Pawn(Color.BLACK, d7);
        board.setPiece(e1, new King(Color.WHITE, e1));
        board.setPiece(h8, new King(Color.BLACK, h8));
        board.setPiece(e5, white);
        board.setPiece(d7, black);
        controller.setBoard(board);
        controller.setCurrentTurn(Color.BLACK);
        click(panel, d7);
        click(panel, d5);
        click(panel, e5);
        check(true, controller.isLegalMoveForSelected(d6), "Immediate en passant is hinted");
        drag(panel, e5, d6);
        check(white, panel.getSquarePanel(d6).getPiece(), "En passant drag moves capturing pawn");
        check(null, panel.getSquarePanel(d5).getPiece(), "En passant clears victim icon");
        check(java.util.List.of(black), board.getCapturedPieces(), "En passant records one rack capture");
        check("exd6", controller.getHistory().get(1).notation(), "En passant history uses capture notation");
        check(Color.BLACK, controller.getCurrentTurn(), "En passant changes turn once");
        check(true, controller.undoLastMove(), "Undo en passant");
        check(black, board.getPiece(d5), "Undo restores victim on its own square");
        check(white, board.getPiece(e5), "Undo restores capturing pawn");
        check(true, board.getCapturedPieces().isEmpty(), "Undo clears captured rack");
        controller.selectSquare(e5);
        check(true, controller.isLegalMoveForSelected(d6), "Undo restores en passant opportunity");
        board.setPiece(e8, new Rook(Color.BLACK, e8));
        check(false, controller.movePiece(e5, d6), "Pinned pawn cannot take en passant");
        check(black, board.getPiece(d5), "Rejected trial restores checking-line blocker");
        board.setPiece(e8, null);
        controller.movePiece(e1, d1);
        controller.movePiece(h8, g8);
        check(false, controller.movePiece(e5, d6), "En passant expires after another reply");
    }

    private static void onlyEnPassantReply() {
        // The white king on A1 is boxed in; the pawn on E5 cannot advance.
        Board board = new Board();
        Position a1 = new Position(0, 0), c2 = new Position(1, 2), b3 = new Position(2, 1);
        Position e5 = new Position(4, 4), e6 = new Position(5, 4);
        Position d7 = new Position(6, 3), d5 = new Position(4, 3), d6 = new Position(5, 3);
        board.setPiece(a1, new King(Color.WHITE, a1));
        board.setPiece(c2, new King(Color.BLACK, c2));
        board.setPiece(b3, new pieces.Queen(Color.BLACK, b3));
        board.setPiece(e5, new Pawn(Color.WHITE, e5));
        board.setPiece(e6, new Pawn(Color.BLACK, e6));
        board.setPiece(d7, new Pawn(Color.BLACK, d7));
        GUIController controller = new GUIController(board, new BoardPanel(board));
        controller.setCurrentTurn(Color.BLACK);
        check(true, controller.movePiece(d7, d5), "Double-step opens sole en passant reply");
        check(false, controller.isGameOver(), "Sole en passant reply prevents stalemate");
        try {
            java.nio.file.Path save = java.nio.file.Files.createTempFile("en-passant-", ".chess");
            try {
                gui.GameFileService.save(save, gui.GameFileService.snapshot(controller));
                gui.GameFileService.GameState loaded = gui.GameFileService.load(save);
                controller.restoreSession(loaded.board(), loaded.turn(), loaded.history());
            } finally {
                java.nio.file.Files.deleteIfExists(save);
            }
        } catch (java.io.IOException ex) {
            throw new AssertionError("En passant save/load", ex);
        }
        check(false, controller.isGameOver(), "Restored position retains its only reply");
        controller.clickSquare(e5);
        controller.clickSquare(d6);
        check("exd6", controller.getHistory().get(1).notation(), "Loaded en passant executes by click");

        Board reversed = new Board();
        Position e2 = new Position(1, 4), e3 = new Position(2, 4), e4 = new Position(3, 4);
        Position d4 = new Position(3, 3);
        reversed.setPiece(e2, new Pawn(Color.WHITE, e2));
        reversed.setPiece(d4, new Pawn(Color.BLACK, d4));
        controller.setBoard(reversed);
        check(true, controller.movePiece(e2, e4), "White double-step opens black en passant");
        check(true, controller.movePiece(d4, e3), "Black captures en passant toward rank one");
        check(null, reversed.getPiece(e4), "White victim removed from fourth rank");
    }

    private static void drag(BoardPanel panel, Position from, Position to) {
        Component label = panel.getSquarePanel(from).getComponent(0);
        Point end = SwingUtilities.convertPoint(panel.getSquarePanel(to), 10, 10, label);
        send(label, MouseEvent.MOUSE_PRESSED, new Point(10, 10), MouseEvent.BUTTON1);
        send(label, MouseEvent.MOUSE_DRAGGED, end, MouseEvent.NOBUTTON);
        send(label, MouseEvent.MOUSE_RELEASED, end, MouseEvent.BUTTON1);
    }

    private static void checkEvasion() {
        Board board = new Board();
        Position e1 = new Position(0, 4), e8 = new Position(7, 4), h8 = new Position(7, 7);
        Position b5 = new Position(4, 1), a2 = new Position(1, 0);
        board.setPiece(e1, new pieces.King(Color.WHITE, e1));
        board.setPiece(h8, new pieces.King(Color.BLACK, h8));
        board.setPiece(e8, new pieces.Rook(Color.BLACK, e8));
        board.setPiece(b5, new pieces.Bishop(Color.WHITE, b5));
        board.setPiece(a2, new pieces.Pawn(Color.WHITE, a2));
        BoardPanel panel = new BoardPanel(board);
        GUIController controller = new GUIController(board, panel);
        JRootPane root = new JRootPane();
        root.setContentPane(panel);
        root.setSize(820, 700);
        layout(root);
        check(true, board.isCheck(Color.WHITE), "Rook checks the white king");
        click(panel, b5);
        check(b5, controller.getSelected(), "Bishop with a legal reply is selectable");
        click(panel, a2);
        check(null, controller.getSelected(), "Pawn unable to answer check cannot be selected");
        Component label = panel.getSquarePanel(a2).getComponent(0);
        Point end = SwingUtilities.convertPoint(panel.getSquarePanel(new Position(2, 0)), 10, 10, label);
        send(label, MouseEvent.MOUSE_PRESSED, new Point(10, 10), MouseEvent.BUTTON1);
        send(label, MouseEvent.MOUSE_DRAGGED, end, MouseEvent.NOBUTTON);
        check(0, root.getLayeredPane().getComponentsInLayer(JLayeredPane.DRAG_LAYER).length,
                "Rejected pawn drag shows no floating piece");
        send(label, MouseEvent.MOUSE_RELEASED, end, MouseEvent.BUTTON1);
        check(Color.WHITE, controller.getCurrentTurn(), "Ignoring check preserves turn");
        check(false, controller.canUndo(), "Ignoring check creates no undo record");
        check(0, controller.getHistory().size(), "Ignoring check creates no history");
        for (Position[] reply : new Position[][] {
                {e1, new Position(0, 5)}, {b5, new Position(1, 4)}, {b5, e8}}) {
            click(panel, reply[0]);
            click(panel, reply[1]);
            check(false, board.isCheck(Color.WHITE), "Reply resolves check at " + reply[1]);
            check(Color.BLACK, controller.getCurrentTurn(), "Legal reply passes turn to Black");
            check(true, controller.undoLastMove(), "Undo returns to the checked position");
            check(true, board.isCheck(Color.WHITE), "Original checking line restored");
        }
    }
    private static void layout(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) if (child instanceof Container) layout((Container) child);
    }
    private static void click(BoardPanel p, Position pos) {
        Component label = p.getSquarePanel(pos).getComponent(0);
        Point point = new Point(label.getWidth()/2, label.getHeight()/2);
        send(label, MouseEvent.MOUSE_PRESSED, point, MouseEvent.BUTTON1);
        send(label, MouseEvent.MOUSE_RELEASED, point, MouseEvent.BUTTON1);
    }
    private static void send(Component c, int id, Point p, int button) {
        int modifiers = id == MouseEvent.MOUSE_DRAGGED ? MouseEvent.BUTTON1_DOWN_MASK : 0;
        c.dispatchEvent(new MouseEvent(c, id, System.currentTimeMillis(), modifiers, p.x,p.y,1,false,button));
    }
    private static void check(Object expected, Object actual, String message) {
        TestUtils.assertEquals(expected, actual, message);
    }
}
