package buckshot.server.game;

import buckshot.common.models.GameState;
import buckshot.common.protocol.UserAction;

/**
 * Mục đích: Định nghĩa "hợp đồng" (Interface) cho một thực thể người chơi.
 * Trừu tượng hóa logic, cho phép GameRoom điều khiển cả ClientHandler (người thật) và BotPlayer (máy) như nhau.
 */
public interface IPlayer {
    // Gửi trạng thái game mới nhất cho người chơi.
    // (Đối với ClientHandler: gửi qua Socket. Đối với BotPlayer: không cần làm gì).
    void sendGameState(GameState state);

    // Yêu cầu người chơi thực hiện một hành động.
    // (Đối với ClientHandler: gửi gói tin YOUR_TURN và chờ phản hồi).
    // (Đối với BotPlayer: chạy logic AI để quyết định hành động).
    UserAction requestAction();

    // Lấy tên của người chơi (dùng để thông báo thắng/thua).
    String getPlayerName();

    // Dùng để thông báo cho ClientHandler/Bot biết ván game đã kết thúc.
    void gameOver();
}
