package core;

import board.Board;
import board.Position;
import pieces.Color;
import pieces.King;
import pieces.Knight;
import pieces.Pawn;
import pieces.Piece;
import pieces.Rook;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev 4 Phase 3 M3: verifies castling legality and non-destructive rejections.
 * This standalone suite does not change production code or other teams' tests.
 */
public final class Dev4M3CastlingQATest {
    /** Number of successful assertions in this invocation. */
    private static int assertions;

    /** Prevent construction of this test utility. */
    private Dev4M3CastlingQATest() { }

    /**
     * Runs all castling rule regression checks.
     *
     * @param args unused
     */
    public static void main(String[] args) {
        for (Color side : Color.values()) {
            for (boolean kingside : new boolean[] {true, false}) {
                verifySuccess(side, kingside);
                verifyObstructions(side, kingside);
                verifyMovedPieces(side, kingside);
                verifyKingSafety(side, kingside);
                verifyWrongSide(side, kingside);
            }
        }
        verifyQueensideBFileAttacked();
        verifyInputGuards();
        System.out.println("Dev 4 M3 castling QA: " + assertions + " assertions passed, 0 failed.");
    }

    /** Accept a clear legal castle and reject a second attempt without mutation. */
    private static void verifySuccess(Color side, boolean kingside) {
        Board board = setup(side, kingside);
        int home = homeRow(side);
        int rookFile = kingside ? 7 : 0;
        int kingTo = kingside ? 6 : 2;
        int rookTo = kingside ? 5 : 3;
        Piece king = board.getPiece(square(home, 4));
        Piece rook = board.getPiece(square(home, rookFile));
        String label = describe(side, kingside) + " success";

        check(SpecialMoveHandler.executeCastling(board, Move.castle(kingside), side),
                label + " accepted");
        check(board.getPiece(square(home, kingTo)) == king, label + " king identity/destination");
        check(board.getPiece(square(home, rookTo)) == rook, label + " rook identity/destination");
        check(board.isEmpty(square(home, 4)), label + " king origin cleared");
        check(board.isEmpty(square(home, rookFile)), label + " rook origin cleared");
        check(king.hasMoved() && rook.hasMoved(), label + " both moved flags set");
        check(king.getPosition().equals(square(home, kingTo)), label + " king internal position");
        check(rook.getPosition().equals(square(home, rookTo)), label + " rook internal position");
        check(board.getCapturedPieces().isEmpty(), label + " no phantom captures");
        rejectedUnchanged(board, side, kingside, label + " cannot castle twice");
    }

    /** Reject occupied squares anywhere between the original King and Rook. */
    private static void verifyObstructions(Color side, boolean kingside) {
        int row = homeRow(side);
        int first = kingside ? 5 : 1;
        int last = kingside ? 6 : 3;
        for (int column = first; column <= last; column++) {
            Board board = setup(side, kingside);
            Position blocked = square(row, column);
            board.setPiece(blocked, new Knight(side, blocked));
            rejectedUnchanged(board, side, kingside,
                    describe(side, kingside) + " blocked at " + blocked);
        }
    }

    /** Formerly moved Kings and Rooks cannot castle, even if back at home. */
    private static void verifyMovedPieces(Color side, boolean kingside) {
        int row = homeRow(side);
        Board movedKing = setup(side, kingside);
        Piece king = movedKing.getPiece(square(row, 4));
        king.move(square(row, 4));
        rejectedUnchanged(movedKing, side, kingside,
                describe(side, kingside) + " previously moved King");

        Board movedRook = setup(side, kingside);
        Piece rook = movedRook.getPiece(square(row, kingside ? 7 : 0));
        rook.move(square(row, kingside ? 7 : 0));
        rejectedUnchanged(movedRook, side, kingside,
                describe(side, kingside) + " previously moved Rook");
    }

    /** King cannot castle out of, through, or into an attacked square. */
    private static void verifyKingSafety(Color side, boolean kingside) {
        int row = homeRow(side);
        int attackingRow = homeRow(other(side));
        int direction = kingside ? 1 : -1;
        for (int step = 0; step <= 2; step++) {
            int file = 4 + direction * step;
            Board board = setup(side, kingside);
            Position threatSource = square(attackingRow, file);
            board.setPiece(threatSource, new Rook(other(side), threatSource));
            Position attacked = square(row, file);
            check(AttackDetector.isSquareAttacked(board, attacked, other(side)),
                    describe(side, kingside) + " threat detected at " + attacked);
            rejectedUnchanged(board, side, kingside,
                    describe(side, kingside) + " attacked " + attacked);
        }

        // Pawn attacks count even on the otherwise empty transit square.
        Board pawnThreat = setup(side, kingside);
        int transit = 4 + direction;
        int pawnFile = transit + (kingside ? 1 : -1);
        int pawnRow = row + (side == Color.WHITE ? 1 : -1);
        Position pawnLocation = square(pawnRow, pawnFile);
        pawnThreat.setPiece(pawnLocation, new Pawn(other(side), pawnLocation));
        check(AttackDetector.isSquareAttacked(
                pawnThreat, square(row, transit), other(side)),
                describe(side, kingside) + " pawn threatens transit square");
        rejectedUnchanged(pawnThreat, side, kingside,
                describe(side, kingside) + " pawn-controlled transit");
    }

