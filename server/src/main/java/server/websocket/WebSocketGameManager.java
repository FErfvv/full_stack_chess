package server.websocket;

import java.io.IOException;
import java.util.HashMap;
import java.util.Objects;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import exceptions.*;
import model.GameData;
import model.requests.AuthRequest;
import model.responses.GameListResponseData;
import org.eclipse.jetty.websocket.api.Session;
import server.ServerHandler;
import service.UserService;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import static websocket.messages.ServerMessage.ServerMessageType.*;

public class WebSocketGameManager {
    HashMap<Integer, PlayerSessionContainer> gameList = new HashMap<>();

    public WebSocketGameManager() {
    }


    private boolean hasOtherPlayerJoined(PlayerSessionContainer container, ChessGame.TeamColor teamColor) {
        if (teamColor == ChessGame.TeamColor.BLACK) {
            return container.getPlayerWhite() != null;
        } else {
            return container.getPlayerBlack() != null;
        }
    }

    private void addPlayerToCorrectColor(PlayerSessionContainer container, ChessGame.TeamColor teamColor, Session session) {
        if (teamColor == ChessGame.TeamColor.BLACK) {
            container.setPlayerBlack(session);
        } else {
            container.setPlayerWhite(session);
        }
    }

    /**
     *
     * @param authRequest
     * @param username
     * @param session
     * @return
     * @throws UnauthorizedException
     * @throws DataAccessException
     * @throws WebSocketException    Adds the player ws session to the instance of the game. If the
     *                               instance of the game does not exist yet (meaning a player hasn't joined)
     *                               it creates that instance and then returns false to let the program know
     *                               that the other player hasn't joined yet.
     */
    public void addPlayerSessionToGame(AuthRequest authRequest, String username, Session session, UserGameCommand command) throws BasicResponseException, IOException {
        // Gets the id of the game with that user. if there is none, throw an exception
        int gameID = command.getGameID();
        GameData gameCopy = getChessGameData(gameID);
        // Creates container for game if it doesn't exist already
        if (!gameList.containsKey(gameID)) {
            gameList.put(gameID, new PlayerSessionContainer());
        }

        PlayerSessionContainer gameContainer = gameList.get(gameID);

        ChessGame.TeamColor playerColor = ChessGame.TeamColor.WHITE;
        // Adds session to container
        if (Objects.equals(gameCopy.blackUsername(), username)) {
            playerColor = ChessGame.TeamColor.BLACK;
        }

        addPlayerToCorrectColor(gameContainer, playerColor, session);

        ServerMessage response = new ServerMessage(LOAD_GAME, gameCopy.chessGame(), "", true);
        if (hasOtherPlayerJoined(gameContainer, playerColor)) {
            response.setMessage("All Players have joined. The game is ready to start!");
        }
        sendMessage(response, session);
        ServerMessage notification = new ServerMessage(NOTIFICATION, gameCopy.chessGame(), username + "has joined the game playing " + playerColor, true);
        sendMessageToAllOtherPlayers(gameContainer, notification, session);
    }

    private boolean checkIfHasPlayers(PlayerSessionContainer game) {
        return (!Objects.equals(game.getPlayerBlack(), null) || !Objects.equals(game.getPlayerWhite(), null));
    }

    public void addObserverSessionToGame(String username, Session session, UserGameCommand command) throws BasicResponseException {
        int gameID = command.getGameID();
        GameData gameCopy = getChessGameData(gameID);
        // Creates container for game if it doesn't exist already
        if (!gameList.containsKey(gameID)) {
            gameList.put(gameID, new PlayerSessionContainer());
        }

        PlayerSessionContainer gameContainer = gameList.get(gameID);
        gameContainer.addGameObserver(session);
        ServerMessage response = new ServerMessage(LOAD_GAME, gameCopy.chessGame(), "", false);
        sendMessage(response, session);
        ServerMessage notification = new ServerMessage(NOTIFICATION, gameCopy.chessGame(), username + "has joined the game as an observer", false);
        sendMessageFromObserver(notification, gameContainer, session);
    }


