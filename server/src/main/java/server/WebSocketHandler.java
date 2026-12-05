package server;

import chess.ChessGame;
import chess.InvalidMoveException;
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
        try {
            switch (command.getCommandType()) {
                case CONNECT -> connect(ctx, command);
                case MAKE_MOVE -> makeMove(ctx, command);
                case LEAVE -> leave(ctx, command);
                case RESIGN -> resign(ctx, command);
            }
        } catch(Exception e){
            connections.send(ctx, ServerMessage.error("Error: " + e.getMessage()));
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx){
        connections.removeClosedConnections(ctx);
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
            connections.notify(command.getGameID(), ctx, ServerMessage.notification(auth.username() + " joined the game as " + roleOf(game, auth.username())));


        } catch (DataAccessException e){
            connections.send(ctx, ServerMessage.error("Error: " + e.getMessage()));
        }

    }

    private void makeMove (WsMessageContext ctx, UserGameCommand command){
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
            String username = auth.username();
            ChessGame thisGame = game.game();
            ChessGame.TeamColor color = findColor(game, username);
            if (thisGame.isGameOver()){
                connections.send(ctx, ServerMessage.error("Error: game is over"));
                return;
            }
            if(color == null){
                connections.send(ctx, ServerMessage.error("Error: Spectators can't make moves"));
                return;
            }
            if (color != thisGame.getTeamTurn()){
                connections.send(ctx, ServerMessage.error("Error: it is not your turn"));
                return;
            }
            if (command.getMove() == null) {
                connections.send(ctx, ServerMessage.error("Error: no move given"));
            }
            thisGame.makeMove(command.getMove());
            ChessGame.TeamColor opponent = thisGame.getTeamTurn();
            String opponentUsername = (opponent == ChessGame.TeamColor.WHITE) ? game.whiteUsername() : game.blackUsername();
            String status = null;
            if (thisGame.isInCheckmate(opponent)) {
                status = opponentUsername + " is in checkmate";
                thisGame.setGameOver(true);
            } else if (thisGame.isInStalemate(opponent)){
                status = "The game is in a stalemate";
                thisGame.setGameOver(true);
            } else if (thisGame.isInCheck(opponent)){
                status = opponentUsername + "is in check";
            }

            gameDAO.updateGame(game);

            connections.notify(command.getGameID(), null, new ServerMessage(thisGame));
            connections.notify(command.getGameID(), ctx, ServerMessage.notification(username + " made a move"));
            if (status != null){
                connections.notify(command.getGameID(), null, ServerMessage.notification(status));
            }

        } catch (DataAccessException e){
            connections.send(ctx, ServerMessage.error("Error: " + e.getMessage()));
        } catch (InvalidMoveException e){
            connections.send(ctx, ServerMessage.error("Error: invalid move"));
        }

    }


    private void resign (WsMessageContext ctx, UserGameCommand command){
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
            String username = auth.username();
            ChessGame thisGame = game.game();
            ChessGame.TeamColor color = findColor(game, username);
            if (color == null){
                connections.send(ctx, ServerMessage.error("Error: spectators can't resign"));
                return;
            }
            if(thisGame.isGameOver()){
                connections.send(ctx, ServerMessage.error("Error: game has already ended"));
                return;
            }

            thisGame.setGameOver(true);
            gameDAO.updateGame(game);
            connections.notify(command.getGameID(), null, ServerMessage.notification(username + " resigned"));

        } catch (DataAccessException e){
            connections.send(ctx, ServerMessage.error("Error: " + e.getMessage()));
        }

    }

    private void leave (WsMessageContext ctx, UserGameCommand command){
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
            String username = auth.username();
            ChessGame.TeamColor color = findColor(game, username);

            if (color == ChessGame.TeamColor.WHITE){
                gameDAO.updateGame(new GameData(game.gameID(), null, game.blackUsername(),
                        game.gameName(), game.game()));
            } else if (color == ChessGame.TeamColor.BLACK){
                gameDAO.updateGame(new GameData(game.gameID(), null, game.whiteUsername(),
                        game.gameName(), game.game()));
            }

            connections.remove(command.getGameID(), ctx);
            connections.notify(command.getGameID(), null,
                    ServerMessage.notification(username + " left the game"));

        } catch (DataAccessException e){
            connections.send(ctx, ServerMessage.error("Error: " + e.getMessage()));
        }

    }





    private ChessGame.TeamColor findColor(GameData game, String username){
        if (username.equals(game.whiteUsername())){
            return ChessGame.TeamColor.WHITE;
        }
        if (username.equals(game.blackUsername())){
            return ChessGame.TeamColor.BLACK;
        }
        return null;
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

}
