package buckshot.server.network;

import buckshot.common.models.GameState;
import buckshot.common.protocol.Packet;
import buckshot.common.protocol.PacketType;
import buckshot.common.protocol.UserAction;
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
 * Mục đích: Quản lý kết nối Socket và luồng (Thread) cho MỘT client.
 * Lắng nghe các gói tin từ client, xử lý yêu cầu (tìm trận, chơi lại) hoặc chuyển tiếp hành động (PLAYER_ACTION) vào GameRoom.
 * Implement IPlayer để đại diện cho một người chơi thật trong GameRoom.
 */
public class ClientHandler extends Thread implements IPlayer{
    private final Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String playerName;

    // Hàng đợi này dùng để chờ hành động từ Client
    // GameRoom sẽ gọi requestAction() và bị block (chờ) cho đến khi Client gửi gì đó.
    private final BlockingQueue<UserAction> actionQueue = new LinkedBlockingQueue<>(1);

    private volatile boolean isRunning = true;
    private GameRoom currentGameRoom = null;
    private volatile boolean isInGame = false; // Cờ hiệu để biết khi nào đang trong trận

    public ClientHandler(Socket socket) {
        this.socket = socket;
        // Tạm đặt tên player theo ID của Socket
        this.playerName = "Player_"+ socket.getPort();
    }

    public void setCurrentGameRoom(GameRoom currentGameRoom) {
        this.currentGameRoom = currentGameRoom;
    }

    public void setInGame(boolean inGame) {
        isInGame = inGame;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            // 1. Đọc gói tin đầu tiên (Luôn luôn là yêu cầu tìm trận)
            Packet firstPacket = (Packet) in.readObject();
            handleMatchRequest(firstPacket);

            // 2. Vòng lặp chính: lắng nghe tất cả các gói tin
            while (isRunning) {
                Packet packetIn = (Packet) in.readObject();

                switch (packetIn.getType()) {
                    case PLAYER_ACTION:
                        // Nếu là hành động trong game, bỏ vào hàng đợi
                        if (isInGame) {
                            actionQueue.put((UserAction) packetIn.getPayload());
                        }
                        break;

                    // Client yêu cầu "Chơi lại" (PvE)
                    case REQUEST_MATCH_PVE:
                        // Client yêu cầu "Chơi lại" (PvP)
                    case REQUEST_MATCH_PVP:
                        handleMatchRequest(packetIn);
                        break;

                    // Client (PvP) vote "Chơi lại" sau khi game kết thúc
                    case REQUEST_REMATCH_PVP:
                        // Client (PvP) "Quay lại Menu" sau khi game kết thúc
                    case REQUEST_LEAVE_PVP:
                        if (currentGameRoom != null) {
                            currentGameRoom.handleLobbyPacket(this, packetIn);
                        }
                        break;
                }
            }
        } catch (IOException | ClassNotFoundException | InterruptedException e) {
            if (isRunning) {
                System.err.println("ClientHandler " + playerName + " Lỗi: " + e.getMessage());
            }
        } finally {
            if (currentGameRoom != null) {
                currentGameRoom.handlePlayerDisconnect((IPlayer) this);
            }
            Matchmaker.getInstance().removePlayerFromQueue(this);
            cleanup(); // Dọn dẹp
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

    // Các phương thức implement từ IPlayer (dùng bởi GameRoom)

    @Override
    public void sendGameState(GameState state) {
        // Gửi trạng thái game mới cho Client qua Socket
        sendPacket(new Packet(PacketType.GAME_UPDATE, state));
    }

    @Override
    public UserAction requestAction() {
        try {
            // Xóa hàng đợi cũ (đề phòng)
            actionQueue.clear();
            // Yêu cầu Client hành động (chúng ta không cần gửi gì,
            // vì Client sẽ tự biết là lượt mình dựa trên GameState)

            // Lệnh này sẽ "treo" (block) Thread của GameRoom
            // cho đến khi ClientHandler (ở hàm run()) nhận được hành động và put() vào queue.
            return actionQueue.take();
        } catch (InterruptedException e) {
            System.err.println("GameRoom chờ Client " + playerName + " bị gián đoạn.");
            Thread.currentThread().interrupt();
            return null; // Trả về null nếu có lỗi
        }
    }

    @Override
    public String getPlayerName() {
        return this.playerName;
    }

    @Override
    public void gameOver() {
        this.isInGame = false;
        System.out.println("ClientHandler: Game over for " + playerName + ". Waiting for client to disconnect.");
        sendPacket(new Packet(PacketType.GAME_OVER, "Game Over!"));
    }

    // Các phương thức nội bộ

    // Gửi một gói tin (Packet) cho Client
    public void sendPacket(Packet packet) {
        try {
            if (out != null) {
                out.writeObject(packet);
                out.flush(); // Đẩy dữ liệu đi ngay
                out.reset(); // Xóa cache của ObjectOutputStream (RẤT QUAN TRỌNG)
            }
        } catch (IOException e) {
            System.err.println("Lỗi gửi packet cho " + playerName + ": " + e.getMessage());
            cleanup(); // Nếu gửi lỗi -> client mất kết nối -> dọn dẹp
        }
    }

    // Dọn dẹp tài nguyên (đóng Socket, Stream)
    private void cleanup() {
        this.isRunning = false;
        try{
            if(in != null) in.close();
            if(out != null) out.close();
            if(socket != null) socket.close();
            System.out.println("ClientHandler: Đã đóng kết nối với " + playerName);
        }catch(IOException e){
            System.err.println("Lỗi khi dọn dẹp ClientHandler: " + e.getMessage());
        }
    }
}
