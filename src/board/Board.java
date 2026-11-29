package board;

import core.AttackDetector;
import pieces.Piece;
import pieces.Color;
import pieces.Bishop;
import pieces.King;
import pieces.Knight;
import pieces.Pawn;
import pieces.Queen;
import pieces.Rook;
import java.util.List;
import java.util.ArrayList;

/**
 * Represents the 8x8 chessboard and handles piece placement and movement.
 * 
 * Developer: Dev 2 (Abid)
 */
public class Board {
    /** Number of ranks and files on a chessboard. */
    private static final int SIZE = 8;

    /** Pieces indexed by row and column; null indicates an empty square. */
    private Piece[][] squares;
    /** Pieces captured during the game, in capture order. */
    private List<Piece> capturedPieces;

    /** Creates an empty board with no captured pieces. */
    public Board() {
        squares = new Piece[SIZE][SIZE];
        capturedPieces = new ArrayList<>();
    }

    /**
     * Retrieves the piece at the given position.
     * 
     * @param position The position to check.
     * @return The Piece at the position, or null if empty/off-board.
     */
    public Piece getPiece(Position position) {
        if (!position.isOnBoard()) {
            return null;
        }
        return squares[position.getRow()][position.getColumn()];
    }

    /**
     * Places a piece at the specified position on the board.
     * Passing null clears the square. This changes only the grid, not the piece's
     * own position; callers must keep the two consistent.
     * 
     * @param position The target square.
     * @param piece The piece to place, or null to clear the square.
     * @throws IllegalArgumentException if the position is off the board
     */
    public void setPiece(Position position, Piece piece) {
        if (!position.isOnBoard()) {
            throw new IllegalArgumentException("Position is off the board: " + position);
        }
        squares[position.getRow()][position.getColumn()] = piece;
    }

    /**
     * Checks if a square is completely empty.
     * 
     * @param position The square to check.
     * @return True if the square is empty and valid.
     */
    public boolean isEmpty(Position position) {
        return position.isOnBoard() && getPiece(position) == null;
    }

    /**
     * Initializes the board with the standard 32 chess pieces in their starting positions.
     * 
     */
    public void initialize() {
        squares = new Piece[SIZE][SIZE];
        capturedPieces.clear();

        placeBackRank(Color.WHITE, 0);
        placePawns(Color.WHITE, 1);
        placePawns(Color.BLACK, 6);
        placeBackRank(Color.BLACK, 7);
    }

    /**
     * Places a complete back rank for one side.
     *
     * @param color the side whose pieces are being placed
     * @param row the back-rank row
     */
    private void placeBackRank(Color color, int row) {
        setPiece(new Position(row, 0), new Rook(color, new Position(row, 0)));
        setPiece(new Position(row, 1), new Knight(color, new Position(row, 1)));
        setPiece(new Position(row, 2), new Bishop(color, new Position(row, 2)));
        setPiece(new Position(row, 3), new Queen(color, new Position(row, 3)));
        setPiece(new Position(row, 4), new King(color, new Position(row, 4)));
        setPiece(new Position(row, 5), new Bishop(color, new Position(row, 5)));
        setPiece(new Position(row, 6), new Knight(color, new Position(row, 6)));
        setPiece(new Position(row, 7), new Rook(color, new Position(row, 7)));
    }

    /**
     * Places eight pawns for one side.
     *
     * @param color the side whose pawns are being placed
     * @param row the pawn row
     */
    private void placePawns(Color color, int row) {
        for (int column = 0; column < SIZE; column++) {
            Position position = new Position(row, column);
            setPiece(position, new Pawn(color, position));
        }
    }

    /**
     * Renders the board into a formatted string with coordinates for console display.
     * 
     * @return The text-based board state, with rank and file labels.
     */
    public String render() {
        StringBuilder rendered = new StringBuilder();
        rendered.append("    A   B   C   D   E   F   G   H\n");
        for (int row = SIZE - 1; row >= 0; row--) {
            rendered.append(row + 1).append(" |");
            for (int column = 0; column < SIZE; column++) {
                Piece piece = squares[row][column];
                rendered.append(' ')
                        .append(piece == null ? "--" : piece.toString())
                        .append(" |");
            }
            rendered.append('\n');
        }
        rendered.append("    A   B   C   D   E   F   G   H");
        return rendered.toString();
    }

    /**
     * Prints the board to the console directly.
     * 
     */
    public void display() {
        System.out.println(render());
    }

