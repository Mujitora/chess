package client;

import chess.ChessGame;
import model.AuthData;
import model.GameData;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.util.Locale;
import java.util.Scanner;

public class Repl implements ServerMessageObserver {
    private ServerFacade facade;
    private boolean running = true;
    private String authToken;
    private GameData[] games = new GameData[0];
    private final int port;
    private WebSocketCommunicator communicator;
    private int currentGameID;
    private boolean whiteSide = true;
    private ChessGame currentGame;
    private boolean inGame = false;






    public Repl(int port){

        facade = new ServerFacade(port);
        this.port = port;
    }


    public void run(){
        Scanner scanner = new Scanner(System.in);

        while (running){
            System.out.print(">>> ");
            String line = scanner.nextLine();
            System.out.println(answer(line));


        }
    }
    private String answer(String line) {
        String[] words = line.trim().split("\\s+");
        if (inGame){
            return inGameCommand(words);
        }
        if (authToken == null){
            return preloginCommand(words);
        }
        return loggedInCommand(words);
    }

    private String inGameCommand(String[] words){
        String command = words[0].toLowerCase();
        switch (command){
            case "help":
                return helpInGame();
            case "redraw":
                return redraw();
            case "leave":
                return leave();
            default:
                return("Please type one of the set commands or 'help' to view command options");


        }
    }


    private String preloginCommand(String[] words){
        String splitLine = words[0].toLowerCase();
        switch (splitLine) {
            case "quit":
                return quit();
            case "help":
                return helpLoggedOut();

            case "register":
                return register(words);

            case "login":
                return login(words);

            default:
                return("Please type one of the set commands or 'help' to view command options");

        }
    }

    private String loggedInCommand(String[] words){
        String splitLine = words[0].toLowerCase();

        switch (splitLine){
            case "quit":
                return quit();
            case "help":
                return helpLoggedIn();
            case "logout":
                return logout(words);
            case "create":
                return create(words);
            case "list":
                return list(words);
            case "play":
                return join(words);
            case "observe":
                return observe(words);
            default:
                return("Please type one of the set commands or 'help' to view command options");
        }
    }

    private String helpInGame(){
        return """
                redraw = draw the board again
                leave - leave the game
                help - see list of commands
                """;
    }

    private String redraw() {
        if (currentGame == null){
            return "There is no board to draw yet";
        }
        return new BoardMaster().createBoard(currentGame.getBoard(), whiteSide);
    }

    private String leave() {
        communicator.send(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, currentGameID));
        communicator.close();
        communicator = null;
        currentGame = null;
        inGame = false;
        return "You have left the game";
    }

    private String quit(){
        running = false;
        return("Thanks For Playing!");
    }

    private String helpLoggedOut(){
        return """
                register [USERNAME] [PASSWORD] [EMAIL] - to create an account
                login [USERNAME] [PASSWORD] - to login 
                quit - to end the program
                help - see list of commands
                """;
    }
    private String helpLoggedIn(){
        return """
                logout - to logout
                quit - to end the program
                help - see list of commands
                create [GAMENAME] - to create a game
                list - list all active games
                play [GameNUMBER] [COLOR BLACK OR WHITE] - to play 
                observe [GameNumber] - to watch a game
                """;
    }

    private String register(String[] words){
        if (words.length != 4){
            return("Please provide the correct number of words. Type help for more assistance");
        } try {
            AuthData auth = facade.register(words[1], words[2], words[3]);
            authToken = auth.authToken();
            return( auth.username() + " successfully registered!");
        } catch (ResponseException e){
            return e.getMessage();
        }
    }

    private String login(String[] words){
        if (words.length != 3){
            return("Please provide the correct number of words. Type help for more assistance");
    } try{
        AuthData auth = facade.login(words[1], words[2]);
        authToken = auth.authToken();
            return( auth.username() + " successfully logged in!");
        } catch (ResponseException e){
            return e.getMessage();
        }
    }

    private String logout(String[] words){
        if (words.length != 1){
            return("Logout doesn't need any words after it");
        } try {
            facade.logout(authToken);
            authToken = null;
            return("successfully logged out!");
        } catch (ResponseException e){
            return e.getMessage();
        }
    }

    private String create(String[] words){
        if (words.length != 2){
            return("Please provide the correct number of words. game name cannot contain any spaces");
        } try {
            int gameID = facade.createGame(authToken, words[1]);
            return("Game created!");
        } catch (ResponseException e){
            return e.getMessage();
        }
    }

    private String list(String[] words){
        try {
            games = facade.listGames(authToken);
            if (games.length == 0){
                return("There aren't any games yet");
            }
            StringBuilder text = new StringBuilder();
            for( int i = 0 ; i < games.length; i++){
                GameData game = games[i];
                text.append(i+1).append(".")
                        .append(game.gameName())
                        .append(" - White: ").append(playerName(game.whiteUsername()))
                        .append(",  Black: ").append(playerName(game.blackUsername()))
                        .append("\n");
            }
            return text.toString();
        } catch (ResponseException e){
            return e.getMessage();
        }
    }

    private String playerName(String username){
        if(username == null) {
            return "no player";
        }
        return username;
    }

    private String join(String[] words){
        if (words.length != 3){
            return("Please provide the correct number of words. Type help to see options");
        }
        String color = words[2].toLowerCase();
        if (!color.equals("white") && !color.equals("black")){
            return("Please type white or black after to game number you would like to join");
        }
        try {
            GameData game = findGame(words[1]);
            facade.joinGame(authToken, color.toUpperCase(), game.gameID());
            boolean white = color.equals("white");
            enterGame(game.gameID(), white);
            return "Joined game '" + game.gameName() + "'";
        } catch (ResponseException e){
            return e.getMessage();
        }
    }


    private GameData findGame(String numberText) throws ResponseException{
        int number;
        try{
            number = Integer.parseInt(numberText);
        } catch (NumberFormatException e) {
            throw new ResponseException("Please use a number to join a game. EX: play 1 white");
        }
        if (number > games.length) {
            games = facade.listGames(authToken);
        }
        if (number < 1 || number > games.length) {
            throw new ResponseException("There is no game with that number. Type list to see the games.");
        }
        return games[number - 1];
    }

    private String observe(String[] words) {
        if (words.length != 2){
            return ("Please provide the correct number of words. Type help to see options");
        }
        try {
            GameData game = findGame(words[1]);
            enterGame(game.gameID(), true);
            return "Observing game '" + game.gameName() + "'";
        } catch(ResponseException e) {
            return e.getMessage();
        }
    }

    @Override
    public void notify(ServerMessage message) {
        switch (message.getServerMessageType()){
            case LOAD_GAME -> {
                currentGame = message.getGame();
                System.out.println();
                System.out.println(new BoardMaster().createBoard(currentGame.getBoard(), whiteSide));
            }
            case NOTIFICATION -> System.out.println("\n" + message.getMessage());
            case ERROR -> System.out.println("\n" + message.getErrorMessage());
        }
        System.out.print(">>> ");
    }

    private void enterGame(int gameID,boolean white){
        communicator = new WebSocketCommunicator(port, this);
        currentGameID = gameID;
        whiteSide = white;
        inGame = true;
        communicator.send(new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID));
    }



    }


