package buckshot.server.game;

import buckshot.common.protocol.Packet;

/**
 * Mục đích: "Hợp đồng" Player đã được nâng cấp.
 * GameRoom sẽ gọi requestAction() để lấy GÓI TIN hành động tiếp theo.
 */
public interface IPlayer {
    /**
     * Lấy Gói tin hành động tiếp theo từ người chơi (blocking).
     * (ClientHandler sẽ lấy từ hàng đợi, BotPlayer sẽ tự tính toán).
     * return Packet (Có thể là CLIENT_PICKS_ITEMS, CLIENT_USES_ITEM, CLIENT_GRABS_GUN, PLAYER_ACTION)
     */
    Packet requestAction();
    /**
     * Gửi một gói tin bất kỳ đến người chơi.
     * (Dùng để gửi GameState, yêu cầu chọn Item, thông báo lỗi, v.v.).
     */
    void sendPacket(Packet packet);
    // Lấy tên của người chơi
    String getPlayerName();

    // --- Quản lý trạng thái ---
    void setTurnsWaiting(int turns); // Dùng cho Còng tay
    int getTurnsWaiting();
    void setCurrentGameRoom(GameRoom room);
    void setInGame(boolean inGame);

    /**
     * Reset trạng thái của Player (xóa hàng đợi action) để chuẩn bị cho ván mới.
     */
    void resetForNewGame();
}
