package server.websocket;

import chess.InvalidMoveException;
import com.google.gson.Gson;
import exceptions.BasicResponseException;
import exceptions.DataAccessException;
import exceptions.UnauthorizedException;
import exceptions.WebSocketException;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsCloseHandler;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsMessageHandler;
import model.requests.AuthRequest;
import server.ServerHandler;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final WebSocketGameManager connections = new WebSocketGameManager();

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) throws IOException {
        try {
            checkUserCommand(ctx);
        } catch (Exception e) {
            e.printStackTrace();
            ServerMessage error = new ServerMessage();
            error.setServerMessageType(ServerMessage.ServerMessageType.ERROR);
            String message = e.getMessage() != null ? e.getMessage() : "Unknown Error in handling message";
            error.setMessage(message);
            ctx.session.getRemote().sendString(new Gson().toJson(error));
        }
    }

    private void checkUserCommand(WsMessageContext ctx) throws BasicResponseException, IOException {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        AuthRequest authRequest = new AuthRequest(command.getAuthToken());
        String username = ServerHandler.USER_SERVICE.checkAuth(authRequest);

        switch (command.getCommandType()) {
            case CONNECT: {
                connections.addPlayerSessionToGame(authRequest, username, ctx.session, command);
                break;
            }
            case OBSERVE: {
                connections.addObserverSessionToGame(authRequest, username, ctx.session, command);
                break;
            }
            case MAKE_MOVE: {
                connections.makeMove(authRequest, username, command, ctx.session);
                break;
            }
            case LEAVE: {
                System.out.println("Leaving");
                break;
            }
            case RESIGN: {
                System.out.println("Resigning");
                break;
            }
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed: status=" + ctx.status() + " reason=" + ctx.reason());
    }

}