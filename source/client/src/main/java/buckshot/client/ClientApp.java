package buckshot.client;

import buckshot.client.network.ServerConnection;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Mục đích: Điểm vào (Entry Point) chính của ứng dụng Client.
 * Khởi động JavaFX, quản lý Stage (cửa sổ) chính và xử lý việc chuyển đổi Scene (màn hình).
 */
public class ClientApp extends Application {
    // Giữ tham chiếu đến Stage chính
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage; // Lưu lại Stage

        // Tải FXML cho màn hình chính
        // Chúng ta cần trỏ đúng đường dẫn (Lưu ý: "views" là thư mục con của package)
        FXMLLoader fxmlLoader = new FXMLLoader(ClientApp.class.getResource("views/MainMenu.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 800, 500); // Kích thước cửa sổ

        stage.setTitle("Buckshot Roulette");
        stage.setScene(scene);
        stage.show();

        // Đảm bảo đóng kết nối khi tắt cửa sổ
        stage.setOnCloseRequest(event -> {
            System.out.println("Đang tắt ứng dụng...");
            ServerConnection.getInstance().disconnect();
            System.exit(0);
        });
    }

    // Phương thức public để các Controller có thể chuyển Scene
    // Nó sẽ thay thế nội dung (root) của Scene hiện tại.
    public static void loadScene(String fxmlFile) throws IOException {
        // NẾU QUAY VỀ MAIN MENU, CHỦ ĐỘNG NGẮT KẾT NỐI VÀ RESET SINGLETON
        if (fxmlFile.contains("MainMenu.fxml")) {
            ServerConnection.getInstance().disconnect();
        }
        FXMLLoader fxmlLoader = new FXMLLoader(ClientApp.class.getResource(fxmlFile));
        primaryStage.getScene().setRoot(fxmlLoader.load());
    }

    public static void main(String[] args) {
        launch();
    }
}
