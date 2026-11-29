package ai;

import board.Board;
import core.Move;
import pieces.Color;

/**
 * Strategy interface for autonomous chess opponents.
 *
 * <p>Implementations evaluate a board state from the requested side's perspective
 * and return a strictly legal move without leaving permanent mutations on the
 * caller's board model.</p>
 *
 * @author Dev 1 (Rayed)
 */
@FunctionalInterface
public interface ChessAI {

    /**
     * Chooses a legal move for {@code aiColor} on the given board.
     *
     * @param board current chessboard state
     * @param aiColor active color controlled by the AI
     * @return a legal {@link Move}, or null if no legal move exists or arguments are invalid
     */
    Move decideMove(Board board, Color aiColor);
}
