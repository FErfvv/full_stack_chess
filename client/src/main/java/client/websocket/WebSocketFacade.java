package client.websocket;

import client.ClientUI;
import client.CommandHandler;
import com.google.gson.Gson;
import exceptions.BasicResponseException;
import jakarta.websocket.*;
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
}
