# MODULE SERVER

> 📘 *Module Server của game Buckshot Roulette - Game Server quản lý kết nối, matchmaking và game logic*

---

## 🎯 MỤC TIÊU

Server chịu trách nhiệm:
- Tiếp nhận kết nối TCP từ các Client
- Quản lý Matchmaking cho PvP và PvE
- Điều hành game logic theo State Machine
- Xử lý game state và broadcast đến clients
- Triển khai BotPlayer AI cho chế độ PvE

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ | Version |
|------------|-----------|---------|
| Ngôn ngữ | Java | 23 |
| Build Tool | Maven | 3.x |
| Giao thức mạng | TCP Socket với Object Serialization | - |
| Pattern thiết kế | Singleton, State Machine, Thread-per-Connection | - |

---

## 🚀 HƯỚNG DẪN CHẠY

### Yêu cầu hệ thống
- Java 23 hoặc cao hơn
- Maven 3.6+ (để build dự án)
- Module `common` đã được build


### Khởi động server

**Từ IDE (IntelliJ IDEA, Eclipse)**
- Import project như Maven project
- Run file `ServerApp.java`

**Server chạy tại:** `localhost:8080`

### Cấu hình Network

**Mặc định:** Server lắng nghe trên `0.0.0.0:8080` (chấp nhận kết nối từ mọi IP)

**Test trên 1 máy (Local):**
- Server: `localhost:8080`
- Client: Kết nối đến `localhost`

**Test trên nhiều máy (LAN):**

1. Các máy Client phải **không** kết nối đến `localhost`, mà đến IP của Server:
  - Sửa `ServerConnection.java` trong module client
  - Đổi `HOST = ""` (IP của máy Server)

2. Khởi động Server và đảm bảo console hiển thị:
   ```
   Server đang khởi động trên cổng 8080...
   ```

**Lưu ý:**
- Nếu Server không nhận được kết nối từ máy khác, kiểm tra:
  - Firewall đã mở port chưa
  - IP có đúng không (ping từ client đến server IP)
  - Cùng mạng LAN hoặc có thể reach được
  - Antivirus không chặn Java

---

## 📦 CẤU TRÚC

```
server/
├── README.md
├── pom.xml                          # Maven configuration
└── src/
    ├── main/
    │   └── java/
    │       └── buckshot/
    │           └── server/
    │               ├── ServerApp.java              # Entry point, TCP Server
    │               ├── network/
    │               │   └── ClientHandler.java      # Handler cho mỗi client connection
    │               └── game/
    │                   ├── IPlayer.java            # Interface cho Player (Client & Bot)
    │                   ├── BotPlayer.java          # AI cho chế độ PvE
    │                   ├── GameRoom.java           # Game logic, State Machine
    │                   └── Matchmaker.java         # Quản lý matchmaking (Singleton)
    └── test/
        └── java/                                   # Unit tests (nếu có)
```

---

## 🔗 GIAO TIẾP VỚI CLIENT

### Giao thức: TCP Socket + Object Serialization

Server xử lý các loại gói tin (`Packet`):

**Nhận từ Client:**
- `REQUEST_MATCH_PVE`: Yêu cầu chơi với Bot
- `REQUEST_MATCH_PVP`: Yêu cầu chơi PvP
- `CLIENT_GRABS_GUN`: Thông báo lấy súng
- `CLIENT_USES_ITEM`: Yêu cầu dùng item
- `CLIENT_PICKS_ITEMS`: Gửi 2 item đã chọn
- `PLAYER_ACTION`: Hành động bắn (SHOOT_SELF/SHOOT_OPPONENT)
- `REQUEST_REMATCH_PVP`: Yêu cầu rematch
- `REQUEST_LEAVE_PVP`: Rời room

**Gửi đến Client:**
- `MATCH_FOUND`: Đã tìm thấy trận
- `WAITING_FOR_PLAYER`: Đang chờ đối thủ
- `SERVER_PRESENT_ITEM_CHOICES`: Gửi 4 item để chọn
- `SERVER_SHOWS_SHELLS`: Hiển thị danh sách đạn
- `GAME_UPDATE`: Cập nhật trạng thái game
- `SHOT_FIRED_ANIMATION`: Trigger animation bắn
- `GAME_OVER`: Trận đấu kết thúc
- `ERROR`: Lỗi

**Cấu hình:**
- Port: `8080` (có thể thay đổi trong `ServerApp.java`)
- Host: `localhost` (chấp nhận mọi kết nối)

---