    /** Reject a castle attempted by the player who does not own the King. */
    private static void verifyWrongSide(Color side, boolean kingside) {
        Board board = setup(side, kingside);
        rejectedUnchanged(board, other(side), kingside,
                describe(side, kingside) + " wrong player");
    }

    /** Only E, D and C are King transit squares during queenside castling. */
    private static void verifyQueensideBFileAttacked() {
        for (Color side : Color.values()) {
            Board board = setup(side, false);
            Position enemyRook = square(homeRow(other(side)), 1);
            board.setPiece(enemyRook, new Rook(other(side), enemyRook));
            check(AttackDetector.isSquareAttacked(
                    board, square(homeRow(side), 1), other(side)),
                    side + " B-file attack actually present");
            check(SpecialMoveHandler.executeCastling(board, Move.castle(false), side),
                    side + " may castle queenside despite attacked B-file");
        }
    }

    /** Invalid API requests fail without changing the board. */
    private static void verifyInputGuards() {
        Board board = setup(Color.WHITE, true);
        check(!SpecialMoveHandler.executeCastling(null, Move.castle(true), Color.WHITE),
                "null board rejected");
        check(!SpecialMoveHandler.executeCastling(board, null, Color.WHITE),
                "null move rejected");
        check(!SpecialMoveHandler.executeCastling(board, Move.castle(true), null),
                "null side rejected");
        String before = board.render();
        check(!SpecialMoveHandler.executeCastling(board,
                new Move(square(0, 4), square(0, 6)), Color.WHITE),
                "ordinary King move cannot call castle handler");
        check(before.equals(board.render()), "invalid move guard keeps board unchanged");
    }

    /** Set up the unmoved King/Rook on their original home squares. */
    private static Board setup(Color side, boolean kingside) {
        Board board = new Board();
        int row = homeRow(side);
        Position king = square(row, 4);
        Position rook = square(row, kingside ? 7 : 0);
        board.setPiece(king, new King(side, king));
        board.setPiece(rook, new Rook(side, rook));
        return board;
    }

    /** Assert rejection, including every piece identity, piece state and capture record. */
    private static void rejectedUnchanged(Board board, Color side, boolean kingside, String label) {
        snapshotAndVerifyRejected(board, side, kingside, label);
    }

    /** Preserve the entire board and all piece state on a rejected castle. */
    private static void snapshotAndVerifyRejected(
            Board board, Color side, boolean kingside, String label) {
        Piece[][] pieces = new Piece[8][8];
        Position[][] positions = new Position[8][8];
        boolean[][] moved = new boolean[8][8];
        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {
                Piece piece = board.getPiece(square(row, column));
                pieces[row][column] = piece;
                if (piece != null) {
                    positions[row][column] = piece.getPosition();
                    moved[row][column] = piece.hasMoved();
                }
            }
        }
        List<Piece> captured = new ArrayList<>(board.getCapturedPieces());
        String rendering = board.render();
        check(!SpecialMoveHandler.executeCastling(board, Move.castle(kingside), side),
                label + " rejected");
        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {
                Piece prior = pieces[row][column];
                check(board.getPiece(square(row, column)) == prior,
                        label + " square " + square(row, column) + " untouched");
                if (prior != null) {
                    check(prior.getPosition().equals(positions[row][column]),
                            label + " piece position unchanged " + square(row, column));
                    check(prior.hasMoved() == moved[row][column],
                            label + " moved flag unchanged " + square(row, column));
                }
            }
        }
        check(board.render().equals(rendering), label + " rendered board unchanged");
        check(board.getCapturedPieces().equals(captured), label + " captures unchanged");
    }

    /** Zero-based rank for the side's starting pieces. */
    private static int homeRow(Color color) { return color == Color.WHITE ? 0 : 7; }

    /** Returns the opposite player. */
    private static Color other(Color color) {
        return color == Color.WHITE ? Color.BLACK : Color.WHITE;
    }

    /** Constructs a position using zero-based coordinates. */
    private static Position square(int row, int column) { return new Position(row, column); }

    /** Label for readable failure messages. */
    private static String describe(Color color, boolean kingside) {
        return color + (kingside ? " kingside" : " queenside");
    }

    /** Abort immediately on any violation so a failed check cannot look like a pass. */
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("Dev 4 M3 castling QA: " + message);
        assertions++;
    }
}
