package gui;

import ai.AIDifficulty;
import ai.AITask;
import ai.ChessAI;
import ai.GameMode;
import ai.MinimaxAI;
import board.Board;
import board.Position;
import core.Move;
import gui.board.BoardPanel;
import gui.dialogs.PromotionDialog;
import pieces.Color;
import pieces.Pawn;
import pieces.Piece;
import pieces.King;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

/**
 * Connects the GUI's board model to its Swing view and coordinates gameplay state.
 *
 * <p>Orchestrates board initialization, model-to-view synchronization, turn-based
 * mouse gestures (click-and-move and drag-and-drop), opponent piece capture handling, and active
 * player turn tracking. All state-mutating operations enforce execution on the Swing Event
 * Dispatch Thread (EDT).</p>
 *
 * @author Dev 3 (Sabid - Architecture &amp; Input) &amp; Dev 1 (Rayed - Capture Logic &amp; Turn State)
 */
public final class GUIController {

    /**
     * Listener invoked whenever the active player turn or status text changes.
     */
    @FunctionalInterface
    public interface StatusListener {
        /**
         * Invoked when the status message or active turn changes.
         *
         * @param statusMessage updated status text
         */
        void onStatusChanged(String statusMessage);
    }

    /**
     * Listener invoked whenever a piece is captured on the board.
     */
    @FunctionalInterface
    public interface CaptureListener {
        /**
         * Invoked when a piece is captured on the board.
         *
         * @param capturedPiece the captured Piece instance
         * @param targetPosition board position where the piece was captured
         */
        void onPieceCaptured(Piece capturedPiece, Position targetPosition);
    }

    /** Receives immutable move-history snapshots on the EDT. */
    @FunctionalInterface
    public interface HistoryListener {
        /**
         * Refreshes history after a successful move or reset.
         * @param entries immutable chronological history
         */
        void onHistoryChanged(List<HistoryEntry> entries);
    }

    /** Completed game outcome; ONGOING is the default for a new game. */
    public enum GameOutcome {
        /** At least one legal reply remains or the position is unfinished. */
        ONGOING,
        /** The next player is in check with no legal reply. */
        CHECKMATE,
        /** The next player is not in check but has no legal reply. */
        STALEMATE
    }

    /** Receives the terminal outcome after a completed GUI move. */
    @FunctionalInterface
    public interface GameEndListener {
        /**
         * Invoked once when a move ends the game.
         * @param outcome completed outcome
         * @param winner winning color on checkmate; null on stalemate
         */
        void onGameEnded(GameOutcome outcome, Color winner);
    }

    /**
     * Reversible state retained for each successful GUI move.
     * @param from original square
     * @param to destination square
     * @param moving moved piece
     * @param captured captured piece, if any
     * @param movedBefore movement flag before the move
     * @param turnBefore active turn before the move
     * @param lastCapturedBefore capture state before the move
     * @param promoted replacement piece, or null when the move did not promote
     * @param castle rook movement to reverse after castling, otherwise null
     */
    private record UndoEntry(Position from, Position to, Piece moving, Piece captured,
                             boolean movedBefore, Color turnBefore,
                             Piece lastCapturedBefore, Piece promoted, GuiCastle castle) { }
    /** Animated status frames shown while the AI engine computes a move. */
    private static final String[] AI_THINKING_FRAMES = {
            "AI is thinking.", "AI is thinking..", "AI is thinking..."
    };
    /** Delay in milliseconds between AI thinking status animation frames. */
    private static final int AI_THINKING_TICK_MS = 350;

    /** Most recent reversible move first. */
    private final Deque<UndoEntry> undoEntries = new ArrayDeque<>();

    /** Completed GUI moves; one entry per accepted gesture. */
    private final List<HistoryEntry> history = new ArrayList<>();
    /** Observers displaying completed moves. */
    private final List<HistoryListener> historyListeners = new ArrayList<>();

    /** Board model used by this GUI session. */
    private Board board;
    /** View displaying the session's board. */
    private final BoardPanel boardPanel;
    /** Selected source square, or null. */
    private Position selected;
    /** Mouse gesture adapter shared by all board components. */
    private final BoardMouseHandler mouseHandler;
    /** Active player whose turn it is to move. */
    private Color currentTurn = Color.WHITE;
    /** Current terminal state, cleared when a new session is started. */
    private GameOutcome gameOutcome = GameOutcome.ONGOING;
    /** The most recently captured piece, or null if no capture has occurred yet. */
    private Piece lastCapturedPiece;
    /** Registered status listeners notified on turn and state changes. */
    private final List<StatusListener> statusListeners = new ArrayList<>();
    /** Registered capture listeners notified when an opponent piece is captured. */
    private final List<CaptureListener> captureListeners = new ArrayList<>();
    /** Registered presenters for checkmate and stalemate. */
    private final List<GameEndListener> gameEndListeners = new ArrayList<>();
    /** Selects a promotion piece before the move changes the board. */
    private Function<Color, Character> promotionChooser;
    /** Current participant mode (Player vs Player or Player vs AI). */
    private GameMode gameMode = GameMode.PLAYER_VS_PLAYER;
    /** Active AI difficulty preset. */
    private AIDifficulty aiDifficulty = AIDifficulty.INTERMEDIATE;
    /** Active AI decision engine. */
    private ChessAI aiEngine = new MinimaxAI(AIDifficulty.INTERMEDIATE);
    /** Whether a background AI worker is currently computing a move. */
    private boolean aiThinking;
    /** Current index into {@link #AI_THINKING_FRAMES}. */
    private int thinkingFrameIndex = AI_THINKING_FRAMES.length - 1;
    /** Running background AI worker, or null when idle. */
    private AITask activeAiTask;
    /** Monotonic session counter used to ignore stale AI completions. */
    private long aiSessionGeneration;
    /** Repeating EDT timer animating the AI thinking status indicator. */
    private Timer thinkingTimer;