## 🎮 CHỨC NĂNG CHÍNH

### ServerApp (Entry Point)
- Khởi tạo `ServerSocket` trên port 8080
- Vòng lặp chính chấp nhận kết nối TCP mới
- Tạo `ClientHandler` thread cho mỗi client
- Thread-per-connection model

**Workflow:**
```
1. Khởi động server
2. Chấp nhận connection → tạo ClientHandler
3. ClientHandler.start() → thread riêng
4. Lặp lại 2-3
```

### ClientHandler (Network Layer)
- **Thread-per-connection**: Mỗi client có thread riêng
- Quản lý `Socket`, `ObjectInputStream`, `ObjectOutputStream`
- Xử lý packet từ client → đưa vào `BlockingQueue`
- Thực hiện `IPlayer` interface để GameRoom tương tác
- Auto-cleanup khi client disconnect

**Responsibilities:**
- Nhận packet từ client
- Phân loại packet:
    - **Hành động**: đưa vào `actionQueue` → GameRoom xử lý
    - **Lobby**: gửi trực tiếp đến GameRoom
    - **Match**: gửi đến Matchmaker
- Gửi packet đến client
- Quản lý lifecycle: connect → game → disconnect

**Key Methods:**
```java
void sendPacket(Packet packet) {     // Gửi packet đến client
    Packet requestAction;            // Block cho đến khi client gửi action
    String getPlayerName;            // Trả về tên người chơi
}// Trả về tên người chơi
```

### Matchmaker (Singleton)
- **Thread-safe**: Synchronized methods
- Quản lý hàng đợi PvP: `Queue<ClientHandler>`
- Ghép cặp 2 người chơi → tạo `GameRoom` PvP
- Tạo BotPlayer → tạo `GameRoom` PvE
- Cleanup khi player disconnect

**Workflow PvP:**
```
1. Client gửi REQUEST_MATCH_PVP
2. Matchmaker.joinPvPQueue(client)
3. Nếu queue.size() >= 2:
   - Lấy 2 clients ra
   - Tạo GameRoom(player1, player2)
   - Start GameRoom thread
   - Gửi MATCH_FOUND đến cả 2
```

**Workflow PvE:**
```
1. Client gửi REQUEST_MATCH_PVE
2. Matchmaker.startPvEGame(client)
3. Tạo BotPlayer
4. Tạo GameRoom(client, bot)
5. Start GameRoom thread
6. Gửi MATCH_FOUND đến client
```

### GameRoom (Game Logic - State Machine)
- **Runnable**: Chạy trên thread riêng
- Quản lý game state cho 2 người chơi
- State Machine với các phases:
    - `ITEM_SELECTION`: Chọn 2 item từ 4
    - `SHELL_VIEW`: Xem đạn 5 giây
    - `PLAYER_TURN`: Chờ dùng item hoặc cầm súng
    - `AWAITING_SHOT`: Chờ bắn
    - `GAME_OVER_LOBBY`: Chờ rematch/quit

**Game Logic:**
- Random 4 đạn (3 thật + 2 giả)
- Load shells → shuffle
- Vòng lặp lượt chơi:
    - Kiểm tra Handcuff → skip lượt nếu bị
    - Player turn → chờ dùng item hoặc grab gun
    - Awaiting shot → chờ bắn
    - Process shot → cập nhật health, xóa shell
    - Swap turn nếu hết lượt
- Game kết thúc khi health <= 0
- Rematch vote nếu PvP

**Key Mechanics:**
- **Damage**: 1 (thường) hoặc 2 (nếu dùng SAW)
- **Beer**: Bỏ qua lượt, xóa next shell
- **Handcuff**: Skip 1 lượt đối thủ
- **Cigarette**: Hồi +1 HP
- **Magnifying Glass**: Xem next shell
- **Bắn trúng đối thủ**: Thêm lượt
- **Bắn trúng mình**: Mất lượt

### BotPlayer (AI)
- **IPlayer** implementation cho chế độ PvE
- Tên: "The Dealer"
- AI đơn giản:
    - `ITEM_SELECTION`: Chọn 2 item đầu tiên
    - `PLAYER_TURN`: Luôn cầm súng ngay
    - `AWAITING_SHOT`: Random 50/50 (SHOOT_SELF hoặc SHOOT_OPPONENT)

**Behavior:**
- Delay 1.5 giây giả lập "suy nghĩ"
- Không dùng item (chỉ dùng hành động cơ bản)
- Nhận packet từ server để cập nhật `currentPhase`

