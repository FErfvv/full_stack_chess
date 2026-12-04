package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsCloseHandler;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsMessageHandler;
import websocket.commands.UserGameCommand;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final WebSocketGameManager connections = new WebSocketGameManager();

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
        connections.addPlayerSessionToGame(ctx.session);
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        try {
            /**
             UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
             switch (command.getCommandType()) {
             case CONNECT -> System.out.println("Connected");
             case MAKE_MOVE -> System.out.println("Made Move");
             case LEAVE -> System.out.println("Leaving");
             case RESIGN -> System.out.println("Resigning");
             }
             **/
            connections.sendMessage(ctx.message(), ctx.session);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }

}