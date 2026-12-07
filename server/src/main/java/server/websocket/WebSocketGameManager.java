package server.websocket;

import java.io.IOException;
import java.util.HashMap;

import exceptions.DataAccessException;
import exceptions.UnauthorizedException;
import org.eclipse.jetty.websocket.api.Session;
import server.ServerHandler;
import websocket.commands.UserGameCommand;

public class WebSocketGameManager {
    HashMap<Integer, PlayerSessionContainer> gameList = new HashMap<>();
    PlayerSessionContainer testGame;

    public WebSocketGameManager() {
        testGame = new PlayerSessionContainer();
    }

    public void sendMessage(String message, Session session) throws IOException {
        Session otherPlayer = testGame.getOtherPlayer(session);
        if (otherPlayer.isOpen()) {
            otherPlayer.getRemote().sendString(message);
        }
    }

    public void addPlayerSessionToGame(UserGameCommand command, Session session) throws UnauthorizedException, DataAccessException {
        ServerHandler.USER_SERVICE.checkAuth(command.getAuthToken());
        // Need to make sure it adds the player to the right position.
        if (testGame.getPlayerBlack() == null) {
            testGame.setPlayerBlack(session);
        } else {
            testGame.setPlayerWhite(session);
        }
    }
}