    /**
     * Connects an existing board and view without resetting the supplied position.
     *
     * @param board board model, including any existing pieces
     * @param boardPanel view to synchronize with the board
     * @throws IllegalArgumentException if either argument is null
     * @throws IllegalStateException if called outside the EDT
     */
    public GUIController(Board board, BoardPanel boardPanel) {
        requireEventDispatchThread();
        if (board == null || boardPanel == null) {
            throw new IllegalArgumentException("Board and board panel must not be null.");
        }
        this.board = board;
        this.boardPanel = boardPanel;
        this.promotionChooser = color -> PromotionDialog.choose(boardPanel, color);
        this.mouseHandler = new BoardMouseHandler(this);
        refreshBoard();
    }

    /**
     * Initializes all 32 starting pieces, resets the turn to White, and clears stale selections.
     * Existing pieces and captures are reset through {@link Board#initialize()}.
     *
     * @throws IllegalStateException if called outside the EDT
     */
    public void startNewGame() {
        requireEventDispatchThread();
        cancelPendingAi();
        cancelSelection();
        board.initialize();
        currentTurn = Color.WHITE;
        gameOutcome = GameOutcome.ONGOING;
        lastCapturedPiece = null;
        boardPanel.clearHighlights();
        refreshBoard();
        clearHistory();
        notifyStatusListeners();
        scheduleAiTurnIfNeeded();
    }

    /**
     * Displays a replacement board without changing its pieces or moved flags.
     * Resets active turn to White and clears previous capture history.
     *
     * @param board replacement board model
     * @throws IllegalArgumentException if the replacement is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void setBoard(Board board) {
        requireEventDispatchThread();
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null.");
        }
        cancelPendingAi();
        cancelSelection();
        this.board = board;
        this.currentTurn = Color.WHITE;
        this.gameOutcome = GameOutcome.ONGOING;
        this.lastCapturedPiece = null;
        boardPanel.clearHighlights();
        refreshBoard();
        clearHistory();
        notifyStatusListeners();
        scheduleAiTurnIfNeeded();
    }

    /**
     * Synchronizes the visual board after a model change made on the EDT.
     *
     * @throws IllegalStateException if called outside the EDT
     */
    public void refreshBoard() {
        requireEventDispatchThread();
        cancelSelection();
        if (boardPanel.getBoard() != board) {
            boardPanel.setBoard(board);
        } else {
            boardPanel.updateFromBoard();
        }
        notifyStatusListeners();
    }

    /**
     * Selects a piece, switches selection to another friendly piece, deselects on repeat click,
     * or attempts a move from the current selection.
     *
     * @param target clicked square, or null for the board margin
     * @throws IllegalStateException if called outside the EDT
     */
    public void clickSquare(Position target) {
        requireEventDispatchThread();
        if (isGameOver() || aiThinking || gameMode.isAiTurn(currentTurn)) {
            cancelSelection();
            return;
        }
        if (selected != null) {
            if (target != null && target.isOnBoard()) {
                Piece pieceAtTarget = board.getPiece(target);
                if (pieceAtTarget != null && pieceAtTarget.getColor() == currentTurn) {
                    if (target.equals(selected)) {
                        cancelSelection();
                    } else {
                        selectSquare(target);
                    }
                    return;
                }
            }
            movePiece(selected, target);
        } else {
            selectSquare(target);
        }
    }

    /**
     * Selects an occupied square matching the active player's turn and updates visual selection.
     *
     * <p>If target is null, off the board, unoccupied, or contains a piece belonging to the
     * opponent, any existing selection and highlights are cleared. While in check,
     * only a piece with a legal reply can be selected.</p>
     *
     * @param target source square, or null to clear selection
     * @throws IllegalStateException if called outside the EDT
     */
    public void selectSquare(Position target) {
        requireEventDispatchThread();
        boardPanel.clearHighlights();
        if (isGameOver() || aiThinking || gameMode.isAiTurn(currentTurn)) {
            selected = null;
            return;
        }
        if (target != null && target.isOnBoard()) {
            Piece piece = board.getPiece(target);
            if (piece != null && piece.getColor() == currentTurn) {
                List<Position> replies = legalDestinations(target);
                if (replies.isEmpty() && board.isCheck(currentTurn)) {
                    selected = null;
                    return;
                }
                selected = target;
                boardPanel.getSquarePanel(selected).setSelected(true);
                boardPanel.showMoveHints(replies);
                return;
            }
        }
        selected = null;
    }

