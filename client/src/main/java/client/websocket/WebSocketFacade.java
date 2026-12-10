package client.websocket;

import chess.ChessGame;
import chess.ChessMove;
import client.ClientUI;
import client.CommandHandler;
import com.google.gson.Gson;
import exceptions.BasicResponseException;
import jakarta.websocket.*;
import model.AuthData;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketFacade extends Endpoint {

    private CommandHandler commandHandler;
    private Session session;

    public WebSocketFacade(String url, CommandHandler cmd) throws BasicResponseException {
        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");
            this.commandHandler = cmd;

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            //set message handler
            this.session.addMessageHandler(new MessageHandler.Whole<String>() {
                @Override
                public void onMessage(String rawMessage) {
                    ServerMessage serverMessage = new Gson().fromJson(rawMessage, ServerMessage.class);
                    commandHandler.updateUser(serverMessage);
                }
            });
        } catch (DeploymentException | IOException | URISyntaxException ex) {
            throw new BasicResponseException(ex.getMessage(), 500);
        }
    }

    // Required by Superclass but does not need to do anything
    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {

    }

    @Override
    public void onClose(Session session, CloseReason closeReason) {
    }

    @Override
    public void onError(Session session, Throwable thr) {
    }

    public void wsConnect(AuthData authdata, int gameID, UserGameCommand.CommandType type) throws BasicResponseException {
        sendMessage(new UserGameCommand(type, authdata.authToken(), gameID, null));
    }


    public void move(AuthData authdata, int gameID, ChessMove move) throws BasicResponseException {
        sendMessage(new UserGameCommand(UserGameCommand.CommandType.MAKE_MOVE, authdata.authToken(), gameID, move));
    }

    public void leave(AuthData authData, int gameID) throws BasicResponseException {
        sendMessage(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authData.authToken(), gameID, null));
        try {
            session.close();
        } catch (IOException e) {
            throw new BasicResponseException("Error while trying to close ws session", BasicResponseException.SERVER_ERROR);
        }
    }

    public void sendMessage(UserGameCommand command) throws BasicResponseException {
        try {
            this.session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch (IOException e) {
            throw new BasicResponseException(e.getMessage(), BasicResponseException.SERVER_ERROR);
        }
    }

    public void resign(AuthData authdata, int gameID) throws BasicResponseException {
        sendMessage(new UserGameCommand(UserGameCommand.CommandType.RESIGN, authdata.authToken(), gameID, null));

    }


}
