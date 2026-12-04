package server.websocket;

import org.eclipse.jetty.websocket.common.WebSocketSession;

import java.io.IOException;
import java.util.HashMap;

import org.eclipse.jetty.websocket.api.Session;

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

    public void addPlayerSessionToGame(Session session) {
        if (testGame.getPlayerBlack() == null) {
            testGame.setPlayerBlack(session);
        } else {
            testGame.setPlayerWhite(session);
        }
    }
}
