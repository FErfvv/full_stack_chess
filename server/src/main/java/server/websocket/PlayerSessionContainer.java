package server.websocket;

import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.common.WebSocketSession;

import java.lang.reflect.Array;
import java.util.ArrayList;

public class PlayerSessionContainer {
    private ArrayList<Session> observerList = new ArrayList<>();

    private boolean gameInProgress = false;

    public void setGameInProgress(boolean gameInProgress) {
        this.gameInProgress = gameInProgress;
    }

    public boolean isGameInProgress() {
        return gameInProgress;
    }

    public Session getPlayerWhite() {
        return playerWhite;
    }

    public Session getPlayerBlack() {
        return playerBlack;
    }

    private Session playerWhite;
    private Session playerBlack;


    public void setPlayerWhite(Session playerWhite) {
        this.playerWhite = playerWhite;
    }

    public void setPlayerBlack(Session playerBlack) {
        this.playerBlack = playerBlack;
    }

    public void addGameObserver(Session observer) {
        this.observerList.add(observer);
    }

    public Session getOtherPlayer(Session currentSession) {
        return currentSession == this.playerBlack ? this.playerWhite : this.playerBlack;
    }

    public ArrayList<Session> getObserverList() {
        return this.observerList;
    }
}
