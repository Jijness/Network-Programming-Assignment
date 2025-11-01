package buckshot.common.protocol;


/**
 * Mục đích: Định nghĩa các hằng số (Enum) cho tất cả các loại gói tin.
 * Giúp Server và Client hiểu ý nghĩa của gói tin nhận được (VD: Yêu cầu, Cập nhật, Lỗi).
 */
public enum PacketType {
    // === Yêu cầu ban đầu ===
    REQUEST_MATCH_PVP,
    REQUEST_MATCH_PVE,
    // === Thông báo từ Server ===
    MATCH_FOUND,
    WAITING_FOR_PLAYER,
    ERROR,
    /**
     * Server -> Client: Gửi 4 item để người chơi chọn.
     * Payload: List<ItemType>
     */
    SERVER_PRESENT_ITEM_CHOICES,
    /**
     * Server -> Client: Gửi danh sách đạn (để hiện 5s).
     * Payload: List<Boolean> (true=thật, false=giả)
     */
    SERVER_SHOWS_SHELLS,
    /**
     * Server -> Client: Gói tin cập nhật chính, chứa TOÀN BỘ trạng thái.
     * Payload: GameState
     */
    GAME_UPDATE,
    /**
     * Server -> Client: Báo cho Client biết kết quả của phát bắn (để chạy animation).
     * Payload: Boolean (true=thật, false=giả)
     */
    SHOT_FIRED_ANIMATION,
    // === Hành động từ Client ===
    /**
     * Client -> Server: Gửi 2 item đã chọn.
     * Payload: List<ItemType>
     */
    CLIENT_PICKS_ITEMS,
    /**
     * Client -> Server: Báo cho Server biết người chơi đã "chộp" lấy súng.
     * Payload: null
     */
    CLIENT_GRABS_GUN,
    /**
     * Client -> Server: Yêu cầu sử dụng một item.
     * Payload: ItemType
     */
    CLIENT_USES_ITEM,
    /**
     * Client -> Server: Gửi hành động bắn (sau khi đã cầm súng).
     * Payload: UserAction (SHOOT_SELF hoặc SHOOT_OPPONENT)
     */
    PLAYER_ACTION,

    // === Logic Lobby cuối game ===
    GAME_OVER,
    REQUEST_REMATCH_PVP,
    REQUEST_LEAVE_PVP
}