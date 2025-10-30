package buckshot.client.network;

import buckshot.client.ClientApp;
import buckshot.common.models.GameState;
import buckshot.common.protocol.Packet;
import buckshot.common.protocol.PacketType;
import buckshot.common.protocol.UserAction;
import javafx.application.Platform;
import javafx.beans.property.*;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mục đích: Lớp Singleton quản lý kết nối Socket đến Server.
 * Chạy một luồng (Thread) ngầm để lắng nghe gói tin đến.
 * Cung cấp các JavaFX Property (GameState, isMyTurn...) để các Controller "bind" (liên kết) dữ liệu vào UI.
 */
public class ServerConnection {
    private String playerName = "Player";

    // 1. Triển khai Singleton
    private static ServerConnection instance;

    public static ServerConnection getInstance() {
        if (instance == null) {
            instance = new ServerConnection();
        }
        return instance;
    }

    // 2. Thuộc tính Mạng
    private Socket socket;
    private ObjectOutputStream outStream;
    private ObjectInputStream inStream;
    private volatile boolean isRunning = false;
    private PacketType lastMatchRequestType;
    private String lastPlayerName;
    private final ExecutorService service = Executors.newSingleThreadExecutor(); // Dùng để chạy luồng lắng nghe
    private static final String HOST = "localhost"; // IP Server
    private static final int PORT = 8080;          // Port Server

    // 3. Thuộc tính Trạng thái Game (Dùng JavaFX Properties)
    // Các Controller sẽ "lắng nghe" các thuộc tính này
    private final ObjectProperty<GameState> gameState = new SimpleObjectProperty<>();
    private final StringProperty statusMessage = new SimpleStringProperty();
    private final BooleanProperty isMyTurn = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    // Constructor private
    private ServerConnection() {}

    // Kết nối đến Server và bắt đầu luồng lắng nghe.
    public void connect() throws IOException {
        if (socket != null && socket.isConnected()) {
            return; // Đã kết nối
        }
        socket = new Socket(HOST, PORT);
        outStream = new ObjectOutputStream(socket.getOutputStream());
        inStream = new ObjectInputStream(socket.getInputStream());
        isRunning = true;
        // Bắt đầu chạy luồng lắng nghe
        startListenerThread();
    }
    public void disconnect() {
        try {
            isRunning = false; // Dừng luồng lắng nghe (nếu đang chạy)
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            if (inStream != null) inStream.close();
            if (outStream != null) outStream.close();
            service.shutdownNow(); // Tắt luồng lắng nghe
        } catch (IOException e) {
            e.printStackTrace();
        }
        instance = null; // Hủy singleton để lần sau tạo cái mới
    }

    // Bắt đầu luồng ngầm để lắng nghe gói tin từ Server
    private void startListenerThread() {
        // Tạo một Task (công việc) chạy ngầm
        Runnable listenerTask = () -> {
            try {
                while (isRunning && socket.isConnected()) {
                    Packet packetIn = (Packet) inStream.readObject();

                    // Xử lý gói tin trên luồng JavaFX để cập nhật UI
                    Platform.runLater(() -> handlePacket(packetIn));
                }
            } catch (IOException | ClassNotFoundException e) {
                if (isRunning && socket.isConnected()) {
                    Platform.runLater(() -> statusMessage.set("Mất kết nối với Server..."));
                }
            }
        };
        // Chạy công việc đó
        service.submit(listenerTask);
    }

    // Xử lý gói tin nhận được từ Server (Chạy trên Main Thread của JavaFX)
    private void handlePacket(Packet packet) {
        try {
            switch (packet.getType()) {
                case WAITING_FOR_PLAYER:
                    statusMessage.set("Đang tìm đối thủ...");
                    break;
                case MATCH_FOUND:
                    statusMessage.set("Đã tìm thấy trận! Đang vào phòng...");
                    ClientApp.loadScene("views/GameRoom.fxml"); // Chuyển cảnh
                    break;
                case GAME_UPDATE:
                    GameState state = (GameState) packet.getPayload();
                    gameState.set(state); // Cập nhật GameState
                    statusMessage.set(state.getMessage());
                    isMyTurn.set(state.isMyTurn());
                    break;
                case GAME_OVER:
                    isGameOver.set(true);
                    break;
                case ERROR:
                    statusMessage.set("Lỗi từ Server: " + packet.getPayload());
                    break;
                case REQUEST_LEAVE_PVP: // Server ép rời phòng
                    ClientApp.loadScene("views/MainMenu.fxml"); // Quay về Menu
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
            statusMessage.set("Lỗi xử lý gói tin: " + e.getMessage());
        }
    }


    // Gửi một gói tin (Packet) đến Server
    public void sendPacket(Packet packet) {
        try {
            if (outStream != null) {
                outStream.writeObject(packet);
                outStream.flush();
                outStream.reset(); // Rất quan trọng!
            }
        } catch (IOException e) {
            statusMessage.set("Lỗi gửi gói tin: " + e.getMessage());
        }
    }

    // Các phương thức tiện ích cho Controller
    public void requestPveMatch() {
        this.lastMatchRequestType = PacketType.REQUEST_MATCH_PVE;
        sendPacket(new Packet(PacketType.REQUEST_MATCH_PVE, this.playerName));
    }

    public void requestPvpMatch() {
        this.lastMatchRequestType = PacketType.REQUEST_MATCH_PVP;
        sendPacket(new Packet(PacketType.REQUEST_MATCH_PVP, this.playerName));
    }

    // Gửi yêu cầu cho một trận đấu mới mà không cần quay về Main Menu
    public void requestNewMatch() {
        if (lastMatchRequestType != null) {
            // Reset trạng thái game over của client
            isGameOver.set(false);

            // Gửi lại gói tin yêu cầu tìm trận (với tên cũ và chế độ cũ)
            sendPacket(new Packet(lastMatchRequestType, this.lastPlayerName));
        } else {
            // Trường hợp dự phòng: Nếu không rõ chế độ cũ, quay về Menu
            try {
                ClientApp.loadScene("views/MainMenu.fxml");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void sendPlayerAction(UserAction action) {
        isMyTurn.set(false); // Tắt nút bấm ngay lập tức (tránh spam)
        sendPacket(new Packet(PacketType.PLAYER_ACTION, action));
    }

    public void sendRematchVote() {
        sendPacket(new Packet(PacketType.REQUEST_REMATCH_PVP, ""));
    }

    public void sendLeaveRequest() {
        sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, ""));
    }

    // Setters
    public void setPlayerName(String name) {
        this.playerName = name;
        this.lastPlayerName = name;
    }
    // Getters cho các Properties (Để UI bind vào)
    public ObjectProperty<GameState> gameStateProperty() { return gameState; }
    public StringProperty statusMessageProperty() { return statusMessage; }
    public BooleanProperty isMyTurnProperty() { return isMyTurn; }
    public BooleanProperty isGameOverProperty() { return isGameOver; }
}
