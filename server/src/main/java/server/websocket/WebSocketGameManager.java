package server.websocket;

import java.io.IOException;
import java.util.HashMap;

import chess.ChessGame;
import exceptions.DataAccessException;
import exceptions.WebSocketException;
import exceptions.UnauthorizedException;
import model.requests.AuthRequest;
import org.eclipse.jetty.websocket.api.Session;
import server.ServerHandler;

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

    public void addPlayerSessionToGame(AuthRequest authRequest, String username, Session session) throws UnauthorizedException, DataAccessException, WebSocketException {
        // Need to make sure it adds the player to the right position.
        ChessGame.TeamColor teamColor = ServerHandler.USER_SERVICE.checkTeamColor(authRequest, username);
        if (teamColor == ChessGame.TeamColor.BLACK) {
            testGame.setPlayerBlack(session);
        } else if (teamColor == ChessGame.TeamColor.WHITE) {
            testGame.setPlayerWhite(session);
        } else {
            throw new WebSocketException("Error while adding Player Session to Game");
        }
    }
}
