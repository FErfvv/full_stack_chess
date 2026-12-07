package server.websocket;

import java.io.IOException;
import java.util.HashMap;
import java.util.Objects;

import chess.ChessGame;
import com.google.gson.Gson;
import exceptions.DataAccessException;
import exceptions.WebSocketException;
import exceptions.UnauthorizedException;
import model.GameData;
import model.requests.AuthRequest;
import model.responses.GameListResponseData;
import org.eclipse.jetty.websocket.api.Session;
import server.ServerHandler;
import service.UserService;
import websocket.messages.ServerMessage;

import static websocket.messages.ServerMessage.ServerMessageType.LOAD_GAME;
import static websocket.messages.ServerMessage.ServerMessageType.NOTIFICATION;

public class WebSocketGameManager {
    HashMap<Integer, PlayerSessionContainer> gameList = new HashMap<>();

    public WebSocketGameManager() {
    }

    public boolean sendMessageToOtherPlayer(ServerMessage message, Session currentSession) throws IOException {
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
            otherPlayer.getRemote().sendString(new Gson().toJson(message));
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
    public void addPlayerSessionToGame(AuthRequest authRequest, String username, Session session) throws UnauthorizedException, DataAccessException, WebSocketException {
        // Gets the id of the game with that user. if there is none, throw an exception
        int gameID = ServerHandler.USER_SERVICE.getGameWithUser(authRequest, username);
        if (gameID == -1) {
            throw new WebSocketException("Error while adding Player Session to Game");
        }

        // pulls the gameData from the database for that game
        GameData gameData = ServerHandler.USER_SERVICE.getGame(Integer.toString(gameID));
        Gson gson = new Gson();
        // Creates a copy of that game to not modify the original game
        GameData gameCopy = gson.fromJson(gson.toJson(gameData), GameData.class);
        ChessGame chessGame = gameCopy.chessGame();
        // Default message type is LOAD_GAME
        ServerMessage.ServerMessageType messageType = LOAD_GAME;
        PlayerSessionContainer game = gameList.get(gameID);
        boolean alreadyExists = game != null;

        // If the other player hasn't joined, it creates a new session container and sets defaults
        if (!alreadyExists) {
            game = new PlayerSessionContainer();
            gameList.put(gameID, game);
            chessGame = null;
            messageType = NOTIFICATION;
        }

        if (Objects.equals(gameCopy.blackUsername(), username)) {
            game.setPlayerBlack(session);
        } else {
            game.setPlayerWhite(session);
        }

        if (session.isOpen()) {
            ServerMessage message = new ServerMessage(messageType, chessGame);
            try {
                session.getRemote().sendString(new Gson().toJson(message));
                sendMessageToOtherPlayer(message, session);
            } catch (IOException e) {
                throw new WebSocketException("Problem while converting response to Json");
            }
        }
    }
}
