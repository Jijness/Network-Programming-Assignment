package buckshot.client.controllers;


import buckshot.client.network.ServerConnection;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.io.IOException;

/**
 * Mục đích: Lớp Controller (logic) cho MainMenu.fxml.
 * Xử lý sự kiện nhấn nút (PvE/PvP), lấy tên người chơi và gọi ServerConnection để bắt đầu tìm trận.
 */

public class MainMenuController {
    @FXML private TextField playerNameField;
    @FXML private Button pveButton;
    @FXML private Button pvpButton;
    @FXML private Label statusLabel;

    private ServerConnection connection;

    @FXML
    public void initialize() {
        this.connection = ServerConnection.getInstance();

        // Liên kết (bind) nhãn trạng thái với thông điệp từ ServerConnection
        statusLabel.textProperty().bind(connection.statusMessageProperty());
    }

    @FXML
    protected void onPveButtonClick() {
        try {
            // Lấy tên người chơi
            String name = playerNameField.getText();
            if (name == null || name.trim().isEmpty()) {
                name = "Player"; // Tên mặc định
            }
            connection.setPlayerName(name); // Gửi tên cho connection
            connection.connect(); // Kết nối đến server
            connection.requestPveMatch(); // Yêu cầu chơi PvE

            // Tắt các nút bấm
            pveButton.setDisable(true);
            pvpButton.setDisable(true);
        } catch (IOException e) {
            statusLabel.setText("Không thể kết nối đến Server!");
        }
    }

    @FXML
    protected void onPvpButtonClick() {
        try {
            // Lấy tên người chơi
            String name = playerNameField.getText();
            if (name == null || name.trim().isEmpty()) {
                name = "Player"; // Tên mặc định
            }
            connection.setPlayerName(name); // Gửi tên cho connection
            connection.connect(); // Kết nối đến server
            connection.requestPvpMatch(); // Yêu cầu chơi PvP

            // Tắt các nút bấm
            pveButton.setDisable(true);
            pvpButton.setDisable(true);

            // Dòng "Đang tìm đối thủ..." sẽ được tự động cập nhật
            // do chúng ta đã bind statusLabel
        } catch (IOException e) {
            statusLabel.setText("Không thể kết nối đến Server!");
        }
    }
}
