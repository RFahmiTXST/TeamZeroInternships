package ai;

import board.Board;
import board.Position;
import core.Move;
import pieces.Bishop;
import pieces.Color;
import pieces.King;
import pieces.Knight;
import pieces.Pawn;
import pieces.Piece;
import pieces.Queen;
import pieces.Rook;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Chess AI opponent using depth-limited Minimax (Negamax formulation)
 * with Alpha-Beta pruning, MVV-LVA move ordering, and iterative deepening.
 *
 * <p>Searches run on a defensive copy of the caller's {@link Board}, ensuring
 * the active board and piece states are never mutated externally.</p>
 *
 * @author Dev 1 (Rayed)
 */
public final class MinimaxAI implements ChessAI {

    /** Base priority added to captures during move ordering. */
    private static final int CAPTURE_ORDER_BASE = 10_000;
    /** Base priority added to pawn promotions during move ordering. */
    private static final int PROMOTION_ORDER_BONUS = 9_000;
    /** Maximum soft search budget (nanoseconds) for iterative deepening past ply 3. */
    private static final long ADVANCED_TIME_BUDGET_NANOS = 900_000_000L;
    /** Initial alpha-beta window bound safely outside checkmate scores. */
    private static final int INFINITY = EvaluationEngine.CHECKMATE_SCORE * 2;

    /** Static evaluator for material and Piece-Square Table scoring. */
    private final EvaluationEngine evaluator;
    /** Configured difficulty preset, or null if constructed with a custom raw depth. */
    private final AIDifficulty difficulty;
    /** Maximum ply depth to search. */
    private final int maxDepth;
    /** Random generator used to break ties among equally rated root moves. */
    private final Random random;

    /**
     * Constructs a MinimaxAI configured with {@link AIDifficulty#INTERMEDIATE}.
     */
    public MinimaxAI() {
        this(AIDifficulty.INTERMEDIATE);
    }

    /**
     * Constructs a MinimaxAI using the given difficulty preset.
     *
     * @param difficulty non-null AI difficulty level
     * @throws IllegalArgumentException if difficulty is null
     */
    public MinimaxAI(AIDifficulty difficulty) {
        this(difficulty, new Random());
    }

    /**
     * Constructs a MinimaxAI with a specific difficulty preset and random tie-breaker.
     *
     * @param difficulty non-null AI difficulty level
     * @param random non-null random number generator
     * @throws IllegalArgumentException if difficulty or random is null
     */
    public MinimaxAI(AIDifficulty difficulty, Random random) {
        if (difficulty == null) {
            throw new IllegalArgumentException("Difficulty must not be null.");
        }
        if (random == null) {
            throw new IllegalArgumentException("Random source must not be null.");
        }
        this.difficulty = difficulty;
        this.maxDepth = difficulty.getSearchDepth();
        this.evaluator = new EvaluationEngine();
        this.random = random;
    }

    /**
     * Constructs a MinimaxAI with an explicit fixed search depth.
     *
     * @param maxDepth maximum search depth in plies (must be &gt;= 1)
     * @throws IllegalArgumentException if {@code maxDepth < 1}
     */
    public MinimaxAI(int maxDepth) {
        if (maxDepth < 1) {
            throw new IllegalArgumentException("Search depth must be at least 1.");
        }
        this.difficulty = null;
        this.maxDepth = maxDepth;
        this.evaluator = new EvaluationEngine();
        this.random = new Random();
    }

    /**
     * Returns the configured difficulty preset, or null if constructed with a raw depth.
     *
     * @return difficulty preset, or null
     */
    public AIDifficulty getDifficulty() {
        return difficulty;
    }

    /**
     * Returns the maximum ply depth searched by this AI.
     *
     * @return maximum search depth (&gt;= 1)
     */
    public int getMaxDepth() {
        return maxDepth;
    }

    /**
     * Selects the best legal move for {@code aiColor} using depth-limited Alpha-Beta search.
     *
     * @param board current chessboard position
     * @param aiColor active AI player color
     * @return chosen legal {@link Move}, or null if no legal move exists or arguments are invalid
     */
    @Override
    public Move decideMove(Board board, Color aiColor) {
        if (board == null || aiColor == null) {
            return null;
        }
        Board workingBoard = copyBoard(board);
        List<ScoredMove> rootMoves = collectOrderedMoves(workingBoard, aiColor);
        if (rootMoves.isEmpty()) {
            return null;
        }
        if (rootMoves.size() == 1) {
            return rootMoves.get(0).move;
        }

        if (maxDepth <= 2) {
            return searchFixedDepth(workingBoard, rootMoves, aiColor, maxDepth, Long.MAX_VALUE);
        }

        long deadline = System.nanoTime() + ADVANCED_TIME_BUDGET_NANOS;
        Move bestSoFar = rootMoves.get(0).move;
        int minCompletedDepth = Math.min(3, maxDepth);
        for (int depth = 1; depth <= maxDepth; depth++) {
            long depthDeadline = (depth <= minCompletedDepth) ? Long.MAX_VALUE : deadline;
            try {
                Move depthBest = searchFixedDepth(workingBoard, rootMoves, aiColor, depth, depthDeadline);
                if (depthBest != null) {
                    bestSoFar = depthBest;
                    promoteMoveToFront(rootMoves, depthBest);
                }
            } catch (SearchAbortedException aborted) {
                break;
            }
            if (depth >= minCompletedDepth && System.nanoTime() >= deadline) {
                break;
            }
        }
        return bestSoFar;
    }

