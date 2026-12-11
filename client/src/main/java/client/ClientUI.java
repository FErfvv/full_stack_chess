package client;

import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import com.google.gson.Gson;
import exceptions.BasicResponseException;
import model.ErrorResponseMessage;
import model.responses.GameListResponseData;
import model.responses.ListGamesResponse;
import ui.ClientGuiMap;
import websocket.messages.ServerMessage;

import java.util.*;

import static java.util.Map.entry;

public class ClientUI {
    private State state = State.SIGNEDOUT;
    private String serverUrl;
    private CommandHandler commandHandler;

    private static final Map<String, Integer> PRE_LOGIN_CMDS = Map.ofEntries(
            entry("register", 3),
            entry("login", 2),
            entry("quit", 0),
            entry("help", 0)
    );

    private static final Map<String, Integer> POST_LOGIN_CMDS = Map.ofEntries(
            entry("quit", 0),
            entry("create", 1),
            entry("list", 0),
            entry("join", 2),
            entry("observe", 1),
            entry("logout", 0),
            entry("help", 0)
    );

    private static final Map<String, Integer> GAME_CMDS = Map.ofEntries(
            entry("redraw", 0),
            entry("move", 2),
            entry("leave", 0),
            entry("resign", 0),
            entry("help", 0),
            entry("highlight", 1)
    );

    private static final Map<String, Integer> OBSERVE_CMDS = Map.ofEntries(
            entry("leave", 0),
            entry("help", 0),
            entry("highlight", 1),
            entry("redraw", 0)
    );

    public ClientUI(String url) throws BasicResponseException {
        commandHandler = new CommandHandler(url, this);
    }

    public void run() throws BasicResponseException {
        System.out.println("Welcome to Chess. Type Help to get started.");
        Scanner scanner = new Scanner(System.in);
        while (!state.equals(State.QUIT)) {
            prompt();
            String input = scanner.nextLine();
            String[] tokens = input.toLowerCase().split(" ");
            String cmd = (tokens.length > 0) ? tokens[0] : "help";
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            if (Objects.equals(cmd, "help")) {
                help();
            } else if (state == State.SIGNEDOUT) {
                if (isInvalidCommand(cmd, params, PRE_LOGIN_CMDS)) {
                    continue;
                }
                handlePreLogin(cmd, params);
            } else if (state == State.SIGNEDIN) {
                if (isInvalidCommand(cmd, params, POST_LOGIN_CMDS)) {
                    continue;
                }
                handlePostLogin(cmd, params);
            } else if (state == State.PLAYINGGAME) {
                if (isInvalidCommand(cmd, params, GAME_CMDS)) {
                    continue;
                }
                handlePlayingGame(cmd, params);
            } else { // While the player is in waiting state, the UI acts as if they are observing
                if (isInvalidCommand(cmd, params, OBSERVE_CMDS)) {
                    continue;
                }
                handleObservingGame(cmd, params);
            }
        }
    }

    private void handlePreLogin(String command, String[] params) throws BasicResponseException {
        try {
            switch (command) {
                case "register":
                    commandHandler.register(params);
                    System.out.print(ClientGuiMap.registeredMessage(params[0]));
                    state = State.SIGNEDIN;
                    break;
                case "login":
                    commandHandler.login(params);
                    System.out.print(ClientGuiMap.loggedInMessage(params[0]));
                    state = State.SIGNEDIN;
                    break;
                case "quit":
                    System.out.print(ClientGuiMap.loggedOutMessage());
                    state = State.QUIT;
                    break;
            }
        } catch (BasicResponseException e) {
            System.out.println(new Gson().fromJson(e.getMessage(), ErrorResponseMessage.class).message());
        }

    }

    private void handlePostLogin(String command, String[] params) {
        try {
            switch (command) {
                case "quit":
                    commandHandler.logout();
                    System.out.println(ClientGuiMap.loggedOutMessage());
                    state = State.QUIT;
                    break;
                case "logout":
                    commandHandler.logout();
                    state = State.SIGNEDOUT;
                    break;
                case "list":
                    ListGamesResponse gameList = commandHandler.listGames();
                    System.out.print(ClientGuiMap.gameList(gameList));
                    break;
                case "join":
                    commandHandler.joinGame(params);
                    state = State.WAITING_FOR_PLAYER;
                    break;
                case "observe":
                    GameListResponseData gameData = commandHandler.observeGame(params);
                    state = State.OBSERVING;
                    break;
                case "create":
                    commandHandler.createGame(params);
                    System.out.print(ClientGuiMap.gameCreated());
                    break;
            }
        } catch (BasicResponseException e) {
            System.out.println(new Gson().fromJson(e.getMessage(), ErrorResponseMessage.class).message());
        }
    }

