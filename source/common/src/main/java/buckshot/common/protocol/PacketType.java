package buckshot.common.protocol;

/**
 * Mục đích: Định nghĩa các hằng số (Enum) cho tất cả các loại gói tin.
 * Giúp Server và Client hiểu ý nghĩa của gói tin nhận được (VD: Yêu cầu, Cập nhật, Lỗi).
 */
public enum PacketType {
    // Client gửi lên Server
    REQUEST_MATCH_PVP,  // Yêu cầu tìm trận PvP
    REQUEST_MATCH_PVE,  // Yêu cầu chơi với máy
    PLAYER_ACTION,      // Gói tin chứa hành động của người chơi (bắn, dùng item)

    // Server gửi về Client
    MATCH_FOUND,        // Thông báo đã tìm thấy trận
    WAITING_FOR_PLAYER, // Thông báo đang chờ người chơi khác
    GAME_UPDATE,        // Gói tin chứa trạng thái game mới nhất
    GAME_OVER,          // Thông báo game kết thúc
    ERROR,               // Thông báo lỗi
    // Yêu cầu từ Client
    REQUEST_REMATCH_PVP,  // Client (PvP) gửi yêu cầu "Chơi lại"
    REQUEST_LEAVE_PVP     // Client (PvP) gửi yêu cầu "Rời phòng"
}