    /**
     * Evaluates root candidates to a fixed depth and returns the best move (breaking ties randomly).
     *
     * @param board isolated working board model
     * @param rootMoves ordered legal root moves
     * @param aiColor side to move at root
     * @param depth ply depth (&gt;= 1)
     * @param deadline nanoTime cutoff, or {@code Long.MAX_VALUE} for unbounded depth
     * @return highest-scoring root {@link Move}
     */
    private Move searchFixedDepth(Board board, List<ScoredMove> rootMoves, Color aiColor,
                                  int depth, long deadline) {
        int bestScore = -INFINITY;
        List<Move> bestMoves = new ArrayList<>();
        int alpha = -INFINITY;
        int beta = INFINITY;
        Color opponent = oppositeColor(aiColor);

        for (ScoredMove candidate : rootMoves) {
            checkCancellation(deadline);
            int score = -executeAndSearch(board, candidate.move, aiColor, opponent,
                    depth - 1, 1, -beta, -alpha, deadline);
            if (score > bestScore) {
                bestScore = score;
                bestMoves.clear();
                bestMoves.add(candidate.move);
            } else if (score == bestScore) {
                bestMoves.add(candidate.move);
            }
            if (score > alpha) {
                alpha = score;
            }
        }
        return bestMoves.get(random.nextInt(bestMoves.size()));
    }

    /**
     * Negamax recursive search with Alpha-Beta pruning.
     *
     * @param board isolated working board model
     * @param depth remaining plies to explore
     * @param ply distance from the search root
     * @param alpha lower score bound
     * @param beta upper score bound
     * @param sideToMove active player at this node
     * @param deadline nanoTime cutoff, or {@code Long.MAX_VALUE}
     * @return centipawn score from {@code sideToMove}'s perspective
     */
    private int negamax(Board board, int depth, int ply, int alpha, int beta,
                        Color sideToMove, long deadline) {
        checkCancellation(deadline);

        List<ScoredMove> moves = collectOrderedMoves(board, sideToMove);
        if (moves.isEmpty()) {
            if (board.isCheck(sideToMove)) {
                return -(EvaluationEngine.CHECKMATE_SCORE - ply);
            }
            return 0;
        }
        if (depth <= 0) {
            return evaluator.evaluate(board, sideToMove);
        }

        int bestScore = -INFINITY;
        Color opponent = oppositeColor(sideToMove);
        for (ScoredMove candidate : moves) {
            int score = -executeAndSearch(board, candidate.move, sideToMove, opponent,
                    depth - 1, ply + 1, -beta, -alpha, deadline);
            if (score > bestScore) {
                bestScore = score;
            }
            if (score > alpha) {
                alpha = score;
            }
            if (alpha >= beta) {
                break;
            }
        }
        return bestScore;
    }

    /**
     * Applies a trial move onto {@code board}, recurses via {@link #negamax}, and rolls back state.
     *
     * @param board working board model
     * @param move legal move to apply
     * @param side moving player color
     * @param opponent opposing player color
     * @param nextDepth remaining depth for child node
     * @param nextPly child node distance from root
     * @param alpha lower bound for child node
     * @param beta upper bound for child node
     * @param deadline nanoTime cutoff
     * @return child negamax score from {@code opponent}'s perspective
     */
    private int executeAndSearch(Board board, Move move, Color side, Color opponent,
                                 int nextDepth, int nextPly, int alpha, int beta, long deadline) {
        Position from = move.getFrom();
        Position to = move.getTo();
        Piece moving = board.getPiece(from);
        boolean wasMoved = moving.hasMoved();
        Piece captured = board.movePiece(from, to);
        boolean promotedHere = false;

        if (move.getPromotionPiece() != '\0' && moving instanceof Pawn pawn) {
            Piece promoted = pawn.createPromotionPiece(move.getPromotionPiece());
            promoted.move(to);
            board.setPiece(to, promoted);
            promotedHere = true;
        }
        try {
            return negamax(board, nextDepth, nextPly, alpha, beta, opponent, deadline);
        } finally {
            if (promotedHere) {
                board.setPiece(to, moving);
            }
            board.undoMove(from, to, moving, captured, wasMoved);
        }
    }

