package gui;

import board.Board;
import board.Position;
import core.Move;
import core.SpecialMoveHandler;
import pieces.Color;
import pieces.Piece;

/** Adapts a two-square king gesture to the shared castling rules and GUI Undo.
 * @param kingFrom original king square
 * @param kingside true for short castling
 */
record GuiCastle(Position kingFrom, boolean kingside) {
    /** Finds the king's landing square.
     * @return destination of the king
     */
    Position kingTo() {
        return new Position(kingFrom.getRow(), kingside ? 6 : 2);
    }

    /** Tries the shared castling operation on the GUI thread and immediately
     * reverses a successful trial before the view or observers see it.
     * @param board board to query
     * @param color active player
     * @return whether the gesture is legal
     */
    boolean isAvailable(Board board, Color color) {
        if (!execute(board, color)) return false;
        undoRook(board);
        board.undoMove(kingFrom, kingTo(), board.getPiece(kingTo()), null, false);
        return true;
    }

    /** Applies the existing domain castling operation.
     * @param board board being updated
     * @param color active player
     * @return whether both pieces moved
     */
    boolean execute(Board board, Color color) {
        return SpecialMoveHandler.executeCastling(board, Move.castle(kingside), color);
    }

    /** Restores the rook and its right to castle after a trial or Undo.
     * @param board board containing the castled rook
     */
    void undoRook(Board board) {
        Position from = new Position(kingFrom.getRow(), kingside ? 7 : 0);
        Position to = new Position(kingFrom.getRow(), kingside ? 5 : 3);
        Piece rook = board.getPiece(to);
        board.undoMove(from, to, rook, null, false);
    }
}
