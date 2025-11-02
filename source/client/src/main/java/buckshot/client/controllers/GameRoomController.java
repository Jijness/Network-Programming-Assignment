package buckshot.client.controllers;

import buckshot.client.ClientApp;
import buckshot.client.network.ServerConnection;
import buckshot.common.models.GameState;
import buckshot.common.protocol.GamePhase;
import buckshot.common.protocol.GunLocation;
import buckshot.common.protocol.ItemType;
import buckshot.common.protocol.UserAction;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.Media;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.*;

/**
 * Controller chính cho giao diện phòng game (GameRoom.fxml).
 * Quản lý toàn bộ logic UI, cập nhật trạng thái
 * và gửi sự kiện tương tác của người dùng lên server.
 */
public class GameRoomController implements Initializable {

    //=========================================================================
    //== BIẾN THÀNH VIÊN (FIELDS) & TRẠNG THÁI ==
    //=========================================================================

    // === Kết nối & Trạng thái Game ===
    private ServerConnection connection;
    private GameState currentState;
    private final List<ItemType> selectedItems = new ArrayList<>();
    private boolean isPvpGame = false;
    private static final int MAX_HEALTH = 4;
    private static final int MAX_ITEMS = 8;

    // === Theo dõi trạng thái UI ===
    private int myLastHealth = MAX_HEALTH;
    private int opponentLastHealth = MAX_HEALTH;
    private Boolean lastKnownShell = null; // Dùng cho hiệu ứng Kính lúp

    private GunLocation lastGunLocation = GunLocation.CENTER; // ✅ Snapshot vị trí súng

    // === Cache tài nguyên (Images) ===
    private final Image gunImage = new Image("/buckshot/client/assets/images/gun.png");
    private final Image sawedGunImage = new Image("/buckshot/client/assets/images/sawed_gun.png");
    private final Image handcuffImage = new Image("/buckshot/client/assets/images/handcuff.png");
    private final Image selfAvatarImage = new Image("/buckshot/client/assets/images/self.jpg");
    private final Image opponentAvatarImage = new Image("/buckshot/client/assets/images/opponent.jpg");
    private final Image dealerAvatarImage = new Image("/buckshot/client/assets/images/dealer.png");
    private final Image fireGunImage = new Image("/buckshot/client/assets/images/gun_fire.png");
    private final Image smokeGunImage = new Image("/buckshot/client/assets/images/gun_smoke.png");
    private final Image gunKnownLiveImage = new Image("/buckshot/client/assets/images/gun_known_live.png");
    private final Image gunKnownBlankImage = new Image("/buckshot/client/assets/images/gun_known_blank.png");
    private final Image avatarFireImage = new Image("/buckshot/client/assets/images/fire.gif");
    private final Image avatarSmokeImage = new Image("/buckshot/client/assets/images/smoke.gif");

    // Map cache ảnh cho các vật phẩm (Item)
    private final Map<ItemType, Image> itemImages = new HashMap<>();

    private MediaPlayer gunshotLivePlayer;
    private MediaPlayer gunshotBlankPlayer;
    private final Map<ItemType, MediaPlayer> itemSoundPlayers = new HashMap<>();
    private String lastItemMessage = null; // Để theo dõi âm thanh item

    // === Quản lý Animations ===
    private FadeTransition playerPulse;
    private FadeTransition opponentPulse;
    private volatile boolean isPlayingShotAnimation = false;
    private GameState pendingState = null;

    //=========================================================================
    //== KHAI BÁO FXML (TƯƠNG ỨNG VỚI CÁC Ô TRÊN GRIDPANE) ==
    //=========================================================================

    // FXML [1t] - Thông tin Người chơi (Player)
    @FXML private Label playerNameLabel;
    @FXML private HBox playerHealthBox;
    @FXML private ImageView playerAvatar;
    @FXML private Button playerAvatarButton;
    @FXML private Rectangle playerDamageOverlay;

    // FXML [3t] - Thông tin Đối thủ (Opponent)
    @FXML private Label opponentNameLabel;
    @FXML private HBox opponentHealthBox;
    @FXML private ImageView opponentAvatar;
    @FXML private Button opponentAvatarButton;
    @FXML private Rectangle opponentDamageOverlay;

    // FXML [1m] - Trạng thái Người chơi
    @FXML private ImageView playerGunImage;
    @FXML private ImageView playerHandcuffIcon;

    // FXML [3m] - Trạng thái Đối thủ
    @FXML private ImageView opponentGunImage;
    @FXML private ImageView opponentHandcuffIcon;

