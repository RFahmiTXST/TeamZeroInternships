package gui;

import ai.AIDifficulty;
import ai.GameMode;
import board.Board;
import gui.board.BoardPanel;
import gui.board.BoardSize;
import gui.board.CapturedPiecesPanel;
import gui.dialogs.SettingsDialog;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;

/**
 * Main application window for the Phase 2 Graphical User Interface (GUI).
 *
 * <p>Houses the 8x8 chessboard view, status bar, and menu bar. Configured with
 * standard window-closing behavior, adaptive minimum dimensions, and clean
 * {@link BorderLayout} separation between visual panels.</p>
 *
 * @author Dev 1 (Rayed)
 */
public final class ChessFrame extends JFrame {

    /** Generated serial version UID for Swing serialization compatibility. */
    private static final long serialVersionUID = 1L;

    /** Default application window title. */
    public static final String DEFAULT_TITLE = "Team Zero Chess - Phase 2 GUI";
    /** Minimum allowed window width in pixels. */
    public static final int MIN_WIDTH = 680;
    /** Minimum allowed window height in pixels. */
    public static final int MIN_HEIGHT = 720;

    /** Mediates the active board model and its Swing view. */
    private transient final GUIController controller;
    /** The central visual board panel component. */
    private final BoardPanel boardPanel;
    /** The status label displayed in the southern footer panel. */
    private final JLabel statusLabel;
    /** Sidebar showing completed moves. */
    private final HistoryPanel historyPanel;
    /** Displays captured pieces alongside the move history. */
    private final CapturedPiecesPanel capturedPanel;
    /** Reverses the latest move. */
    private final JButton undoButton;
    /** The toolbar settings button. */
    private final JButton settingsButton;
    /** Cached customization settings dialog. */
    private SettingsDialog settingsDialog;

    /**
     * Constructs a new ChessFrame with a fresh, initialized standard chess board.
     *
     * @throws IllegalStateException if constructed outside the Swing EDT
     */
    public ChessFrame() {
        this(new Board());
        controller.startNewGame();
    }

