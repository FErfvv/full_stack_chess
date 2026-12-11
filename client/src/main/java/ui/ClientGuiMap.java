package ui;

import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import model.responses.GameListResponseData;
import model.responses.ListGamesResponse;

import java.util.ArrayList;
import java.util.Objects;

public class ClientGuiMap {

    private static String[][][] boardRenderInfo = new String[10][10][3];


    public static String loggedOutHelp() {
        return String.format("""
                        %sregister <USERNAME> <PASSWORD> <EMAIL>%s - to create an account
                        %slogin <USERNAME> <PASSWORD>%s - to play chess
                        %squit%s - playing chess
                        %shelp%s - with possible commands%s
                        """,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String loggedInHelp() {
        return String.format("""
                        %screate <NAME>%s - a game
                        %slist%s - games
                        %sjoin <ID> [WHITE|BLACK]%s - a game
                        %sobserve <ID>%s - a game
                        %slogout%s - when you are done
                        %squit%s - playing chess
                        %shelp%s - with possible commands%s
                        """,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String playingGameHelp() {
        return String.format("""
                        %sredraw%s - the chess board
                        %sleave%s - the game
                        %smove <START> <END>%s - a piece (ex: move e2 e4)
                        %sresign%s - the game
                        %shighlight <POSITION>%s - legal moves (ex: highlight d7)
                        %shelp%s - with possible commands%s
                        """,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String observingHelp() {
        return String.format("""
                        %sleave%s - the game
                        %shelp%s - with possible commands
                        %shighlight <POSITION>%s - legal moves (ex: highlight d7)
                        %sredraw%s - the chess board%s
                        """,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String loggedOutMessage() {
        return String.format("%sThank you for playing! Come again soon.%s\n",
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String loggedInMessage(String name) {
        return String.format("%sSuccessfully logged in! Welcome, %s%s\n",
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                name,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String registeredMessage(String name) {
        return String.format("%sSuccessfully registered! Welcome, %s%s\n",
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                name,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String gameCreated() {
        return String.format("%sSuccessfully created the game! Type <list> to see the game ID %s\n",
                EscapeSequences.SET_TEXT_COLOR_GREEN,
                EscapeSequences.RESET_TEXT_COLOR);
    }

    public static String gameList(ListGamesResponse list) {
        StringBuilder myString = new StringBuilder();
        if (list.getGames().isEmpty()) {
            return "There are currently no games available.\n";
        }
        for (int i = 1; i <= list.getGames().size(); i++) {
            GameListResponseData game = list.getGames().get(i - 1);
            String gameString = String.format("""
                            Game %s: %s
                              - White: %s
                              - Black: %s
                            """,
                    i,
                    game.gameName(),
                    game.whiteUsername(),
                    game.blackUsername());
            myString.append(gameString);
        }
        return myString.toString();
    }

    public static String renderGame(ChessGame game, ChessGame.TeamColor team, String message, ArrayList<ChessPosition> spotsToHighlight) {


        ChessPiece[][] board = game.getBoard().getMyBoard();

        boolean[][] highlightSpots = new boolean[board.length][board[0].length];
        if (spotsToHighlight != null) {
            for (ChessPosition highlight : spotsToHighlight) {
                highlightSpots[highlight.getRow() - 1][highlight.getColumn() - 1] = true;
            }
        }

        StringBuilder renderedBoard = new StringBuilder();
        renderedBoard.append(message).append("\n");
        int startingValue = team == ChessGame.TeamColor.WHITE ? 0 : boardRenderInfo.length - 1;
        int iterDirection = team == ChessGame.TeamColor.WHITE ? 1 : -1;
        for (int rowCoor = startingValue; checkDirection(rowCoor, boardRenderInfo.length, iterDirection); rowCoor += iterDirection) {
            for (int colCoor = startingValue; checkDirection(colCoor, boardRenderInfo.length, iterDirection); colCoor += iterDirection) {
                if (rowCoor == 0 || rowCoor == 9) {
                    boardRenderInfo[rowCoor][colCoor][0] = getCharFromNumber(colCoor);
                    boardRenderInfo[rowCoor][colCoor][1] = EscapeSequences.SET_BG_COLOR_LIGHT_GREY;
                    boardRenderInfo[rowCoor][colCoor][2] = EscapeSequences.SET_TEXT_COLOR_BLACK;
                } else if (colCoor == 0 || colCoor == 9) {
                    boardRenderInfo[rowCoor][colCoor][0] = getNumber(rowCoor);
                    boardRenderInfo[rowCoor][colCoor][1] = EscapeSequences.SET_BG_COLOR_LIGHT_GREY;
                    boardRenderInfo[rowCoor][colCoor][2] = EscapeSequences.SET_TEXT_COLOR_BLACK;
                } else {
                    addPiecesToRender(boardRenderInfo, board, rowCoor, colCoor);
                    boolean isHighlighted = highlightSpots[8 - rowCoor][colCoor - 1];
                    if (isHighlighted) {
                        boardRenderInfo[rowCoor][colCoor][1] = (rowCoor + colCoor) % 2 == 0 ?
                                EscapeSequences.SET_BG_COLOR_GREEN :
                                EscapeSequences.SET_BG_COLOR_DARK_GREEN;
                    } else {
                        boardRenderInfo[rowCoor][colCoor][1] = (rowCoor + colCoor) % 2 == 0 ?
                                EscapeSequences.SET_BG_COLOR_WHITE :
                                EscapeSequences.SET_BG_COLOR_BLACK;
                    }
                }
                renderedBoard.append(renderCell(boardRenderInfo[rowCoor][colCoor]));
            }
            renderedBoard.append("\n");
        }
        return renderedBoard.toString();
    }

    private static boolean checkDirection(int value, int stop, int direction) {
        return direction == 1 ? value < stop : value >= 0;
    }

    private static String renderCell(String[] info) {
        String cell = info[1] + info[2] + " ";
        cell += !Objects.equals(info[0], "") ? info[0] : " ";
        cell += " " + EscapeSequences.RESET_BG_COLOR + EscapeSequences.RESET_TEXT_COLOR;
        return cell;
    }

    private static void addPiecesToRender(String[][][] boardRenderInfo, ChessPiece[][] myBoard, int row, int col) {
        ChessPiece piece = myBoard[8 - row][col - 1];

        if (piece == null) {
            boardRenderInfo[row][col][0] = "";
            boardRenderInfo[row][col][2] = "";
        } else {
            switch (piece.getPieceType()) {
                case PAWN:
                    boardRenderInfo[row][col][0] = "P";
                    break;
                case ROOK:
                    boardRenderInfo[row][col][0] = "R";
                    break;
                case KNIGHT:
                    boardRenderInfo[row][col][0] = "N";
                    break;
                case BISHOP:
                    boardRenderInfo[row][col][0] = "B";
                    break;
                case KING:
                    boardRenderInfo[row][col][0] = "K";
                    break;
                case QUEEN:
                    boardRenderInfo[row][col][0] = "Q";
                    break;
            }

            boardRenderInfo[row][col][2] =
                    piece.getTeamColor() == ChessGame.TeamColor.WHITE ?
                            EscapeSequences.SET_TEXT_COLOR_BLUE :
                            EscapeSequences.SET_TEXT_COLOR_RED;


        }
    }

    private static String getCharFromNumber(int i) {
        return i > 0 && i < 9 ? String.valueOf((char) (i + 64)) : "";
    }

    private static String getNumber(int i) {
        return i > 0 && i < 9 ? Integer.toString(9 - i) : "";
    }

}