    // FXML [1b] - Kho đồ Người chơi
    @FXML private GridPane playerItemBox;
    private final List<Button> playerItemButtons = new ArrayList<>();

    // FXML [3b] - Kho đồ Đối thủ
    @FXML private GridPane opponentItemBox;
    private final List<Button> opponentItemButtons = new ArrayList<>();

    // FXML [2t] - Vỏ đạn & Lobby Hết ván
    @FXML private VBox spentShellsContainer;
    @FXML private HBox spentShellsBox;
    @FXML private VBox endGameLobbyBox;
    @FXML private Label winnerLabel;
    @FXML private Button playAgainButton;
    @FXML private Button backToMenuButton;

    // FXML [2m] - Súng (Vị trí trung tâm)
    @FXML private VBox mainGunContainer;
    @FXML private ImageView mainGunImage;
    @FXML private Button centerGunButton;

    // FXML [2b] - Giao diện động & Thông báo
    @FXML private StackPane dynamicContentPane;
    @FXML private Label messageLabel;
    @FXML private Label knownShellLabel;
    @FXML private VBox defaultMessageBox;

    // FXML [2b] - Con: Chọn Item
    @FXML private VBox itemChoiceBox;
    @FXML private Label itemChoiceLabel;
    @FXML private Button choiceBtn1;
    @FXML private Button choiceBtn2;
    @FXML private Button choiceBtn3;
    @FXML private Button choiceBtn4;
    private List<Button> itemChoiceButtons;

    // FXML [2b] - Con: Xem Băng đạn
    @FXML private VBox shellPreviewBox;
    @FXML private HBox shellPreviewHBox;
    @FXML private ImageView playerShotEffect;
    @FXML private ImageView opponentShotEffect;

    //=========================================================================
    //== PHƯƠNG THỨC KHỞI TẠO (INITIALIZE) ==
    //=========================================================================

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        this.connection = ServerConnection.getInstance();
        this.itemChoiceButtons = List.of(choiceBtn1, choiceBtn2, choiceBtn3, choiceBtn4);

        loadItemImages();
        loadSounds();

        // Gán các ảnh cố định ban đầu
        mainGunImage.setImage(gunImage);
        playerGunImage.setImage(gunImage);
        opponentGunImage.setImage(gunImage);
        playerAvatar.setImage(selfAvatarImage);
        opponentAvatar.setImage(opponentAvatarImage);
        playerHandcuffIcon.setImage(handcuffImage);
        opponentHandcuffIcon.setImage(handcuffImage);

        // Khởi tạo các thành phần UI động (máu, ô item)
        initializeHealthUI(playerHealthBox);
        initializeHealthUI(opponentHealthBox);
        initializeItemUI(playerItemBox, playerItemButtons, true);
        initializeItemUI(opponentItemBox, opponentItemButtons, false);

        // Khởi tạo animations
        playerPulse = createPulseAnimation(playerAvatarButton);
        opponentPulse = createPulseAnimation(opponentAvatarButton);

        // Lắng nghe các thay đổi trạng thái từ ServerConnection
        connection.gameStateProperty().addListener((obs, old, state) -> {
            if (state != null) {
                Platform.runLater(() -> {
                    if (isPlayingShotAnimation) {
                        // Nếu đang bắn, LƯU TRẠNG THÁI lại để chờ
                        pendingState = state;
                    } else {
                        // Nếu rảnh, cập nhật UI ngay
                        updateUI(state);
                    }
                });
            }
        });
        connection.itemChoicesProperty().addListener((obs, old, choices) -> {
            if (choices != null) Platform.runLater(() -> showItemChoiceUI(choices));
        });
        connection.shellPreviewProperty().addListener((obs, old, shells) -> {
            if (shells != null) Platform.runLater(() -> showShellPreviewUI());
        });
        connection.shotAnimationProperty().addListener((obs, old, shotData) -> {
            if (shotData != null) {
                // "Chụp" vị trí súng ngay tại thời điểm này
                GunLocation location = currentState.getGunLocation();
                boolean isLive = shotData.get("isLive");
                boolean isShotSelf = shotData.get("isShotSelf");
                // Truyền vị trí đã chụp vào hàm
                Platform.runLater(() -> playShotAnimation(isLive, location, isShotSelf));
            }
        });