    private void handlePlayingGame(String command, String[] params) {
        switch (command) {
            case "redraw":
                renderGame(null, true);
                break;
            case "move":
                if (commandHandler.getTeamColor() != commandHandler.getCurrentGame().getTeamTurn()) {
                    System.out.println("It is not your turn. Please wait while your opponent moves.");
                    break;
                }
                if (commandHandler.isGameOver()) {
                    System.out.print("The game has finished, you can no longer make any moves");
                }
                try {
                    commandHandler.move(params);
                } catch (BasicResponseException e) {
                    System.out.println(new Gson().fromJson(e.getMessage(), ErrorResponseMessage.class).message());
                }
                break;
            case "leave":
                leaveGame();
                state = State.SIGNEDIN;
                break;
            case "resign":
                if (commandHandler.isGameOver()) {
                    System.out.print("The game has finished, there is no need to resign");
                }
                if (!playerDoesWantToResign()) {
                    break;
                }
                try {
                    commandHandler.resign();
                } catch (BasicResponseException e) {
                    System.out.println(new Gson().fromJson(e.getMessage(), ErrorResponseMessage.class).message());
                }

                break;
            case "highlight":
                highlight(params);
                break;
            case "help":
                break;
        }
    }

    public void highlight(String[] params) {
        try {
            ArrayList<ChessPosition> endPositions = commandHandler.getPiecePossibleMoves(params);

            renderGame(endPositions, !commandHandler.isObserving());
        } catch (BasicResponseException e) {
            System.out.println(new Gson().fromJson(e.getMessage(), ErrorResponseMessage.class).message());
        }
    }

    public ChessPiece.PieceType getPromotionPiece() {
        System.out.println("Congrats! You can promote you piece. Please input one of the following values:");
        System.out.print("""
                - queen
                - knight
                - bishop
                - rook
                """);
        System.out.print("What piece do you want to promote your pawn to: ");
        boolean inputNotValid = true;
        String input = "";
        while (inputNotValid) {
            inputNotValid = false;
            input = new Scanner(System.in).nextLine();
            if (!List.of("queen", "knight", "bishop", "rook").contains(input)) {
                inputNotValid = true;
                System.out.print("That input is not valid, please input a valid piece: ");
            }
        }

        switch (input) {
            case "queen":
                return ChessPiece.PieceType.QUEEN;
            case "knight":
                return ChessPiece.PieceType.KNIGHT;
            case "bishop":
                return ChessPiece.PieceType.BISHOP;
            case "rook":
                return ChessPiece.PieceType.ROOK;
        }
        return null;
    }

    public boolean playerDoesWantToResign() {
        System.out.println("Are you sure you want to resign? (y/n)");
        String input = new Scanner(System.in).nextLine();
        return !(Objects.equals(input, "n") || Objects.equals(input, "no"));
    }


    private void leaveGame() {
        try {
            commandHandler.leaveGame();
        } catch (BasicResponseException e) {
            System.out.println(new Gson().fromJson(e.getMessage(), ErrorResponseMessage.class).message());
        }
    }

    private void handleObservingGame(String command, String[] params) {
        switch (command) {
            case "leave":
                leaveGame();
                state = State.SIGNEDIN;
                break;
            case "help":
                break;
            case "highlight":
                highlight(params);
                break;
            case "redraw":
                renderGame(null, false);
                break;
        }
    }

    private void help() {
        if (state == State.SIGNEDOUT) {
            System.out.println(ClientGuiMap.loggedOutHelp());
        } else if (state == State.PLAYINGGAME) {
            System.out.println(ClientGuiMap.playingGameHelp());
        } else if (state == State.SIGNEDIN) {
            System.out.println(ClientGuiMap.loggedInHelp());
        } else {
            // Help while waiting for another player uses observes help commmands.
            System.out.println(ClientGuiMap.observingHelp());
        }
    }

    private boolean isInvalidCommand(String cmd, String[] params, Map<String, Integer> commandList) {
        if (!commandList.containsKey(cmd)) {
            System.out.printf("The command '%s' is an invalid command, please try again\n", cmd);
            return true;
        } else if (commandList.get(cmd) != params.length) {
            System.out.printf("The parameter length %s is an invalid for the command '%s', please try again\n", params.length, cmd);
            return true;
        }
        return false;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public void prompt() {
        if (!commandHandler.isWsCommunicating()) {
            switch (state) {
                case SIGNEDOUT -> System.out.print("(Signed Out) >> ");
                case SIGNEDIN -> System.out.print("(Signed In) >> ");
                case PLAYINGGAME -> System.out.print("(Playing) >> ");
                case OBSERVING -> System.out.print("(Observing) >> ");
                case WAITING_FOR_PLAYER -> System.out.print("(Waiting for Opponent to Join) >> ");
                case GAMEOVER -> System.out.print("(Game Over) >> ");
            }
        }
    }

    public void printMessage(ServerMessage serverMessage) {
        System.out.printf("%n%s", serverMessage.getMessage());
    }

    public void printErrorMessage(ServerMessage serverMessage) {
        System.out.printf("%n%s", serverMessage.getErrorMessage());
    }

    public void printRawString(String rawMessage) {
        System.out.print(rawMessage);
    }

    public void renderGame(ArrayList<ChessPosition> spotsToHighlight, boolean isPlayer) {
        String message = "";
        ChessGame.TeamColor color = commandHandler.getTeamColor();
        if (isPlayer) {
            message = String.format("%nPlaying as player %s", commandHandler.getTeamColor());
        } else {
            message = String.format("%nObserving game");
            color = ChessGame.TeamColor.WHITE;
        }
        System.out.print(ClientGuiMap.renderGame(
                commandHandler.getCurrentGame(),
                color,
                message,
                spotsToHighlight));
    }

}
