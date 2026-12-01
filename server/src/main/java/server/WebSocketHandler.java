package server;

import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.GameDAO;
import io.javalin.websocket.*;
import websocket.commands.UserGameCommand;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private AuthDAO authDAO;
    private GameDAO gameDAO;
    private Mapper conections = new Mapper();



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

    }
    private void makeMove (WsMessageContext ctx, UserGameCommand command){

    }
    private void leave (WsMessageContext ctx, UserGameCommand command){

    }
    private void resign (WsMessageContext ctx, UserGameCommand command){

    }

}
