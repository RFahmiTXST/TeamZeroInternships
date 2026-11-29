package ai;

import pieces.Color;

/**
 * Supported gameplay participant configurations in the GUI.
 *
 * @author Dev 1 (Rayed)
 */
public enum GameMode {
    /** Standard two-player local match where humans control both sides. */
    PLAYER_VS_PLAYER("Player vs Player", null),
    /** Single-player match where the computer controls Black and human plays White. */
    PLAY_VS_AI_BLACK("Play vs AI (Black)", Color.BLACK),
    /** Single-player match where the computer controls White and human plays Black. */
    PLAY_VS_AI_WHITE("Play vs AI (White)", Color.WHITE);

    /** Menu item label displayed under the Game menu. */
    private final String displayName;
    /** Color controlled by the computer opponent, or null in Player vs Player mode. */
    private final Color aiColor;

    /**
     * Constructs a game mode configuration.
     *
     * @param displayName user-facing menu label
     * @param aiColor side controlled by AI, or null for human vs human
     */
    GameMode(String displayName, Color aiColor) {
        this.displayName = displayName;
        this.aiColor = aiColor;
    }

    /**
     * Returns the display label for menu controls.
     *
     * @return user-facing game mode label
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the side played by the computer opponent, or null in Player vs Player mode.
     *
     * @return AI piece color, or null if no AI player is active
     */
    public Color getAiColor() {
        return aiColor;
    }

    /**
     * Reports whether the specified turn belongs to the computer opponent.
     *
     * @param turn active player color to check
     * @return true if this mode assigns {@code turn} to the AI
     */
    public boolean isAiTurn(Color turn) {
        return aiColor != null && aiColor == turn;
    }
}
