package gui.board;

import board.Board;
import board.Position;
import pieces.King;
import pieces.Piece;
import pieces.Rook;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Renders the 8x8 chessboard grid with perimeter coordinate labels and square components.
 *
 * <p>Orchestrates 64 {@link SquarePanel} instances arranged in standard chess orientation:
 * White back rank at the bottom (rank 1), Black back rank at the top (rank 8), with files
 * A through H spanning left to right. Synchronizes piece placement directly with the
 * underlying {@link Board} domain model.</p>
 *
 * @author Dev 2 (Abid - Primary Owner) &amp; Dev 1 (Rayed - Architecture)
 */
public final class BoardPanel extends JPanel {

    /** Generated serial version UID for Swing serialization compatibility. */
    private static final long serialVersionUID = 1L;

    /** Number of rows and columns on the board. */
    public static final int BOARD_SIZE = 8;

    /** 2D matrix of square panels indexed by [row][column]. */
    private final SquarePanel[][] squarePanels;

    /** Panel holding the 8x8 squares. */
    private final JPanel gridContainer;

    /** Coordinate labels beside and below the grid. */
    private final JPanel rankLabels;
    /** File labels below the grid. */
    private final JPanel fileLabels;

    /** Space reserved for coordinate labels. */
    private static final int LABEL_SIZE = 24;
    /** Width of the grid's outer border. */
    private static final int GRID_BORDER = 2;

    /** The current domain board model. */
    private transient Board board;
    /** Timer clearing the temporary rook marker after castling. */
    private Timer castleTimer;

    /** Currently active visual board theme. */
    private BoardTheme currentTheme = BoardTheme.CLASSIC_WOOD;

    /** Currently active board size preset. */
    private BoardSize currentBoardSize = BoardSize.MEDIUM;

    /**
     * Constructs a BoardPanel initialized with the given Board model.
     *
     * @param board the domain Board model to display; must not be null
     */
    public BoardPanel(Board board) {
        super(null);
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null.");
        }
        this.board = board;
        this.squarePanels = new SquarePanel[BOARD_SIZE][BOARD_SIZE];

        setPreferredSize(new Dimension(688, 688));
        setBackground(new Color(40, 42, 48));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        gridContainer = new JPanel(new GridLayout(BOARD_SIZE, BOARD_SIZE, 0, 0));
        gridContainer.setBorder(BorderFactory.createLineBorder(new Color(50, 50, 55), 2));

        // Create the 64 squares.
        // Screen row 0 is rank 8 (row index 7), screen row 7 is rank 1 (row index 0).
        for (int screenRow = 0; screenRow < BOARD_SIZE; screenRow++) {
            int boardRow = (BOARD_SIZE - 1) - screenRow;
            for (int col = 0; col < BOARD_SIZE; col++) {
                Position pos = new Position(boardRow, col);
                SquarePanel square = new SquarePanel(pos);
                squarePanels[boardRow][col] = square;
                gridContainer.add(square);
            }
        }

        fileLabels = createFileLabelsPanel();
        rankLabels = createRankLabelsPanel();
        add(gridContainer);
        add(fileLabels);
        add(rankLabels);