    /** Returns the ordinary and special moves available through either mouse gesture.
     * @param from source square
     * @return legal destinations for the current player
     */
    private List<Position> legalDestinations(Position from) {
        List<Position> moves = board.getLegalMoves(from, currentTurn);
        Piece piece = board.getPiece(from);
        if (piece != null && piece.getColor() == currentTurn) {
            addSpecialDestinations(from, piece, moves);
        }
        return moves;
    }

    /** Adds legal GUI special moves to a destination list.
     * @param from source square
     * @param piece active player's piece
     * @param moves destination list
     */
    private void addSpecialDestinations(Position from, Piece piece, List<Position> moves) {
        if (piece instanceof King && !piece.hasMoved()
                && from.equals(new Position(currentTurn == Color.WHITE ? 0 : 7, 4))) {
            for (boolean kingside : new boolean[]{true, false}) {
                GuiCastle castle = new GuiCastle(from, kingside);
                if (castle.isAvailable(board, currentTurn)) moves.add(castle.kingTo());
            }
        }
        if (!(piece instanceof Pawn pawn) || history.isEmpty()) return;
        HistoryEntry last = history.get(history.size() - 1);
        if (!last.piece().equals("Pawn") || !last.captured().isEmpty()) return;
        for (int offset : new int[]{-1, 1}) {
            int file = from.getColumn() + offset;
            Position adjacent = new Position(from.getRow(), file);
            Position to = new Position(from.getRow() + pawn.getForwardDirection(), file);
            if (!(board.getPiece(adjacent) instanceof Pawn other)
                    || other.getColor() == currentTurn || !board.isEmpty(to)) continue;
            Position start = new Position(other.getStartRow(), file);
            if (from.getRow() != start.getRow() + 2 * other.getForwardDirection()
                    || !last.side().equals(other.getColor().name())
                    || !last.from().equals(start.toString()) || !last.to().equals(adjacent.toString())) continue;
            // An en passant capture can uncover a rook line through both pawns.
            board.setPiece(adjacent, null);
            try {
                if (!board.wouldExposeKing(from, to, currentTurn)) moves.add(to);
            } finally {
                board.setPiece(adjacent, other);
            }
        }
    }

    /**
     * Cancels selection and any pending mouse gesture without changing the model.
     *
     * @throws IllegalStateException if called outside the EDT
     */
    public void cancelSelection() {
        requireEventDispatchThread();
        mouseHandler.cancel();
        selectSquare(null);
    }

    /**
     * Returns the currently selected square coordinate, or null if no square is selected.
     *
     * @return currently selected Position, or null
     */
    public Position getSelected() {
        return selected;
    }

    /**
     * Returns an unmodifiable list of legal destination coordinates for the currently selected piece.
     *
     * <p>If no piece is selected, or if the selected piece has no legal moves, returns an empty list.</p>
     *
     * @return unmodifiable list of legal destination Positions for the selected piece
     */
    public List<Position> getLegalMovesForSelected() {
        if (selected == null || isGameOver() || aiThinking) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(legalDestinations(selected));
    }

    /**
     * Checks whether the specified target coordinate is a legal move for the currently selected piece.
     *
     * @param target the target board coordinate to check
     * @return true if a piece is selected and target is in its legal moves; false otherwise
     */
    public boolean isLegalMoveForSelected(Position target) {
        if (isGameOver() || aiThinking || selected == null || target == null || !target.isOnBoard()) {
            return false;
        }
        return legalDestinations(selected).contains(target);
    }

    /**
     * Returns the active model. Callers must mutate it only on the EDT and
     * then call {@link #refreshBoard()} to synchronize the view.
     *
     * @return active board model
     */
    public Board getBoard() {
        return board;
    }

    /**
     * Returns the associated Swing view.
     *
     * @return board view; any changes to it must occur on the EDT
     */
    public BoardPanel getBoardPanel() {
        return boardPanel;
    }

    /**
     * Configures the selector used when a pawn reaches its promotion rank.
     * The selector returns Q, R, B or N, or null to cancel the move.
     * @param chooser selection callback, invoked on the EDT
     * @throws IllegalArgumentException if chooser is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void setPromotionChooser(Function<Color, Character> chooser) {
        requireEventDispatchThread();
        if (chooser == null) throw new IllegalArgumentException("Promotion chooser must not be null.");
        promotionChooser = chooser;
    }

    /**
     * Returns the active player whose turn it is to move.
     *
     * @return current active turn Color (WHITE or BLACK)
     */
    public Color getCurrentTurn() {
        return currentTurn;
    }

    /**
     * Sets the active player turn directly.
     *
     * @param turn the player Color whose turn it should be; must not be null
     * @throws IllegalArgumentException if turn is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void setCurrentTurn(Color turn) {
        requireEventDispatchThread();
        if (turn == null) {
            throw new IllegalArgumentException("Turn color cannot be null.");
        }
        cancelPendingAi();
        cancelSelection();
        this.currentTurn = turn;
        notifyStatusListeners();
        scheduleAiTurnIfNeeded();
    }

    /**
     * Toggles the active player turn between White and Black and notifies status listeners.
     *
     * @throws IllegalStateException if called outside the EDT
     */
    public void switchTurn() {
        requireEventDispatchThread();
        cancelPendingAi();
        cancelSelection();
        this.currentTurn = (currentTurn == Color.WHITE) ? Color.BLACK : Color.WHITE;
        notifyStatusListeners();
        scheduleAiTurnIfNeeded();
    }

