package chess;

import javax.print.DocFlavor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;

/**
 * A class that can manage a chess game, making moves on a board
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessGame {
    private ChessBoard board;
    private TeamColor teamTurn;
    private boolean gameOver = false;
    public ChessGame() {
       this.board = new ChessBoard();
       board.resetBoard();
       this.teamTurn = TeamColor.WHITE;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChessGame chessGame = (ChessGame) o;
        return Objects.equals(board, chessGame.board) && teamTurn == chessGame.teamTurn;
    }
    public boolean isGameOver() {
        return gameOver;
    }
    public void setGameOver(boolean gameOver){
        this.gameOver = gameOver;
    }

    @Override
    public int hashCode() {
        return Objects.hash(board, teamTurn);
    }

    @Override
    public String toString() {
        return "ChessGame{" +
                "board=" + board +
                ", teamTurn=" + teamTurn +
                '}';
    }

    /**
     * @return Which team's turn it is
     */
    public TeamColor getTeamTurn() {
        return teamTurn;
    }

    /**
     * Sets which teams turn it is
     *
     * @param team the team whose turn it is
     */
    public void setTeamTurn(TeamColor team) {
       this.teamTurn = team;
    }

    /**
     * Enum identifying the 2 possible teams in a chess game
     */
    public enum TeamColor {
        WHITE,
        BLACK
    }

    /**
     * Gets all valid moves for a piece at the given location
     *
     * @param startPosition the piece to get valid moves for
     * @return Set of valid moves for requested piece, or null if no piece at
     * startPosition
     */
    public Collection<ChessMove> validMoves(ChessPosition startPosition) {
        ChessPiece currentPiece = board.getPiece(startPosition);
        if(currentPiece == null){
            return null;
        }else {
            Collection<ChessMove> validMoves = new ArrayList<>();
            Collection<ChessMove> possibleMoves = currentPiece.pieceMoves(board, startPosition);
            for( ChessMove move : possibleMoves){
                ChessPiece startSquare = board.getPiece(move.getStartPosition());
                ChessPiece endSquare = board.getPiece(move.getEndPosition());
                //simulate the move
                board.addPiece(startPosition, null);
                board.addPiece(move.getEndPosition(), currentPiece);
                //check if in check, if not add to validMoves
                if (isInCheck(currentPiece.getTeamColor()) == false){
                    validMoves.add(move);
                }
                //undo the move
                board.addPiece(startPosition, currentPiece);
                board.addPiece(move.getEndPosition(),endSquare);
            }
            return validMoves;
        }
    }

    /**
     * Makes a move in the chess game
     *
     * @param move chess move to perform
     * @throws InvalidMoveException if move is invalid
     */
    public void makeMove(ChessMove move) throws InvalidMoveException {
        if(board.getPiece(move.getStartPosition()) == null){
            throw new InvalidMoveException("There is no piece in the starting square");
        }
        ChessPiece movingPiece = board.getPiece(move.getStartPosition());
        if(!movingPiece.getTeamColor().equals(teamTurn)){
            throw new InvalidMoveException("It is not your turn");
        }
        Collection<ChessMove> possibleValidMoves = validMoves(move.getStartPosition());
            if(possibleValidMoves.contains(move)){
                if(move.getPromotionPiece() == null){
                    board.addPiece(move.getStartPosition(), null);
                    board.addPiece(move.getEndPosition(), movingPiece);
                }else{
                    board.addPiece(move.getStartPosition(),null);
                    board.addPiece(move.getEndPosition(),  new ChessPiece(movingPiece.getTeamColor(), move.getPromotionPiece()));
                }
                //flip the turn to the other team
                if (movingPiece.getTeamColor() == TeamColor.WHITE){
                    teamTurn = TeamColor.BLACK;
                } else{
                    teamTurn = TeamColor.WHITE;
                }
        }else{
                throw new InvalidMoveException("Not a valid move");
            }

    }

    // loop over every square and find where the relevant King is given the teamColor
    private ChessPosition getKingPosition(TeamColor kingColor){
        //for each row and each column
        for(int i = 1;i <=8; i++ ){
            for(int j = 1; j <= 8;j++){
                ChessPiece possibleKing = board.getPiece(new ChessPosition(i,j));
                if (possibleKing != null && possibleKing.getPieceType() == ChessPiece.PieceType.KING &&
                        possibleKing.getTeamColor().equals(kingColor)){
                    //found the king of the right color
                    ChessPosition kingPosition = new ChessPosition(i,j);
                    return kingPosition;
                }
            }
        }
        return null;
    }

    /**
     * Determines if the given team is in check
     *
     * @param teamColor which team to check for check
     * @return True if the specified team is in check
     */
    public boolean isInCheck(TeamColor teamColor) {
        TeamColor enemyTeam;
        //make sure that it is checking the correct teams pieces
        if (teamColor == TeamColor.WHITE){
            enemyTeam = TeamColor.BLACK;
        } else{
            enemyTeam = TeamColor.WHITE;
        }
        ChessPosition kingPosition = getKingPosition(teamColor);
        //loop through every piece one by one
        for(int i = 1;i <=8; i++ ) {
            for (int j = 1; j <= 8; j++) {
                ChessPiece currentPiece = board.getPiece(new ChessPosition(i,j));
                ChessPosition currentPiecePosition = new ChessPosition(i,j);
                if (currentPiece!= null) {
                    if (currentPiece.getTeamColor().equals(enemyTeam)){
                        Collection<ChessMove> enemyMoves = currentPiece.pieceMoves(board, currentPiecePosition);
                        for (ChessMove enemyMove : enemyMoves) {
                            if(enemyMove.getEndPosition().equals(kingPosition)){
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * Determines if the given team is in checkmate
     *
     * @param teamColor which team to check for checkmate
     * @return True if the specified team is in checkmate
     */
    public boolean isInCheckmate(TeamColor teamColor) {
        for(int i = 1; i <= 8; i++){
            for(int j = 1; j <= 8; j++){
                ChessPiece thisPiece = board.getPiece(new ChessPosition(i,j));
                if(thisPiece != null){
                    if(thisPiece.getTeamColor().equals(teamColor)){
                        Collection<ChessMove> thisPieceMoves = validMoves(new ChessPosition(i,j));
                        if(!thisPieceMoves.isEmpty()){
                            return false;
                        }
                    }
                }
            }
        }
        return isInCheck(teamColor);
    }

    /**
     * Determines if the given team is in stalemate, which here is defined as having
     * no valid moves while not in check.
     *
     * @param teamColor which team to check for stalemate
     * @return True if the specified team is in stalemate, otherwise false
     */
    public boolean isInStalemate(TeamColor teamColor) {
        for(int i = 1; i <= 8; i++){
            for(int j = 1; j <= 8; j++){
                ChessPiece thisPiece = board.getPiece(new ChessPosition(i,j));
                if(thisPiece != null){
                    if(thisPiece.getTeamColor().equals(teamColor)){
                        Collection<ChessMove> thisPieceMoves = validMoves(new ChessPosition(i,j));
                        if(!thisPieceMoves.isEmpty()){
                            return false;
                        }
                    }
                }
            }
        }
        //need to make sure it is not in check or else it would count as checkmate not stalemate
       if(isInCheck(teamColor)){
           return false;
        }else{
           return true;
        }
    }

    /**
     * Sets this game's chessboard to a given board
     *
     * @param board the new board to use
     */
    public void setBoard(ChessBoard board) {
        this.board = board;
    }

    /**
     * Gets the current chessboard
     *
     * @return the chessboard
     */
    public ChessBoard getBoard() {
        return board;
    }
}
