package buckshot.server.game;

import buckshot.common.models.GameState;
import buckshot.common.protocol.*;
import buckshot.server.network.ClientHandler;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Mục đích: GameRoom đã được tái cấu trúc thành một "Máy trạng thái" (State Machine).
 * Quản lý các Pha (GamePhase) và tích hợp logic Item.
 */
public class GameRoom implements Runnable{
    private final IPlayer player1;
    private final IPlayer player2;
    private GameState stateP1, stateP2;
    private GamePhase currentPhase;
    private IPlayer playerWithTurn;
    private List<Boolean> shells;
    private final Random random = new Random();
    private int p1Damage = 1, p2Damage = 1;
    private int p1Health = 4, p2Health = 4;
    private static final int MAX_HEALTH = 4;
    private static final int MAX_ITEMS = 8;
    private List<ItemType> p1Items, p2Items;
    private List<Boolean> spentShells;
    private int rematchVotes = 0;
    private final boolean isPvpRoom;

    public GameRoom(IPlayer player1, IPlayer player2) {
        this.player1 = player1;
        this.player2 = player2;
        this.isPvpRoom = !(player2 instanceof BotPlayer);
        this.shells = new ArrayList<>();
        this.p1Items = new ArrayList<>();
        this.p2Items = new ArrayList<>();
        this.spentShells = new ArrayList<>();
    }

    // Vòng lặp chính của game (State Machine)
    @Override
    public void run() {
        try {
            initializeGame();

            // Vòng lặp "Game" (sẽ lặp lại mỗi khi hết đạn)
            while (p1Health > 0 && p2Health > 0) {
                // GIAI ĐOẠN 1: CHỌN ITEM
                currentPhase = GamePhase.ITEM_SELECTION;
                runItemSelectionPhase();

                // GIAI ĐOẠN 2: XEM ĐẠN
                currentPhase = GamePhase.SHELL_VIEW;
                loadShells(); // Nạp đạn
                runShellViewPhase(); // Hiển thị 5s

                // --- GIAI ĐOẠN 3: VÒNG LẶP CHÍNH (Lượt chơi) ---
                while (!shells.isEmpty() && p1Health > 0 && p2Health > 0) {
                    // Reset Kính lúp
                    stateP1.setKnownShell(null);
                    stateP2.setKnownShell(null);

                    // Kiểm tra Còng tay
                    if (playerWithTurn.getTurnsWaiting() > 0) {
                        playerWithTurn.setTurnsWaiting(0);
                        updateStateAndSend(playerWithTurn.getPlayerName() + " bị còng! Mất lượt.", GamePhase.PLAYER_TURN, GunLocation.CENTER, null);
                        TimeUnit.SECONDS.sleep(2);
                        swapTurn();
                        continue;
                    }

                    // PHA 3.1: CHỜ HÀNH ĐỘNG
                    currentPhase = GamePhase.PLAYER_TURN;
                    runPlayerTurnPhase();

                    // Nếu dùng Beer hết đạn, lập tức nạp đạn mới
                    if (shells.isEmpty()) {
                        updateStateAndSend("Hết đạn! Nạp lại...", GamePhase.PLAYER_TURN, GunLocation.CENTER, null);
                        TimeUnit.SECONDS.sleep(2);
                        break; // Thoát vòng lặp "Round", quay về vòng lặp "Game" để nạp đạn
                    }

                    // PHA 3.2: CHỜ BẮN
                    currentPhase = GamePhase.AWAITING_SHOT;
                    boolean turnEnds = runAwaitingShotPhase();

                    if (p1Health <= 0 || p2Health <= 0) break;
                    if (turnEnds) swapTurn();
                }
                // (Kết thúc vòng lặp "Round")
            }
            // (Kết thúc vòng lặp "Game")
            // GIAI ĐOẠN 4: KẾT THÚC GAME (LOBBY)
            currentPhase = GamePhase.GAME_OVER_LOBBY;
            runGameOverPhase();

        } catch (InterruptedException e) {
            System.err.println("GameRoom bị gián đoạn: " + e.getMessage());
        } finally {
            // (Dọn dẹp được xử lý bởi ClientHandler)
            System.out.println("GameRoom: Trận đấu giữa " + player1.getPlayerName() + " và " + player2.getPlayerName() + " kết thúc.");
        }
    }
    // =======================================================
    // LOGIC CỦA CÁC PHA (GAME PHASES)
    // =======================================================
    private void initializeGame() {
        this.p1Health = 4;
        this.p2Health = 4;
        this.playerWithTurn = (random.nextBoolean()) ? player1 : player2;
        player1.resetForNewGame();
        player2.resetForNewGame();

        this.stateP1 = new GameState();
        this.stateP2 = new GameState();

        this.rematchVotes = 0;
        this.p1Items.clear();
        this.p2Items.clear();
        this.spentShells.clear();
        resetDamage();

        stateP1.setAmIHandcuffed(false);
        stateP1.setOpponentHandcuffed(false);
        stateP2.setAmIHandcuffed(false);
        stateP2.setOpponentHandcuffed(false);

        // Gán kho đồ (item)
        stateP1.setMyItems(p1Items); stateP1.setOpponentItems(p2Items);
        stateP2.setMyItems(p2Items); stateP2.setOpponentItems(p1Items);

        // Gán vỏ đạn
        this.spentShells.clear();
        stateP1.setSpentShells(this.spentShells);
        stateP2.setSpentShells(this.spentShells);
    }

