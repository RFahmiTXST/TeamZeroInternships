package ai;

import board.Board;
import core.Move;
import pieces.Color;

import javax.swing.SwingWorker;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Asynchronous {@link SwingWorker} task executing AI move search off the Swing
 * Event Dispatch Thread (EDT) to prevent UI freezing.
 *
 * <p>Operates strictly on an isolated deep copy of the board taken at construction
 * time, delivering the selected {@link Move} back onto the EDT when completed.</p>
 *
 * @author Dev 1 (Rayed)
 */
public final class AITask extends SwingWorker<Move, Void> {

    /** Isolated snapshot of the board model searched on the worker thread. */
    private final Board boardSnapshot;
    /** Active side controlled by the AI. */
    private final Color aiColor;
    /** AI decision strategy used to compute the move. */
    private final ChessAI engine;
    /** Callback invoked on the EDT when a move decision completes normally. */
    private final Consumer<Move> onComplete;
    /** Optional error handler invoked on the EDT if background computation fails. */
    private final Consumer<Throwable> onFailure;

    /**
     * Creates an asynchronous AI move-computation task for a deep-copied board snapshot.
     *
     * @param board live board model to snapshot cleanly before background execution
     * @param aiColor side controlled by the AI
     * @param engine non-null {@link ChessAI} engine implementation
     * @param onComplete EDT callback receiving the computed {@link Move} (or null)
     * @param onFailure optional EDT callback receiving any thrown error
     * @throws NullPointerException if {@code board}, {@code aiColor}, {@code engine},
     *                              or {@code onComplete} is null
     */
    public AITask(Board board, Color aiColor, ChessAI engine,
                  Consumer<Move> onComplete, Consumer<Throwable> onFailure) {
        this.boardSnapshot = MinimaxAI.copyBoard(Objects.requireNonNull(board, "Board must not be null."));
        this.aiColor = Objects.requireNonNull(aiColor, "AI color must not be null.");
        this.engine = Objects.requireNonNull(engine, "AI engine must not be null.");
        this.onComplete = Objects.requireNonNull(onComplete, "Completion callback must not be null.");
        this.onFailure = onFailure;
    }

    /**
     * Computes the AI move on a background worker thread using the isolated snapshot.
     *
     * @return chosen legal {@link Move}, or null if cancelled or no move exists
     */
    @Override
    protected Move doInBackground() {
        if (isCancelled()) {
            return null;
        }
        return engine.decideMove(boardSnapshot, aiColor);
    }

    /**
     * Delivers the computed move back onto the Swing Event Dispatch Thread unless cancelled.
     */
    @Override
    protected void done() {
        if (isCancelled()) {
            return;
        }
        try {
            Move chosenMove = get();
            if (!isCancelled()) {
                onComplete.accept(chosenMove);
            }
        } catch (CancellationException ignored) {
            // Task was cancelled while completing; discard result cleanly.
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException failure) {
            if (onFailure != null) {
                onFailure.accept(failure.getCause());
            }
        }
    }
}
