package passoff.chess.game;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import chess.InvalidMoveException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import passoff.chess.TestUtilities;

public class GameStatusTests {
    static final String INCORRECT_BLACK_CHECK = "Black is not in check but isInCheck returned true";
    static final String INCORRECT_WHITE_CHECK = "White is not in check but isInCheck returned true";
    static final String INCORRECT_BLACK_CHECKMATE = "Black is not in checkmate but isInCheckmate returned true";
    static final String INCORRECT_WHITE_CHECKMATE = "White is not in checkmate but isInCheckmate returned true";
    static final String INCORRECT_BLACK_STALEMATE = "Black is not in stalemate but isInStalemate returned true";
    static final String INCORRECT_WHITE_STALEMATE = "White is not in stalemate but isInStalemate returned true";
    static final String MISSING_WHITE_CHECK = "White is in check but isInCheck returned false";
    static final String MISSING_BLACK_CHECK = "Black is in check but isInCheck returned false";
    static final String MISSING_BLACK_CHECKMATE = "Black is in checkmate but isInCheckmate returned false";
    static final String MISSING_WHITE_CHECKMATE = "White is in checkmate but isInCheckmate returned false";
    static final String MISSING_WHITE_STALEMATE = "White is in stalemate but isInStalemate returned false";

    @Test
    @DisplayName("New Game Default Values")
    public void newGame() {
        var game = new ChessGame();
        var expectedBoard = TestUtilities.defaultBoard();
        Assertions.assertEquals(expectedBoard, game.getBoard(), "Incorrect starting board");
        Assertions.assertEquals(ChessGame.TeamColor.WHITE, game.getTeamTurn(), "Incorrect starting team turn");
    }

    @Test
    @DisplayName("Default Board No Statuses")
    public void noGameStatuses() {
        var game = new ChessGame();
        game.setBoard(TestUtilities.defaultBoard());
        game.setTeamTurn(ChessGame.TeamColor.WHITE);

        Assertions.assertFalse(game.isInCheck(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_CHECK);
        Assertions.assertFalse(game.isInCheck(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_CHECK);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_CHECKMATE);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_CHECKMATE);
        Assertions.assertFalse(game.isInStalemate(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_STALEMATE);
        Assertions.assertFalse(game.isInStalemate(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_STALEMATE);
    }


    @Test
    @DisplayName("White in Check")
    public void whiteCheck() {
        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                | | | | | | | |k|
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | |K| | | |r| | |
                | | | | | | | | |
                | | | | | | | | |
                """));

        Assertions.assertTrue(game.isInCheck(ChessGame.TeamColor.WHITE), MISSING_WHITE_CHECK);
        Assertions.assertFalse(game.isInCheck(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_CHECK);
    }


    @Test
    @DisplayName("Black in Check")
    public void blackCheck() {
        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                | | | |K| | | | |
                | | | | | | | | |
                | | | |k| | | | |
                | | | | | | | | |
                | | | | | | | | |
                |B| | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                """));

        Assertions.assertTrue(game.isInCheck(ChessGame.TeamColor.BLACK), MISSING_BLACK_CHECK);
        Assertions.assertFalse(game.isInCheck(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_CHECK);
    }


    @Test
    @DisplayName("White in Checkmate")
    public void whiteTeamCheckmate() {

        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                | | | | | | | | |
                | | |b|q| | | | |
                | | | | | | | | |
                | | | |p| | | |k|
                | | | | | |K| | |
                | | |r| | | | | |
                | | | | |n| | | |
                | | | | | | | | |
                """));
        game.setTeamTurn(ChessGame.TeamColor.WHITE);

        Assertions.assertTrue(game.isInCheckmate(ChessGame.TeamColor.WHITE), MISSING_WHITE_CHECKMATE);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_CHECKMATE);
    }


    @Test
    @DisplayName("Black in Checkmate by Pawns")
    public void blackTeamPawnCheckmate() {
        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                | | | |k| | | | |
                | | | |P|P| | | |
                | |P| | |P|P| | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | |K| | | | |
                """));
        game.setTeamTurn(ChessGame.TeamColor.BLACK);

