package buckshot.server.game;

import buckshot.common.models.GameState;
import buckshot.common.protocol.Packet;
import buckshot.common.protocol.PacketType;
import buckshot.common.protocol.UserAction;
import buckshot.server.network.ClientHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Mục đích: Chứa toàn bộ logic cốt lõi của một ván đấu.
 * Quản lý trạng thái (máu, đạn, item), xử lý lượt đi, logic thắng/thua.
 * Quản lý 2 IPlayer và trạng thái lobby sau trận (vote chơi lại, rời phòng).
 */
public class GameRoom implements Runnable{
    private final IPlayer player1;
    private final IPlayer player2;

    private int p1Health;
    private int p2Health;
    private List<Boolean> shells; // true = đạn thật, false = đạn giả
    private IPlayer currentPlayer;
    private IPlayer otherPlayer;
    private final Random random = new Random();

    private static final int MAX_HEALTH = 4;

    // Thêm các biến Lobby (phòng chơi)
    private int rematchVotes = 0;
    private boolean isPvpRoom = false;

    public GameRoom(IPlayer player1, IPlayer player2) {
        this.player1 = player1;
        this.player2 = player2;
        this.p1Health = MAX_HEALTH;
        this.p2Health = MAX_HEALTH;
        this.shells = new ArrayList<>();

        // Chọn ngẫu nhiên người chơi bắt đầu
        this.currentPlayer = (random.nextBoolean()) ? player1 : player2;
        this.otherPlayer = (this.currentPlayer == player1) ? player2 : player1;

        this.otherPlayer = (this.currentPlayer == player1) ? player2 : player1;
        // Nếu player2 không phải Bot, thì đây là phòng PvP
        this.isPvpRoom = !(player2 instanceof BotPlayer);
        System.out.println("GameRoom: " + player1.getPlayerName() + " vs " + player2.getPlayerName() + " bắt đầu! (PvP: " + isPvpRoom + ")");
    }

    // Vòng lặp chính của game
    @Override
    public void run() {
        try {
            while (p1Health > 0 && p2Health > 0) {
                // 1. Nạp đạn (nếu hết đạn)
                if (shells.isEmpty()) {
                    loadShells();
                    sendStateToPlayers("Nạp đạn! " + shells.size() + " viên. Lượt của " + currentPlayer.getPlayerName());
                    Thread.sleep(6000); // Chờ 6s
                }

                // 2. Gửi trạng thái và yêu cầu hành động
                sendStateToPlayers("Lượt của " + currentPlayer.getPlayerName());
                UserAction action = currentPlayer.requestAction();

                // 3. Rút 1 viên đạn
                boolean isLiveShell = shells.remove(0); // Lấy viên đạn đầu tiên ra

                // 4. Xử lý hành động
                boolean turnEnds = processAction(action, isLiveShell);

                // 5. Kiểm tra thắng/thua
                if (p1Health <= 0 || p2Health <= 0) {
                    break; // Thoát vòng lặp
                }

                // 6. Đổi lượt (nếu cần)
                if (turnEnds) {
                    IPlayer temp = currentPlayer;
                    currentPlayer = otherPlayer;
                    otherPlayer = temp;
                }
            }

            // 7. Kết thúc game
            announceWinner();

        } catch (InterruptedException e) {
            System.err.println("GameRoom bị gián đoạn: " + e.getMessage());
        } finally {
            // Thông báo cho các IPlayer biết game đã kết thúc
            player1.gameOver();
            player2.gameOver();
            System.out.println("GameRoom: Trận đấu kết thúc.");
        }
    }

    // Đếm số đạn thật còn lại
    private int getLiveShells() {
        int count = 0;
        for (boolean shell : shells) if (shell) count++;
        return count;
    }
    // Đếm số đạn giả còn lại
    private int getBlankShells() {
        return shells.size() - getLiveShells();
    }