    /**
     * Returns a standardized turn status string ("White's Turn" or "Black's Turn").
     *
     * @return turn status string
     */
    public String getTurnStatusText() {
        return (currentTurn == Color.WHITE) ? "White's Turn" : "Black's Turn";
    }

    /**
     * Returns the current status bar message.
     *
     * @return status message representing active turn, AI thinking state, check, or completed game
     */
    public String getStatusMessage() {
        if (gameOutcome == GameOutcome.CHECKMATE) {
            return "Checkmate! " + (getWinner() == Color.WHITE ? "White" : "Black")
                    + " wins by checkmate!";
        }
        if (gameOutcome == GameOutcome.STALEMATE) return "Stalemate! Draw!";
        String turnOrThinking = aiThinking
                ? AI_THINKING_FRAMES[thinkingFrameIndex]
                : getTurnStatusText();
        if (board.isCheck(currentTurn)) {
            String color = currentTurn == Color.WHITE ? "White" : "Black";
            return "Check! " + color + " King is under attack! " + turnOrThinking;
        }
        return turnOrThinking;
    }

    /**
     * Retrieves the piece captured in the most recent move, if any.
     *
     * @return the last captured {@link Piece}, or null if none
     */
    public Piece getLastCapturedPiece() {
        return lastCapturedPiece;
    }

    /**
     * Reports whether the current game has finished.
     *
     * @return true after checkmate or stalemate until a new session begins
     */
    public boolean isGameOver() {
        return gameOutcome != GameOutcome.ONGOING;
    }

    /**
     * Returns the current game result without changing the board.
     *
     * @return ongoing, checkmate, or stalemate
     */
    public GameOutcome getGameOutcome() {
        return gameOutcome;
    }

    /**
     * Returns the winning player after checkmate.
     *
     * @return winning side on checkmate, or null for other outcomes
     */
    public Color getWinner() {
        if (gameOutcome != GameOutcome.CHECKMATE) return null;
        return currentTurn == Color.WHITE ? Color.BLACK : Color.WHITE;
    }

    /**
     * Registers a callback for a move that ends the game.
     * @param listener callback on the Swing event dispatch thread
     * @throws NullPointerException if listener is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void addGameEndListener(GameEndListener listener) {
        requireEventDispatchThread();
        if (listener == null) throw new NullPointerException("Game end listener is required.");
        if (!gameEndListeners.contains(listener)) gameEndListeners.add(listener);
    }

    /**
     * Removes an endgame callback.
     * @param listener callback to unregister
     * @throws IllegalStateException if called outside the EDT
     */
    public void removeGameEndListener(GameEndListener listener) {
        requireEventDispatchThread();
        gameEndListeners.remove(listener);
    }

    /**
     * Returns the currently active game mode.
     *
     * @return current {@link GameMode}
     */
    public GameMode getGameMode() {
        return gameMode;
    }

    /**
     * Sets the active gameplay participant mode and starts an AI move immediately
     * if the current turn belongs to the computer.
     *
     * @param mode target {@link GameMode}; must not be null
     * @throws IllegalArgumentException if {@code mode} is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void setGameMode(GameMode mode) {
        requireEventDispatchThread();
        if (mode == null) {
            throw new IllegalArgumentException("Game mode must not be null.");
        }
        cancelPendingAi();
        cancelSelection();
        this.gameMode = mode;
        notifyHistoryListeners();
        notifyStatusListeners();
        scheduleAiTurnIfNeeded();
    }

    /**
     * Returns the currently configured AI difficulty preset.
     *
     * @return active {@link AIDifficulty}
     */
    public AIDifficulty getAiDifficulty() {
        return aiDifficulty;
    }

    /**
     * Updates the AI search difficulty preset and rebuilds the active {@link MinimaxAI} engine.
     *
     * @param difficulty target {@link AIDifficulty}; must not be null
     * @throws IllegalArgumentException if {@code difficulty} is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void setAiDifficulty(AIDifficulty difficulty) {
        requireEventDispatchThread();
        if (difficulty == null) {
            throw new IllegalArgumentException("AI difficulty must not be null.");
        }
        boolean wasThinking = aiThinking;
        cancelPendingAi();
        this.aiDifficulty = difficulty;
        this.aiEngine = new MinimaxAI(difficulty);
        if (wasThinking) {
            scheduleAiTurnIfNeeded();
        }
    }

    /**
     * Replaces the active AI strategy engine directly.
     *
     * @param engine non-null {@link ChessAI} engine implementation
     * @throws IllegalArgumentException if {@code engine} is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void setAiEngine(ChessAI engine) {
        requireEventDispatchThread();
        if (engine == null) {
            throw new IllegalArgumentException("AI engine must not be null.");
        }
        this.aiEngine = engine;
    }

    /**
     * Reports whether the computer opponent is currently searching on a background thread.
     *
     * @return true while an {@link AITask} search is active
     */
    public boolean isAiThinking() {
        return aiThinking;
    }