### IPlayer (Interface)
- **Contract** cho mọi player (Client & Bot)
- Các phương thức:
    - `Packet requestAction()`: Lấy action từ player (blocking)
    - `void sendPacket(Packet packet)`: Gửi packet đến player
    - `String getPlayerName()`: Trả về tên
    - `void setTurnsWaiting(int)`: Set handcuff status
    - `void resetForNewGame()`: Reset state cho ván mới

---

## 🔄 WORKFLOW HOẠT ĐỘNG

### 1. Server Startup
```
ServerApp.main() → Tạo ServerSocket(8080)
→ Vòng lặp chờ connection
```

### 2. Client Connection
```
Client kết nối → Server.accept()
→ Tạo ClientHandler(clientSocket)
→ ClientHandler.start() → thread mới
```

### 3. Matchmaking
```
ClientHandler nhận REQUEST_MATCH_PVP/PVE
→ Gọi Matchmaker
→ Matchmaker tạo GameRoom(player1, player2)
→ GameRoom.start() → thread mới
→ Gửi MATCH_FOUND đến clients
```

### 4. Game Loop
```
GameRoom.run():
1. Initialize game (health, damage, v.v.)
2. WHILE game not over:
   a. ITEM_SELECTION: Gửi 4 item, chờ chọn 2
   b. SHELL_VIEW: Load 4 đạn, hiển thị 5s
   c. WHILE shells not empty:
      - Check handcuff → skip nếu bị
      - PLAYER_TURN: Chờ dùng item hoặc grab gun
      - AWAITING_SHOT: Chờ bắn
      - Process shot → update health
      - Swap turn nếu cần
3. GAME_OVER_LOBBY: Chờ rematch/quit
```

### 5. Disconnect
```
Client disconnect → ClientHandler cleanup
→ Matchmaker.removePlayerFromQueue()
→ GameRoom.handlePlayerDisconnect()
→ Close socket, streams
```

---

## 🧵 THREAD MODEL

**Mỗi GameRoom có thread riêng:**
- Chạy State Machine
- Block tại `requestAction()` chờ player
- Broadcast state đến 2 players

**Mỗi ClientHandler có thread riêng:**
- Nhận packet từ client
- Đưa vào `BlockingQueue`
- Gửi packet đến client

**Thread Safety:**
- `Matchmaker`: Synchronized methods
- `GameRoom`: Thread-local, không chia sẻ giữa rooms
- `ClientHandler`: Thread-per-connection

---

## 📝 GHI CHÚ QUAN TRỌNG

- Server **không có database** - state chỉ tồn tại trong memory
- Mỗi `GameRoom` là isolated - không ảnh hưởng rooms khác
- `BlockingQueue<Packet>` đảm bảo thread-safe giữa ClientHandler và GameRoom
- `GameState` được tạo riêng cho mỗi player (POV khác nhau)
- Bot chỉ chạy trong PvE mode
- Version common phải match giữa server và client (`1.0-SNAPSHOT`)

---

## 🐛 TROUBLESHOOTING

**Lỗi: "Address already in use"**
- Port 8080 đã bị chiếm
- Tìm process: `netstat -ano | findstr :8080` (Windows) hoặc `lsof -i :8080` (Linux/Mac)
- Kill process hoặc đổi port trong `ServerApp.java`

**Client không kết nối được**
- Kiểm tra firewall block port 8080
- Verify server đã khởi động
- Kiểm tra IP và port đúng

**Game logic lỗi**
- Xem console log server
- Kiểm tra GameRoom thread không bị interrupt
- Verify common version match

**Memory leak**
- Đảm bảo cleanup khi disconnect
- Kiểm tra GameRoom threads kết thúc sau game
- Xem thời lượng runtime và số clients

---

## 🧪 TESTING

**Test manual:**
1. Khởi động server
2. Connect nhiều clients (telnet, client app)
3. Test PvP matchmaking
4. Test PvE với bot
5. Test disconnect mid-game

**Đề xuất unit tests:**
- Test `Matchmaker` singleton
- Test `BotPlayer` AI logic
- Test `GameRoom` state transitions
- Test `ClientHandler` packet handling

---

## 🧩 PHÁT TRIỂN THÊM

- [ ] Thêm database (Redis, SQLite) để persist high scores
- [ ] Cải thiện Bot AI (sử dụng item thông minh hơn)
- [ ] Thêm spectator mode cho PvP
- [ ] Tournament/League system
- [ ] Rate limiting và anti-cheat
- [ ] Metrics và monitoring

---


