package ai;

import board.Board;
import board.Position;
import pieces.Bishop;
import pieces.Color;
import pieces.King;
import pieces.Knight;
import pieces.Pawn;
import pieces.Piece;
import pieces.Queen;
import pieces.Rook;

/**
 * Static board evaluation heuristic combining standard material weights
 * and Piece-Square Tables (PST) for positional assessment.
 *
 * <p>Positive scores favor the evaluated perspective color; negative scores favor
 * its opponent.</p>
 *
 * @author Dev 1 (Rayed)
 */
public final class EvaluationEngine {

    /** Material weight of a Pawn in centipawns. */
    public static final int PAWN_VALUE = 100;
    /** Material weight of a Knight in centipawns. */
    public static final int KNIGHT_VALUE = 320;
    /** Material weight of a Bishop in centipawns. */
    public static final int BISHOP_VALUE = 330;
    /** Material weight of a Rook in centipawns. */
    public static final int ROOK_VALUE = 500;
    /** Material weight of a Queen in centipawns. */
    public static final int QUEEN_VALUE = 900;
    /** Material weight of a King in centipawns. */
    public static final int KING_VALUE = 20_000;
    /** Base score assigned to checkmate before subtracting ply distance. */
    public static final int CHECKMATE_SCORE = 1_000_000;

    /**
     * Pawn piece-square table indexed by [row][col] from White's perspective (row 0 = rank 1).
     */
    private static final int[][] PAWN_PST = {
            { 0,   0,   0,   0,   0,   0,   0,   0},
            { 5,  10,  10, -20, -20,  10,  10,   5},
            { 5,  -5, -10,   0,   0, -10,  -5,   5},
            { 0,   0,   0,  22,  22,   0,   0,   0},
            { 5,   5,  10,  27,  27,  10,   5,   5},
            {10,  10,  20,  32,  32,  20,  10,  10},
            {50,  50,  50,  50,  50,  50,  50,  50},
            { 0,   0,   0,   0,   0,   0,   0,   0}
    };

    /**
     * Knight piece-square table encouraging centralization and avoiding rim squares.
     */
    private static final int[][] KNIGHT_PST = {
            {-50, -40, -30, -30, -30, -30, -40, -50},
            {-40, -20,   0,   5,   5,   0, -20, -40},
            {-30,   5,  10,  15,  15,  10,   5, -30},
            {-30,   0,  15,  20,  20,  15,   0, -30},
            {-30,   5,  15,  20,  20,  15,   5, -30},
            {-30,   0,  10,  15,  15,  10,   0, -30},
            {-40, -20,   0,   0,   0,   0, -20, -40},
            {-50, -40, -30, -30, -30, -30, -40, -50}
    };

    /**
     * Bishop piece-square table encouraging diagonal activity and avoiding edges.
     */
    private static final int[][] BISHOP_PST = {
            {-20, -10, -10, -10, -10, -10, -10, -20},
            {-10,   5,   0,   0,   0,   0,   5, -10},
            {-10,  10,  10,  10,  10,  10,  10, -10},
            {-10,   0,  10,  10,  10,  10,   0, -10},
            {-10,   5,   5,  10,  10,   5,   5, -10},
            {-10,   0,   5,  10,  10,   5,   0, -10},
            {-10,   0,   0,   0,   0,   0,   0, -10},
            {-20, -10, -10, -10, -10, -10, -10, -20}
    };

    /**
     * Rook piece-square table rewarding open central files and seventh-rank penetration.
     */
    private static final int[][] ROOK_PST = {
            { 0,  0,  0,  5,  5,  0,  0,  0},
            {-5,  0,  0,  0,  0,  0,  0, -5},
            {-5,  0,  0,  0,  0,  0,  0, -5},
            {-5,  0,  0,  0,  0,  0,  0, -5},
            {-5,  0,  0,  0,  0,  0,  0, -5},
            {-5,  0,  0,  0,  0,  0,  0, -5},
            { 5, 10, 10, 10, 10, 10, 10,  5},
            { 0,  0,  0,  0,  0,  0,  0,  0}
    };

    /**
     * Queen piece-square table rewarding central flexibility and discouraging edge placement.
     */
    private static final int[][] QUEEN_PST = {
            {-20, -10, -10, -5, -5, -10, -10, -20},
            {-10,   0,   5,  0,  0,   0,   0, -10},
            {-10,   5,   5,  5,  5,   5,   0, -10},
            {  0,   0,   5,  5,  5,   5,   0,  -5},
            { -5,   0,   5,  5,  5,   5,   0,  -5},
            {-10,   0,   5,  5,  5,   5,   0, -10},
            {-10,   0,   0,  0,  0,   0,   0, -10},
            {-20, -10, -10, -5, -5, -10, -10, -20}
    };

    /**
     * Middlegame King piece-square table encouraging sheltered castled positions.
     */
    private static final int[][] KING_PST = {
            { 20,  30,  10,   0,   0,  10,  30,  20},
            { 20,  20,   0,   0,   0,   0,  20,  20},
            {-10, -20, -20, -20, -20, -20, -20, -10},
            {-20, -30, -30, -40, -40, -30, -30, -20},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30}
    };

    /**
     * Constructs an EvaluationEngine using standard material weights and piece-square tables.
     */
    public EvaluationEngine() { }

    /**
     * Evaluates the given board from {@code perspective}'s viewpoint.
     *
     * @param board board position to evaluate
     * @param perspective side receiving positive scores for advantages
     * @return centipawn evaluation (positive favors {@code perspective}); 0 on invalid arguments
     */
    public int evaluate(Board board, Color perspective) {
        if (board == null || perspective == null) {
            return 0;
        }
        int score = 0;
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position pos = new Position(row, col);
                Piece piece = board.getPiece(pos);
                if (piece == null) {
                    continue;
                }
                int pieceScore = getPieceValue(piece) + getPositionalBonus(piece, pos);
                if (piece.getColor() == perspective) {
                    score += pieceScore;
                } else {
                    score -= pieceScore;
                }
            }
        }
        return score;
    }

    /**
     * Returns the standard material value for the given piece.
     *
     * @param piece piece to evaluate (may be null)
     * @return centipawn material weight, or 0 if null
     */
    public int getPieceValue(Piece piece) {
        if (piece instanceof Pawn) return PAWN_VALUE;
        if (piece instanceof Knight) return KNIGHT_VALUE;
        if (piece instanceof Bishop) return BISHOP_VALUE;
        if (piece instanceof Rook) return ROOK_VALUE;
        if (piece instanceof Queen) return QUEEN_VALUE;
        if (piece instanceof King) return KING_VALUE;
        return 0;
    }

    /**
     * Returns the Piece-Square Table positional bonus for a piece at {@code pos}.
     *
     * @param piece piece to evaluate
     * @param pos board coordinate occupied by the piece
     * @return positional bonus in centipawns, or 0 if arguments are invalid
     */
    public int getPositionalBonus(Piece piece, Position pos) {
        if (piece == null || pos == null || !pos.isOnBoard()) {
            return 0;
        }
        int row = (piece.getColor() == Color.WHITE) ? pos.getRow() : (7 - pos.getRow());
        int col = pos.getColumn();
        if (piece instanceof Pawn) return PAWN_PST[row][col];
        if (piece instanceof Knight) return KNIGHT_PST[row][col];
        if (piece instanceof Bishop) return BISHOP_PST[row][col];
        if (piece instanceof Rook) return ROOK_PST[row][col];
        if (piece instanceof Queen) return QUEEN_PST[row][col];
        if (piece instanceof King) return KING_PST[row][col];
        return 0;
    }
}