    /**
     * Cancels any in-flight background AI computation and stops its status timer cleanly.
     *
     * @throws IllegalStateException if called outside the EDT
     */
    public void cancelPendingAi() {
        requireEventDispatchThread();
        aiSessionGeneration++;
        stopThinkingState();
    }

    /**
     * Stops the thinking animation timer and cancels the active {@link AITask}, if any.
     */
    private void stopThinkingState() {
        aiThinking = false;
        thinkingFrameIndex = AI_THINKING_FRAMES.length - 1;
        if (thinkingTimer != null) {
            thinkingTimer.stop();
        }
        if (activeAiTask != null) {
            activeAiTask.cancel(true);
            activeAiTask = null;
        }
    }

    /**
     * Captures and removes the piece currently occupying the specified position.
     *
     * <p>Removes the piece from the underlying {@link Board} model, clears its icon
     * immediately from the display, records the capture, and notifies capture listeners.</p>
     *
     * @param target position of the piece to capture
     * @return the captured {@link Piece}, or null if the square was unoccupied
     * @throws IllegalArgumentException if target is null or off-board
     * @throws IllegalStateException if called outside the EDT
     */
    public Piece capturePiece(Position target) {
        requireEventDispatchThread();
        if (isGameOver() || aiThinking) return null;
        if (target == null || !target.isOnBoard()) {
            throw new IllegalArgumentException("Target position must be on the board: " + target);
        }
        Piece targetPiece = board.getPiece(target);
        if (targetPiece == null) {
            return null;
        }
        // A direct capture is not a recorded move, so older undo records
        // cannot safely be replayed against the changed board.
        undoEntries.clear();
        board.recordCapture(targetPiece);
        board.setPiece(target, null);
        this.lastCapturedPiece = targetPiece;
        boardPanel.updateSquare(target);
        notifyHistoryListeners();
        notifyStatusListeners();
        notifyCaptureListeners(targetPiece, target);
        return targetPiece;
    }

    /**
     * Moves a piece to a legal destination for the current player.
     *
     * <p>Same-square moves, empty sources, off-board coordinates, and friendly captures are
     * rejected without modifying the board or throwing exceptions, allowing mouse gestures
     * to cancel cleanly. If the destination square contains an opponent piece, the captured piece
     * is removed from the board model, its icon is cleared immediately from the display, and
     * capture listeners are notified. Upon a successful move or capture, the active turn switches
     * and status listeners are notified.</p>
     *
     * @param from source coordinate containing the piece to move
     * @param to destination target coordinate
     * @return true if the move was executed; false if rejected
     * @throws IllegalStateException if called outside the EDT
     */
    public boolean movePiece(Position from, Position to) {
        requireEventDispatchThread();
        cancelSelection();
        if (isGameOver() || aiThinking || gameMode.isAiTurn(currentTurn)) {
            notifyStatusListeners();
            return false;
        }
        if (movePieceInternal(from, to, '\0')) {
            scheduleAiTurnIfNeeded();
            return true;
        }
        return false;
    }

    /**
     * Applies a validated move for the active turn, including optional Pawn promotion,
     * updates history and captures, toggles the turn, and evaluates checkmate/stalemate completion.
     *
     * @param from source square coordinate
     * @param to destination target coordinate
     * @param promotionPiece promotion piece code ({@code Q}, {@code R}, {@code B}, {@code N}),
     *                       or {@code '\0'} for standard moves
     * @return true if the move was legal and executed; false otherwise
     */
    private boolean movePieceInternal(Position from, Position to, char promotionPiece) {
        if (from == null || to == null || !from.isOnBoard() || !to.isOnBoard()
                || from.equals(to)) {
            notifyStatusListeners("Illegal move. " + getStatusMessage());
            return false;
        }
        if (!legalDestinations(from).contains(to)) {
            notifyStatusListeners("Illegal move. " + getStatusMessage());
            return false;
        }
        Piece moving = board.getPiece(from);
        char promotion = promotionPiece == '\0' ? '\0' : Character.toUpperCase(promotionPiece);
        boolean isPromotion = moving instanceof Pawn pawn && to.getRow() == pawn.getPromotionRow();
        if (promotion != '\0' && (!isPromotion || !isValidPromotionCode(promotion))) {
            notifyStatusListeners("Illegal move. " + getStatusMessage());
            return false;
        }
        if (isPromotion && promotion == '\0') {
            Board originalBoard = board;
            Color originalTurn = currentTurn;
            GameMode originalMode = gameMode;
            Character selection = promotionChooser.apply(moving.getColor());
            if (selection == null || "QRBN".indexOf(selection) < 0) return false;
            // A modal dialog can process other events while it is open.
            if (board != originalBoard || currentTurn != originalTurn || isGameOver()
                    || gameMode != originalMode || aiThinking || gameMode.isAiTurn(currentTurn)
                    || board.getPiece(from) != moving || !legalDestinations(from).contains(to)) {
                return false;
            }
            promotion = selection;
        }
        boolean movedBefore = moving.hasMoved();
        Color turnBefore = currentTurn;
        Piece previousCapture = lastCapturedPiece;
        GuiCastle castle = null;
        Piece captured;
        if (moving instanceof King && Math.abs(to.getColumn() - from.getColumn()) == 2) {
            castle = new GuiCastle(from, to.getColumn() == 6);
            if (!castle.execute(board, currentTurn)) return false;
            captured = null;
        } else if (moving instanceof Pawn && from.getColumn() != to.getColumn() && board.isEmpty(to)) {
            Position victim = new Position(from.getRow(), to.getColumn());
            captured = board.getPiece(victim);
            board.recordCapture(captured);
            board.setPiece(victim, null);
            board.movePiece(from, to);
        } else {
            captured = board.movePiece(from, to);
        }
        Piece promoted = null;
        if (promotion != '\0') {
            promoted = ((Pawn) moving).createPromotionPiece(promotion);
            promoted.move(to);
            board.setPiece(to, promoted);
        }
        undoEntries.push(new UndoEntry(from, to, moving, captured, movedBefore,
                turnBefore, previousCapture, promoted, castle));
        this.lastCapturedPiece = captured;

        boardPanel.clearHighlights();
        refreshBoard();

        history.add(new HistoryEntry(history.size() + 1, moving.getColor().toString(),
                moving.getClass().getSimpleName(), from.toString(), to.toString(),
                captured == null ? "" : captured.getColor() + " " + captured.getClass().getSimpleName(),
                board.isCheck(currentTurn == Color.WHITE ? Color.BLACK : Color.WHITE), promotion));
        notifyHistoryListeners();

        if (captured != null) {
            notifyCaptureListeners(captured, captured.getPosition());
        }

        cancelSelection();
        this.currentTurn = (currentTurn == Color.WHITE) ? Color.BLACK : Color.WHITE;
        notifyStatusListeners();
        completeMoveIfGameOver();
        return true;
    }