    private void runItemSelectionPhase() throws InterruptedException {
        // 1. Chuẩn bị item cho mỗi người
        List<ItemType> p1Choices = generateRandomItems(4);
        List<ItemType> p2Choices = generateRandomItems(4);

        // 2. CẬP NHẬT stateP1 và stateP2 (cho đầy đủ)
        stateP1.setItemsToChooseFrom(p1Choices);
        stateP2.setItemsToChooseFrom(p2Choices);

        // 3. Gửi yêu cầu (Bây giờ cả 2 state đều đủ)
        updateStateAndSend("Chọn 2 vật phẩm...", GamePhase.ITEM_SELECTION, GunLocation.CENTER, null);

        // 4. Tạo 2 "biến chứa"
        final List<ItemType>[] p1Picks = new List[1];
        final List<ItemType>[] p2Picks = new List[1];

        // 5. Tạo và chạy 2 Luồng (Thread) song song
        Thread p1Thread = new Thread(() -> {
            try { p1Picks[0] = getPlayerItemPicks(player1, p1Choices); }
            catch (InterruptedException e) { p1Picks[0] = new ArrayList<>(); }
        });
        Thread p2Thread = new Thread(() -> {
            try { p2Picks[0] = getPlayerItemPicks(player2, p2Choices); }
            catch (InterruptedException e) { p2Picks[0] = new ArrayList<>(); }
        });
        p1Thread.start();
        p2Thread.start();
        p1Thread.join();
        p2Thread.join();

        // 6. Cập nhật kho đồ chính thức
        p1Items.addAll(p1Picks[0]);
        p2Items.addAll(p2Picks[0]);
        if (p1Items.size() > MAX_ITEMS) p1Items = p1Items.subList(0, MAX_ITEMS);
        if (p2Items.size() > MAX_ITEMS) p2Items = p2Items.subList(0, MAX_ITEMS);

        // 7. Xóa item choice khỏi state
        stateP1.setItemsToChooseFrom(null);
        stateP2.setItemsToChooseFrom(null);
    }

    private List<ItemType> getPlayerItemPicks(IPlayer player, List<ItemType> choices) throws InterruptedException {
        if (player instanceof BotPlayer) {
            // Bot tự động chọn 2 item đầu tiên
            return new ArrayList<>(choices.subList(0, 2));
        }

        // Người thật: Chờ gói tin CLIENT_PICKS_ITEMS
        Packet packet = player.requestAction();
        if (packet != null && packet.getType() == PacketType.CLIENT_PICKS_ITEMS) {
            return (List<ItemType>) packet.getPayload();
        }
        return new ArrayList<>(); // Trả về list rỗng nếu có lỗi
    }

