package buckshot.server.game;

import buckshot.common.protocol.Packet;
import buckshot.common.protocol.PacketType;
import buckshot.server.network.ClientHandler;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Lớp Matchmaker (Singleton)
 * Quản lý hàng đợi tìm trận PvP và khởi tạo các phòng game (cả PvP và PvE).
 * Các phương thức là "synchronized" để đảm bảo an toàn khi nhiều ClientHandler
 * gọi cùng lúc (an toàn về luồng - thread-safe).
 */
public class Matchmaker {
    // 1. Triển khai Singleton
    private static final Matchmaker instance = new Matchmaker();

    // Hàng đợi chứa những người chơi đang chờ trận PvP
    private final Queue<ClientHandler> pvpQueue = new LinkedList<>();

    // Constructor private để ngăn người khác tạo mới
    private Matchmaker() {}

    // Phương thức public để mọi nơi có thể truy cập
    public static Matchmaker getInstance() {
        return instance;
    }

    // 2. Logic ghép cặp PvP
    public synchronized void joinPvPQueue(ClientHandler player) {
        System.out.println("Matchmaker: " + player.getPlayerName() + " tham gia hàng đợi PvP.");
        pvpQueue.add(player);
        player.sendPacket(new Packet(PacketType.WAITING_FOR_PLAYER, "Đang tìm đối thủ..."));

        // Nếu có đủ 2 người trong hàng đợi
        if (pvpQueue.size() >= 2) {
            // Lấy 2 người chơi ra
            ClientHandler player1 = pvpQueue.poll();
            ClientHandler player2 = pvpQueue.poll();
            System.out.println("Matchmaker: Tìm thấy trận! " + player1.getPlayerName() + " vs " + player2.getPlayerName());
            // Thông báo cho 2 người chơi biết
            player1.sendPacket(new Packet(PacketType.MATCH_FOUND, "Đã tìm thấy trận!"));
            player2.sendPacket(new Packet(PacketType.MATCH_FOUND, "Đã tìm thấy trận!"));

            // Tạo phòng game và bắt đầu
            GameRoom room = new GameRoom(player1, player2);
            player1.setCurrentGameRoom(room);
            player2.setCurrentGameRoom(room);
            player1.setInGame(true);
            player2.setInGame(true);
            new Thread(room).start(); // Chạy GameRoom trên Thread mới
        }
    }

    // 3. Logic tạo phòng PvE
    public synchronized void startPvEGame(ClientHandler player) {
        System.out.println("Matchmaker: " + player.getPlayerName() + " yêu cầu chơi PvE.");
        player.sendPacket(new Packet(PacketType.MATCH_FOUND, "Bắt đầu chơi với máy!"));

        BotPlayer bot = new BotPlayer();
        // Tạo phòng game và bắt đầu
        GameRoom room = new GameRoom(player, bot);
        player.setCurrentGameRoom(room);
        player.setInGame(true);
        new Thread(room).start(); // Chạy GameRoom trên Thread mới
    }

    // 4. Xử lý khi Client ngắt kết nối
    public synchronized void removePlayerFromQueue(ClientHandler player) {
        // Nếu người chơi bị ngắt kết nối khi đang chờ, xóa họ khỏi hàng đợi
        if (pvpQueue.contains(player)) {
            pvpQueue.remove(player);
            System.out.println("Matchmaker: " + player.getPlayerName() + " đã rời hàng đợi.");
        }
    }
}
