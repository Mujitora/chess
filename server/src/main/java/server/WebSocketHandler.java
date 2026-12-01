package server;

import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private AuthDAO authDAO;
    private GameDAO gameDAO;
    private Mapper connections = new Mapper();



    public WebSocketHandler(AuthDAO authDAO, GameDAO gameDAO){
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx){
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        switch (command.getCommandType()){
            case CONNECT -> connect(ctx, command);
            case MAKE_MOVE -> makeMove(ctx, command);
            case LEAVE -> leave(ctx, command);
            case RESIGN -> resign(ctx, command);
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx){
        System.out.println("Websocket Closed");
    }

    private void connect (WsMessageContext ctx, UserGameCommand command){
        try {
            AuthData auth = authDAO.getAuth(command.getAuthToken());
            if (auth == null){
                connections.send(ctx, ServerMessage.error("Error: unauthorized"));
                return;
            }
            GameData game = gameDAO.getGame(command.getGameID());
            if(game == null) {
                connections.send(ctx, ServerMessage.error("Error: game not found"));
                return;
            }
            connections.add(command.getGameID(), ctx);
            connections.send(ctx, new ServerMessage(game.game()));
            connections.notify(command.getGameID(), ctx, ServerMessage.notification(auth.username() + "joined the game as " + roleOf(game, auth.username())));


        } catch (DataAccessException e){
            connections.send(ctx, ServerMessage.error("Error: " + e.getMessage()));
        }

    }

    private String roleOf(GameData game, String username){
        if (username.equals(game.whiteUsername())){
            return "white";
        }
        if (username.equals(game.blackUsername())){
            return"black";
        }
        return "a spectator";
    }

    private void makeMove (WsMessageContext ctx, UserGameCommand command){

    }
    private void leave (WsMessageContext ctx, UserGameCommand command){

    }
    private void resign (WsMessageContext ctx, UserGameCommand command){

    }

}