    /**
     * Checks whether the supplied uppercase character identifies a supported promotion piece.
     *
     * @param code uppercase promotion character
     * @return true for Q, R, B, or N
     */
    private static boolean isValidPromotionCode(char code) {
        return code == 'Q' || code == 'R' || code == 'B' || code == 'N';
    }

    /**
     * Alias for {@link #movePiece(Position, Position)} supporting alternative caller conventions.
     *
     * @param from starting square
     * @param to destination square
     * @return true if the move was executed; false if rejected
     * @throws IllegalStateException if called outside the EDT
     */
    public boolean executeMove(Position from, Position to) {
        return movePiece(from, to);
    }

    /**
     * Adds a status listener to receive turn and status update notifications.
     *
     * @param listener listener to register; must not be null
     * @throws IllegalArgumentException if listener is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void addStatusListener(StatusListener listener) {
        requireEventDispatchThread();
        if (listener == null) {
            throw new IllegalArgumentException("Status listener must not be null.");
        }
        if (!statusListeners.contains(listener)) {
            statusListeners.add(listener);
        }
    }

    /**
     * Removes a previously registered status listener.
     *
     * @param listener listener to unregister
     * @throws IllegalStateException if called outside the EDT
     */
    public void removeStatusListener(StatusListener listener) {
        requireEventDispatchThread();
        statusListeners.remove(listener);
    }

    /**
     * Adds a capture listener to receive notifications when pieces are captured.
     *
     * @param listener listener to register; must not be null
     * @throws IllegalArgumentException if listener is null
     * @throws IllegalStateException if called outside the EDT
     */
    public void addCaptureListener(CaptureListener listener) {
        requireEventDispatchThread();
        if (listener == null) {
            throw new IllegalArgumentException("Capture listener must not be null.");
        }
        if (!captureListeners.contains(listener)) {
            captureListeners.add(listener);
        }
    }

    /**
     * Removes a previously registered capture listener.
     *
     * @param listener listener to unregister
     * @throws IllegalStateException if called outside the EDT
     */
    public void removeCaptureListener(CaptureListener listener) {
        requireEventDispatchThread();
        captureListeners.remove(listener);
    }

    /**
     * Reports whether a recorded move can currently be undone.
     * @return true if an undo record is available
     * @throws IllegalStateException if called outside the EDT
     */
    public boolean canUndo() {
        requireEventDispatchThread();
        return !isGameOver() && !aiThinking && !undoEntries.isEmpty();
    }

    /**
     * Reverses the last successful GUI move and notifies the view and history.
     * In Player vs AI mode, reverses through the AI's reply back to the human player's turn
     * when a prior human move is available.
     *
     * @return true if at least one move was undone
     * @throws IllegalStateException if called off the EDT or board state changed externally
     */
    public boolean undoLastMove() {
        requireEventDispatchThread();
        if (isGameOver() || aiThinking || undoEntries.isEmpty()) return false;
        undoSingleEntry();
        while (gameMode.isAiTurn(currentTurn) && !undoEntries.isEmpty()) {
            undoSingleEntry();
        }
        cancelSelection();
        refreshBoard();
        notifyHistoryListeners();
        notifyStatusListeners();
        scheduleAiTurnIfNeeded();
        return true;
    }

