package buckshot.client.network;

import buckshot.client.ClientApp;
import buckshot.common.models.GameState;
import buckshot.common.protocol.ItemType;
import buckshot.common.protocol.Packet;
import buckshot.common.protocol.PacketType;
import buckshot.common.protocol.UserAction;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lớp ServerConnection (Singleton)
 * Quản lý Socket, Stream, và một luồng (Thread) lắng nghe Server.
 * Cung cấp các "Property" (JavaFX) để UI có thể "bind" (liên kết) vào.
 */
public class ServerConnection {
    private String playerName = "Player";
    private PacketType lastMatchRequestType;
    private String lastPlayerName;

    private MediaPlayer lobbyMusicPlayer;
    private MediaPlayer gameMusicPlayer;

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
    private final ExecutorService service = Executors.newSingleThreadExecutor();
    private static final String HOST = "localhost"; // IP Server
    private static final int PORT = 8080;          // Port Server

    // 3. Thuộc tính Trạng thái Game (JavaFX Properties)
    private final ObjectProperty<GameState> gameState = new SimpleObjectProperty<>();
    private final StringProperty statusMessage = new SimpleStringProperty();
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);
    private final StringProperty playerNameProperty = new SimpleStringProperty(this.playerName);

    // THUỘC TÍNH MỚI CHO CÁC PHA ĐẶC BIỆT
    private final ObjectProperty<List<ItemType>> itemChoices = new SimpleObjectProperty<>();
    private final ObjectProperty<List<Boolean>> shellPreview = new SimpleObjectProperty<>();
    private final ObjectProperty<Map<String, Boolean>> shotAnimation = new SimpleObjectProperty<>();

    // Constructor private
    private ServerConnection() {
        initializeAudio();
    }

    // Kết nối đến Server và bắt đầu luồng lắng nghe.
    public void connect() throws IOException {
        if (socket != null && socket.isConnected()) {
            return;
        }
        socket = new Socket(HOST, PORT);
        outStream = new ObjectOutputStream(socket.getOutputStream());
        outStream.flush();
        inStream = new ObjectInputStream(socket.getInputStream());
        isRunning = true;
        startListenerThread();
    }

    public void disconnect() {
        stopAllMusic();
        try {
            isRunning = false;
            if (socket != null && !socket.isClosed()) socket.close();
            if (inStream != null) inStream.close();
            if (outStream != null) outStream.close();
            service.shutdownNow();
        } catch (IOException e) {
            e.printStackTrace();
        }
        instance = null; // Hủy singleton
    }

    // Bắt đầu luồng ngầm để lắng nghe gói tin từ Server
    private void startListenerThread() {
        Runnable listenerTask = () -> {
            try {
                while (isRunning && socket.isConnected()) {
                    Packet packetIn = (Packet) inStream.readObject();
                    Platform.runLater(() -> handlePacket(packetIn));
                }
            } catch (IOException | ClassNotFoundException e) {
                if (isRunning && socket.isConnected()) {
                    Platform.runLater(() -> statusMessage.set("Mất kết nối với Server..."));
                }
            }
        };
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
                    playGameMusic();
                    statusMessage.set("Đã tìm thấy trận! Đang tải...");
                    ClientApp.loadScene("views/GameRoom.fxml");
                    break;

                // --- XỬ LÝ CÁC PACKET MỚI ---
                case SERVER_PRESENT_ITEM_CHOICES:
                    // Thêm annotation và biến tạm để code "sạch" hơn
                    @SuppressWarnings("unchecked")
                    List<ItemType> choices = (List<ItemType>) packet.getPayload();
                    itemChoices.set(choices);
                    break;

                case SERVER_SHOWS_SHELLS:
                    @SuppressWarnings("unchecked")
                    List<Boolean> shells = (List<Boolean>) packet.getPayload();
                    shellPreview.set(shells);
                    break;

                case SHOT_FIRED_ANIMATION:
                    @SuppressWarnings("unchecked")
                    Map<String, Boolean> shotData = (Map<String, Boolean>) packet.getPayload();
                    shotAnimation.set(shotData);
                    shotAnimation.set(null);
                    break;

                // --- PACKET CẬP NHẬT CHÍNH ---
                case GAME_UPDATE:
                    GameState state = (GameState) packet.getPayload();
                    gameState.set(state); // Cập nhật GameState
                    statusMessage.set(state.getMessage());
                    isGameOver.set(state.isGameOver());
                    break;

                case GAME_OVER:
                    isGameOver.set(true);
                    break;

                case REQUEST_LEAVE_PVP: // Server ép ta rời phòng
                    ClientApp.loadScene("views/MainMenu.fxml");
                    break;

                case ERROR:
                    statusMessage.set("Lỗi từ Server: " + packet.getPayload());
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
            statusMessage.set("Lỗi xử lý gói tin: " + e.getMessage());
        }
    }

    // Gửi một gói tin (Packet) đến Server
    private void sendPacket(Packet packet) {
        try {
            if (outStream != null) {
                outStream.writeObject(packet);
                outStream.flush();
                outStream.reset();
            }
        } catch (IOException e) {
            statusMessage.set("Lỗi gửi gói tin: " + e.getMessage());
        }
    }

    // ==========================================================
    // CÁC HÀM GỬI TIN MỚI (CHO CONTROLLER GỌI)
    // ==========================================================

    public void sendItemPicks(List<ItemType> pickedItems) {
        ArrayList<ItemType> serializablePicks = new ArrayList<>(pickedItems);
        sendPacket(new Packet(PacketType.CLIENT_PICKS_ITEMS, serializablePicks));
    }

    public void sendGrabGun() {
        sendPacket(new Packet(PacketType.CLIENT_GRABS_GUN, null));
    }

    public void sendUseItem(ItemType item) {
        sendPacket(new Packet(PacketType.CLIENT_USES_ITEM, item));
    }

    public void sendPlayerAction(UserAction action) {
        sendPacket(new Packet(PacketType.PLAYER_ACTION, action));
    }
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
            isGameOver.set(false);
            sendPacket(new Packet(lastMatchRequestType, this.lastPlayerName));
        } else {
            try { ClientApp.loadScene("views/MainMenu.fxml"); } catch (IOException e) { e.printStackTrace(); }
        }
    }

    public void sendRematchVote() {
        sendPacket(new Packet(PacketType.REQUEST_REMATCH_PVP, ""));
    }

    public void sendLeaveRequest() {
        sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, ""));
    }

    private void initializeAudio() {
        try {
            // Nhạc chờ ở Main Menu (dùng file bạn cung cấp)
            Media lobbyMusic = new Media(getClass().getResource("/buckshot/client/assets/sounds/blank-shell.mp3").toExternalForm());
            lobbyMusicPlayer = new MediaPlayer(lobbyMusic);
            lobbyMusicPlayer.setCycleCount(MediaPlayer.INDEFINITE); // Lặp lại vô hạn
            lobbyMusicPlayer.setVolume(0.2); // Âm lượng nhỏ

            // Nhạc nền trong phòng game
            Media gameMusic = new Media(getClass().getResource("/buckshot/client/assets/sounds/Buckshot-roulette.mp3").toExternalForm());
            gameMusicPlayer = new MediaPlayer(gameMusic);
            gameMusicPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            gameMusicPlayer.setVolume(0.1);

        } catch (Exception e) {
            System.err.println("Lỗi nghiêm trọng: Không thể tải file nhạc nền. " + e.getMessage());
        }
    }
    public void playLobbyMusic() {
        if (gameMusicPlayer != null && gameMusicPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            gameMusicPlayer.stop();
        }
        if (lobbyMusicPlayer != null && lobbyMusicPlayer.getStatus() != MediaPlayer.Status.PLAYING) {
            lobbyMusicPlayer.play();
        }
    }

    public void playGameMusic() {
        if (lobbyMusicPlayer != null && lobbyMusicPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            lobbyMusicPlayer.stop();
        }
        if (gameMusicPlayer != null && gameMusicPlayer.getStatus() != MediaPlayer.Status.PLAYING) {
            gameMusicPlayer.play();
        }
    }

    public void stopAllMusic() {
        if (lobbyMusicPlayer != null) lobbyMusicPlayer.stop();
        if (gameMusicPlayer != null) gameMusicPlayer.stop();
    }


    // Setters
    public void setPlayerName(String name) {
        this.playerName = name;
        this.lastPlayerName = name;
        this.playerNameProperty.set(name);
    }
    // Getters cho các Properties (Để UI bind vào)
    public ObjectProperty<GameState> gameStateProperty() { return gameState; }
    public StringProperty statusMessageProperty() { return statusMessage; }
    public BooleanProperty isGameOverProperty() { return isGameOver; }
    public ObjectProperty<List<ItemType>> itemChoicesProperty() { return itemChoices; }
    public ObjectProperty<List<Boolean>> shellPreviewProperty() { return shellPreview; }
    public ObjectProperty<Map<String, Boolean>> shotAnimationProperty() { return shotAnimation; }
    public StringProperty playerNameProperty() { return playerNameProperty; }
}
