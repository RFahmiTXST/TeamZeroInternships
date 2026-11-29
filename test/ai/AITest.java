package ai;

import board.Board;
import board.Position;
import core.Move;
import core.SpecialMoveHandler;
import pieces.Color;
import pieces.King;
import pieces.Pawn;
import pieces.Piece;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Dev 4 Phase 3 M3 AI stress QA: 100 completed chess plies, split between
 * Minimax vs random and Minimax vs capture-prioritizing heuristic opponents.
 * Every decision must be legal and finish within two seconds. An AI decision
 * must never mutate the caller-owned board.
 *
 * <p>Run against Dev 1's M3 AI implementation with {@code java -ea -cp out ai.AITest}.</p>
 *
 * @author Dev 4 (Towsif)
 */
public final class AITest {
    /** Number of completed half-moves (plies) required across the two scenarios. */
    private static final int TOTAL_PLIES = 100;
    /** Maximum wall-clock time allowed for one move decision. */
    private static final long MAX_DECISION_NANOS = TimeUnit.SECONDS.toNanos(2);
    /** Fixed seed for reproducible baseline choices. */
    private static final long SEED = 24242L;
    /** Assertion counter for the standalone test. */
    private static int assertions;

    /** Prevents instantiation. */
    private AITest() { }

    /**
     * Executes random-opponent and heuristic-opponent stress scenarios.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        ThreadFactory daemonThreads = task -> {
            Thread thread = new Thread(task, "dev4-ai-stress-worker");
            thread.setDaemon(true);
            return thread;
        };
        ExecutorService pool = Executors.newSingleThreadExecutor(daemonThreads);
        try {
            RunResult randomResult = playScenario(
                    "Minimax Novice (Black) vs RandomAI (White)",
                    new MinimaxAI(AIDifficulty.NOVICE, new Random(SEED + 1)),
                    new RandomAI(new Random(SEED + 2)),
                    Color.BLACK, TOTAL_PLIES / 2, pool);
            RunResult heuristicResult = playScenario(
                    "Minimax Intermediate (White) vs heuristic (Black)",
                    new MinimaxAI(AIDifficulty.INTERMEDIATE, new Random(SEED + 3)),
                    new CaptureHeuristic(new Random(SEED + 4)),
                    Color.WHITE, TOTAL_PLIES / 2, pool);

            ensure(randomResult.plies + heuristicResult.plies == TOTAL_PLIES,
                    "Exactly 100 simulated turns/plies were completed");
            System.out.println("Dev 4 M3 AI stress QA PASS: " + TOTAL_PLIES
                    + " legal plies, " + assertions + " assertions, 0 failures; worst AI decision "
                    + Math.max(randomResult.worstAiMs, heuristicResult.worstAiMs) + " ms.");
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Simulates an alternating game, restarting only if a position is terminal.
     *
     * @param name human-readable scenario name
     * @param ai Minimax opponent under test
     * @param baseline random or heuristic opponent
     * @param aiColor color controlled by the Minimax AI
     * @param plies number of completed half-moves required
     * @param pool bounded background decision executor
     * @return scenario statistics
     */
    private static RunResult playScenario(String name, ChessAI ai, ChessAI baseline,
                                          Color aiColor, int plies, ExecutorService pool) {
        Board board = new Board();
        board.initialize();
        Color turn = Color.WHITE;
        int complete = 0;
        int resets = 0;
        long worstAiMs = 0;

        while (complete < plies) {
            List<Move> legal = enumerateLegal(board, turn);
            if (legal.isEmpty()) {
                ensure(board.isCheckmate(turn) || board.isStalemate(turn),
                        name + ": no legal replies must be terminal");
                board = new Board();
                board.initialize();
                turn = Color.WHITE;
                resets++;
                continue;
            }

            ChessAI mover = turn == aiColor ? ai : baseline;
            Color active = turn;
            Board current = board;
            String before = fingerprint(board);
            long start = System.nanoTime();
            Future<Move> pending = pool.submit((Callable<Move>) () -> mover.decideMove(current, active));
            Move decision;
            try {
                decision = pending.get(2, TimeUnit.SECONDS);
            } catch (TimeoutException exception) {
                pending.cancel(true);
                throw new AssertionError(name + ": decision timed out at ply " + (complete + 1), exception);
            } catch (InterruptedException exception) {
                pending.cancel(true);
                Thread.currentThread().interrupt();
                throw new AssertionError(name + ": stress test interrupted", exception);
            } catch (ExecutionException exception) {
                throw new AssertionError(name + ": AI threw at ply " + (complete + 1), exception.getCause());
            }
            long elapsed = System.nanoTime() - start;
            ensure(elapsed <= MAX_DECISION_NANOS,
                    name + ": ply " + (complete + 1) + " decision completed in under two seconds");
            if (active == aiColor) {
                worstAiMs = Math.max(worstAiMs, TimeUnit.NANOSECONDS.toMillis(elapsed));
            }
            ensure(before.equals(fingerprint(board)),
                    name + ": move generator did not mutate the live board at ply " + (complete + 1));
            ensure(decision != null, name + ": move generator returned a move while legal moves exist");
            ensure(!decision.isCastling(), name + ": move generator returned a directly applicable move");
            ensure(decision.getFrom() != null && decision.getTo() != null
                            && decision.getFrom().isOnBoard() && decision.getTo().isOnBoard(),
                    name + ": returned move has valid coordinates");
            ensure(board.getLegalMoves(decision.getFrom(), active).contains(decision.getTo()),
                    name + ": generated move is strictly legal at ply " + (complete + 1));
            Piece moving = board.getPiece(decision.getFrom());
            ensure(moving != null && moving.getColor() == active,
                    name + ": move belongs to active side");
            Piece captured = board.getPiece(decision.getTo());
            ensure(!(captured instanceof King), name + ": generated move does not capture a King");

            char promotion = decision.getPromotionPiece();
            if (promotion != '\0') {
                ensure(moving instanceof Pawn,
                        name + ": promotion originates from a Pawn");
                ensure(promotion == 'Q' || promotion == 'R' || promotion == 'B' || promotion == 'N',
                        name + ": valid promotion selection");
                ensure(SpecialMoveHandler.executePromotion(board, decision, active),
                        name + ": valid promotion completed");
            } else {
                ensure(!(moving instanceof Pawn pawn &&
                                decision.getTo().getRow() == pawn.getPromotionRow()),
                        name + ": promotion move specifies a promoted piece");
                board.movePiece(decision.getFrom(), decision.getTo());
            }
            ensure(board.getPiece(decision.getTo()) != null
                            && board.getPiece(decision.getTo()).getColor() == active,
                    name + ": moved piece remains at legal destination");
            turn = opposite(turn);
            complete++;
        }
        System.out.println("PASS: " + name + " — " + complete + " plies; "
                + "terminal resets=" + resets + "; worst Minimax=" + worstAiMs + " ms");
        return new RunResult(complete, worstAiMs);
    }

