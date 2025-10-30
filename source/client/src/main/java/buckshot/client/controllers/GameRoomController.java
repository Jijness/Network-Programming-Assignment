package buckshot.client.controllers;


import buckshot.client.ClientApp;
import buckshot.client.network.ServerConnection;
import buckshot.common.models.GameState;
import buckshot.common.protocol.UserAction;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Mục đích: Lớp Controller (logic) cho GameRoom.fxml.
 * Liên kết (bind) các thành phần UI (Label, Button) với các JavaFX Property từ ServerConnection.
 * Xử lý các sự kiện UI trong game (Bắn, Dùng Item, Chơi lại, Quay lại).
 */
public class GameRoomController implements Initializable {
    // Tiêm (Inject) các thành phần UI từ FXML
    @FXML private Label playerHealthLabel;
    @FXML private Label opponentNameLabel;
    @FXML private Label opponentHealthLabel;
    @FXML private Label messageLabel;
    @FXML private Label shellCountLabel;
    @FXML private HBox actionBox;
    @FXML private Button shootSelfButton;
    @FXML private Button shootOpponentButton;
    @FXML private HBox endGameButtonBox;
    @FXML private Button playAgainButton;
    @FXML private Button backToMenuButton;

    private ServerConnection connection;
    private boolean isPvpGame = false;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        this.connection = ServerConnection.getInstance();

        // 1. Liên kết nhãn thông báo
        messageLabel.textProperty().bind(connection.statusMessageProperty());

        // 2. Liên kết HBox hành động (Bắn)
        // Chỉ hiện khi là lượt của tôi VÀ game chưa kết thúc
        actionBox.visibleProperty().bind(
                connection.isMyTurnProperty().and(connection.isGameOverProperty().not())
        );

        // 3. Liên kết HBox kết thúc game
        // Chỉ hiện khi game ĐÃ kết thúc
        endGameButtonBox.visibleProperty().bind(
                connection.isGameOverProperty()
        );

        // 4. Liên kết với đối tượng GameState (khi nó thay đổi)
        connection.gameStateProperty().addListener((obs, oldState, newState) -> {
            if (newState != null) {
                updateUI(newState);
            }
        });

        // Lấy trạng thái game hiện tại (nếu có)
        GameState currentState = connection.gameStateProperty().get();
        if (currentState != null) {
            updateUI(currentState);
        }
    }

    // Cập nhật toàn bộ giao diện dựa trên GameState mới
    private void updateUI(GameState state) {
        if (playerHealthLabel != null) playerHealthLabel.setText("Máu: " + state.getMyHealth());
        if (opponentHealthLabel != null) opponentHealthLabel.setText("Máu: " + state.getOpponentHealth());
        if (opponentNameLabel != null) opponentNameLabel.setText("Đối thủ: " + state.getOpponentName());
        if (!state.getOpponentName().equals("The Dealer")) isPvpGame = true;
        if (shellCountLabel != null) {
            shellCountLabel.setText(
                    String.format("Đạn thật: %d / Đạn giả: %d", state.getLiveShells(), state.getBlankShells())
            );
        }
    }

    @FXML
    protected void onShootSelfClick() {
        connection.sendPlayerAction(UserAction.SHOOT_SELF);
    }

    @FXML
    protected void onShootOpponentClick() {
        connection.sendPlayerAction(UserAction.SHOOT_OPPONENT);
    }

    // Xử lý khi nhấn "Chơi lại"
    // Gửi yêu cầu tìm trận mới mà KHÔNG ngắt kết nối
    @FXML
    protected void onPlayAgainClick() {
        if (isPvpGame) {
            // Chế độ PvP: Gửi vote "Chơi lại"
            connection.sendRematchVote();
            playAgainButton.setDisable(true); // Tắt nút sau khi vote
        } else {
            // Chế độ PvE: Yêu cầu trận mới (như cũ)
            endGameButtonBox.setVisible(false);
            connection.requestNewMatch();
        }
    }
    // Xử lý khi nhấn "Quay lại Menu"
    // Ngắt kết nối và quay về Main Menu
    @FXML
    protected void onBackToMenuClick() {
        try {
            if (isPvpGame) {
                // Chế độ PvP: Gửi yêu cầu "Rời phòng"
                connection.sendLeaveRequest();
                // Server sẽ trả về gói tin REQUEST_LEAVE_PVP
                // và Client sẽ tự động về Menu
            } else {
                // Chế độ PvE: Tự về Menu (như cũ)
                ClientApp.loadScene("views/MainMenu.fxml");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

