package server;

import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataaccess.sql.DataBaseDataAccess;
import exceptions.*;
import io.javalin.*;
import io.javalin.http.Context;
import model.AuthData;
import model.responses.GameListResponseData;
import server.websocket.WebSocketHandler;
import service.UserService;

import java.util.List;
import java.util.Map;
import java.util.Objects;


public class Server {
    
    private final Javalin javalin;
    private final WebSocketHandler webSocketHandler = new WebSocketHandler();

    public Server() {

        javalin = Javalin.create(config -> config.staticFiles.add("web"));
        javalin.post("/user", Server::register);
        javalin.post("/session", Server::login);
        javalin.delete("/session", Server::logout);
        javalin.post("/game", Server::createGame);
        javalin.delete("/db", Server::clear);
        javalin.get("/game", Server::listGames);
        javalin.put("/game", Server::joinGame);
        javalin.ws("/ws", ws -> {
            ws.onConnect(webSocketHandler);
            ws.onMessage(webSocketHandler);
            ws.onClose(webSocketHandler);
        });

        javalin.exception(BasicResponseException.class, this::exceptionHandler);

        // Register your endpoints and exception handlers here.

    }

    private void exceptionHandler(BasicResponseException ex, Context ctx) {
        ctx.status(ex.getHttpCode());
        ctx.result(ex.getJsonMessage());
    }

    private static void register(Context ctx) throws BadRequestException, UsernameAlreadyTakenException, DataAccessException {
        AuthData myData = ServerHandler.register(ctx.body());
        ctx.contentType("application/json");
        ctx.result(new Gson().toJson(Map.of("username", myData.username(), "authToken", myData.authToken())));
        ctx.status(200);
    }

    private static void login(Context ctx) throws UnauthorizedException, BadRequestException, DataAccessException {
        AuthData myData = ServerHandler.login(ctx.body());
        ctx.contentType("application/json");
        ctx.result(new Gson().toJson(Map.of("username", myData.username(), "authToken", myData.authToken())));
        ctx.status(200);
    }

    private static void logout(Context ctx) throws UnauthorizedException, BadRequestException, DataAccessException {
        ServerHandler.logout(Objects.requireNonNull(ctx.header("Authorization")));
        ctx.status(200);
    }

    private static void createGame(Context ctx) throws UnauthorizedException, BadRequestException, DataAccessException {
        int gameId = ServerHandler.createGame(Objects.requireNonNull(ctx.header("Authorization")), ctx.body());
        ctx.result(new Gson().toJson(Map.of("gameID", gameId)));
        ctx.status(200);
    }

    private static void listGames(Context ctx) throws UnauthorizedException, BadRequestException, DataAccessException {
        List<GameListResponseData> gameDataList = ServerHandler.listGames(Objects.requireNonNull(ctx.header("Authorization")));
        ctx.result(new Gson().toJson(Map.of("games", gameDataList)));
        ctx.status(200);
    }

    private static void joinGame(Context ctx)
            throws ColorTakenException,
            UnauthorizedException,
            BadRequestException,
            NoGameException,
            DataAccessException {
        ServerHandler.addUserToGame(Objects.requireNonNull(ctx.header("Authorization")), ctx.body());
        ctx.status(200);
    }

    public static void clear(Context ctx) throws DataAccessException {
        ServerHandler.clearDb();
        ctx.status(200);
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }


}
