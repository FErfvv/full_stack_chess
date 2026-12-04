package server.websocket;

import org.eclipse.jetty.websocket.common.WebSocketSession;

import java.lang.reflect.Array;
import java.util.ArrayList;

public class PlayerSessionContainer {
    ArrayList<WebSocketSession> observerList = new ArrayList<>();
    WebSocketSession playerWhite;
    WebSocketSession playerBlack;


    public void setPlayerWhite(WebSocketSession playerWhite) {
        this.playerWhite = playerWhite;
    }

    public void setPlayerBlack(WebSocketSession playerBlack) {
        this.playerBlack = playerBlack;
    }

    public void addGameObserver(WebSocketSession observer) {
        this.observerList.add(observer);
    }

    public WebSocketSession getOtherPlayer(WebSocketSession currentSession) {
        return currentSession == this.playerBlack ? this.playerWhite : this.playerBlack;
    }

    public ArrayList<WebSocketSession> getObserverList() {
        return this.observerList;
    }
}