    private void runShellViewPhase() throws InterruptedException {
        // Tạo một ArrayList (là Serializable) từ List
        ArrayList<Boolean> serializableShells = new ArrayList<>(shells);
        // Gửi đạn theo thứ tự (Thật trước -> Giả sau). Client sẽ tự hiển thị 8 ô
        int liveCount = 0;
        for (boolean s : serializableShells) if (s) liveCount++;
        int blankCount = serializableShells.size() - liveCount;
        Map<Boolean, Integer> shellMap = Map.of(true, liveCount, false, blankCount);
        stateP1.setShellCountForPreview(shellMap);
        stateP2.setShellCountForPreview(shellMap);

        // Gửi packet chứa danh sách đạn (để Client biết)
        player1.sendPacket(new Packet(PacketType.SERVER_SHOWS_SHELLS, serializableShells));
        player2.sendPacket(new Packet(PacketType.SERVER_SHOWS_SHELLS, serializableShells));

        updateStateAndSend("Ghi nhớ các viên đạn...", GamePhase.SHELL_VIEW, GunLocation.CENTER);
        TimeUnit.SECONDS.sleep(5); // Chờ 5s
    }

    private void runPlayerTurnPhase() throws InterruptedException {
        updateStateAndSend("Lượt của " + playerWithTurn.getPlayerName(), GamePhase.PLAYER_TURN, GunLocation.CENTER);

        while (true) {
            // Kiểm tra hết đạn ngay đầu vòng lặp
            if (shells.isEmpty()) break;
            Packet packet = playerWithTurn.requestAction();
            if (packet == null) continue;

            if (packet.getType() == PacketType.CLIENT_USES_ITEM) {
                // Xử lý logic dùng Item
                ItemType item = (ItemType) packet.getPayload();
                boolean itemUsed = processItem(item);
                // Thêm tên người dùng vào thông báo
                String itemMessage = playerWithTurn.getPlayerName() + (itemUsed ? " đã dùng " : " không thể dùng ") + item.name();
                updateStateAndSend(itemMessage, GamePhase.PLAYER_TURN, GunLocation.CENTER, itemMessage);

            } else if (packet.getType() == PacketType.CLIENT_GRABS_GUN) {
                updateStateAndSend("Chờ bắn...", GamePhase.AWAITING_SHOT, (playerWithTurn == player1) ? GunLocation.PLAYER : GunLocation.OPPONENT, null);
                break;
            }
        }
    }

    private boolean runAwaitingShotPhase() throws InterruptedException {
        Packet packet = playerWithTurn.requestAction();
        if (packet != null && packet.getType() == PacketType.PLAYER_ACTION) {
            UserAction action = (UserAction) packet.getPayload();

            // Lấy đạn
            boolean isLiveShell = shells.remove(0);
            this.spentShells.add(isLiveShell);

            boolean isShotSelf = (action == UserAction.SHOOT_SELF);
            // Tạo payload mới chứa cả 2 thông tin
            // (Map là Serializable, nên có thể gửi qua mạng)
            Map<String, Boolean> payload = Map.of(
                    "isLive", isLiveShell,
                    "isShotSelf", isShotSelf
            );

            // Gửi animation cho Client
            Packet animPacket = new Packet(PacketType.SHOT_FIRED_ANIMATION, (Serializable)  payload);
            player1.sendPacket(animPacket);
            player2.sendPacket(animPacket);

            // Xử lý phát bắn
            return processShot(action, isLiveShell);
        }
        return true; // Mặc định mất lượt nếu có lỗi
    }

    private void runGameOverPhase() {
        // Logic Vote (Giữ nguyên code cũ của bạn)
        boolean p1Wins = p2Health <= 0;
        String winner = p1Wins ? player1.getPlayerName() : player2.getPlayerName();
        stateP1.setWinnerName(winner);
        stateP2.setWinnerName(winner);

        String finalMsg = "Kết thúc! " + winner + " thắng!";
        if (isPvpRoom) {
            finalMsg += " (Vote: 0/2)";
            updateStateAndSend(finalMsg, GamePhase.GAME_OVER_LOBBY, GunLocation.CENTER);
        } else {
            // PvE thì không cần vote
            updateStateAndSend(finalMsg, GamePhase.GAME_OVER_LOBBY, GunLocation.CENTER);
        }

        // Gửi gói tin GAME_OVER riêng (để kích hoạt logic)
        player1.sendPacket(new Packet(PacketType.GAME_OVER, null));
        player2.sendPacket(new Packet(PacketType.GAME_OVER, null));
    }

