package buckshot.server.game;

import buckshot.common.models.GameState;
import buckshot.common.protocol.UserAction;

import java.util.Random;

/**
 * Mục đích: Triển khai (implement) IPlayer.
 * Cung cấp logic AI (đơn giản) để mô phỏng một người chơi máy cho chế độ PvE.
 */
public class BotPlayer implements IPlayer{
    private final String name = "The Dealer";
    private final Random random = new Random();

    @Override
    public void sendGameState(GameState state) {
        // Bot không có giao diện, nên không cần làm gì ở đây.
        // In ra console của SERVER để debug (nếu cần).
        // System.out.println("BOT STATE: " + state.getMessage());
    }

    @Override
    public UserAction requestAction() {
        // Đây là logic AI "thông minh" nhất thế giới :)
        // 50% tự bắn mình, 50% bắn đối thủ.
        try {
            // Giả lập bot đang "suy nghĩ"
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (random.nextBoolean()) {
            System.out.println("BOT Action: SHOOT_OPPONENT");
            return UserAction.SHOOT_OPPONENT;
        } else {
            System.out.println("BOT Action: SHOOT_SELF");
            return UserAction.SHOOT_SELF;
        }
    }

    @Override
    public String getPlayerName() {
        return this.name;
    }

    @Override
    public void gameOver() {
        // Bot không cần làm gì khi game kết thúc.
        System.out.println("BOT: Game over.");
    }
}
