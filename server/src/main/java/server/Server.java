package server;

import dataaccess.*;
import dataaccess.sql.DatabaseSetup;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import io.javalin.*;
import model.UserData;
import service.*;
import com.google.gson.Gson;

import java.util.Map;

public class Server {

    private final Javalin javalin;
    private UserDAO userDAO;
    private GameDAO gameDAO;
    private AuthDAO authDAO;

    public Server() {
        javalin = Javalin.create(config -> config.staticFiles.add("web"));


        try {
            DatabaseSetup.createTable();
        } catch (DataAccessException e) {
            throw new RuntimeException("could not set up the database: " + e.getMessage());
        }

        userDAO = new SQLUserDAO();
        gameDAO = new SQLGameDAO();
        authDAO = new SQLAuthDAO();
        ClearService clearService = new ClearService(userDAO, gameDAO, authDAO);
        // Register your endpoints and exception handlers here.
        javalin.delete("/db", ctx->{
            clearService.clear();
            ctx.result("{}");
        });
        javalin.exception(DataAccessException.class, (e, ctx) ->{
            ctx.status(500);
            ctx.result(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        });

        UserService userService = new UserService(userDAO, authDAO);
        javalin.post("/user", ctx->{
           UserData userData = new Gson().fromJson(ctx.body(), UserData.class);
           AuthResult result = userService.register(userData);
           ctx.result(new Gson().toJson(result));
        });
        javalin.exception(BadRequestException.class, (e, ctx)->{
            ctx.status(400);
            ctx.result(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        });
        javalin.exception(AlreadyTakenException.class, (e, ctx)->{
            ctx.status(403);
            ctx.result(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        });

        javalin.post("/session", ctx->{
            LoginRequest loginRequest = new Gson().fromJson(ctx.body(), LoginRequest.class);
            AuthResult result = userService.login(loginRequest);
            ctx.result(new Gson().toJson(result));
        });


        javalin.exception(UnauthorizedException.class, (e, ctx)->{
            ctx.status(401);
            ctx.result(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        });

        javalin.delete("/session", ctx->{
            String token = ctx.header("authorization");
            userService.logout(token);
            ctx.result("{}");
        });

        GameService gameService = new GameService(authDAO, gameDAO);
        javalin.get("/game", ctx->{
            String token = ctx.header("authorization");
            ListGamesResult result = gameService.listGames(token);
            ctx.result(new Gson().toJson(result));
        });

        javalin.post("/game", ctx ->{
            String token = ctx.header("authorization");
            CreateGameRequest gameData = new Gson().fromJson(ctx.body(), CreateGameRequest.class);
            CreateGameResult result = gameService.createGame(token, gameData);
            ctx.result(new Gson().toJson(result));
        });

        javalin.put("/game", ctx ->{
            String token = ctx.header("authorization");
            JoinGameRequest request = new Gson().fromJson(ctx.body(), JoinGameRequest.class);
            gameService.joinGame(token, request);
            ctx.result("{}");

        });

        WebSocketHandler wsHandler = new WebSocketHandler(authDAO, gameDAO);
        javalin.ws("/ws", ws -> {
            ws.onConnect(wsHandler);
            ws.onMessage(wsHandler);
            ws.onClose(wsHandler);
        });




    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }
}