    // LOGIC HELPER


    // Xử lý logic bắn, return true nếu lượt chơi kết thúc
    private boolean processShot(UserAction action, boolean isLiveShell) {
        int damage = (playerWithTurn == player1) ? p1Damage : p2Damage;
        resetDamage();

        if (action == UserAction.SHOOT_SELF) {
            if (isLiveShell) {
                // Tự bắn trúng -> Mất lượt
                if (playerWithTurn == player1) p1Health -= damage; else p2Health -= damage;
                return true;
            } else return false;
        } else if (action == UserAction.SHOOT_OPPONENT) {
            if (isLiveShell) {
                // Bắn trúng đối thủ -> Thêm lượt
                if (playerWithTurn == player1) p2Health -= damage; else p1Health -= damage;
                return false;
            } else return true;
        }
        return true;
    }

    // Xử lý logic dùng Item, return true nếu item được dùng thành công
    private boolean processItem(ItemType item) {
        // Xác định ai là người dùng, ai là mục tiêu
        GameState userState = (playerWithTurn == player1) ? stateP1 : stateP2;
        GameState targetState = (playerWithTurn == player1) ? stateP2 : stateP1;
        IPlayer targetPlayer = (playerWithTurn == player1) ? player2 : player1;

        if (!userState.getMyItems().contains(item)) return false;

        switch (item) {
            case SAW:
                if (playerWithTurn == player1) p1Damage = 2; else p2Damage = 2;
                stateP1.setGunSawedOff(true); stateP2.setGunSawedOff(true);
                break;
            case BEER:
                if (shells.isEmpty()) return false;
                boolean ejectedShell = shells.remove(0); // Lấy viên đạn ra
                spentShells.add(ejectedShell);
                break;
            case CIGARETTE:
                if (playerWithTurn == player1) {
                    if (p1Health < MAX_HEALTH) p1Health++;
                } else {
                    if (p2Health < MAX_HEALTH) p2Health++;
                }
                break;
            case MAGNIFYING_GLASS:
                if (shells.isEmpty()) return false;
                userState.setKnownShell(shells.get(0));
                playerWithTurn.sendPacket(new Packet(PacketType.GAME_UPDATE, userState));
                break;
            case HANDCUFFS:
                if (targetPlayer.getTurnsWaiting() > 0) return false;
                targetPlayer.setTurnsWaiting(1);
                targetState.setAmIHandcuffed(true);
                userState.setOpponentHandcuffed(true);
                break;
        }
        userState.getMyItems().remove(item);
        return true;
    }

    // CÁC HÀM QUẢN LÝ KHÁC
    private List<ItemType> generateRandomItems(int count) {
        List<ItemType> items = new ArrayList<>();
        ItemType[] pool = ItemType.values();
        for (int i = 0; i < count; i++) {
            items.add(pool[random.nextInt(pool.length)]);
        }
        return items;
    }

    private void loadShells() {
        int totalShells = random.nextInt(7) + 2; // Nạp từ 2 đến 8 viên
        int liveShells = random.nextInt(totalShells - 1) + 1; // Ít nhất 1 đạn thật
        int blankShells = totalShells - liveShells;
        shells.clear();
        this.spentShells.clear();
        for (int i = 0; i < liveShells; i++) shells.add(true);
        for (int i = 0; i < blankShells; i++) shells.add(false);
        Collections.shuffle(shells);

        stateP1.setAmIHandcuffed(false);
        stateP1.setOpponentHandcuffed(false);
        stateP2.setAmIHandcuffed(false);
        stateP2.setOpponentHandcuffed(false);
    }

    private void swapTurn() {
        this.playerWithTurn = (playerWithTurn == player1) ? player2 : player1;
    }