    public String getOpponentName(GameData data, String username) {
        if (Objects.equals(data.blackUsername(), username)) {
            return data.whiteUsername();
        }
        return data.blackUsername();
    }

    public void makeMove(
            String username,
            UserGameCommand command,
            Session session)

            throws BasicResponseException, IOException {

        ChessGame chessGame = makeMoveAndUpdateGame(command);
        PlayerSessionContainer container = gameList.get(command.getGameID());
        ServerMessage loadGameServerMessage = new ServerMessage(LOAD_GAME, chessGame, "", true);
        sendMessage(loadGameServerMessage, session);
        String message = username + " has moved: " + convertChessMoveToText(command.getChessMove());
        loadGameServerMessage.setMessage(message);
        sendMessageToAllOtherPlayers(container, loadGameServerMessage, session);

        checkEndGameAndNotify(chessGame, session, container);

    }

    private void checkEndGameAndNotify(ChessGame chessGame, Session session, PlayerSessionContainer container) throws BasicResponseException {
        ServerMessage serverResponse = new ServerMessage(NOTIFICATION, chessGame, "", true);

        if (chessGame.isInCheckmate(chessGame.getTeamTurn())) {
            serverResponse.setMessage(String.format("%s has been checkmated", chessGame.getTeamTurn()));
        } else if (chessGame.isInCheck(chessGame.getTeamTurn())) {
            serverResponse.setMessage(String.format("%s is in check!", chessGame.getTeamTurn()));
        } else if (chessGame.isInStalemate(chessGame.getTeamTurn())) {
            serverResponse.setMessage(String.format("%s is in a stalemate", chessGame.getTeamTurn()));
        }

        // if the message has been changed to contain something, it sends the message
        if (!serverResponse.getMessage().isEmpty()) {
            sendMessage(serverResponse, session);
            sendMessageToAllOtherPlayers(container, serverResponse, session);
        }
    }

    private ChessGame makeMoveAndUpdateGame(UserGameCommand command) throws BasicResponseException {
        GameData chessGameData = getChessGameData(command.getGameID());
        ChessGame chessGame = chessGameData.chessGame();
        try {
            chessGame.makeMove(command.getChessMove());
        } catch (InvalidMoveException e) {
            throw new BasicResponseException("Invalid Move", BasicResponseException.BAD_REQUEST);
        } catch (Exception e) {
            throw new BasicResponseException(String.format("Server Error while trying to move piece: %s", e.getMessage()), BasicResponseException.SERVER_ERROR);
        }
        chessGameData.setChessGame(chessGame);
        ServerHandler.USER_SERVICE.updateGame(chessGameData);
        return chessGame;
    }

    private String convertChessMoveToText(ChessMove move) {
        String stringMove = "";
        char colStart = (char) ('a' + move.getStartPosition().getColumn() - 1);
        char colEnd = (char) ('a' + move.getEndPosition().getColumn() - 1);
        return colStart +
                Integer.toString(move.getStartPosition().getRow()) +
                " " +
                colEnd +
                Integer.toString(move.getEndPosition().getRow());
    }

    public GameData getChessGameData(int gameID) throws BasicResponseException {
        // pulls the gameData from the database for that game
        GameData gameData;
        try {
            gameData = ServerHandler.USER_SERVICE.getGame(Integer.toString(gameID));
            Gson gson = new Gson();
        } catch (DataAccessException e) {
            throw new BasicResponseException("Error while trying to get chess game data on move", BasicResponseException.SERVER_ERROR);
        }
        // Creates a copy of that game to not modify the original game
        return gameData;
    }


    private void sendMessage(ServerMessage msg, Session session) throws BasicResponseException {
        if (session == null) {
            System.out.println("Session was null when trying to send message: " + msg);
            return;
        }
        try {
            if (session.isOpen()) {
                session.getRemote().sendString(new Gson().toJson(msg));
            }
        } catch (IOException e) {
            throw new WebSocketException("Problem while sending message " + e.getMessage());
        } catch (Exception e) {
            throw new BasicResponseException(String.format("Error: %s", e.getMessage()), BasicResponseException.SERVER_ERROR);
        }
    }