        Assertions.assertTrue(game.isInCheckmate(ChessGame.TeamColor.BLACK), MISSING_BLACK_CHECKMATE);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_CHECKMATE);

    }

    @Test
    @DisplayName("Black can escape Check by capturing")
    public void escapeCheckByCapturingThreateningPiece() {

        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                | | | | | |r|k| |
                | | | | | |P| |p|
                | | | |N| | | | |
                | | | | |B| | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | |n| | | |
                |K| | | | | | | |
                """));
        game.setTeamTurn(ChessGame.TeamColor.BLACK);

        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_CHECKMATE);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_CHECKMATE);
    }

    /**
     * Regression: canBeAttacked used to skip the king, so an unprotected queen
     * checking the king was treated as checkmate even though the king could capture it.
     */
    @Test
    @DisplayName("King can escape check by capturing unprotected queen")
    public void kingEscapesCheckByCapturingUnprotectedQueen() throws InvalidMoveException {
        var game = new ChessGame();
        // White queen on e5 checks black king on f5; only the king can capture the queen.
        game.setBoard(TestUtilities.loadBoard("""
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | |Q|k| | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | |K| | | | |
                """));
        game.setTeamTurn(ChessGame.TeamColor.BLACK);

        Assertions.assertTrue(game.isInCheck(ChessGame.TeamColor.BLACK), MISSING_BLACK_CHECK);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.BLACK),
                "Black king can capture the unprotected queen; should not be checkmate");

        ChessPosition kingPos = new ChessPosition(5, 6);
        ChessPosition queenPos = new ChessPosition(5, 5);
        Assertions.assertDoesNotThrow(() -> game.makeMove(new ChessMove(kingPos, queenPos, null)));
        Assertions.assertFalse(game.isInCheck(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_CHECK);
    }


    @Test
    @DisplayName("Black CANNOT escape Check by capturing")
    public void cannotEscapeCheckByCapturingThreateningPiece() {

        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                | | | | | |r|k| |
                | | | | | |P| |p|
                | | | |N| | | | |
                | | | | |B| | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | |n| | | |
                |K| | | | | |R| |
                """));
        game.setTeamTurn(ChessGame.TeamColor.BLACK);

        Assertions.assertTrue(game.isInCheckmate(ChessGame.TeamColor.BLACK), MISSING_BLACK_CHECKMATE);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_CHECKMATE);
    }


    @Test
    @DisplayName("Checkmate, where blocking a threat reveals a new threat")
    public void checkmateWhereBlockingThreateningPieceOpensNewThreat() {

        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                | | | | | | |r|k|
                | | |R| | | | | |
                | | | | | | | | |
                | | | | |r| | | |
                | | | | | | | | |
                | | |B| | | | | |
                | | | | | | | | |
                |K| | | | | | |R|
                """));
        game.setTeamTurn(ChessGame.TeamColor.BLACK);

        Assertions.assertTrue(game.isInCheckmate(ChessGame.TeamColor.BLACK), MISSING_BLACK_CHECKMATE);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_CHECKMATE);
    }


    @Test
    @DisplayName("Pinned King Causes Stalemate")
    public void stalemate() {
        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                |k| | | | | | | |
                | | | | | | | |r|
                | | | | | | | | |
                | | | | |q| | | |
                | | | |n| | |K| |
                | | | | | | | | |
                | | | | | | | | |
                | | | | |b| | | |
                """));
        game.setTeamTurn(ChessGame.TeamColor.WHITE);

        Assertions.assertTrue(game.isInStalemate(ChessGame.TeamColor.WHITE), MISSING_WHITE_STALEMATE);
        Assertions.assertFalse(game.isInStalemate(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_STALEMATE);
    }

    @Test
    @DisplayName("Stalemate Requires not in Check")
    public void checkmateNotStalemate() {
        var game = new ChessGame();
        game.setBoard(TestUtilities.loadBoard("""
                |k| | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | | | | | |
                | | | | |P| | | |
                | | | | | | | |r|
                |K| | | | | |r| |
                """));
        game.setTeamTurn(ChessGame.TeamColor.WHITE);

        Assertions.assertFalse(game.isInStalemate(ChessGame.TeamColor.WHITE), INCORRECT_WHITE_STALEMATE);
        Assertions.assertFalse(game.isInStalemate(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_STALEMATE);
    }

    /**
     * Scenario from gameplay: c2c3 e7e6 b2b3 e8e7 c1a3.
     * White bishop on a3 checks the black king on e7, but black still has escapes
     * (block/capture/king move), so this must be check — not checkmate.
     */
    @Test
    @DisplayName("Bishop a3 check is not checkmate (c2c3 e7e6 b2b3 e8e7 c1a3)")
    public void bishopA3ChecksButNotCheckmate() throws InvalidMoveException {
        var game = new ChessGame();

        // White: c2 -> c3
        game.makeMove(new ChessMove(new ChessPosition(2, 3), new ChessPosition(3, 3), null));
        // Black: e7 -> e6
        game.makeMove(new ChessMove(new ChessPosition(7, 5), new ChessPosition(6, 5), null));
        // White: b2 -> b3
        game.makeMove(new ChessMove(new ChessPosition(2, 2), new ChessPosition(3, 2), null));
        // Black: e8 -> e7
        game.makeMove(new ChessMove(new ChessPosition(8, 5), new ChessPosition(7, 5), null));
        // White: c1 -> a3 (bishop checks king)
        game.makeMove(new ChessMove(new ChessPosition(1, 3), new ChessPosition(3, 1), null));

        Assertions.assertEquals(ChessGame.TeamColor.BLACK, game.getTeamTurn(),
                "After white's bishop move it should be black's turn");
        Assertions.assertTrue(game.isInCheck(ChessGame.TeamColor.BLACK), MISSING_BLACK_CHECK);
        Assertions.assertFalse(game.isInCheckmate(ChessGame.TeamColor.BLACK),
                "Black is only in check after Ba3; king still has legal escapes so this is not checkmate");
        Assertions.assertFalse(game.isInStalemate(ChessGame.TeamColor.BLACK), INCORRECT_BLACK_STALEMATE);

        // Helpful when debugging: black king on e7 should still have at least one valid move
        var kingMoves = game.validMoves(new ChessPosition(7, 5));
        Assertions.assertNotNull(kingMoves, "King should be on e7");
        Assertions.assertFalse(kingMoves.isEmpty(),
                "Black king on e7 should have at least one legal escape move; got: " + kingMoves);
    }
}
