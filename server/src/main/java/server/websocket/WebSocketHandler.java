package server.websocket;

import com.google.gson.Gson;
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

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final WebSocketGameManager connections = new WebSocketGameManager();

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) throws UnauthorizedException, DataAccessException, WebSocketException {

        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        AuthRequest authRequest = new AuthRequest(command.getAuthToken());
        String username = ServerHandler.USER_SERVICE.checkAuth(authRequest);

        switch (command.getCommandType()) {
            case CONNECT: {
                connections.addPlayerSessionToGame(authRequest, username, ctx.session);
                break;
            }
            case MAKE_MOVE: {
                System.out.println("Made Move");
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
        System.out.println("Websocket closed");
    }

}