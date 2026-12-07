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

public class WebSocketGameManager {
    HashMap<Integer, PlayerSessionContainer> gameList = new HashMap<>();
    PlayerSessionContainer testGame;


    public WebSocketGameManager() {
        testGame = new PlayerSessionContainer();
    }

    public boolean sendMessageToOtherPlayer(ServerMessage message, Session currentSession) throws IOException {
        Session otherPlayer = testGame.getOtherPlayer(currentSession);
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
        // Need to make sure it adds the player to the right position.
        int gameID = ServerHandler.USER_SERVICE.getGameWithUser(authRequest, username);
        if (gameID == -1) {
            throw new WebSocketException("Error while adding Player Session to Game");
        }

        GameData gameData = ServerHandler.USER_SERVICE.getGame(Integer.toString(gameID));
        Gson gson = new Gson();
        GameData gameCopy = gson.fromJson(gson.toJson(gameData), GameData.class);
        ChessGame chessGame = gameCopy.chessGame();

        PlayerSessionContainer game = gameList.get(gameID);
        boolean alreadyExists = game != null;

        if (!alreadyExists) {
            game = new PlayerSessionContainer();
            gameList.put(gameID, game);
            chessGame = null;
        }

        if (Objects.equals(gameCopy.blackUsername(), username)) {
            game.setPlayerBlack(session);
        } else {
            game.setPlayerWhite(session);
        }

        if (session.isOpen()) {
            ServerMessage message = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, chessGame);
            try {
                session.getRemote().sendString(new Gson().toJson(message));
                if (!sendMessageToOtherPlayer(message, session)) {
                    throw new WebSocketException("Problem while message other player");
                }
            } catch (IOException e) {
                throw new WebSocketException("Problem while converting response to Json");
            }
        }
    }
}
