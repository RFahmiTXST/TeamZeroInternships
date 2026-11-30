import pieces.PawnTest;
import pieces.KingTest;
import test.TestUtils;
import java.util.Objects;

/**
 * Runs automated tests for the chess project.
 *
 * Developer: Dev 4
 */
public class TestRunner {

    /**
     * Runs all registered test suites.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {

        System.out.println("Running Chess Project Tests...\n");

        // Dev 4: Pawn and King movement tests
        System.out.println("Running Pawn and King tests...\n");
        PawnTest.main(args);
        KingTest.main(args);
        pieces.PawnPromotionTest.main(args);
        System.out.println("\nRunning special move integration tests...\n");
        core.SpecialMoveHandlerTest.main(args);
        core.AttackDetectorTest.main(args);
        core.CastlingTest.main(args);

        // Dev 1: Milestone 1 & 2 Legal Moves & King Safety tests
        System.out.println("\nRunning Dev 1 M1 Legal Move tests...\n");
        core.LegalMoveTest.main(args);
        System.out.println("\nRunning Dev 1 M2 King Safety & Pin tests...\n");
        core.Dev1M2Test.main(args);

        // Dev 1: Milestone 3 AI Chess Player Engine & GUI integration tests
        System.out.println("\nRunning Dev 1 M3 AI Chess Player tests...\n");
        ai.Dev1M3Test.main(args);

        // Dev 1: Rook, Bishop, Queen and Knight tests
        System.out.println("\nRunning other piece movement tests...\n");
        pieces.PieceMovementTest.main(args);

        // Dev 1: Phase 2 GUI tests
        System.out.println("\nRunning Phase 2 GUI tests...\n");
        test.gui.PieceIconManagerTest.main(args);
        test.gui.BoardPanelTest.main(args);
        test.gui.GuiSmokeTest.main(args);
        test.gui.GUIControllerTest.main(args);
        test.gui.Dev1M1Test.main(args);
        test.gui.MoveHintTest.main(args);
        test.gui.CheckHighlightTest.main(args);
        try {
            test.gui.PromotionTest.main(args);
        } catch (Exception exception) {
            throw new IllegalStateException("Promotion tests failed", exception);
        }
        test.gui.CaptureAndTurnTest.main(args);
        test.gui.MouseMovementTest.main(args);
        test.gui.HistoryPanelTest.main(args);
        test.gui.UndoTest.main(args);
        test.gui.CapturedPiecesPanelTest.main(args);
        test.gui.GameFileServiceTest.main(args);
        test.gui.KingCaptureHandlerTest.main(args);
        test.gui.SettingsDialogTest.main(args);

        // Dev 4: Board, Player, and Piece integration tests
        board.BoardIntegrationTest.main(args);
        board.BoardCheckTest.main(args);

        // Dev 3: Player and console UI tests
        System.out.println("\nRunning Player and UI tests...\n");
        core.PlayerTest.main(args);
        ui.ConsoleUITest.main(args);
        core.GameTest.main(args);
        core.MoveTest.main(args);

        // Summary for shared TestUtils assertions
        System.out.println("\nShared test summary:");
        TestUtils.printSummary();

        // Dev 3: Input validation and parsing tests
        // UtilsTest manages its own assertion counters.
        System.out.println("\nRunning Utils tests...\n");
        UtilsTest.main(args);

        // Ensure failures produce a non-zero exit code.
        if (TestUtils.getFailedCount() > 0) {
            System.exit(1);
        }
    }

    /**
     * Compares expected and actual values.
     * Retained for compatibility with existing tests.
     *
     * @param expected expected result
     * @param actual actual result
     * @param message assertion description
     */
    public static void assertEquals(
            Object expected, Object actual, String message) {

        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(
                    message + " - Expected: " + expected
                    + ", Actual: " + actual
            );
        }
    }
}