    /**
     * Reverts the top entry from {@link #undoEntries} onto the board and history models.
     */
    private void undoSingleEntry() {
        UndoEntry entry = undoEntries.peek();
        if (entry.promoted() != null) {
            validatePromotedUndoPreconditions(entry);
            try {
                board.setPiece(entry.to(), entry.moving());
                board.undoMove(entry.from(), entry.to(), entry.moving(),
                        entry.captured(), entry.movedBefore());
            } catch (RuntimeException failure) {
                board.setPiece(entry.to(), entry.promoted());
                throw failure;
            }
        } else {
            board.undoMove(entry.from(), entry.to(), entry.moving(),
                    entry.captured(), entry.movedBefore());
        }
        if (entry.castle() != null) entry.castle().undoRook(board);
        if (entry.captured() != null && !entry.captured().getPosition().equals(entry.to())) {
            // Board.undoMove restored the capture on the destination; en passant uses the adjacent file.
            board.setPiece(entry.to(), null);
            board.setPiece(entry.captured().getPosition(), entry.captured());
        }
        undoEntries.pop();
        history.remove(history.size() - 1);
        currentTurn = entry.turnBefore();
        lastCapturedPiece = entry.lastCapturedBefore();
    }

    /**
     * Verifies all board and capture-list preconditions for undoing a promoted move
     * before mutating any square on {@link #board}.
     *
     * @param entry undo record containing a non-null promoted replacement piece
     * @throws IllegalStateException if the board or capture history no longer matches the move
     */
    private void validatePromotedUndoPreconditions(UndoEntry entry) {
        List<Piece> captured = board.getCapturedPieces();
        if (entry.from() == null || entry.to() == null || entry.moving() == null
                || !entry.from().isOnBoard() || !entry.to().isOnBoard()
                || entry.from().equals(entry.to())
                || board.getPiece(entry.from()) != null
                || board.getPiece(entry.to()) != entry.promoted()
                || (entry.captured() != null
                && (captured.isEmpty() || captured.get(captured.size() - 1) != entry.captured()))) {
            throw new IllegalStateException("Board no longer matches the move to undo");
        }
    }

    /**
     * Restores a validated saved game including board, turn, captures and history.
     * Clears undo records from the prior session so stale moves cannot be replayed.
     * Loading does not notify capture listeners or declare a winner.
     *
     * @param restoredBoard board reconstructed from a file
     * @param restoredTurn next player turn
     * @param restoredHistory chronological move records
     * @throws IllegalArgumentException if data is missing or invalid
     * @throws IllegalStateException if called off the Swing event dispatch thread
     */
    public void restoreSession(Board restoredBoard, Color restoredTurn,
                               List<HistoryEntry> restoredHistory) {
        requireEventDispatchThread();
        if (restoredBoard == null || restoredTurn == null || restoredHistory == null) {
            throw new IllegalArgumentException("Restored board, turn and history are required.");
        }
        List<HistoryEntry> restored = List.copyOf(restoredHistory);
        for (int i = 0; i < restored.size(); i++) {
            if (restored.get(i).number() != i + 1) {
                throw new IllegalArgumentException("Restored history numbering is invalid.");
            }
        }
        cancelPendingAi();
        cancelSelection();
        undoEntries.clear();
        this.board = restoredBoard;
        this.currentTurn = restoredTurn;
        List<Piece> captured = restoredBoard.getCapturedPieces();
        this.lastCapturedPiece = captured.isEmpty() ? null : captured.get(captured.size() - 1);
        history.clear();
        history.addAll(restored);
        this.gameOutcome = determineOutcome();
        boardPanel.clearHighlights();
        refreshBoard();
        // Dev 2's frame observer updates history, captured rack and Undo button together.
        notifyHistoryListeners();
        notifyStatusListeners();
        scheduleAiTurnIfNeeded();
    }

    /**
     * Returns a snapshot that cannot change with future moves.
     * @return immutable chronological move history
     */
    public List<HistoryEntry> getHistory() {
        requireEventDispatchThread();
        return List.copyOf(history);
    }

    /**
     * Registers a history observer and supplies its initial snapshot.
     * @param listener observer; must not be null
     */
    public void addHistoryListener(HistoryListener listener) {
        requireEventDispatchThread();
        if (listener == null) throw new IllegalArgumentException("History listener must not be null.");
        if (!historyListeners.contains(listener)) {
            historyListeners.add(listener);
            listener.onHistoryChanged(getHistory());
        }
    }

    /**
     * Unregisters a history observer.
     * @param listener observer to remove
     */
    public void removeHistoryListener(HistoryListener listener) {
        requireEventDispatchThread();
        historyListeners.remove(listener);
    }

    /**
     * Determines the end state without changing the current model or history.
     * @return ongoing, checkmate, or stalemate
     */
    private GameOutcome determineOutcome() {
        boolean mate = board.isCheckmate(currentTurn);
        if (!mate && !board.isStalemate(currentTurn)) return GameOutcome.ONGOING;
        List<Position> replies = new ArrayList<>();
        for (Piece piece : board.getPieces(currentTurn)) {
            addSpecialDestinations(piece.getPosition(), piece, replies);
            if (!replies.isEmpty()) return GameOutcome.ONGOING;
        }
        return mate ? GameOutcome.CHECKMATE : GameOutcome.STALEMATE;
    }