    private void sendMessageToAllOtherPlayers(PlayerSessionContainer container, ServerMessage msg, Session session) throws BasicResponseException {
        sendMessageToOtherPlayer(msg, container, session);
        messageAllObservers(msg, container, null);
    }

    private void messageAllObservers(ServerMessage msg, PlayerSessionContainer game, Session exception) throws BasicResponseException {
        for (Session session : game.getObserverList()) {
            if (session == exception) {
                continue;
            }
            sendMessage(msg, session);
        }
    }

    public void sendMessageToOtherPlayer(ServerMessage message, PlayerSessionContainer container, Session currentSession) throws BasicResponseException {
        if (currentSession == null) {
            return;
        }
        Session otherPlayer = container.getOtherPlayer(currentSession);
        if (otherPlayer == null) {
            return;
        }
        if (otherPlayer.isOpen()) {
            try {
                otherPlayer.getRemote().sendString(new Gson().toJson(message));
            } catch (IOException e) {
                throw new BasicResponseException(e.getMessage(), BasicResponseException.SERVER_ERROR);
            }
        } else {
            throw new BasicResponseException("Session is not available (sendMessageToOtherPlayer)", BasicResponseException.SERVER_ERROR);
        }
    }

    public void sendMessageFromObserver(ServerMessage message, PlayerSessionContainer container, Session currentSession) throws BasicResponseException {
        sendMessage(message, container.getPlayerBlack());
        sendMessage(message, container.getPlayerWhite());
        messageAllObservers(message, container, currentSession);
    }

    public void leaveGame(String username,
                          UserGameCommand command,
                          Session session) throws BasicResponseException {
        int gameID = command.getGameID();

        GameData chessGameData = getChessGameData(command.getGameID());
        ChessGame chessGame = chessGameData.chessGame();
        PlayerSessionContainer container = gameList.get(gameID);
        boolean gameOver = (session == container.getPlayerBlack() &&
                container.getPlayerWhite() != null) ||
                (session == container.getPlayerWhite() && container.getPlayerBlack() != null);
        ServerMessage gameOverMessage = new ServerMessage(NOTIFICATION, chessGame, username + " has left the game. ", false);

        if (gameOver) {
            try {
                ServerHandler.USER_SERVICE.deleteGame(gameID);
            } catch (DataAccessException e) {
                throw new BasicResponseException("Error while trying to delete game from database", BasicResponseException.SERVER_ERROR);
            }

            gameOverMessage.setMessage(gameOverMessage.getMessage() + "The game is over");
        }

        sendMessageToAllOtherPlayers(gameList.get(gameID), gameOverMessage, session);
    }

    public boolean removeSessionFromGameAndReturnGameOver(int gameID, Session session) throws BasicResponseException {
        if (gameID == -1) {
            gameID = getGameIdFromSession(session);
        }
        GameData chessGame = getChessGameData(gameID);
        PlayerSessionContainer container = gameList.get(gameID);
        if (session == container.getPlayerBlack()) {
            container.setPlayerBlack(null);
            chessGame.setBlackUsername(null);
            ServerHandler.USER_SERVICE.updateGame(chessGame);
            // If the opponent has joined already, then the game has started and so the game needs to be over
            return container.getPlayerWhite() != null;
        } else if (session == container.getPlayerWhite()) {
            container.setPlayerWhite(null);
            chessGame.setWhiteUsername(null);
            ServerHandler.USER_SERVICE.updateGame(chessGame);
            return container.getPlayerBlack() != null;
        } else {
            for (Session observer : container.getObserverList()) {
                if (session == observer) {
                    container.getObserverList().remove(session);
                    break;
                }
            }
        }
        return false;
    }

    public int getGameIdFromSession(Session session) {
        for (var entry : gameList.entrySet()) {
            PlayerSessionContainer container = entry.getValue();
            if (session == container.getPlayerBlack() ||
                    session == container.getPlayerWhite() ||
                    container.getObserverList().contains(session)) {
                return entry.getKey();
            }
        }
        return -1;
    }
}

