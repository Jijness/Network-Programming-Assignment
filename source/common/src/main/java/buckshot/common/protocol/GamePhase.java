package buckshot.common.protocol;

import java.io.Serializable;

/**
 * Mục đích: Định nghĩa các "pha" (trạng thái) của một ván game.
 * Giúp Server và Client đồng bộ về logic và giao diện.
 */
public enum GamePhase implements Serializable {
    // Trạng thái chờ, Client đang ở Main Menu hoặc hàng đợi.
    WAITING_FOR_PLAYERS,
    // Pha chọn Item: Server gửi 4 item, Client chọn 2
    ITEM_SELECTION,
    // Pha xem đạn: Server gửi danh sách đạn, Client hiển thị 5s.
    SHELL_VIEW,
    // Pha hành động: Lượt của người chơi, súng ở giữa bàn.
    // Người chơi có thể dùng Item hoặc cầm súng.
    PLAYER_TURN,
    // Pha bắn: Người chơi đã cầm súng. Chỉ có thể bắn, không thể dùng Item.
    AWAITING_SHOT,
    // Pha kết thúc: Game đã xong, hiển thị lobby "Chơi lại" / "Quay lại".
    GAME_OVER_LOBBY
}
