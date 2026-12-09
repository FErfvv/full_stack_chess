package websocket.messages;

import chess.ChessGame;

import java.util.Objects;

/**
 * Represents a Message the server can send through a WebSocket
 * <p>
 * Note: You can add to this class, but you should not alter the existing
 * methods.
 */
public class ServerMessage {
    ServerMessageType serverMessageType;
    ChessGame chessGame;
    String message;
    boolean isFromPlayer;

    public enum ServerMessageType {
        LOAD_GAME,
        ERROR,
        NOTIFICATION,
        GAME_STATE_CHANGE,
    }

    public ServerMessage() {
    }

    public ServerMessage(ServerMessageType type, ChessGame game, String message, boolean isFromPlayer) {
        this.serverMessageType = type;
        this.chessGame = game;
        this.message = message;
        this.isFromPlayer = isFromPlayer;
    }

    public ServerMessageType getServerMessageType() {
        return this.serverMessageType;
    }

    public void setServerMessageType(ServerMessageType serverMessageType) {
        this.serverMessageType = serverMessageType;
    }

    public boolean isFromOtherPlayer() {
        return isFromPlayer;
    }

    public ChessGame getChessGame() {
        return this.chessGame;
    }

    public void setChessGame(ChessGame chessGame) {
        this.chessGame = chessGame;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServerMessage that)) {
            return false;
        }
        return getServerMessageType() == that.getServerMessageType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getServerMessageType());
    }
}