    /**
     * Generates all legal moves for {@code color} and sorts captures/promotions first.
     *
     * @param board board to inspect
     * @param color side to move
     * @return ordered list of candidate {@link ScoredMove}s
     */
    private List<ScoredMove> collectOrderedMoves(Board board, Color color) {
        List<ScoredMove> ordered = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position from = new Position(row, col);
                Piece piece = board.getPiece(from);
                if (piece == null || piece.getColor() != color) {
                    continue;
                }
                for (Position to : board.getLegalMoves(from, color)) {
                    char promo = (piece instanceof Pawn pawn && to.getRow() == pawn.getPromotionRow())
                            ? 'Q' : '\0';
                    Move move = (promo == '\0') ? new Move(from, to) : new Move(from, to, promo);
                    int priority = scoreMoveOrdering(board, piece, from, to, promo);
                    ordered.add(new ScoredMove(move, priority));
                }
            }
        }
        ordered.sort(Comparator.comparingInt((ScoredMove sm) -> sm.priority).reversed());
        return ordered;
    }

    /**
     * Heuristic priority used solely to improve Alpha-Beta pruning efficiency.
     *
     * @param board board state before move
     * @param moving moving piece
     * @param from source position
     * @param to destination position
     * @param promo promotion character or null char
     * @return higher integer for stronger tactical candidates
     */
    private int scoreMoveOrdering(Board board, Piece moving, Position from, Position to, char promo) {
        int priority = 0;
        Piece target = board.getPiece(to);
        if (target != null) {
            priority += CAPTURE_ORDER_BASE + evaluator.getPieceValue(target)
                    - (evaluator.getPieceValue(moving) / 10);
        }
        if (promo != '\0') {
            priority += PROMOTION_ORDER_BONUS;
        }
        priority += evaluator.getPositionalBonus(moving, to) - evaluator.getPositionalBonus(moving, from);
        return priority;
    }

    /**
     * Places the best move from an earlier iteration first in {@code rootMoves}.
     *
     * @param rootMoves mutable list of root moves
     * @param bestMove move to promote to index 0
     */
    private static void promoteMoveToFront(List<ScoredMove> rootMoves, Move bestMove) {
        for (int i = 1; i < rootMoves.size(); i++) {
            Move candidate = rootMoves.get(i).move;
            if (Objects.equals(candidate.getFrom(), bestMove.getFrom())
                    && Objects.equals(candidate.getTo(), bestMove.getTo())
                    && candidate.getPromotionPiece() == bestMove.getPromotionPiece()) {
                ScoredMove promoted = rootMoves.remove(i);
                rootMoves.add(0, promoted);
                return;
            }
        }
    }

    /**
     * Checks whether the worker thread was interrupted or exceeded its soft time budget.
     *
     * @param deadline nanoTime deadline, or {@code Long.MAX_VALUE}
     */
    private static void checkCancellation(long deadline) {
        if (Thread.currentThread().isInterrupted() || System.nanoTime() > deadline) {
            throw new SearchAbortedException();
        }
    }

    /**
     * Creates an independent deep copy of {@code source} preserving piece types and moved flags.
     *
     * @param source board model to clone
     * @return deep copy safe for background search threads
     */
    public static Board copyBoard(Board source) {
        if (source == null) {
            return null;
        }
        Board copy = new Board();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position pos = new Position(row, col);
                Piece piece = source.getPiece(pos);
                if (piece != null) {
                    copy.setPiece(pos, clonePiece(piece, pos));
                }
            }
        }
        return copy;
    }

    /**
     * Instantiates an independent copy of {@code piece} at {@code pos} with identical moved state.
     *
     * @param piece source piece
     * @param pos square coordinate
     * @return cloned piece instance
     */
    private static Piece clonePiece(Piece piece, Position pos) {
        Piece clone;
        if (piece instanceof Pawn) clone = new Pawn(piece.getColor(), pos);
        else if (piece instanceof Rook) clone = new Rook(piece.getColor(), pos);
        else if (piece instanceof Knight) clone = new Knight(piece.getColor(), pos);
        else if (piece instanceof Bishop) clone = new Bishop(piece.getColor(), pos);
        else if (piece instanceof Queen) clone = new Queen(piece.getColor(), pos);
        else if (piece instanceof King) clone = new King(piece.getColor(), pos);
        else throw new IllegalArgumentException("Unsupported piece type: " + piece.getClass().getName());
        clone.restoreState(pos, piece.hasMoved());
        return clone;
    }

    /**
     * Returns the opposing chess color.
     *
     * @param color active player color
     * @return opposite color
     */
    private static Color oppositeColor(Color color) {
        return (color == Color.WHITE) ? Color.BLACK : Color.WHITE;
    }

    /**
     * Pairs a candidate move with its move-ordering score.
     *
     * @param move candidate legal move
     * @param priority move-ordering heuristic score
     */
    private record ScoredMove(Move move, int priority) { }

    /** Internal control-flow signal for clean unwinding when time budget or interrupt triggers. */
    private static final class SearchAbortedException extends RuntimeException {
        /** Serial version UID. */
        private static final long serialVersionUID = 1L;

        /** Constructs a search-abort signal. */
        private SearchAbortedException() { }
    }
}
