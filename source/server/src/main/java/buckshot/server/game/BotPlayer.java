package buckshot.server.game;

import buckshot.common.models.GameState;
import buckshot.common.protocol.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lớp BotPlayer (AI)
 * Implement IPlayer để có thể "chơi" trong một GameRoom.
 * Toàn bộ logic của Bot nằm trên Server.
 */
public class BotPlayer implements IPlayer{
    private final String name = "The Dealer";
    private final Random random = new Random();
    private GameRoom currentGameRoom;
    private int turnsWaiting = 0;
    // Biến trạng thái để Bot biết nó đang ở pha nào
    private GamePhase currentPhase;
    // Bot sẽ lưu trữ các item được chọn
    private List<ItemType> myItems = new ArrayList<>();


    @Override
    public Packet requestAction() {
        // Logic AI của Bot dựa trên GamePhase
        try {
            // Giả lập bot đang "suy nghĩ"
            Thread.sleep(1500);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        switch (this.currentPhase) {
            case ITEM_SELECTION:
                // Bot luôn chọn 2 item đầu tiên
                System.out.println("BOT: Đã chọn 2 item.");
                // (Server sẽ phải cung cấp danh sách item cho bot, xem ở GameRoom)
                List<ItemType> pickedItems = new ArrayList<>();
                // (Logic chọn item của bot sẽ được gọi từ GameRoom)
                // Hàm này sẽ không được gọi trực tiếp cho pha này.
                return null; // Sẽ được xử lý riêng

            case PLAYER_TURN:
                // Bot luôn quyết định cầm súng ngay lập tức
                System.out.println("BOT: Cầm súng.");
                return new Packet(PacketType.CLIENT_GRABS_GUN, null);

            case AWAITING_SHOT:
                // Logic bắn 50/50 như cũ
                if (random.nextBoolean()) {
                    System.out.println("BOT Action: SHOOT_OPPONENT");
                    return new Packet(PacketType.PLAYER_ACTION, UserAction.SHOOT_OPPONENT);
                } else {
                    System.out.println("BOT Action: SHOOT_SELF");
                    return new Packet(PacketType.PLAYER_ACTION, UserAction.SHOOT_SELF);
                }

            default:
                return null;
        }
    }

    @Override
    public void sendPacket(Packet packet) {
        // Bot nhận packet và cập nhật trạng thái nội bộ của nó
        if (packet.getType() == PacketType.GAME_UPDATE) {
            GameState state = (GameState) packet.getPayload();
            this.currentPhase = state.getCurrentPhase();
            this.myItems = state.getMyItems();
        }
        // (Bot không có UI, nên chỉ cần cập nhật state)
    }

    @Override
    public String getPlayerName() { return this.name; }

    @Override
    public void setTurnsWaiting(int turns) { this.turnsWaiting = turns; }

    @Override
    public int getTurnsWaiting() { return this.turnsWaiting; }

    @Override
    public void setCurrentGameRoom(GameRoom room) { this.currentGameRoom = room; }

    @Override
    public void setInGame(boolean inGame) { /* Bot không cần cờ này */ }

    @Override
    public void resetForNewGame() {
        this.turnsWaiting = 0;
        this.myItems.clear();
    }
}