    // Nạp 1 loạt đạn mới (tổng ngẫu nhiên, tối đa 8 viên; ít nhất 1 viên đạn thật) - vinh
    private void loadShells() {
        // Tổng viên ngẫu nhiên trong khoảng 4...8 (<=8)
        int totalShells = random.nextInt(4, 9) ; // 4..8
        int liveShells = random.nextInt(1, totalShells - 1); //(1 ... total - 2)
        int blankShells = totalShells - liveShells;

        shells.clear();
        for (int i = 0; i < liveShells; i++) shells.add(true);
        for (int i = 0; i < blankShells; i++) shells.add(false);
        Collections.shuffle(shells); // Xáo trộn vị trí đạn
    }

    // Xử lý hành động của người chơi và trả về true nếu lượt chơi kết thúc -- vinh
    private boolean processAction(UserAction action, boolean isLiveShell) throws InterruptedException {
        if (action == UserAction.SHOOT_OPPONENT) {
            if (isLiveShell) {
                // Bắn trúng đối thủ (đạn thật)
                if (otherPlayer == player1) p1Health--; else p2Health--;
                sendStateToPlayers(currentPlayer.getPlayerName() + " bắn đối thủ. Trúng!");
                Thread.sleep(1500);
                return false; // bắn trúng đối thủ thì thêm lượt
            } else {
                // Bắn trượt (đạn giả)
                sendStateToPlayers(currentPlayer.getPlayerName() + " bắn đối thủ. Trượt (đạn giả)!");
                Thread.sleep(1500);
                return true; // bắn trượt thì mất lượt
            }
        }
        else if (action == UserAction.SHOOT_SELF) {
            if (isLiveShell) {
                // Tự sát (đạn thật) -> Mất máu, mất lượt
                if (currentPlayer == player1) p1Health--; else p2Health--;
                sendStateToPlayers(currentPlayer.getPlayerName() + " tự bắn mình... trúng đạn thật. Mất lượt!");
                Thread.sleep(1500); // Chờ 1.5s
                return true;
            } else {
                // Bắn mình (đạn giả) -> Không mất máu, được thêm lượt
                sendStateToPlayers(currentPlayer.getPlayerName() + " tự bắn mình... là đạn giả. Được thêm lượt!");
                Thread.sleep(1500); // Chờ 1.5s
                return false; // Không mất lượt
            }
        }

        return true; // Mặc định là mất lượt
    }
    private void announceWinner() {
        boolean p1Wins = p2Health <= 0;
        String winner = p1Wins ? player1.getPlayerName() : player2.getPlayerName();

        String finalMsg = "Kết thúc! " + winner + " thắng!";
        if (isPvpRoom) {
            finalMsg += " (Vote: 0/2)"; // Thêm trạng thái vote ban đầu
        }

        // Gửi trạng thái Game Over cho cả 2
        sendStateToPlayers(finalMsg, true);
    }
    private void sendStateToPlayers(String message) {
        sendStateToPlayers(message, false); // Mặc định là game chưa kết thúc
    }
    // Gửi trạng thái game cho cả 2 người chơi
    private void sendStateToPlayers(String message, boolean gameOver) {
        GameState stateP1 = createGameStateForPlayer(player1, message, gameOver, (p2Health <= 0 ? player1.getPlayerName() : (p1Health <= 0 ? player2.getPlayerName() : null)));
        GameState stateP2 = createGameStateForPlayer(player2, message, gameOver, (p2Health <= 0 ? player1.getPlayerName() : (p1Health <= 0 ? player2.getPlayerName() : null)));

        player1.sendGameState(stateP1);
        player2.sendGameState(stateP2);
    }

