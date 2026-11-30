package websocket.messages;

import chess.ChessGame;

import java.util.Objects;

/**
 * Represents a Message the server can send through a WebSocket
 * <p>
 * Note: You can add to this class, but you should not alter the existing
 * methods.
 */
public class ServerMessage {
    ServerMessageType serverMessageType;
    private ChessGame game;
    private String errorMessage;
    private String message;

    public enum ServerMessageType {
        LOAD_GAME,
        ERROR,
        NOTIFICATION
    }

    public ServerMessage(ServerMessageType type) {
        this.serverMessageType = type;
    }

    public ServerMessage(ChessGame game){
        this.serverMessageType = ServerMessageType.LOAD_GAME;
        this.game = game;
    }

    public static ServerMessage error(String errorText){
        ServerMessage msg = new ServerMessage(ServerMessageType.ERROR);
        msg.errorMessage= errorText;
        return msg;
    }

    public static ServerMessage notification(String text){
        ServerMessage msg = new ServerMessage(ServerMessageType.NOTIFICATION);
        msg.message = text;
        return msg;
    }

    public ChessGame getGame(){
        return game;
    }
    public String getErrorMessage(){
        return errorMessage;
    }

    public String getMessage(){
        return message;
    }




    public ServerMessageType getServerMessageType() {
        return this.serverMessageType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServerMessage that)) {
            return false;
        }
        return getServerMessageType() == that.getServerMessageType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getServerMessageType());
    }
}