    /**
     * Moves a piece from one square to another, handling captures.
     * 
     * @param from The starting square.
     * @param to The destination square.
     * @return The captured piece, or null if no capture occurred.
     * @throws IllegalArgumentException if either position is invalid or the
     *         starting square is empty
     */
    public Piece movePiece(Position from, Position to) {
        if (from == null || to == null || !from.isOnBoard() || !to.isOnBoard()) {
            throw new IllegalArgumentException("Move positions must be on the board");
        }

        Piece movingPiece = getPiece(from);
        if (movingPiece == null) {
            throw new IllegalArgumentException("No piece at starting position: " + from);
        }

        Piece capturedPiece = getPiece(to);
        if (capturedPiece != null) {
            capturedPieces.add(capturedPiece);
        }
        squares[from.getRow()][from.getColumn()] = null;
        squares[to.getRow()][to.getColumn()] = movingPiece;
        movingPiece.move(to);
        return capturedPiece;
    }

    /**
     * Reverses the most recent move and restores its captured piece, if any.
     *
     * @param from original position of the moving piece
     * @param to destination of the move being reversed
     * @param moving the piece that moved
     * @param captured the piece captured by that move, or null
     * @param previouslyMoved the moving piece's saved movement flag
     * @throws IllegalStateException if the board no longer matches the move
     */
    public void undoMove(Position from, Position to, Piece moving, Piece captured,
                         boolean previouslyMoved) {
        if (from == null || to == null || moving == null || !from.isOnBoard()
                || !to.isOnBoard() || from.equals(to) || getPiece(from) != null
                || getPiece(to) != moving || (captured != null
                && (capturedPieces.isEmpty()
                || capturedPieces.get(capturedPieces.size() - 1) != captured))) {
            throw new IllegalStateException("Board no longer matches the move to undo");
        }
        if (captured != null) {
            capturedPieces.remove(capturedPieces.size() - 1);
        }
        setPiece(from, moving);
        setPiece(to, captured);
        moving.restoreState(from, previouslyMoved);
    }

    /**
     * Records a captured piece in the captured pieces list.
     *
     * @param piece the piece that was captured
     * @throws IllegalArgumentException if piece is null
     */
    public void recordCapture(Piece piece) {
        if (piece == null) {
            throw new IllegalArgumentException("Captured piece cannot be null");
        }
        capturedPieces.add(piece);
    }

    /**
     * Gets a list of all pieces captured during this game in capture order.
     *
     * @return a defensive copy of the captured pieces list
     */
    public List<Piece> getCapturedPieces() {
        return new ArrayList<>(capturedPieces);
    }

    /**
     * Gets a list of captured pieces filtered by piece color.
     *
     * @param color the color of captured pieces to retrieve
     * @return a new list containing captured pieces of the specified color
     */
    public List<Piece> getCapturedPieces(Color color) {
        List<Piece> pieces = new ArrayList<>();
        for (Piece piece : capturedPieces) {
            if (piece.getColor() == color) {
                pieces.add(piece);
            }
        }
        return pieces;
    }

