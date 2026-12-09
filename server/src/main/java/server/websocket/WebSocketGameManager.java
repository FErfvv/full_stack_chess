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

    public boolean sendMessageToOtherPlayer(ServerMessage message, Session currentSession) throws WebSocketException {
        Session otherPlayer = null;
        for (PlayerSessionContainer playerSessionContainer : gameList.values()) {
            if (playerSessionContainer.getPlayerBlack() == currentSession || playerSessionContainer.getPlayerWhite() == currentSession) {
                otherPlayer = playerSessionContainer.getOtherPlayer(currentSession);
            }
        }
        if (otherPlayer == null) {
            return false;
        }
        if (otherPlayer.isOpen()) {
            try {
                otherPlayer.getRemote().sendString(new Gson().toJson(message));
            } catch (IOException e) {
                throw new WebSocketException("Problem while converting response to Json");
            }
            return true;
        }
        return false;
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
    public void addPlayerSessionToGame(AuthRequest authRequest, String username, Session session) throws BasicResponseException, IOException {
        // Gets the id of the game with that user. if there is none, throw an exception
        int gameID = getGameID(authRequest, username);
        GameData gameCopy = getChessGameData(gameID);

        // Default message type is LOAD_GAME

        ServerMessage.ServerMessageType messageType = LOAD_GAME;
        PlayerSessionContainer game = gameList.get(gameID);
        boolean alreadyExists = game != null;
        String message = "Please wait while we find you an opponent...";
        // The game hasn't been made yet, it creates a new session container and sets defaults
        if (!alreadyExists) {
            game = new PlayerSessionContainer();
            gameList.put(gameID, game);
            gameCopy.setChessGame(null);
            messageType = NOTIFICATION;
        } else {
            if (checkIfHasPlayers(game)) {
                message = String.format("%s has joined the game. White will play first", getOpponentName(gameCopy, username));
            } else {
                messageType = NOTIFICATION;
                gameCopy.setChessGame(null);
            }
        }


        if (Objects.equals(gameCopy.blackUsername(), username)) {
            game.setPlayerBlack(session);
        } else {
            game.setPlayerWhite(session);
        }

        if (session.isOpen()) {
            ServerMessage serverMessage = new ServerMessage(messageType, gameCopy.chessGame(), message);
            sendMessage(serverMessage, session);
            sendMessageToOtherPlayer(serverMessage, session);
        }
        ServerMessage messageToObservers = new ServerMessage(NOTIFICATION, gameCopy.chessGame(), message = String.format("%s has joined the game", getOpponentName(gameCopy, username)));
        messageAllObservers(messageToObservers, game);
        sendMessageToOtherPlayer(messageToObservers, session);
    }

    private boolean checkIfHasPlayers(PlayerSessionContainer game) {
        return (!Objects.equals(game.getPlayerBlack(), null) || !Objects.equals(game.getPlayerWhite(), null));
    }

    public void addObserverSessionToGame(AuthRequest authRequest, String username, Session session, UserGameCommand command) throws BasicResponseException {
        int gameID = ServerHandler.USER_SERVICE.getGame(Integer.toString(command.getGameID())).gameID();

        GameData gameCopy = getChessGameData(gameID);

        PlayerSessionContainer game = gameList.get(gameID);
        // If the other player hasn't joined, it creates a new session container and sets defaults
        if (game == null) {
            game = new PlayerSessionContainer();
            gameList.put(gameID, game);
            gameCopy.setChessGame(null);
        }

        game.addGameObserver(session);
        ServerMessage msg = new ServerMessage(DISPLAY_OBSERVED_GAME, gameCopy.chessGame(), "You are now observing");
        sendMessage(msg, session);
    }

    private void messageAllObservers(ServerMessage msg, PlayerSessionContainer game) throws IOException {
        for (Session session : game.getObserverList()) {
            session.getRemote().sendString(new Gson().toJson(msg));
        }
    }

    public String getOpponentName(GameData data, String username) {
        if (Objects.equals(data.blackUsername(), username)) {
            return data.whiteUsername();
        }
        return data.blackUsername();
    }

    public void makeMove(
            AuthRequest authRequest,
            String username,
            UserGameCommand command,
            Session session)

            throws BasicResponseException, IOException {

        int gameID = getGameID(authRequest, username);
        GameData chessGameData = getChessGameData(gameID);
        ChessGame chessGame = chessGameData.chessGame();

        try {
            chessGame.makeMove(command.getChessMove());
        } catch (InvalidMoveException e) {
            throw new BasicResponseException("Invalid Move", BasicResponseException.BAD_REQUEST);
        } catch (Exception e) {
            throw new BasicResponseException(String.format("Server Error: %s", e.getMessage()), BasicResponseException.SERVER_ERROR);
        }
        chessGameData.setChessGame(chessGame);
        ServerHandler.USER_SERVICE.updateGame(chessGameData);

        ServerMessage serverResponse = new ServerMessage(ENDGAME, chessGame, "");

        if (chessGame.isInCheckmate(chessGame.getTeamTurn())) {
            serverResponse.setMessage(String.format("%s, checkmate", chessGame.getTeamTurn()));
        } else if (chessGame.isInCheck(chessGame.getTeamTurn())) {
            serverResponse.setServerMessageType(NOTIFICATION);
            serverResponse.setMessage(String.format("%s is in check!", chessGame.getTeamTurn()));
        } else if (chessGame.isInStalemate(chessGame.getTeamTurn())) {
            serverResponse.setMessage(String.format("%s, stalemate", chessGame.getTeamTurn()));
        } else {
            serverResponse.setServerMessageType(LOAD_GAME);
            serverResponse.setMessage("");
        }
        System.out.println("Sending message");
        System.out.println("Message Type: " + serverResponse.getServerMessageType());
        sendMessage(serverResponse, session);
        sendMessageToOtherPlayer(serverResponse, session);

        if (serverResponse.getServerMessageType() == LOAD_GAME) {
            serverResponse.setServerMessageType(NOTIFICATION);
            serverResponse.setMessage(username + " has moved: " + convertChessMoveToText(command.getChessMove()));
            messageAllObservers(serverResponse, gameList.get(gameID));
            sendMessageToOtherPlayer(serverResponse, session);
        }
        serverResponse.setServerMessageType(DISPLAY_OBSERVED_GAME);
        messageAllObservers(serverResponse, gameList.get(gameID));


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

    private ChessPosition parsePosition(String position) {
        position = position.toLowerCase();
        int col = position.charAt(0) - 'a' + 1;
        int row = Character.getNumericValue(position.charAt(1));
        return new ChessPosition(row, col);
    }

    public GameData getChessGameData(int gameID) throws DataAccessException {
        // pulls the gameData from the database for that game
        GameData gameData = ServerHandler.USER_SERVICE.getGame(Integer.toString(gameID));
        Gson gson = new Gson();
        // Creates a copy of that game to not modify the original game
        return gson.fromJson(gson.toJson(gameData), GameData.class);
    }

    public int getGameID(AuthRequest authRequest, String username) throws WebSocketException, UnauthorizedException, DataAccessException {
        int gameID = ServerHandler.USER_SERVICE.getGameWithUser(authRequest, username);
        if (gameID == -1) {
            throw new WebSocketException("Error while adding Player Session to Game");
        }
        return gameID;
    }

    private void sendMessage(ServerMessage msg, Session session) throws BasicResponseException {
        try {
            session.getRemote().sendString(new Gson().toJson(msg));
        } catch (IOException e) {
            throw new WebSocketException("Problem while converting response to Json");
        } catch (Exception e) {
            throw new BasicResponseException(String.format("Error: %s", e.getMessage()), BasicResponseException.SERVER_ERROR);
        }
    }
}