    private void resetDamage() {
        p1Damage = 1;
        p2Damage = 1;
        stateP1.setGunSawedOff(false);
        stateP2.setGunSawedOff(false);
    }
    // Hàm trung tâm để cập nhật và gửi GameState
    private void updateStateAndSend(String message, GamePhase phase, GunLocation gunLoc) {
        updateStateAndSend(message, phase, gunLoc, null);
    }
    // Hàm trung tâm để cập nhật và gửi GameState (có itemUserMessage)
    private void updateStateAndSend(String message, GamePhase phase, GunLocation gunLoc, String itemUserMessage) {
        // Cập nhật State cho Player 1
        stateP1.setCurrentPhase(phase);
        stateP1.setMessage(message);
        stateP1.setMyHealth(p1Health);
        stateP1.setOpponentHealth(p2Health);
        stateP1.setOpponentName(player2.getPlayerName());
        stateP1.setAmIHandcuffed(player1.getTurnsWaiting() > 0);
        stateP1.setOpponentHandcuffed(player2.getTurnsWaiting() > 0);
        stateP1.setGunLocation( (gunLoc == GunLocation.PLAYER) ? GunLocation.PLAYER : (gunLoc == GunLocation.OPPONENT) ? GunLocation.OPPONENT : GunLocation.CENTER );
        stateP1.setMyTurn(playerWithTurn == player1 && phase != GamePhase.GAME_OVER_LOBBY);
        stateP1.setGameOver(phase == GamePhase.GAME_OVER_LOBBY);
        stateP1.setItemUserMessage(itemUserMessage);

        // Cập nhật State cho Player 2
        stateP2.setCurrentPhase(phase);
        stateP2.setMessage(message);
        stateP2.setMyHealth(p2Health);
        stateP2.setOpponentHealth(p1Health);
        stateP2.setOpponentName(player1.getPlayerName());
        stateP2.setAmIHandcuffed(player2.getTurnsWaiting() > 0);
        stateP2.setOpponentHandcuffed(player1.getTurnsWaiting() > 0);
        stateP2.setGunLocation( (gunLoc == GunLocation.PLAYER) ? GunLocation.OPPONENT : (gunLoc == GunLocation.OPPONENT) ? GunLocation.PLAYER : GunLocation.CENTER );
        stateP2.setMyTurn(playerWithTurn == player2 && phase != GamePhase.GAME_OVER_LOBBY);
        stateP2.setGameOver(phase == GamePhase.GAME_OVER_LOBBY);
        stateP2.setItemUserMessage(itemUserMessage);

        sendStateTo(player1);
        sendStateTo(player2);
    }

    private void sendStateTo(IPlayer player) {
        GameState stateToSend = (player == player1) ? stateP1 : stateP2;
        player.sendPacket(new Packet(PacketType.GAME_UPDATE, stateToSend));
    }

    // --- Logic Lobby (Giữ nguyên) ---
    public synchronized void handleLobbyPacket(IPlayer player, Packet packet) {
        if (!isPvpRoom) return;
        if (packet.getType() == PacketType.REQUEST_REMATCH_PVP) handleVote(player);
        else if (packet.getType() == PacketType.REQUEST_LEAVE_PVP) handleLeave(player);
    }
    private void handleVote(IPlayer voter) {
        rematchVotes++;
        String voteMsg = "Kết thúc! " + stateP1.getWinnerName() + " thắng! (Vote: " + rematchVotes + "/2)";
        stateP1.setRematchVoteStatus(rematchVotes + "/2");
        stateP2.setRematchVoteStatus(rematchVotes + "/2");
        updateStateAndSend(voteMsg, GamePhase.GAME_OVER_LOBBY, GunLocation.CENTER);

        if (rematchVotes == 2) {
            System.out.println("GameRoom: Cả 2 đồng ý chơi lại. Reset trận...");
            new Thread(this).start(); // Chạy lại chính nó (this) trên Thread mới
        }
    }
    private void handleLeave(IPlayer leaver) {
        IPlayer remainingPlayer = (leaver == player1) ? player2 : player1;
        if (leaver instanceof ClientHandler) {
            ((ClientHandler) leaver).sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, "OK_LEAVE"));
        }
        if (remainingPlayer instanceof ClientHandler) {
            ((ClientHandler) remainingPlayer).sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, "OPPONENT_LEFT"));
        }
    }
    public synchronized void handlePlayerDisconnect(IPlayer leaver) {
        if (!isPvpRoom) return;
        IPlayer remainingPlayer = (leaver == player1) ? player2 : player1;
        if (remainingPlayer instanceof ClientHandler) {
            ((ClientHandler) remainingPlayer).sendPacket(new Packet(PacketType.REQUEST_LEAVE_PVP, "OPPONENT_LEFT"));
        }
    }
}