    /**
     * Gets a list of all active pieces of a specific color.
     * 
     * @param color The color to look for.
     * @return a new list containing the active pieces of the requested color
     */
    public List<Piece> getPieces(Color color) {
        List<Piece> pieces = new ArrayList<>();
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                Piece piece = squares[row][column];
                if (piece != null && piece.getColor() == color) {
                    pieces.add(piece);
                }
            }
        }
        return pieces;
    }

    /**
     * Locates the board coordinate of the specified side's King.
     *
     * @param color the color of the King to locate
     * @return the King's {@link Position} on the board grid, or null if absent
     */
    private Position findKingPosition(Color color) {
        if (color == null) {
            return null;
        }
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                Piece piece = squares[row][column];
                if (piece instanceof King && piece.getColor() == color) {
                    return new Position(row, column);
                }
            }
        }
        return null;
    }

    /**
     * Checks if a given color's king is currently under attack (in check).
     * 
     * @param color The color to check.
     * @return true if the color's king is targeted by an opposing piece;
     *         false when it is not targeted or the king is absent
     */
    public boolean isCheck(Color color) {
        Position kingPosition = findKingPosition(color);
        if (kingPosition == null) {
            return false;
        }
        Color opponent = (color == Color.WHITE) ? Color.BLACK : Color.WHITE;
        return AttackDetector.isSquareAttacked(this, kingPosition, opponent);
    }

    /**
     * Checks if executing a hypothetical move would leave or expose the friendly King in check.
     *
     * <p>Creates a lightweight trial move directly on the board grid, evaluates King safety
     * using {@link AttackDetector#isSquareAttacked(Board, Position, Color)}, and restores the
     * exact pre-trial board and piece state in a {@code finally} block.</p>
     *
     * @param from the starting position of the moving piece
     * @param to the target destination position
     * @param color the color of the moving player
     * @return true if moving from {@code from} to {@code to} is invalid or leaves/exposes
     *         the friendly King in check; false otherwise
     */
    public boolean wouldExposeKing(Position from, Position to, Color color) {
        if (from == null || to == null || !from.isOnBoard() || !to.isOnBoard() || color == null) {
            return true;
        }
        Piece movingPiece = getPiece(from);
        if (movingPiece == null || movingPiece.getColor() != color) {
            return true;
        }
        Piece captured = getPiece(to);
        if (from.equals(to) || (captured != null && captured.getColor() == color)) {
            return true;
        }
        boolean wasMoved = movingPiece.hasMoved();
        Position previousPosition = movingPiece.getPosition();
        try {
            squares[from.getRow()][from.getColumn()] = null;
            squares[to.getRow()][to.getColumn()] = movingPiece;
            movingPiece.move(to);
            Position targetKingPos = (movingPiece instanceof King) ? to : findKingPosition(color);
            if (targetKingPos == null) {
                return false;
            }
            Color opponentColor = (color == Color.WHITE) ? Color.BLACK : Color.WHITE;
            return AttackDetector.isSquareAttacked(this, targetKingPos, opponentColor);
        } finally {
            squares[from.getRow()][from.getColumn()] = movingPiece;
            squares[to.getRow()][to.getColumn()] = captured;
            movingPiece.restoreState(previousPosition, wasMoved);
        }
    }

    /**
     * Convenience alias for {@link #wouldExposeKing(Position, Position, Color)}.
     *
     * @param from the starting position
     * @param to the destination position
     * @param color the player's color
     * @return true if the move would leave the friendly King in check; false otherwise
     */
    public boolean wouldLeaveInCheck(Position from, Position to, Color color) {
        return wouldExposeKing(from, to, color);
    }

    /**
     * Calculates all strictly legal moves for the piece at the given position,
     * ensuring that no move leaves the friendly King in check and an opponent King is never captured.
     *
     * @param position the board coordinate of the piece to move
     * @param color the color of the player whose turn it is
     * @return a list of legal destination positions; empty if position is invalid, empty,
     *         or piece does not belong to the specified color
     */
    public List<Position> getLegalMoves(Position position, Color color) {
        if (position == null || !position.isOnBoard() || color == null) {
            return new ArrayList<>();
        }
        Piece piece = getPiece(position);
        if (piece == null || piece.getColor() != color) {
            return new ArrayList<>();
        }
        List<Position> candidates = piece.possibleMoves(this);
        if (candidates == null || candidates.isEmpty()) {
            return new ArrayList<>();
        }
        List<Position> legalMoves = new ArrayList<>();
        for (Position target : candidates) {
            if (target == null || !target.isOnBoard()) {
                continue;
            }
            // In standard chess rules, an opponent's King cannot be captured
            Piece destPiece = getPiece(target);
            if (destPiece instanceof King) {
                continue;
            }
            if (!wouldExposeKing(position, target, color)) {
                legalMoves.add(target);
            }
        }
        return legalMoves;
    }

    /**
     * Calculates all strictly legal moves for the piece at the given position,
     * using the color of the piece occupying that square.
     *
     * @param position the board coordinate of the piece to move
     * @return a list of legal destination positions; empty if position is empty or invalid
     */
    public List<Position> getLegalMoves(Position position) {
        if (position == null || !position.isOnBoard()) {
            return new ArrayList<>();
        }
        Piece piece = getPiece(position);
        if (piece == null) {
            return new ArrayList<>();
        }
        return getLegalMoves(position, piece.getColor());
    }

    /**
     * Reports whether the given side is in check and has no legal reply.
     * Invalid/incomplete boards without both Kings are not completed games.
     *
     * @param color side whose King is evaluated
     * @return true only when in check with zero legal moves
     */
    public boolean isCheckmate(Color color) {
        if (!hasBothKings(color) || !isCheck(color)) {
            return false;
        }
        return !hasAnyLegalMove(color);
    }

    /**
     * Reports whether the given side is not in check but has no legal move.
     * Invalid/incomplete boards without both Kings are not treated as draws.
     *
     * @param color side to evaluate
     * @return true when not in check and no legal move exists
     */
    public boolean isStalemate(Color color) {
        if (!hasBothKings(color) || isCheck(color)) {
            return false;
        }
        return !hasAnyLegalMove(color);
    }

    /**
     * Reports whether both players have a King on the board.
     *
     * @param color side for which a King is required
     * @return true if both the requested side and its opponent have a King
     */
    private boolean hasBothKings(Color color) {
        return hasKing(color) && hasKing(color == Color.WHITE ? Color.BLACK : Color.WHITE);
    }

    /**
     * Reports whether the requested player has a King on the board.
     *
     * @param color player to examine
     * @return true if the player has a King; false for null or a missing King
     */
    private boolean hasKing(Color color) {
        if (color == null) return false;
        for (Piece piece : getPieces(color)) {
            if (piece instanceof King) return true;
        }
        return false;
    }

    /**
     * Searches for at least one legal move available to the player.
     *
     * @param color player whose moves are examined
     * @return true if at least one legal move exists
     */
    private boolean hasAnyLegalMove(Color color) {
        for (Piece piece : getPieces(color)) {
            if (!getLegalMoves(piece.getPosition(), color).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
