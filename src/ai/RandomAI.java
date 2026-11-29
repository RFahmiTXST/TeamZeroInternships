package ai;

import board.Board;
import board.Position;
import core.Move;
import pieces.Color;
import pieces.Pawn;
import pieces.Piece;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Baseline chess AI opponent that selects uniformly at random among all legal moves.
 *
 * <p>Serves as an unpredictable baseline opponent and fallback legal-move selector.</p>
 *
 * @author Dev 1 (Rayed)
 */
public final class RandomAI implements ChessAI {

    /** Random number generator used to pick among legal moves. */
    private final Random random;

    /**
     * Constructs a RandomAI with a default {@link Random} source.
     */
    public RandomAI() {
        this(new Random());
    }

    /**
     * Constructs a RandomAI using the supplied {@link Random} instance for deterministic testing.
     *
     * @param random non-null random number generator
     */
    public RandomAI(Random random) {
        this.random = Objects.requireNonNull(random, "Random source must not be null.");
    }

    /**
     * Selects a uniformly random legal move for {@code aiColor}.
     *
     * @param board current chessboard state
     * @param aiColor color of the side to move
     * @return a randomly selected legal {@link Move}, or null if none exist
     */
    @Override
    public Move decideMove(Board board, Color aiColor) {
        if (board == null || aiColor == null) {
            return null;
        }
        List<Move> legalMoves = collectLegalMoves(board, aiColor);
        if (legalMoves.isEmpty()) {
            return null;
        }
        return legalMoves.get(random.nextInt(legalMoves.size()));
    }

    /**
     * Enumerates all legal moves available to {@code color} across the board.
     *
     * @param board chessboard to inspect
     * @param color side to move
     * @return list of legal {@link Move} instances
     */
    static List<Move> collectLegalMoves(Board board, Color color) {
        List<Move> moves = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position from = new Position(row, col);
                Piece piece = board.getPiece(from);
                if (piece == null || piece.getColor() != color) {
                    continue;
                }
                List<Position> targets = board.getLegalMoves(from, color);
                for (Position to : targets) {
                    if (piece instanceof Pawn pawn && to.getRow() == pawn.getPromotionRow()) {
                        moves.add(new Move(from, to, 'Q'));
                    } else {
                        moves.add(new Move(from, to));
                    }
                }
            }
        }
        return moves;
    }
}
