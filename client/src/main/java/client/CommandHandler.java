package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import client.websocket.WebSocketFacade;
import exceptions.BasicResponseException;
import model.AuthData;
import model.responses.GameListResponseData;
import model.responses.ListGamesResponse;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.util.ArrayList;
import java.util.Collection;

public class CommandHandler {
    private static ServerFacade facade;
    private static String serverUrl;
    private ListGamesResponse gameList;
    private int gameID;
    private ChessGame currentGame;
    private ClientUI clientUI;
    private WebSocketFacade webSocketFacade;
    private AuthData authData;
    private ChessGame.TeamColor clientTeamColor = null;
    private boolean isGameOver = false;
    // This is used by the UI to prevent printing out the scanner twice.
    private static boolean wsCommunicating = false;
    private boolean isObserving = false;
    private GameState gameState = GameState.PREGAME;
    private int numPlayersJoined = 0;

    private enum GameState {
        PREGAME,
        PLAYING,
        FINISHED
    }


    public CommandHandler(String url, ClientUI ui) throws BasicResponseException {
        serverUrl = url;
        facade = new ServerFacade(serverUrl);
        clientUI = ui;
        authData = null;
        currentGame = new ChessGame();
    }

    public boolean isWsCommunicating() {
        return wsCommunicating;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    public void register(String[] params) throws BasicResponseException {
        authData = facade.register(params);
    }

    public boolean isObserving() {
        return isObserving;
    }

    public void login(String[] params) throws BasicResponseException {
        authData = facade.login(params);
    }

    public void logout() throws BasicResponseException {
        facade.logout();
    }

    public void createGame(String[] params) throws BasicResponseException {
        gameID = facade.createGame(params);
    }

    public ListGamesResponse listGames() throws BasicResponseException {
        gameList = facade.listGames();
        return gameList;
    }

    public ChessGame getCurrentGame() {
        return currentGame;
    }

    public ChessGame.TeamColor getTeamColor() {
        return clientTeamColor;
    }

    public ChessGame joinGame(String[] params) throws BasicResponseException {
        int gameId;
        try {
            gameId = Integer.parseInt(params[0]);
        } catch (Exception e) {
            throw new BasicResponseException("{'message':'Error: the game ID needs to be a valid integer'}", 400);
        }
        gameList = facade.listGames();
        if (gameList != null && gameList.getGames().size() >= gameId && gameId > 0) {
            gameId = gameList.getGames().get(gameId - 1).gameID();
        }
        this.gameID = gameId;
        String playerColor = params[1].toUpperCase();
        facade.joinGame(playerColor, Integer.toString(gameId));
        clientTeamColor = playerColor.equals("WHITE") ? ChessGame.TeamColor.WHITE : ChessGame.TeamColor.BLACK;
        currentGame = new ChessGame();
        webSocketFacade = new WebSocketFacade(serverUrl, this);
        gameState = GameState.PREGAME;
        webSocketFacade.wsConnect(authData, gameId, UserGameCommand.CommandType.CONNECT);
        isGameOver = false;
        wsCommunicating = true;
        return currentGame;
    }

    public GameListResponseData observeGame(String[] params) throws BasicResponseException {
        int gameId = Integer.parseInt(params[0]);
        gameList = facade.listGames();
        this.gameID = gameId;
        if (gameList == null) {
            throw new BasicResponseException("{ 'message': 'Error: there are currently no games to observe.'}", 403);
        }
        if (gameList.getGames().size() >= gameId && gameId > 0) {
            gameId = gameList.getGames().get(gameId - 1).gameID();
        } else {
            throw new BasicResponseException("{ 'message': 'Error: requested game does not exist.'} ", 403);
        }
        webSocketFacade = new WebSocketFacade(serverUrl, this);
        isObserving = true;
        wsCommunicating = true;
        numPlayersJoined = 0;
        webSocketFacade.wsConnect(authData, gameId, UserGameCommand.CommandType.OBSERVE);
        return gameList.getGames().get(gameId - 1);
    }

    public void leaveGame() throws BasicResponseException {
        webSocketFacade.leave(authData, this.gameID);
        isGameOver = true;
        isObserving = false;
    }

    public void resign() throws BasicResponseException {
        webSocketFacade.resign(authData, this.gameID);
        isGameOver = true;
    }

    // When receiving a message from WS, this is what is called
    public void updateUser(ServerMessage msg) {
        if (isObserving) {
            updateObserverUser(msg);
            return;
        }
        switch (msg.getServerMessageType()) {
            case ServerMessage.ServerMessageType.LOAD_GAME: {
                wsCommunicating = false;
                currentGame = msg.getGame();
                clientUI.renderGame(null, true);
                if (msg.isGameInProgress()) {
                    changeState(msg);
                }

                clientUI.prompt();
                break;
            }
            case ServerMessage.ServerMessageType.NOTIFICATION: {
                clientUI.printMessage(msg);
                clientUI.printRawString("\n");

                if (msg.isFromOtherPlayer() && gameState == GameState.PREGAME && msg.isGameInProgress()) {
                    changeState(msg);
                }

                wsCommunicating = false;
                if (msg.isFromOtherPlayer() && gameState == GameState.PREGAME) {
                    changeState(msg);
                }
                if (msg.getMessage().contains("checkmated")) {
                    clientUI.setState(State.GAMEOVER);
                }
                if (msg.getMessage().contains("over") || msg.getMessage().contains("resign")) {
                    clientUI.setState(State.GAMEOVER);
                }
                clientUI.prompt();
                break;
            }
            case ServerMessage.ServerMessageType.ERROR: {
                clientUI.printErrorMessage(msg);
                wsCommunicating = false;
                clientUI.printRawString("\n");
                clientUI.prompt();
                break;
            }
        }
    }

    public void updateObserverUser(ServerMessage msg) {

        switch (msg.getServerMessageType()) {
            case ServerMessage.ServerMessageType.LOAD_GAME: {
                wsCommunicating = false;
                currentGame = msg.getGame();
                clientUI.renderGame(null, false);

                clientUI.printRawString("\n");
                clientUI.prompt();
                break;
            }
            case ServerMessage.ServerMessageType.NOTIFICATION: {
                clientUI.printMessage(msg);
                clientUI.printRawString("\n");
                wsCommunicating = false;
                clientUI.prompt();
                break;
            }
            case ServerMessage.ServerMessageType.ERROR: {
                clientUI.printErrorMessage(msg);
                wsCommunicating = false;
                clientUI.prompt();
                break;
            }
        }
    }

    public void changeState(ServerMessage msg) {
        if (!isObserving) {
            clientUI.setState(State.PLAYINGGAME);
        }
        gameState = GameState.PLAYING;
    }

    public void move(String[] params) throws BasicResponseException {
        try {
            ChessPosition start = parsePosition(params[0]);
            ChessPosition end = parsePosition(params[1]);
            ChessMove move = new ChessMove(start, end, getPromotionPiece(start, end));
            webSocketFacade.move(authData, gameID, move);
            wsCommunicating = true;
        } catch (Exception e) {
            e.printStackTrace();
            throw new BasicResponseException("{'message':'Error: invalid move format. Example: move e2 e4'}", 400);
        }
    }

    private ChessPosition parsePosition(String position) {
        position = position.toLowerCase();
        int col = position.charAt(0) - 'a' + 1;
        int row = Character.getNumericValue(position.charAt(1));
        return new ChessPosition(row, col);
    }

    private ChessPiece.PieceType getPromotionPiece(ChessPosition start, ChessPosition end) {
        if (currentGame.getBoard().getPiece(start) == null) {
            return null;
        }
        if (currentGame.getBoard().getPiece(start).getPieceType() != ChessPiece.PieceType.PAWN) {
            return null;
        }
        if ((getTeamColor() == ChessGame.TeamColor.WHITE && end.getRow() == 8)
                || getTeamColor() == ChessGame.TeamColor.BLACK && end.getRow() == 1) {
            return clientUI.getPromotionPiece();
        }
        return null;
    }

    public ArrayList<ChessPosition> getPiecePossibleMoves(String[] params) throws BasicResponseException {
        ChessPosition start;
        try {
            start = parsePosition(params[0]);
        } catch (Exception e) {
            System.out.println(e.getMessage());
            throw new BasicResponseException("{'message':'Error: invalid highlight. Example: highlight e2'} ", 400);
        }
        Collection<ChessMove> moves = currentGame.validMoves(start);
        if (moves == null) {
            throw new BasicResponseException("{'message':'Error: invalid highlight. Select a spot with a piece'}", 400);
        }
        ArrayList<ChessPosition> possibleEndPositions = new ArrayList<>();

        for (ChessMove move : moves) {
            possibleEndPositions.add(move.getEndPosition());
        }
        return possibleEndPositions;

    }


}
