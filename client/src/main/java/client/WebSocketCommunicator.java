package client;

import com.google.gson.Gson;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class WebSocketCommunicator implements WebSocket.Listener {
    private ServerMessageObserver observer;
    private StringBuilder buffer = new StringBuilder();
    private WebSocket socket;

    public WebSocketCommunicator(int port, ServerMessageObserver observer){
        this.observer = observer;
        try {
            URI uri = new URI("ws://localhost:" + port + "/ws");
            socket = HttpClient.newHttpClient().newWebSocketBuilder().buildAsync(uri, this).join();
        } catch (Exception e) {
            throw new RuntimeException("could not connect to the server: " + e.getMessage());
        }
    }

    public void send(UserGameCommand command){
        socket.sendText(new Gson().toJson(command), true);
    }


    public void close() {
        socket.sendClose(WebSocket.NORMAL_CLOSURE, "leaving");
    }

    @Override
    public void onOpen(WebSocket webSocket){
        webSocket.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last){
        buffer.append(data);
        if(last) {
            ServerMessage message = new Gson().fromJson(buffer.toString(), ServerMessage.class);
            buffer.setLength(0);
            observer.notify(message);
        }
        webSocket.request(1);
        return null;
    }

}