        updateFromBoard();
    }

    /**
     * Creates the horizontal panel displaying file labels ('A' through 'H').
     *
     * @return JPanel containing file coordinate labels
     */
    private JPanel createFileLabelsPanel() {
        JPanel filePanel = new JPanel(new GridLayout(1, BOARD_SIZE));
        filePanel.setOpaque(false);
        filePanel.setPreferredSize(new Dimension(0, 24));
        filePanel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        Font labelFont = new Font("SansSerif", Font.BOLD, 14);
        for (int col = 0; col < BOARD_SIZE; col++) {
            char fileChar = (char) ('A' + col);
            JLabel label = new JLabel(String.valueOf(fileChar), SwingConstants.CENTER);
            label.setFont(labelFont);
            label.setForeground(new Color(220, 224, 230));
            filePanel.add(label);
        }
        return filePanel;
    }

    /**
     * Creates the vertical panel displaying rank labels ('8' down to '1').
     *
     * @return JPanel containing rank coordinate labels
     */
    private JPanel createRankLabelsPanel() {
        JPanel rankPanel = new JPanel(new GridLayout(BOARD_SIZE, 1));
        rankPanel.setOpaque(false);
        rankPanel.setPreferredSize(new Dimension(24, 0));
        rankPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));

        Font labelFont = new Font("SansSerif", Font.BOLD, 14);
        for (int screenRow = 0; screenRow < BOARD_SIZE; screenRow++) {
            int rankNum = BOARD_SIZE - screenRow;
            JLabel label = new JLabel(String.valueOf(rankNum), SwingConstants.CENTER);
            label.setFont(labelFont);
            label.setForeground(new Color(220, 224, 230));
            rankPanel.add(label);
        }
        return rankPanel;
    }

    /** Centers the grid and aligns its labels while keeping every square square. */
    @Override
    public void doLayout() {
        Insets insets = getInsets();
        int width = Math.max(0, getWidth() - insets.left - insets.right);
        int height = Math.max(0, getHeight() - insets.top - insets.bottom);
        int available = Math.max(0, Math.min(width - LABEL_SIZE, height - LABEL_SIZE));
        if (currentBoardSize != null) {
            available = Math.min(available, currentBoardSize.getDimension());
        }
        int cell = Math.max(0, (available - 2 * GRID_BORDER) / BOARD_SIZE);
        int gridSize = cell == 0 ? 0 : cell * BOARD_SIZE + 2 * GRID_BORDER;
        int x = insets.left + Math.max(0, (width - LABEL_SIZE - gridSize) / 2) + LABEL_SIZE;
        int y = insets.top + Math.max(0, (height - LABEL_SIZE - gridSize) / 2);
        gridContainer.setBounds(x, y, gridSize, gridSize);
        rankLabels.setBounds(x - LABEL_SIZE, y + GRID_BORDER, LABEL_SIZE, cell * BOARD_SIZE);
        fileLabels.setBounds(x + GRID_BORDER, y + gridSize, cell * BOARD_SIZE, LABEL_SIZE);
    }

    /**
     * Synchronizes all square views with the current state of the domain board model.
     */
    public void updateFromBoard() {
        Position castlingRook = findCastlingRookDestination();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                SquarePanel square = squarePanels[row][column];
                if (square.isCastlingRook()
                        && square.getPiece() != board.getPiece(new Position(row, column))) {
                    clearCastlingRook();
                }
            }
        }
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                Position pos = new Position(r, c);
                squarePanels[r][c].setPiece(board.getPiece(pos));
            }
        }
        updateCheckHighlights();
        if (castlingRook != null) showCastlingRook(castlingRook);
        repaint();
    }

    /**
     * Detects a simultaneous standard king and rook move between view refreshes.
     * @return the rook destination, or null when no castle was detected
     */
    private Position findCastlingRookDestination() {
        for (int row : new int[] {0, 7}) {
            Piece king = squarePanels[row][4].getPiece();
            if (!(king instanceof King) || board.getPiece(new Position(row, 4)) != null) continue;
            for (boolean kingSide : new boolean[] {true, false}) {
                int rookFrom = kingSide ? 7 : 0;
                int rookTo = kingSide ? 5 : 3;
                int kingTo = kingSide ? 6 : 2;
                Piece rook = squarePanels[row][rookFrom].getPiece();
                if (rook instanceof Rook && rook.getColor() == king.getColor()
                        && board.getPiece(new Position(row, kingTo)) == king
                        && board.getPiece(new Position(row, rookTo)) == rook
                        && board.getPiece(new Position(row, rookFrom)) == null) {
                    return new Position(row, rookTo);
                }
            }
        }
        return null;
    }

    /** Displays a short-lived rook destination marker after castling.
     * @param position rook destination
     */
    private void showCastlingRook(Position position) {
        clearCastlingRook();
        SquarePanel square = getSquarePanel(position);
        square.setCastlingRook(true);
        castleTimer = new Timer(1400, event -> square.setCastlingRook(false));
        castleTimer.setRepeats(false);
        castleTimer.start();
    }

    /** Removes any prior temporary castling marker. */
    private void clearCastlingRook() {
        if (castleTimer != null) castleTimer.stop();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                squarePanels[row][column].setCastlingRook(false);
            }
        }
    }

    /**
     * Synchronizes a single square's visual state with the domain board model.
     *
     * @param pos the board position to synchronize
     */
    public void updateSquare(Position pos) {
        if (pos != null && pos.isOnBoard()) {
            squarePanels[pos.getRow()][pos.getColumn()].setPiece(board.getPiece(pos));
            updateCheckHighlights();
        }
    }

    /** Synchronizes persistent king warnings independently of selection feedback. */
    private void updateCheckHighlights() {
        boolean whiteInCheck = board.isCheck(pieces.Color.WHITE);
        boolean blackInCheck = board.isCheck(pieces.Color.BLACK);
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                Piece piece = board.getPiece(new Position(row, column));
                boolean checkedKing = piece instanceof King
                        && (piece.getColor() == pieces.Color.WHITE ? whiteInCheck : blackInCheck);
                squarePanels[row][column].setKingInCheck(checkedKing);
            }
        }
    }

    /**
     * Replaces the active domain board model and repaints the board.
     *
     * @param newBoard the new Board model to display
     */
    public void setBoard(Board newBoard) {
        if (newBoard != null) {
            clearCastlingRook();
            this.board = newBoard;
            updateFromBoard();
        }
    }

    /**
     * Gets the domain Board currently displayed.
     *
     * @return the Board model
     */
    public Board getBoard() {
        return board;
    }

    /**
     * Retrieves the SquarePanel component at the given coordinate position.
     *
     * @param pos the board Position
     * @return the corresponding SquarePanel, or null if off-board
     */
    public SquarePanel getSquarePanel(Position pos) {
        if (pos == null || !pos.isOnBoard()) {
            return null;
        }
        return squarePanels[pos.getRow()][pos.getColumn()];
    }

    /**
     * Retrieves the SquarePanel component at the specified row and column indices.
     *
     * @param row zero-based row index (0 = rank 1)
     * @param column zero-based column index (0 = file A)
     * @return the corresponding SquarePanel, or null if indices are out of bounds
     */
    public SquarePanel getSquarePanel(int row, int column) {
        if (row < 0 || row >= BOARD_SIZE || column < 0 || column >= BOARD_SIZE) {
            return null;
        }
        return squarePanels[row][column];
    }

    /**
     * Applies a preset visual board theme and refreshes all squares.
     *
     * @param theme the BoardTheme to apply; must not be null
     * @throws IllegalArgumentException if theme is null
     */
    public void setTheme(BoardTheme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("BoardTheme must not be null.");
        }
        this.currentTheme = theme;
        setThemeColors(theme.getLightColor(), theme.getDarkColor());
    }

    /**
     * Gets the currently active visual board theme.
     *
     * @return active BoardTheme
     */
    public BoardTheme getTheme() {
        return currentTheme;
    }

    /**
     * Configures the visual chessboard grid size preset and revalidates layout.
     *
     * @param size target BoardSize preset; must not be null
     * @throws IllegalArgumentException if size is null
     */
    public void setBoardSize(BoardSize size) {
        if (size == null) {
            throw new IllegalArgumentException("BoardSize must not be null.");
        }
        this.currentBoardSize = size;
        int target = size.getDimension();
        int total = target + LABEL_SIZE + 2 * GRID_BORDER + 20;
        setPreferredSize(new Dimension(total, total));
        revalidate();
        repaint();
    }

    /**
     * Gets the currently active BoardSize preset.
     *
     * @return active BoardSize
     */
    public BoardSize getBoardSize() {
        return currentBoardSize;
    }

    /**
     * Configures the board theme colors for light and dark squares across the grid.
     *
     * @param lightColor background color for light squares
     * @param darkColor background color for dark squares
     */
    public void setThemeColors(Color lightColor, Color darkColor) {
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                squarePanels[r][c].setSquareColors(lightColor, darkColor);
            }
        }
        repaint();
    }

    /**
     * Clears all selection and highlight states across all squares on the board.
     */
    public void clearHighlights() {
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                squarePanels[r][c].setSelected(false);
                squarePanels[r][c].setHighlighted(false);
                squarePanels[r][c].setMoveHint(false);
            }
        }
    }

    /**
     * Displays markers for legal destinations supplied by the controller.
     * @param destinations legal destination coordinates
     */
    public void showMoveHints(List<Position> destinations) {
        for (Position position : destinations) {
            SquarePanel square = getSquarePanel(position);
            if (square != null) square.setMoveHint(true);
        }
    }
}