        // Tải trạng thái game ban đầu nếu đã có
        GameState initialState = connection.gameStateProperty().get();
        if (initialState != null) updateUI(initialState);
    }

    /**
     * Tải ảnh vật phẩm vào Map cache
     */
    private void loadItemImages() {
        itemImages.put(ItemType.SAW, new Image("/buckshot/client/assets/images/saw.png"));
        itemImages.put(ItemType.BEER, new Image("/buckshot/client/assets/images/beer.png"));
        itemImages.put(ItemType.CIGARETTE, new Image("/buckshot/client/assets/images/cigarette.png"));
        itemImages.put(ItemType.HANDCUFFS, new Image("/buckshot/client/assets/images/handcuff.png"));
        itemImages.put(ItemType.MAGNIFYING_GLASS, new Image("/buckshot/client/assets/images/magnifying_glass.png"));
    }

    private void loadSounds() {
        try {
            // 1. Âm thanh bắn (Tải Media và tạo Player)
            Media liveSound = new Media(getClass().getResource("/buckshot/client/assets/sounds/gunshot_live.mp3").toExternalForm());
            gunshotLivePlayer = new MediaPlayer(liveSound);
            gunshotLivePlayer.setVolume(0.2); // Đặt âm lượng 20% một lần duy nhất

            Media blankSound = new Media(getClass().getResource("/buckshot/client/assets/sounds/gunshot_blank.mp3").toExternalForm());
            gunshotBlankPlayer = new MediaPlayer(blankSound);
            gunshotBlankPlayer.setVolume(1.0); // Âm lượng 100%

            // 2. Âm thanh vật phẩm (Tải Media và tạo Player)
            Media beer = new Media(getClass().getResource("/buckshot/client/assets/sounds/use_beer.mp3").toExternalForm());
            itemSoundPlayers.put(ItemType.BEER, new MediaPlayer(beer));

            Media cig = new Media(getClass().getResource("/buckshot/client/assets/sounds/use_cigarettes.mp3").toExternalForm());
            itemSoundPlayers.put(ItemType.CIGARETTE, new MediaPlayer(cig));

            Media cuffs = new Media(getClass().getResource("/buckshot/client/assets/sounds/use_handcuffs.mp3").toExternalForm());
            itemSoundPlayers.put(ItemType.HANDCUFFS, new MediaPlayer(cuffs));

            Media saw = new Media(getClass().getResource("/buckshot/client/assets/sounds/use_handsaw.mp3").toExternalForm());
            itemSoundPlayers.put(ItemType.SAW, new MediaPlayer(saw));

            Media glass = new Media(getClass().getResource("/buckshot/client/assets/sounds/use_magnifier.mp3").toExternalForm());
            itemSoundPlayers.put(ItemType.MAGNIFYING_GLASS, new MediaPlayer(glass));

        } catch (Exception e) {
            System.err.println("Lỗi nghiêm trọng: Không thể tải file âm thanh. Kiểm tra lại đường dẫn và tên file.");
            e.printStackTrace(); // In ra lỗi chi tiết
        }
    }

    //=========================================================================
    //== HÀM CẬP NHẬT UI TRUNG TÂM (MASTER UPDATE) ==
    //=========================================================================

    /**
     * Cập nhật toàn bộ giao diện dựa trên GameState mới nhất.
     * Đây là hàm "render" UI chính, được gọi mỗi khi có trạng thái mới từ server.
     */
    private void updateUI(GameState state) {
        // === 1. Cập nhật trạng thái nội bộ ===
        this.currentState = state;

        // === 2. Xử lý hiệu ứng máu ===
        if (state.getMyHealth() < myLastHealth) {
            playDamageEffect(playerDamageOverlay);
        }
        if (state.getOpponentHealth() < opponentLastHealth) {
            playDamageEffect(opponentDamageOverlay);
        }
        myLastHealth = state.getMyHealth();
        opponentLastHealth = state.getOpponentHealth();

        String newItemMessage = state.getItemUserMessage();
        // 1. Chỉ kiểm tra xem tin nhắn có tồn tại không (KHÔNG so sánh với lastItemMessage)
        if (newItemMessage != null && !newItemMessage.isEmpty()) {

            // 2. Phân tích tin nhắn để tìm ItemType
            if (newItemMessage.contains(ItemType.SAW.name())) {
                playSound(itemSoundPlayers.get(ItemType.SAW));
            } else if (newItemMessage.contains(ItemType.BEER.name())) {
                playSound(itemSoundPlayers.get(ItemType.BEER));
            } else if (newItemMessage.contains(ItemType.CIGARETTE.name())) {
                playSound(itemSoundPlayers.get(ItemType.CIGARETTE));
            } else if (newItemMessage.contains(ItemType.HANDCUFFS.name())) {
                playSound(itemSoundPlayers.get(ItemType.HANDCUFFS));
            } else if (newItemMessage.contains(ItemType.MAGNIFYING_GLASS.name())) {
                playSound(itemSoundPlayers.get(ItemType.MAGNIFYING_GLASS));
            }

            // 3. Quan trọng: "Tiêu thụ" tin nhắn ngay lập tức
            // Bằng cách này, server phải gửi một tin nhắn "sạch" (null)
            // trước khi tin nhắn "Dùng BEER" tiếp theo có thể kích hoạt âm thanh.
            this.currentState.setItemUserMessage(null);
        }

        // Reset nút avatar
        playerAvatarButton.setDisable(true);
        opponentAvatarButton.setDisable(true);

        // === 3. Cập nhật [1t, 3t] - Tên, Avatar, Máu ===
        playerNameLabel.setText(connection.playerNameProperty().get());
        opponentNameLabel.setText(state.getOpponentName());
        if (state.getOpponentName() != null && !state.getOpponentName().contains("Dealer")) isPvpGame = true;
        if (isPvpGame) {
            opponentAvatar.setImage(opponentAvatarImage);
        } else {
            opponentAvatar.setImage(dealerAvatarImage);
        }
        updateHealthUI(playerHealthBox, state.getMyHealth());
        updateHealthUI(opponentHealthBox, state.getOpponentHealth());

        // === 4. Cập nhật [1b, 3b] - Vật phẩm (Item) ===
        boolean itemsClickable = (state.getCurrentPhase() == GamePhase.PLAYER_TURN && state.isMyTurn());
        updateItemUI(playerItemButtons, state.getMyItems(), itemsClickable);
        updateItemUI(opponentItemButtons, state.getOpponentItems(), false);

        // === 5. Cập nhật [1m, 3m] - Trạng thái (Còng tay, Súng cưa) ===
        Image currentGunImg = state.isGunSawedOff() ? sawedGunImage : gunImage;
        playerGunImage.setImage(currentGunImg);
        opponentGunImage.setImage(currentGunImg);
        playerHandcuffIcon.setVisible(state.isAmIHandcuffed());
        opponentHandcuffIcon.setVisible(state.isOpponentHandcuffed());

        // === 6. Cập nhật [1m, 2m, 3m] - Vị trí và trạng thái của súng ===
        mainGunImage.setImage(currentGunImg); // Cập nhật ảnh súng giữa

        // Logic hiển thị vị trí súng (chỉ 1 trong 3 được thấy)
        playerGunImage.setVisible(state.getGunLocation() == GunLocation.PLAYER);
        opponentGunImage.setVisible(state.getGunLocation() == GunLocation.OPPONENT);
        mainGunContainer.setVisible(state.getGunLocation() == GunLocation.CENTER);

        // Logic tương tác: Chỉ cho phép bấm súng giữa khi đến lượt
        centerGunButton.setDisable( !(state.isMyTurn() && state.getCurrentPhase() == GamePhase.PLAYER_TURN) );

        // === 7. Xử lý hiệu ứng Kính lúp (nếu vừa được dùng) ===
        boolean justLearnedShell = (lastKnownShell == null && state.getKnownShell() != null);
        lastKnownShell = state.getKnownShell(); // Cập nhật trạng thái cho lần check sau

        if (justLearnedShell && state.getGunLocation() == GunLocation.CENTER) {
            Platform.runLater(() -> playMagnifyingGlassAnimation(state.getKnownShell()));
        }

        // === 8. Cập nhật [2t] - Vỏ đạn đã bắn ===
        updateShellsUI(spentShellsBox, state.getSpentShells());

        // === 9. Cập nhật [2b] - Thông báo & Trạng thái đạn (nếu biết) ===
        messageLabel.setText(state.getMessage());
        if (state.getItemUserMessage() != null && !state.getItemUserMessage().isEmpty()) {
            messageLabel.setText(state.getItemUserMessage());
        }

        // === 10. Xử lý hiển thị theo Pha (Phase) ===
        // Reset (ẩn) tất cả các giao diện động
        itemChoiceBox.setVisible(false);
        shellPreviewBox.setVisible(false);
        defaultMessageBox.setVisible(false);
        endGameLobbyBox.setVisible(false);
        spentShellsContainer.setVisible(true);

        // Dừng mọi hiệu ứng nhấp nháy
        stopPulseAnimation(playerPulse, playerAvatarButton);
        stopPulseAnimation(opponentPulse, opponentAvatarButton);

        // Hiển thị giao diện cho pha (Phase) hiện tại
        switch (state.getCurrentPhase()) {
            case ITEM_SELECTION:
                itemChoiceBox.setVisible(true);
                showItemChoiceUI(state.getItemsToChooseFrom());
                break;
            case SHELL_VIEW:
                spentShellsContainer.setVisible(false);
                showShellPreviewUI();
                break;
            case PLAYER_TURN:
                defaultMessageBox.setVisible(true);
                break;
            case AWAITING_SHOT:
                defaultMessageBox.setVisible(true);
                // Kích hoạt nút bắn (vào mình hoặc đối thủ)
                if (state.isMyTurn()) {
                    playerAvatarButton.setDisable(false);
                    opponentAvatarButton.setDisable(false);
                    playerPulse.play();
                    opponentPulse.play();
                }
                break;
            case GAME_OVER_LOBBY:
                // Hiển thị lobby cuối game
                spentShellsContainer.setVisible(false);
                endGameLobbyBox.setVisible(true);
                winnerLabel.setText(state.getWinnerName() + " thắng!");
                String vote = state.getRematchVoteStatus() != null ? state.getRematchVoteStatus() : "";
                playAgainButton.setText("Chơi lại " + vote);
                playAgainButton.setDisable(false);
                break;
        }
    }

    //=========================================================================
    //== CÁC HÀM KHỞI TẠO UI (INITIALIZERS) ==
    //=========================================================================

    /**
     * Khởi tạo các ô hiển thị máu
     */
    private void initializeHealthUI(HBox healthBox) {
        for (int i = 0; i < MAX_HEALTH; i++) {
            healthBox.getChildren().add(new Circle(10, Color.RED));
        }
    }

    /**
     * Khởi tạo các ô chứa vật phẩm (8 ô)
     */
    private void initializeItemUI(GridPane itemBox, List<Button> buttonList, boolean isPlayer) {
        itemBox.getChildren().clear();
        buttonList.clear();
        for (int i = 0; i < MAX_ITEMS; i++) {
            Button itemButton = new Button();
            itemButton.getStyleClass().add("item-slot");
            itemButton.setVisible(true);
            itemButton.setDisable(true);
            if (isPlayer) itemButton.setOnAction(this::onUseItemClick);
            itemBox.add(itemButton, i % 4, i / 4);
            buttonList.add(itemButton);
        }
    }

    //=========================================================================
    //== CÁC HÀM CẬP NHẬT UI PHỤ (UPDATERS) ==
    //=========================================================================

    /**
     * Cập nhật số lượng máu hiển thị
     */
    private void updateHealthUI(HBox healthBox, int health) {
        for (int i = 0; i < healthBox.getChildren().size(); i++) {
            healthBox.getChildren().get(i).setVisible(i < health);
        }
    }

    /**
     * Cập nhật các ô vật phẩm với ảnh và trạng thái (click được hay không)
     */
    private void updateItemUI(List<Button> itemButtons, List<ItemType> items, boolean isClickable) {
        for (int i = 0; i < MAX_ITEMS; i++) {
            Button itemButton = itemButtons.get(i);
            if (items != null && i < items.size()) {
                ItemType item = items.get(i);
                ImageView itemIcon = new ImageView(itemImages.get(item));
                itemIcon.setFitWidth(40);
                itemIcon.setFitHeight(40);
                itemIcon.setPreserveRatio(true);
                itemButton.setGraphic(itemIcon);
                itemButton.setText("");
                itemButton.setDisable(!isClickable);
                itemButton.setUserData(item);
            } else {
                itemButton.setText("");
                itemButton.setGraphic(null);
                itemButton.setDisable(true);
                itemButton.setUserData(null);
            }
        }
    }

    /**
     * Cập nhật danh sách vỏ đạn đã bắn (đỏ = thật, xám = giả)
     */
    private void updateShellsUI(HBox shellBox, List<Boolean> shells) {
        shellBox.getChildren().clear();
        if (shells == null) return;
        for (Boolean isLive : shells) {
            Color color = isLive ? Color.rgb(139, 0, 0) : Color.web("#4A4A4A");
            shellBox.getChildren().add(new Circle(8, color));
        }
    }

    //=========================================================================
    //== LOGIC CÁC PHA ĐẶC BIỆT (GAME PHASES) ==
    //=========================================================================

    /**
     * Hiển thị giao diện chọn 4 vật phẩm
     */
    private void showItemChoiceUI(List<ItemType> choices) {
        if (choices == null) return;
        selectedItems.clear();
        itemChoiceLabel.setText("Chọn 2 vật phẩm:");
        for(int i = 0; i < itemChoiceButtons.size(); i++) {
            Button btn = itemChoiceButtons.get(i);
            if (i < choices.size()) {
                ImageView itemIcon = new ImageView(itemImages.get(choices.get(i)));
                itemIcon.setFitWidth(50);
                itemIcon.setFitHeight(50);
                itemIcon.setPreserveRatio(true);
                btn.setGraphic(itemIcon);

                btn.setText("");
                btn.setUserData(choices.get(i));
                btn.setDisable(false);
                btn.setVisible(true);
                btn.setStyle("");
            } else {
                btn.setVisible(false);
            }
        }
    }

    /**
     * Hiển thị số lượng đạn thật/giả trong 5 giây
     */
    private void showShellPreviewUI() {
        spentShellsBox.getChildren().clear();
        shellPreviewHBox.getChildren().clear();
        Map<Boolean, Integer> counts = currentState.getShellCountForPreview();
        if (counts == null) return;

        int liveCount = counts.getOrDefault(true, 0);
        int blankCount = counts.getOrDefault(false, 0);

        for (int i = 0; i < MAX_ITEMS; i++) {
            Circle c = new Circle(8);
            if (i < liveCount) {
                c.setFill(Color.RED);
            } else if (i < liveCount + blankCount) {
                c.setFill(Color.web("#5A5A5A"));
            } else {
                c.setFill(Color.TRANSPARENT);
                c.setStroke(Color.GRAY);
                c.setStrokeWidth(1);
            }
            shellPreviewHBox.getChildren().add(c);
        }

        shellPreviewBox.setVisible(true);

        // Tự động ẩn sau 5 giây
        PauseTransition delay = new PauseTransition(Duration.seconds(5));
        delay.setOnFinished(event -> shellPreviewBox.setVisible(false));
        delay.play();
    }

    //=========================================================================
    //== CÁC HÀM HIỆU ỨNG (ANIMATIONS) ==
    //=========================================================================

    /**
     * Hiệu ứng khi dùng kính lúp.
     * Mờ dần ảnh súng hiện tại, hiển thị ảnh súng đặc biệt trong 2s, rồi mờ dần về ảnh gốc.
     * param isLive Viên đạn tiếp theo là đạn thật (true) hay giả (false).
     */
    private void playMagnifyingGlassAnimation(boolean isLive) {
        // 1. Xác định ảnh gốc và ảnh đặc biệt
        Image originalGunImage = currentState.isGunSawedOff() ? sawedGunImage : gunImage;
        Image specialGunImage = isLive ? gunKnownLiveImage : gunKnownBlankImage;

        // 2. Tạo hiệu ứng Fade Out 1 (mờ súng gốc)
        FadeTransition fadeOut1 = new FadeTransition(Duration.millis(300), mainGunImage);
        fadeOut1.setFromValue(1.0);
        fadeOut1.setToValue(0.0);

        // 3. Tạo hiệu ứng Fade In 1 (hiện súng đặc biệt)
        FadeTransition fadeIn1 = new FadeTransition(Duration.millis(300), mainGunImage);
        fadeIn1.setFromValue(0.0);
        fadeIn1.setToValue(1.0);

        // 4. Tạo hiệu ứng Fade Out 2 (mờ súng đặc biệt)
        FadeTransition fadeOut2 = new FadeTransition(Duration.millis(300), mainGunImage);
        fadeOut2.setFromValue(1.0);
        fadeOut2.setToValue(0.0);

        // 5. Tạo hiệu ứng Fade In 2 (hiện lại súng gốc)
        FadeTransition fadeIn2 = new FadeTransition(Duration.millis(300), mainGunImage);
        fadeIn2.setFromValue(0.0);
        fadeIn2.setToValue(1.0);

        // 6. Tạo một khoảng dừng 2 giây
        PauseTransition pause = new PauseTransition(Duration.seconds(2));

        // 7. Lồng ghép các sự kiện (callback chain)
        fadeOut1.setOnFinished(e -> {
            mainGunImage.setImage(specialGunImage); // Đổi ảnh khi đã mờ
            fadeIn1.play(); // Chạy fade in 1
        });

        fadeIn1.setOnFinished(e -> {
            pause.play(); // Chạy pause sau khi đã hiện rõ
        });

        pause.setOnFinished(e -> {
            fadeOut2.play(); // Chạy fade out 2 sau khi pause
        });

        fadeOut2.setOnFinished(e -> {
            mainGunImage.setImage(originalGunImage); // Đổi về ảnh gốc khi đã mờ
            fadeIn2.play(); // Chạy fade in 2
        });

        // 8. Bắt đầu chuỗi hiệu ứng
        fadeOut1.play();
    }

    /**
     * Tạo hiệu ứng nhấp nháy (pulse) cho một Node
     */
    private FadeTransition createPulseAnimation(Node node) {
        FadeTransition ft = new FadeTransition(Duration.seconds(0.7), node);
        ft.setFromValue(1.0);
        ft.setToValue(0.5);
        ft.setCycleCount(FadeTransition.INDEFINITE);
        ft.setAutoReverse(true);
        return ft;
    }

    /**
     * Dừng hiệu ứng nhấp nháy và reset độ mờ
     */
    private void stopPulseAnimation(FadeTransition ft, Node node) {
        ft.stop();
        node.setOpacity(1.0);
    }

    /**
     * Chạy hiệu ứng súng bắn (nổ hoặc khói). Chỉ hiển thị hiệu ứng nổ/khói, sau đó làm nó mờ dần và biến mất.
     * Không tự ý đặt lại ảnh súng hay di chuyển súng.
     */
    private void playShotAnimation(boolean isLive, GunLocation location, boolean isShotSelf) {
        if (isLive) {
            playSound(gunshotLivePlayer);
        } else {
            playSound(gunshotBlankPlayer);
        }
        // 1. KHÓA UPDATE UI
        isPlayingShotAnimation = true;
        pendingState = null;
        // 2. Lấy thông tin. Xác định mục tiêu là "mình" hay "đối thủ" TỪ GÓC NHÌN CỦA CLIENT
        // (Nếu là lượt mình và tự bắn, HOẶC là lượt đối thủ và họ bắn mình)
        boolean isTargetingSelf = (currentState.isMyTurn() && isShotSelf) || (!currentState.isMyTurn() && !isShotSelf);

        ImageView gunToShow = (location == GunLocation.PLAYER) ? playerGunImage : opponentGunImage;
        Image originalGunImage = currentState.isGunSawedOff() ? sawedGunImage : gunImage;
        // 3. Chạy hiệu ứng trên AVATAR
        playAvatarShotEffect(isLive, isTargetingSelf);
        // 4. Chạy hiệu ứng trên SÚNG

        gunToShow.setImage(null);
        gunToShow.setOpacity(0.99); // ép refresh
        gunToShow.setVisible(false);

        gunToShow.setImage(isLive ? fireGunImage : smokeGunImage);
        gunToShow.setVisible(true);
        gunToShow.setOpacity(1.0);
        gunToShow.applyCss();
        gunToShow.setFitWidth(gunToShow.getFitWidth()); // ép layout lại
        // 5. Tạo một khoảng dừng 2.5 giây (cho khớp với hiệu ứng avatar)
        PauseTransition delay = new PauseTransition(Duration.seconds(2.5));

        delay.setOnFinished(event -> {
            // 6. SAU KHI HIỆU ỨNG KẾT THÚC:
            gunToShow.setImage(originalGunImage);
            gunToShow.setOpacity(1.0);
            isPlayingShotAnimation = false;
            if (pendingState != null) {
                updateUI(pendingState);
                pendingState = null;
            }
        });
        // 7. Bắt đầu chạy delay
        delay.play();
    }
    private void playAvatarShotEffect(boolean isLive, boolean isSelfTarget) {
        // Xác định mục tiêu là avatar của mình hay của đối thủ
        ImageView targetEffectView = isSelfTarget ? playerShotEffect : opponentShotEffect;
        Image shotImage = isLive ? avatarFireImage : avatarSmokeImage;

        targetEffectView.setImage(shotImage);
        targetEffectView.setVisible(true);
        targetEffectView.setOpacity(1.0);

        // Hiệu ứng này sẽ kéo dài 2.5 giây rồi mờ dần
        FadeTransition fadeOut = new FadeTransition(Duration.seconds(2.5), targetEffectView);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> targetEffectView.setVisible(false));
        fadeOut.play();
    }
    /**
     * Chạy hiệu ứng nhận sát thương (màn hình đỏ mờ dần)
     */
    private void playDamageEffect(Node overlayNode) {
        overlayNode.setVisible(true);
        FadeTransition ft = new FadeTransition(Duration.seconds(2.5), overlayNode);
        ft.setFromValue(1.0);
        ft.setToValue(0.0);
        ft.setOnFinished(e -> overlayNode.setVisible(false));
        ft.play();
    }

    private void resetUIForNewGame() {
        this.myLastHealth = MAX_HEALTH;
        this.opponentLastHealth = MAX_HEALTH;
        this.lastKnownShell = null;
        this.selectedItems.clear();
        this.lastItemMessage = null;

        updateHealthUI(playerHealthBox, MAX_HEALTH);
        updateHealthUI(opponentHealthBox, MAX_HEALTH);

        stopPulseAnimation(playerPulse, playerAvatarButton);
        stopPulseAnimation(opponentPulse, opponentAvatarButton);

        playerDamageOverlay.setVisible(false);
        opponentDamageOverlay.setVisible(false);
        playerHandcuffIcon.setVisible(false);
        opponentHandcuffIcon.setVisible(false);

        mainGunContainer.setVisible(true);
        playerGunImage.setVisible(false);
        opponentGunImage.setVisible(false);
        mainGunImage.setImage(gunImage);

        spentShellsBox.getChildren().clear();
        shellPreviewHBox.getChildren().clear();

        updateItemUI(playerItemButtons, new ArrayList<>(), false);
        updateItemUI(opponentItemButtons, new ArrayList<>(), false);

        itemChoiceBox.setVisible(false);
        shellPreviewBox.setVisible(false);
        defaultMessageBox.setVisible(true);

        messageLabel.setText("Đang chờ...");
        knownShellLabel.setText("");
        winnerLabel.setText("");
        endGameLobbyBox.setVisible(false);
        spentShellsContainer.setVisible(true);
    }

    // Hàm playSound mới (dùng cho MediaPlayer đã tạo sẵn)
    private void playSound(MediaPlayer player) {
        if (player != null) {
            try {
                player.stop(); // Tua về đầu
                player.play(); // Phát lại
            } catch (Exception e) {
                System.err.println("Lỗi phát âm thanh: " + e.getMessage());
            }
        }
    }

    //=========================================================================
    //== CÁC HÀM XỬ LÝ SỰ KIỆN (EVENT HANDLERS - @FXML) ==
    //=========================================================================

    @FXML
    protected void onPlayerAvatarClick() {
        if (currentState != null && currentState.isMyTurn() && currentState.getCurrentPhase() == GamePhase.AWAITING_SHOT) {
            connection.sendPlayerAction(UserAction.SHOOT_SELF);
        }
    }

    @FXML
    protected void onOpponentAvatarClick() {
        if (currentState != null && currentState.isMyTurn() && currentState.getCurrentPhase() == GamePhase.AWAITING_SHOT) {
            connection.sendPlayerAction(UserAction.SHOOT_OPPONENT);
        }
    }

    @FXML
    protected void onItemChoiceClick(ActionEvent event) {
        Button clickedButton = (Button) event.getSource();
        ItemType selected = (ItemType) clickedButton.getUserData();

        if (selected == null || selectedItems.size() >= 2) return;

        selectedItems.add(selected);
        clickedButton.setDisable(true);
        clickedButton.setStyle("-fx-opacity: 0.5;");

        // Cập nhật UI local ngay lập tức để phản hồi
        // 1. Lấy danh sách item hiện tại một cách an toàn
        List<ItemType> currentItems = (currentState != null && currentState.getMyItems() != null)
                ? new ArrayList<>(currentState.getMyItems())
                : new ArrayList<>();
        // 2. Thêm các item vừa chọn vào danh sách tạm
        currentItems.addAll(selectedItems);
        // 3. Cập nhật giao diện kho đồ với danh sách tạm này
        updateItemUI(playerItemButtons, currentItems, false);

        // Nếu đã chọn đủ 2 item, gửi lên server
        if (selectedItems.size() == 2) {
            connection.sendItemPicks(selectedItems);
            itemChoiceLabel.setText("Đang chờ đối thủ...");
            for (Button btn : itemChoiceButtons) btn.setDisable(true);
        }
    }

    @FXML
    protected void onUseItemClick(ActionEvent event) {
        Button clickedButton = (Button) event.getSource();
        ItemType itemToUse = (ItemType) clickedButton.getUserData();

        if (itemToUse != null && currentState.isMyTurn() && currentState.getCurrentPhase() == GamePhase.PLAYER_TURN) {
            System.out.println("CLIENT: Gửi yêu cầu dùng item: " + itemToUse.name());
            connection.sendUseItem(itemToUse);
        }
    }

    @FXML
    protected void onCenterGunClick() {
        // Logic disable đã được xử lý trong updateUI
        connection.sendGrabGun();
    }

    @FXML
    protected void onPlayAgainClick() {
        resetUIForNewGame();
        this.lastKnownShell = null;
        if (isPvpGame) {
            connection.sendRematchVote();
            playAgainButton.setDisable(true);
        } else {
            // Chơi với máy thì chỉ cần yêu cầu trận mới
            connection.requestNewMatch();
        }
    }

    @FXML
    protected void onBackToMenuClick() {
        resetUIForNewGame();
        connection.playLobbyMusic();
        try {
            if (isPvpGame) {
                connection.sendLeaveRequest();
            }
            // Dù là PvP hay PvE, cuối cùng cũng quay về Menu
            ClientApp.loadScene("views/MainMenu.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}