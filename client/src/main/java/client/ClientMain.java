package client;

import chess.*;
import exceptions.BasicResponseException;

public class ClientMain {
    public static void main(String[] args) {
        String serverUrl = "http://localhost:8080";
        try {
            ClientUI client = new ClientUI(serverUrl);
            client.run();
        } catch (Throwable ex) {
            System.out.printf("Unable to start server: %s%n", ex.getMessage());
        }

    }
}
