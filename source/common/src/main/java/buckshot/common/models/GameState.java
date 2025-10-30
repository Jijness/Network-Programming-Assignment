package buckshot.common.models;
import java.io.Serializable;
/**
 * Mục đích: Định nghĩa đối tượng (POJO) chứa toàn bộ trạng thái ván game.
 * Được tuần tự hóa (Serializable) để truyền tải qua mạng, đồng bộ trạng thái từ Server về Client.
 */
public class GameState implements Serializable{
    // Thông tin cơ bản
    private int myHealth;
    private int opponentHealth;
    private String opponentName;
    private int liveShells; // Số đạn thật trong súng
    private int blankShells; // Số đạn giả trong súng

    // Thông tin lượt chơi và kết quả
    private boolean isMyTurn; // Cho client biết có phải lượt của mình không
    private String message;   // Tin nhắn hiển thị cho người chơi (VD: "Đến lượt bạn!", "Bạn đã bắn trúng!")
    private boolean isGameOver;
    private String winnerName;

    public GameState(int myHealth, int opponentHealth, String opponentName, int liveShells, int blankShells, boolean isMyTurn, String message, boolean isGameOver, String winnerName) {
        this.myHealth = myHealth;
        this.opponentHealth = opponentHealth;
        this.opponentName = opponentName;
        this.liveShells = liveShells;
        this.blankShells = blankShells;
        this.isMyTurn = isMyTurn;
        this.message = message;
        this.isGameOver = isGameOver;
        this.winnerName = winnerName;
    }

    public GameState() {
    }

    public String getWinnerName() {
        return winnerName;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    public String getMessage() {
        return message;
    }

    public boolean isMyTurn() {
        return isMyTurn;
    }

    public int getBlankShells() {
        return blankShells;
    }

    public int getLiveShells() {
        return liveShells;
    }

    public String getOpponentName() {
        return opponentName;
    }

    public int getOpponentHealth() {
        return opponentHealth;
    }

    public int getMyHealth() {
        return myHealth;
    }

    public void setMyHealth(int myHealth) {
        this.myHealth = myHealth;
    }

    public void setOpponentHealth(int opponentHealth) {
        this.opponentHealth = opponentHealth;
    }

    public void setOpponentName(String opponentName) {
        this.opponentName = opponentName;
    }

    public void setLiveShells(int liveShells) {
        this.liveShells = liveShells;
    }

    public void setBlankShells(int blankShells) {
        this.blankShells = blankShells;
    }

    public void setMyTurn(boolean myTurn) {
        isMyTurn = myTurn;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setGameOver(boolean gameOver) {
        isGameOver = gameOver;
    }

    public void setWinnerName(String winnerName) {
        this.winnerName = winnerName;
    }
}