    /**
     * Enumerates legal moves independently of the AI under test.
     *
     * @param board current game board
     * @param color side to move
     * @return all legal moves, promoting a Pawn to Queen when needed
     */
    private static List<Move> enumerateLegal(Board board, Color color) {
        List<Move> legal = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position from = new Position(row, col);
                Piece piece = board.getPiece(from);
                if (piece == null || piece.getColor() != color) continue;
                for (Position to : board.getLegalMoves(from, color)) {
                    if (piece instanceof Pawn pawn && to.getRow() == pawn.getPromotionRow()) {
                        legal.add(new Move(from, to, 'Q'));
                    } else {
                        legal.add(new Move(from, to));
                    }
                }
            }
        }
        return legal;
    }

    /**
     * Returns a snapshot including every piece's location and moved flag.
     *
     * @param board board to inspect
     * @return stable string fingerprint to detect AI-induced state mutation
     */
    private static String fingerprint(Board board) {
        StringBuilder out = new StringBuilder();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position square = new Position(row, col);
                Piece piece = board.getPiece(square);
                if (piece == null) {
                    out.append(".");
                } else {
                    out.append(piece).append(piece.hasMoved() ? '1' : '0')
                            .append(square.equals(piece.getPosition()) ? 'S' : 'X');
                }
                out.append(',');
            }
        }
        out.append("captures=").append(board.getCapturedPieces().size());
        return out.toString();
    }

    /**
     * Returns the opponent's color.
     *
     * @param color current active side
     * @return opposing side
     */
    private static Color opposite(Color color) {
        return color == Color.WHITE ? Color.BLACK : Color.WHITE;
    }

    /**
     * Validates one invariant and fails the standalone test immediately if violated.
     *
     * @param ok whether the invariant holds
     * @param message description of the invariant
     */
    private static void ensure(boolean ok, String message) {
        if (!ok) throw new AssertionError("Dev4 M3: " + message);
        assertions++;
    }

    /**
     * Simple capture-biased baseline opponent with a positional pawn preference.
     * It deliberately does not reuse MinimaxAI's evaluator or move ordering.
     */
    private static final class CaptureHeuristic implements ChessAI {
        /** Seeded random tie-breaker. */
        private final Random random;

        /**
         * Creates a deterministic heuristic baseline.
         *
         * @param random tie-breaking random generator
         */
        private CaptureHeuristic(Random random) {
            this.random = random;
        }

        /**
         * Picks a legal move prioritizing valuable captures, promotions, and Pawn progress.
         *
         * @param board current board
         * @param color active side
         * @return selected legal move, or null in terminal positions
         */
        @Override
        public Move decideMove(Board board, Color color) {
            List<Move> moves = enumerateLegal(board, color);
            if (moves.isEmpty()) return null;
            int best = Integer.MIN_VALUE;
            List<Move> ties = new ArrayList<>();
            for (Move move : moves) {
                Piece victim = board.getPiece(move.getTo());
                Piece moving = board.getPiece(move.getFrom());
                int score = pieceValue(victim) * 100 + (move.getPromotionPiece() != '\0' ? 900 : 0);
                if (moving instanceof Pawn) {
                    score += color == Color.WHITE ? move.getTo().getRow() : 7 - move.getTo().getRow();
                }
                if (score > best) {
                    best = score;
                    ties.clear();
                    ties.add(move);
                } else if (score == best) {
                    ties.add(move);
                }
            }
            return ties.get(random.nextInt(ties.size()));
        }

        /**
         * Assigns simple material values for choosing captures.
         *
         * @param piece target piece or null
         * @return approximate material value
         */
        private static int pieceValue(Piece piece) {
            if (piece == null) return 0;
            if (piece instanceof pieces.Queen) return 9;
            if (piece instanceof pieces.Rook) return 5;
            if (piece instanceof pieces.Bishop || piece instanceof pieces.Knight) return 3;
            if (piece instanceof Pawn) return 1;
            return 0;
        }
    }

    /**
     * Statistics for one match.
     *
     * @param plies completed half-moves
     * @param worstAiMs maximum Minimax decision latency in milliseconds
     */
    private record RunResult(int plies, long worstAiMs) { }
}