    /**
     * Evaluates a completed move, updates notation and locks the finished game.
     * Invokes modal presenters only after history and status observers have updated.
     */
    private void completeMoveIfGameOver() {
        GameOutcome result = determineOutcome();
        if (result == GameOutcome.ONGOING) return;
        gameOutcome = result;
        if (result == GameOutcome.CHECKMATE && !history.isEmpty()) {
            int index = history.size() - 1;
            HistoryEntry last = history.get(index);
            String mateDestination = last.to().replaceFirst("[+#]+$", "") + "#";
            history.set(index, new HistoryEntry(last.number(), last.side(), last.piece(),
                    last.from(), mateDestination, last.captured(), false, last.promotion()));
        }
        notifyHistoryListeners(); // update move notation and disable Undo
        notifyStatusListeners();
        Color winner = getWinner();
        for (GameEndListener listener : List.copyOf(gameEndListeners)) {
            listener.onGameEnded(result, winner);
        }
    }

    /**
     * Launches an asynchronous {@link AITask} when the game is ongoing and the active turn
     * belongs to the computer opponent.
     */
    private void scheduleAiTurnIfNeeded() {
        if (isGameOver() || !gameMode.isAiTurn(currentTurn) || aiThinking) {
            return;
        }
        final Color aiColor = currentTurn;
        final long generation = ++aiSessionGeneration;
        aiThinking = true;
        thinkingFrameIndex = AI_THINKING_FRAMES.length - 1;
        cancelSelection();
        notifyHistoryListeners();
        notifyStatusListeners();
        startThinkingAnimation(generation);

        AITask task = new AITask(board, aiColor, aiEngine,
                chosenMove -> onAiMoveComputed(generation, aiColor, chosenMove),
                error -> onAiMoveFailed(generation));
        activeAiTask = task;
        task.execute();
    }

    /**
     * Starts or restarts the repeating EDT animation timer for the AI status message.
     *
     * @param generation session generation token bound to the active search
     */
    private void startThinkingAnimation(long generation) {
        if (thinkingTimer != null) {
            thinkingTimer.stop();
        }
        thinkingTimer = new Timer(AI_THINKING_TICK_MS, event -> {
            if (!aiThinking || generation != aiSessionGeneration) {
                ((Timer) event.getSource()).stop();
                return;
            }
            thinkingFrameIndex = (thinkingFrameIndex + 1) % AI_THINKING_FRAMES.length;
            notifyStatusListeners();
        });
        thinkingTimer.setRepeats(true);
        thinkingTimer.start();
    }

    /**
     * Executes the AI move on the EDT once background computation succeeds,
     * ignoring stale results from cancelled sessions.
     *
     * @param generation session generation token captured when search launched
     * @param aiColor side the AI was computing for
     * @param chosenMove legal move selected by the AI, or null if none exists
     */
    private void onAiMoveComputed(long generation, Color aiColor, Move chosenMove) {
        requireEventDispatchThread();
        if (generation != aiSessionGeneration) {
            return;
        }
        stopThinkingState();
        if (isGameOver() || !gameMode.isAiTurn(currentTurn) || currentTurn != aiColor
                || chosenMove == null || chosenMove.getFrom() == null || chosenMove.getTo() == null) {
            notifyHistoryListeners();
            notifyStatusListeners();
            return;
        }
        char promo = chosenMove.getPromotionPiece();
        Piece moving = board.getPiece(chosenMove.getFrom());
        if (promo == '\0' && moving instanceof Pawn pawn
                && chosenMove.getTo().getRow() == pawn.getPromotionRow()) {
            promo = 'Q';
        }
        movePieceInternal(chosenMove.getFrom(), chosenMove.getTo(), promo);
        notifyHistoryListeners();
    }

    /**
     * Cleans up thinking UI state if a background AI worker throws an unexpected error.
     *
     * @param generation session generation token captured when search launched
     */
    private void onAiMoveFailed(long generation) {
        requireEventDispatchThread();
        if (generation != aiSessionGeneration) {
            return;
        }
        stopThinkingState();
        notifyHistoryListeners();
        notifyStatusListeners();
    }

    /** Clears stale history when a new board session starts. */
    private void clearHistory() {
        undoEntries.clear();
        history.clear();
        notifyHistoryListeners();
    }

    /** Publishes a stable snapshot before capture handlers may exit the application. */
    private void notifyHistoryListeners() {
        List<HistoryEntry> snapshot = getHistory();
        for (HistoryListener listener : List.copyOf(historyListeners)) {
            listener.onHistoryChanged(snapshot);
        }
    }

    /**
     * Broadcasts the current status message to all registered status listeners.
     */
    private void notifyStatusListeners() {
        notifyStatusListeners(getStatusMessage());
    }

    /**
     * Sends feedback to the status bar.
     *
     * @param message text to display
     */
    private void notifyStatusListeners(String message) {
        for (StatusListener listener : statusListeners) {
            listener.onStatusChanged(message);
        }
    }

    /**
     * Broadcasts a piece capture event to all registered capture listeners.
     *
     * @param captured the captured piece
     * @param targetPosition position where the capture occurred
     */
    private void notifyCaptureListeners(Piece captured, Position targetPosition) {
        for (CaptureListener listener : captureListeners) {
            listener.onPieceCaptured(captured, targetPosition);
        }
    }

    /**
     * Rejects calls that could mutate Swing components from another thread.
     *
     * @throws IllegalStateException if the current thread is not the EDT
     */
    private static void requireEventDispatchThread() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("GUI controller updates must run on the Swing EDT.");
        }
    }
}
