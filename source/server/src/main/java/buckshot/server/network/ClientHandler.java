package buckshot.server.network;


import buckshot.common.protocol.Packet;
import buckshot.common.protocol.PacketType;
import buckshot.server.game.GameRoom;
import buckshot.server.game.IPlayer;
import buckshot.server.game.Matchmaker;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Mục đích: ClientHandler đã nâng cấp để xử lý tất cả các PacketType.
 * Nó đưa các gói tin "hành động" vào hàng đợi để GameRoom xử lý.
 */
public class ClientHandler extends Thread implements IPlayer {
    private final Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String playerName;

    // Hàng đợi này chứa các GÓI TIN (Packet), không chỉ UserAction
    private final BlockingQueue<Packet> actionQueue = new LinkedBlockingQueue<>();
    private volatile boolean isRunning = true;

    private GameRoom currentGameRoom = null;
    private int turnsWaiting = 0;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        this.playerName = "Player_" + socket.getPort();
    }

    @Override
    public void run() {
        try {
            in = new ObjectInputStream(socket.getInputStream());
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();

            // 1. Đọc gói tin đầu tiên (Luôn là yêu cầu tìm trận)
            Packet firstPacket = (Packet) in.readObject();
            handleMatchRequest(firstPacket);

            // 2. Vòng lặp chính: lắng nghe tất cả các gói tin
            while (isRunning) {
                Packet packetIn = (Packet) in.readObject();

                switch (packetIn.getType()) {
                    // --- CÁC GÓI TIN HÀNH ĐỘNG (ĐƯA VÀO HÀNG ĐỢI) ---
                    case CLIENT_PICKS_ITEMS:
                    case CLIENT_GRABS_GUN:
                    case CLIENT_USES_ITEM:
                    case PLAYER_ACTION:
                        actionQueue.put(packetIn);
                        break;

                    // --- CÁC GÓI TIN LOBBY (GỌI TRỰC TIẾP GAMEROOM) ---
                    case REQUEST_REMATCH_PVP:
                    case REQUEST_LEAVE_PVP:
                        if (currentGameRoom != null) {
                            currentGameRoom.handleLobbyPacket(this, packetIn);
                        }
                        break;

                    // --- CÁC GÓI TIN TÌM TRẬN (GỌI MATCHMAKER) ---
                    case REQUEST_MATCH_PVE:
                    case REQUEST_MATCH_PVP:
                        handleMatchRequest(packetIn);
                        break;

                    default:
                        System.out.println("ClientHandler: Nhận được packet không xác định: " + packetIn.getType());
                }
            }
        } catch (IOException | ClassNotFoundException | InterruptedException e) {
            if (isRunning) {
                System.out.println("ClientHandler: " + playerName + " đã ngắt kết nối.");
            }
        } finally {
            if (currentGameRoom != null) currentGameRoom.handlePlayerDisconnect(this);
            Matchmaker.getInstance().removePlayerFromQueue(this);
            cleanup();
        }
    }

    // Xử lý gói tin yêu cầu tìm trận (mới hoặc chơi lại)
    private void handleMatchRequest(Packet packet) {
        try {
            this.playerName = (String) packet.getPayload();
            System.out.println("ClientHandler: " + this.playerName + " yêu cầu trận đấu.");
        } catch (Exception e) { /* Bỏ qua nếu payload không phải String */ }

        if (packet.getType() == PacketType.REQUEST_MATCH_PVP) {
            Matchmaker.getInstance().joinPvPQueue(this);
        } else if (packet.getType() == PacketType.REQUEST_MATCH_PVE) {
            Matchmaker.getInstance().startPvEGame(this);
        }
    }

    // =======================================================
    // TRIỂN KHAI (IMPLEMENT) IPLAYER
    // =======================================================

    @Override
    public Packet requestAction() {
        try {
            // Treo (block) Thread của GameRoom cho đến khi Client gửi hành động
            return actionQueue.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    @Override
    public void sendPacket(Packet packet) {
        try {
            if (out != null) {
                out.writeObject(packet);
                out.flush();
                out.reset();
            }
        } catch (IOException e) {
            System.err.println("Lỗi gửi packet cho " + playerName + ": " + e.getMessage());
            cleanup();
        }
    }

    @Override
    public String getPlayerName() { return this.playerName; }

    @Override
    public void setTurnsWaiting(int turns) { this.turnsWaiting = turns; }

    @Override
    public int getTurnsWaiting() { return this.turnsWaiting; }

    @Override
    public void setCurrentGameRoom(GameRoom room) { this.currentGameRoom = room; }

    @Override
    public void setInGame(boolean inGame) { /* Client tự biết qua GamePhase */ }

    @Override
    public void resetForNewGame() {
        actionQueue.clear();
        this.turnsWaiting = 0;
    }

    private void cleanup() {
        this.isRunning = false;
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
            System.out.println("ClientHandler: Đã đóng kết nối với " + playerName);
        } catch (IOException e) {
            System.err.println("Lỗi khi dọn dẹp ClientHandler: " + e.getMessage());
        }
    }
}