    /**
     * Constructs a new ChessFrame with the specified Board model.
     *
     * @param board the domain Board model to display; must not be null
     * @throws IllegalArgumentException if the board is null
     * @throws IllegalStateException if constructed outside the Swing EDT
     */
    public ChessFrame(Board board) {
        super(DEFAULT_TITLE);
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("ChessFrame must be constructed on the Swing EDT.");
        }
        if (board == null) {
            throw new IllegalArgumentException("Board model must not be null.");
        }
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(MIN_WIDTH + HistoryPanel.PANEL_WIDTH, MIN_HEIGHT));
        setPreferredSize(new Dimension(740 + HistoryPanel.PANEL_WIDTH, 780));
        setLayout(new BorderLayout());

        // North: Top toolbar with gear customization button
        JPanel topToolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        topToolbar.setBackground(new Color(32, 34, 38));
        this.settingsButton = new JButton("⚙ Settings");
        settingsButton.setFocusable(false);
        settingsButton.setToolTipText("Open Customization Settings (Ctrl+,)");
        settingsButton.setFont(new Font("SansSerif", Font.PLAIN, 12));
        settingsButton.addActionListener(e -> openSettingsDialog());
        topToolbar.add(settingsButton);
        add(topToolbar, BorderLayout.NORTH);

        // Center: Chessboard panel
        this.boardPanel = new BoardPanel(board);
        this.controller = new GUIController(board, boardPanel);
        // Phase 3 M2: King captures are prohibited. Endgame dialog follows checkmate/stalemate.
        add(boardPanel, BorderLayout.CENTER);
        historyPanel = new HistoryPanel();
        capturedPanel = new CapturedPiecesPanel();
        undoButton = new JButton("Undo");
        undoButton.addActionListener(event -> controller.undoLastMove());
        JPanel actions = new JPanel(new BorderLayout());
        actions.add(capturedPanel, BorderLayout.CENTER);
        actions.add(undoButton, BorderLayout.SOUTH);
        historyPanel.add(actions, BorderLayout.SOUTH);
        controller.addHistoryListener(entries -> {
            historyPanel.setHistory(entries);
            capturedPanel.refresh(controller.getBoard());
            undoButton.setEnabled(controller.canUndo());
        });
        controller.addCaptureListener((piece, position) -> capturedPanel.refresh(controller.getBoard()));
        add(historyPanel, BorderLayout.EAST);

        // South: Status bar panel
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(new Color(32, 34, 38));
        statusPanel.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));

        statusLabel = new JLabel(controller.getStatusMessage(), SwingConstants.LEFT);
        statusLabel.setForeground(new Color(220, 224, 230));
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        setStatusMessage(controller.getStatusMessage());
        statusPanel.add(statusLabel, BorderLayout.CENTER);

        add(statusPanel, BorderLayout.SOUTH);

        // Register controller status updates with the frame status bar
        controller.addStatusListener(this::setStatusMessage);
        new CheckmateHandler(this, controller);

        // Top: Menu bar skeleton
        setJMenuBar(createMenuBarSkeleton());

        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Creates an initial MenuBar skeleton for the window.
     *
     * @return configured JMenuBar
     */
    private JMenuBar createMenuBarSkeleton() {
        JMenuBar menuBar = new JMenuBar();
        GameMenuActions gameMenuActions = new GameMenuActions(this, controller);
        menuBar.add(gameMenuActions.createFileMenu());

        JMenu gameMenu = new JMenu("Game");
        gameMenu.add(gameMenuActions.createNewGameItem());
        gameMenu.addSeparator();

        ButtonGroup modeGroup = new ButtonGroup();
        for (GameMode mode : GameMode.values()) {
            JRadioButtonMenuItem modeItem = new JRadioButtonMenuItem(
                    mode.getDisplayName(), controller.getGameMode() == mode);
            modeItem.addActionListener(e -> controller.setGameMode(mode));
            modeGroup.add(modeItem);
            gameMenu.add(modeItem);
        }

        JMenu difficultyMenu = new JMenu("AI Difficulty");
        ButtonGroup difficultyGroup = new ButtonGroup();
        for (AIDifficulty difficulty : AIDifficulty.values()) {
            JRadioButtonMenuItem diffItem = new JRadioButtonMenuItem(
                    difficulty.getDisplayName(), controller.getAiDifficulty() == difficulty);
            diffItem.addActionListener(e -> controller.setAiDifficulty(difficulty));
            difficultyGroup.add(diffItem);
            difficultyMenu.add(diffItem);
        }
        gameMenu.add(difficultyMenu);
        gameMenu.addSeparator();

        JMenuItem settingsItem = new JMenuItem("Settings...");
        settingsItem.setMnemonic('S');
        settingsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        settingsItem.addActionListener(e -> openSettingsDialog());
        gameMenu.add(settingsItem);
        gameMenu.addSeparator();

        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));
        gameMenu.add(exitItem);
        menuBar.add(gameMenu);

        JMenu optionsMenu = new JMenu("Options");
        JMenuItem appearanceItem = new JMenuItem("Appearance & Settings...");
        appearanceItem.addActionListener(e -> openSettingsDialog());
        optionsMenu.add(appearanceItem);
        menuBar.add(optionsMenu);

        return menuBar;
    }

    /**
     * Cancels any running background AI worker before releasing window resources.
     */
    @Override
    public void dispose() {
        if (controller != null) {
            controller.cancelPendingAi();
        }
        super.dispose();
    }

    /**
     * Gets the domain Board model associated with this frame.
     *
     * @return the Board model
     */
    public Board getBoard() {
        return controller.getBoard();
    }

    /**
     * Returns the controller for board initialization and model-view updates.
     *
     * @return the GUI controller
     */
    public GUIController getController() {
        return controller;
    }

    /**
     * Gets the central BoardPanel component.
     *
     * @return the BoardPanel instance
     */
    public BoardPanel getBoardPanel() {
        return boardPanel;
    }

    /**
     * Returns the sidebar containing completed moves.
     * @return history panel
     */
    public HistoryPanel getHistoryPanel() { return historyPanel; }

    /**
     * Gets the footer status label component.
     *
     * @return the JLabel status label
     */
    public JLabel getStatusLabel() {
        return statusLabel;
    }

    /**
     * Updates the status bar message displayed at the bottom of the window.
     *
     * @param message text message to display
     */
    public void setStatusMessage(String message) {
        if (message != null) {
            statusLabel.setText(message);
            statusLabel.setFont(statusLabel.getFont().deriveFont(
                    controller.getBoard().isCheck(controller.getCurrentTurn()) ? Font.BOLD : Font.PLAIN));
        }
    }

    /**
     * Refreshes the board visual components from the domain model.
     *
     * @throws IllegalStateException if called outside the Swing EDT
     */
    public void refresh() {
        controller.refreshBoard();
    }

    /**
     * Gets the active player turn Color from the controller.
     *
     * @return current active player Color
     */
    public pieces.Color getCurrentTurn() {
        return controller.getCurrentTurn();
    }

    /**
     * Executes a move on the underlying board and view through the controller.
     *
     * @param from starting square
     * @param to destination square
     * @return true if the move was executed; false if rejected
     */
    public boolean movePiece(board.Position from, board.Position to) {
        return controller.movePiece(from, to);
    }

    /** Refreshes captured-piece icons after a change in piece appearance. */
    public void refreshCapturedPieces() {
        capturedPanel.refresh(controller.getBoard());
    }

    /**
     * Opens the customization settings dialog window centered over this frame.
     */
    public void openSettingsDialog() {
        if (settingsDialog == null || !settingsDialog.isDisplayable()) {
            settingsDialog = new SettingsDialog(this, boardPanel);
        }
        settingsDialog.setLocationRelativeTo(this);
        settingsDialog.setVisible(true);
    }

    /**
     * Gets the active SettingsDialog instance, creating one if not yet initialized.
     *
     * @return the SettingsDialog instance
     */
    public SettingsDialog getSettingsDialog() {
        if (settingsDialog == null) {
            settingsDialog = new SettingsDialog(this, boardPanel);
        }
        return settingsDialog;
    }

    /**
     * Gets the toolbar gear settings button.
     *
     * @return JButton settings button
     */
    public JButton getSettingsButton() {
        return settingsButton;
    }

    /**
     * Dynamically updates the window sizing and layout to accommodate a new BoardSize preset.
     *
     * @param size target BoardSize preset
     */
    public void applyBoardSize(BoardSize size) {
        if (size != null) {
            boardPanel.setBoardSize(size);
            int targetDim = size.getDimension();
            int frameW = Math.max(MIN_WIDTH, targetDim + 60) + HistoryPanel.PANEL_WIDTH;
            int frameH = Math.max(MIN_HEIGHT, targetDim + 120);
            setPreferredSize(new Dimension(frameW, frameH));
            pack();
            setLocationRelativeTo(null);
        }
    }
}

