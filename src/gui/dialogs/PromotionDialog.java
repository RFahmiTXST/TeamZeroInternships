package gui.dialogs;

import gui.pieces.PieceIconManager;
import pieces.Bishop;
import pieces.Color;
import pieces.Knight;
import pieces.Piece;
import pieces.Queen;
import pieces.Rook;
import board.Position;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Window;

/** Modal piece selector for a pawn reaching its final rank. */
public final class PromotionDialog extends JDialog {
    /** Swing serialization identifier. */
    private static final long serialVersionUID = 1L;
    /** Selected piece code, or null if the dialog was closed. */
    private Character choice;

    /**
     * Constructs the selector with the promoting player's piece icons.
     * @param owner owning window, if any
     * @param color promoting pawn's color
     */
    private PromotionDialog(Window owner, Color color) {
        super(owner, "Choose promotion", Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel buttons = new JPanel(new GridLayout(1, 4, 8, 8));
        Position sample = new Position(0, 0);
        Piece[] pieces = {new Queen(color, sample), new Rook(color, sample),
                new Bishop(color, sample), new Knight(color, sample)};
        char[] codes = {'Q', 'R', 'B', 'N'};
        for (int i = 0; i < pieces.length; i++) {
            char code = codes[i];
            JButton button = new JButton(pieces[i].getClass().getSimpleName(),
                    PieceIconManager.getPieceIcon(pieces[i]));
            button.setVerticalTextPosition(JButton.BOTTOM);
            button.setHorizontalTextPosition(JButton.CENTER);
            button.addActionListener(event -> { choice = code; dispose(); });
            buttons.add(button);
        }
        setContentPane(buttons);
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * Shows the selector on the Swing event dispatch thread.
     * @param parent component used to locate the owner
     * @param color promoting pawn's color
     * @return selected piece code, or null if cancelled or headless
     */
    public static Character choose(Component parent, Color color) {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Promotion selection must run on the EDT.");
        }
        if (GraphicsEnvironment.isHeadless()) return null;
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        PromotionDialog dialog = new PromotionDialog(owner, color);
        dialog.setVisible(true);
        return dialog.choice;
    }
}
