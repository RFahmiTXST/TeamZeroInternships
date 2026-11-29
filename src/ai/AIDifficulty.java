package ai;

/**
 * Difficulty presets controlling search depth and move selection behavior
 * for the computer chess opponent.
 *
 * @author Dev 1 (Rayed)
 */
public enum AIDifficulty {
    /** Level 1: 1-ply immediate tactical/positional evaluation. */
    NOVICE("Novice (Level 1)", 1),
    /** Level 2: 2-ply Minimax search with Alpha-Beta pruning. */
    INTERMEDIATE("Intermediate (Level 2)", 2),
    /** Level 3: 3-to-4 ply Alpha-Beta search with iterative deepening. */
    ADVANCED("Advanced (Level 3)", 4);

    /** Human-readable menu and dialog label. */
    private final String displayName;
    /** Maximum ply depth searched by this preset. */
    private final int searchDepth;

    /**
     * Constructs an AI difficulty preset.
     *
     * @param displayName menu label shown to players
     * @param searchDepth maximum search depth in plies
     */
    AIDifficulty(String displayName, int searchDepth) {
        this.displayName = displayName;
        this.searchDepth = searchDepth;
    }

    /**
     * Returns the display label for UI menus and status indicators.
     *
     * @return user-facing difficulty label
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the target search depth in plies for this difficulty.
     *
     * @return search depth (&gt;= 1)
     */
    public int getSearchDepth() {
        return searchDepth;
    }
}
