package buckshot.common.models;

import buckshot.common.protocol.GamePhase;
import buckshot.common.protocol.GunLocation;
import buckshot.common.protocol.ItemType;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Mục đích: Định nghĩa đối tượng (POJO) chứa toàn bộ trạng thái ván game.
 * Được tuần tự hóa (Serializable) để truyền tải qua mạng.
 */
public class GameState implements Serializable {
    // --- Trạng thái Game (QUAN TRỌNG) ---
    private GamePhase currentPhase;
    private boolean isMyTurn;
    private String message; // Thông báo chính (VD: "Đến lượt bạn", "Chọn 2 item")
    private String itemUserMessage;

    // --- Thông tin Người chơi ---
    private int myHealth;
    private int opponentHealth;
    private String opponentName;
    private List<ItemType> myItems; // 8 ô item của bạn
    private List<ItemType> opponentItems; // 8 ô item của đối thủ
    private boolean amIHandcuffed;
    private boolean isOpponentHandcuffed;

    // --- Thông tin Súng & Bàn chơi ---
    private GunLocation gunLocation;
    private boolean isGunSawedOff;
    private List<Boolean> spentShells; // Vỏ đạn đã bắn (hiện trên bàn)

    // --- Trạng thái tạm thời (Dùng cho các pha đặc biệt) ---
    private List<ItemType> itemsToChooseFrom; // 4 item hiện ra để chọn
    private Boolean knownShell; // Thông tin từ Kính lúp (null nếu không biết)
    private Map<Boolean, Integer> shellCountForPreview;

    // --- Trạng thái Lobby cuối game ---
    private boolean isGameOver;
    private String winnerName;
    private String rematchVoteStatus; // (VD: "(1/2)")

    public GameState() {
    }

    public GamePhase getCurrentPhase() {
        return currentPhase;
    }

    public void setCurrentPhase(GamePhase currentPhase) {
        this.currentPhase = currentPhase;
    }

    public boolean isMyTurn() {
        return isMyTurn;
    }

    public void setMyTurn(boolean myTurn) {
        isMyTurn = myTurn;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getItemUserMessage() {
        return itemUserMessage;
    }

    public void setItemUserMessage(String itemUserMessage) {
        this.itemUserMessage = itemUserMessage;
    }

    public int getMyHealth() {
        return myHealth;
    }

    public void setMyHealth(int myHealth) {
        this.myHealth = myHealth;
    }

    public int getOpponentHealth() {
        return opponentHealth;
    }

    public void setOpponentHealth(int opponentHealth) {
        this.opponentHealth = opponentHealth;
    }

    public String getOpponentName() {
        return opponentName;
    }

    public void setOpponentName(String opponentName) {
        this.opponentName = opponentName;
    }

    public List<ItemType> getMyItems() {
        return myItems;
    }

    public void setMyItems(List<ItemType> myItems) {
        this.myItems = myItems;
    }

    public List<ItemType> getOpponentItems() {
        return opponentItems;
    }

    public void setOpponentItems(List<ItemType> opponentItems) {
        this.opponentItems = opponentItems;
    }

    public boolean isAmIHandcuffed() {
        return amIHandcuffed;
    }

    public void setAmIHandcuffed(boolean amIHandcuffed) {
        this.amIHandcuffed = amIHandcuffed;
    }

    public boolean isOpponentHandcuffed() {
        return isOpponentHandcuffed;
    }

    public void setOpponentHandcuffed(boolean opponentHandcuffed) {
        isOpponentHandcuffed = opponentHandcuffed;
    }

    public GunLocation getGunLocation() {
        return gunLocation;
    }

    public void setGunLocation(GunLocation gunLocation) {
        this.gunLocation = gunLocation;
    }

    public boolean isGunSawedOff() {
        return isGunSawedOff;
    }

    public void setGunSawedOff(boolean gunSawedOff) {
        isGunSawedOff = gunSawedOff;
    }

    public List<Boolean> getSpentShells() {
        return spentShells;
    }

    public void setSpentShells(List<Boolean> spentShells) {
        this.spentShells = spentShells;
    }

    public List<ItemType> getItemsToChooseFrom() {
        return itemsToChooseFrom;
    }

    public void setItemsToChooseFrom(List<ItemType> itemsToChooseFrom) {
        this.itemsToChooseFrom = itemsToChooseFrom;
    }

    public Boolean getKnownShell() {
        return knownShell;
    }

    public void setKnownShell(Boolean knownShell) {
        this.knownShell = knownShell;
    }

    public Map<Boolean, Integer> getShellCountForPreview() {
        return shellCountForPreview;
    }

    public void setShellCountForPreview(Map<Boolean, Integer> shellCountForPreview) {
        this.shellCountForPreview = shellCountForPreview;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    public void setGameOver(boolean gameOver) {
        isGameOver = gameOver;
    }

    public String getWinnerName() {
        return winnerName;
    }

    public void setWinnerName(String winnerName) {
        this.winnerName = winnerName;
    }

    public String getRematchVoteStatus() {
        return rematchVoteStatus;
    }

    public void setRematchVoteStatus(String rematchVoteStatus) {
        this.rematchVoteStatus = rematchVoteStatus;
    }
}
