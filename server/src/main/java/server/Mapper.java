package server;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import websocket.messages.ServerMessage;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Mapper {
    private final Map<Integer, Set<WsContext>> connections = new ConcurrentHashMap<>();

    public void add(int gameID, WsContext ctx){
        Set<WsContext> group = connections.get(gameID);
        if(group == null){
            group = ConcurrentHashMap.newKeySet();
            connections.put(gameID, group);
        }
        group.add(ctx);
    }

    public void remove(int gameID, WsContext ctx){
        Set<WsContext> group = connections.get(gameID);
        if (group != null){
            group.remove(ctx);
        }
    }

    public void send(WsContext ctx, ServerMessage msg){
        try {
            ctx.send(new Gson().toJson(msg));
        } catch (Exception e){
            System.out.println("Could not send because the connection is closed");
        }
    }

    public void removeClosedConnections(WsContext ctx){
        for (Set<WsContext> group : connections.values()){
            group.remove(ctx);
        }
    }

    public void notify(int gameID, WsContext exclude, ServerMessage msg){
        Set<WsContext> group = connections.get(gameID);
        if (group == null){
            return;
        }
        for (WsContext ctx : group){
            if(exclude == null || !ctx.equals(exclude)){
                send(ctx, msg);
            }
        }
    }
}