    // Tạo đối tượng GameState tùy chỉnh cho từng người chơi
    private GameState createGameStateForPlayer(IPlayer player, String message, boolean gameOver, String winner) {
        GameState state = new GameState();
        if (player == player1) {
            state.setMyHealth(p1Health);
            state.setOpponentHealth(p2Health);
            state.setOpponentName(player2.getPlayerName());
        } else {
            state.setMyHealth(p2Health);
            state.setOpponentHealth(p1Health);
            state.setOpponentName(player1.getPlayerName());
        }

        int live = 0;
        int blank = 0;
        for (boolean shell : shells) {
            if (shell) live++; else blank++;
        }
        state.setLiveShells(live);
        state.setBlankShells(blank);

        state.setMyTurn(player == currentPlayer && !gameOver); // Chỉ là lượt của bạn NẾU game chưa kết thúc
        state.setMessage(message);
        state.setGameOver(gameOver);
        state.setWinnerName(winner);

        return state;
    }

    // Hàm này được ClientHandler gọi khi nhận được gói tin từ Client
    // CHỈ xử lý khi game đã kết thúc (tức là sau khi run() đã xong)
    public synchronized void handleLobbyPacket(IPlayer player, Packet packet) {
        if (!isPvpRoom) return; // Chỉ PvP mới có logic này

        if (packet.getType() == PacketType.REQUEST_REMATCH_PVP) {
            handleVote(player);
        } else if (packet.getType() == PacketType.REQUEST_LEAVE_PVP) {
            handleLeave(player);
        }
    }
    // Xử lý khi có người chơi vote "Chơi lại"
    private void handleVote(IPlayer voter) {
        rematchVotes++;
        // Thông báo cho cả 2 người chơi
        String voteMsg = "Kết thúc! " + (p1Health > 0 ? player1.getPlayerName() : player2.getPlayerName()) + " thắng! (Vote: " + rematchVotes + "/2)";
        sendStateToPlayers(voteMsg, true); // Gửi trạng thái game over với thông báo vote

        // Nếu đủ 2 vote
        if (rematchVotes == 2) {
            System.out.println("GameRoom: Cả 2 đồng ý chơi lại. Reset trận...");
            // Reset và bắt đầu trận mới trên một Thread mới
            resetGame();
            new Thread(this).start();
        }
    }
    // Xử lý khi có người chơi "Quay lại Menu"
    private void handleLeave(IPlayer leaver) {
        System.out.println("GameRoom: " + leaver.getPlayerName() + " đã rời phòng.");
        // Tìm người chơi còn lại
        IPlayer remainingPlayer = (leaver == player1) ? player2 : player1;

        // (Đây là logic đơn giản: 1 người rời, cả 2 cùng bị kick)
        // (Logic countdown 10s sẽ phức tạp hơn nhiều)
        // Kiểm tra xem người chơi có phải là người thật không
        if (leaver instanceof ClientHandler) {
            // Ép kiểu (cast) về ClientHandler
            ClientHandler leaverHandler = (ClientHandler) leaver;
            // Bây giờ mới có thể gọi sendPacket()
            leaverHandler.sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, "OK_LEAVE"));
        }

        if (remainingPlayer instanceof ClientHandler) {
            ClientHandler remainingHandler = (ClientHandler) remainingPlayer;
            remainingHandler.sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, "OPPONENT_LEFT"));
        }
    }
    // Xử lý khi người chơi đột ngột ngắt kết nối (tắt game)
    public synchronized void handlePlayerDisconnect(IPlayer leaver) {
        if (!isPvpRoom) return; // Chỉ PvP mới quan tâm

        System.out.println("GameRoom: " + leaver.getPlayerName() + " đã ngắt kết nối.");
        IPlayer remainingPlayer = (leaver == player1) ? player2 : player1;
        // Bảo người còn lại về Menu
        if (remainingPlayer instanceof ClientHandler) {
            ClientHandler remainingHandler = (ClientHandler) remainingPlayer;
            remainingHandler.sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, "OPPONENT_LEFT"));
        }
    }

    // Reset trạng thái game để chơi lại
    private void resetGame() {
        this.p1Health = MAX_HEALTH;
        this.p2Health = MAX_HEALTH;
        this.shells.clear();
        this.rematchVotes = 0;
        this.currentPlayer = (random.nextBoolean()) ? player1 : player2;
        this.otherPlayer = (this.currentPlayer == player1) ? player2 : player1;
    }
}
