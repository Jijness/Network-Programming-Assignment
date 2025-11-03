# MODULE CLIENT

> 📘 *Module Client của game Buckshot Roulette - Ứng dụng desktop JavaFX với giao diện đồ họa trực quan*

---

## 🎯 MỤC TIÊU

Client chịu trách nhiệm:
- Hiển thị giao diện game với JavaFX (Main Menu và Game Room)
- Kết nối và giao tiếp với server qua TCP Socket
- Xử lý tương tác người dùng (PvP/PvE, chọn item, bắn súng, v.v.)
- Render animation và cập nhật UI theo trạng thái game real-time
- Quản lý lifecycle của session game

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ | Version |
|------------|-----------|---------|
| Ngôn ngữ | Java | 23 |
| Framework UI | JavaFX | 22.0.1 |
| Build Tool | Maven | 3.x |
| Giao thức mạng | TCP Socket với Object Serialization | - |


---

## 🚀 HƯỚNG DẪN CHẠY

### Yêu cầu hệ thống
- Java 23 hoặc cao hơn
- Maven 3.6+ (để build dự án)
- Server đang chạy tại `localhost:8080`


### Chạy chương trình

**Sử dụng JavaFX Maven Plugin (Khuyến nghị)**
```bash
cd source/client
mvn javafx:run
```

### Cấu hình kết nối Server

**Mặc định:** Client kết nối đến `localhost:8080` (test trên 1 máy)

**Để test trên nhiều máy:** Nhập địa chỉ IP Server

Sửa file `ServerConnection.java`:
```java
// Tìm dòng này:
private static final String HOST = ""; // IP Server
```
---

## 📦 CẤU TRÚC

```
client/
├── README.md
├── pom.xml                          # Maven configuration
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── buckshot/
│   │   │       └── client/
│   │   │           ├── ClientApp.java              # Entry point, JavaFX Application
│   │   │           ├── controllers/
│   │   │           │   ├── MainMenuController.java # Controller cho màn hình chính
│   │   │           │   └── GameRoomController.java # Controller cho phòng game
│   │   │           └── network/
│   │   │               └── ServerConnection.java   # Quản lý kết nối TCP (Singleton)
│   │   └── resources/
│   │       └── buckshot/
│   │           └── client/
│   │               ├── views/
│   │               │   ├── MainMenu.fxml           # Layout màn hình chính
│   │               │   └── GameRoom.fxml           # Layout phòng game
│   │               ├── assets/
│   │               │   ├── images/                 # Hình ảnh, sprites, icons
│   │               │   └── style/
│   │               │       └── style.css           # CSS styling
│   └── test/
│       └── java/                                    # Unit tests (nếu có)
└── target/                                          # Build output
```

---

## 🔗 GIAO TIẾP VỚI SERVER

### Giao thức: TCP Socket + Object Serialization

Client sử dụng các loại gói tin (`Packet`):

**Gửi đi (Client → Server):**
- `REQUEST_MATCH_PVE`: Yêu cầu chơi với Bot
- `REQUEST_MATCH_PVP`: Yêu cầu chơi PvP
- `CLIENT_GRABS_GUN`: Lấy súng từ giữa bàn
- `CLIENT_USES_ITEM`: Sử dụng item (handcuff, beer, cigarette, v.v.)
- `CLIENT_PICKS_ITEMS`: Chọn item khi bắt đầu vòng
- `PLAYER_ACTION`: Hành động bắn (SHOOT_SELF, SHOOT_OPPONENT)
- `REQUEST_REMATCH_PVP`: Yêu cầu rematch
- `REQUEST_LEAVE_PVP`: Rời phòng game

**Nhận về (Server → Client):**
- `WAITING_FOR_PLAYER`: Đang tìm đối thủ
- `MATCH_FOUND`: Đã tìm thấy trận
- `GAME_UPDATE`: Cập nhật trạng thái game
- `SERVER_PRESENT_ITEM_CHOICES`: Server gửi danh sách item để chọn
- `SERVER_SHOWS_SHELLS`: Hiển thị preview đạn
- `SHOT_FIRED_ANIMATION`: Trigger animation bắn
- `GAME_OVER`: Trận đấu kết thúc
- `ERROR`: Lỗi từ server

**Cấu hình kết nối:**
- Host: `localhost`
- Port: `8080` (có thể thay đổi trong `ServerConnection.java`)

---

## 💡 SỬ DỤNG

### Workflow cơ bản

1. **Khởi động ứng dụng**
    - Chạy `ClientApp.java` → Hiển thị Main Menu

2. **Chọn chế độ chơi**
    - **PvE**: Chơi với Bot (ngẫu nhiên hoặc AI)
    - **PvP**: Tìm đối thủ thật qua Matchmaking

3. **Nhập tên người chơi** (tùy chọn, mặc định: "Player")

4. **Vào game**
    - Tự động chuyển sang màn hình `GameRoom`
    - Hiển thị trạng thái: health, item, lượt chơi
    - Chờ server broadcast trạng thái game

5. **Gameplay**
    - Chọn item ở phase `ITEM_SELECTION`
    - Lấy súng khi đến lượt
    - Chọn bắn mình hoặc đối thủ
    - Xem animation bắn và kết quả

6. **Kết thúc**
    - Rematch hoặc Back to Menu

---

## 🎮 CHỨC NĂNG CHÍNH

### MainMenuController
- Quản lý nhập tên người chơi
- Xử lý click PvE/PvP
- Bind status message từ `ServerConnection`
- Kết nối server và gửi request match

### GameRoomController
- Render UI theo `GameState` (health bar, inventory, gun location)
- Xử lý event chọn item, dùng item, bắn súng
- Animation: shot, fire, smoke, avatar
- Responsive theo phase game (ITEM_SELECTION, PLAYER_TURN, v.v.)
- Rematch và leave room

### ServerConnection (Singleton)
- Quản lý `Socket`, `ObjectInputStream`, `ObjectOutputStream`
- Thread riêng lắng nghe packet từ server
- JavaFX Properties để UI bind reactive
- Auto-reconnect và error handling

---

## 📝 GHI CHÚ QUAN TRỌNG

- **Đảm bảo server đã chạy** trước khi khởi động client
- Mặc định kết nối đến `localhost:8080`
- **JavaFX** cần runtime libraries đầy đủ (tự động bundle trong `jar-with-dependencies`)
- `ServerConnection` là Singleton: mỗi session game chỉ có 1 instance
- UI được bind với `GameState` qua JavaFX Properties → tự động cập nhật khi server gửi update
- Xử lý thread-safe: listener thread → `Platform.runLater()` cho UI updates

---

## 🐛 TROUBLESHOOTING

**Lỗi: "Cannot connect to server"**
- Kiểm tra server đã chạy chưa
- Đảm bảo port 8080 không bị firewall block
- Thử restart cả server và client

**Lỗi: "JavaFX runtime components are missing"**
```bash
# Xem lại pom.xml đã có JavaFX dependencies
# Hoặc chạy bằng mvn javafx:run
```

**UI không cập nhật**
- Kiểm tra log console có packet nhận được không
- Verify `Platform.runLater()` trong `ServerConnection.handlePacket()`

---

## 🧩 PHÁT TRIỂN THÊM

- [ ] Thêm sound effects cho các action
- [ ] Cải thiện animation và particle effects
- [ ] Thêm settings menu (volume, theme, v.v.)
- [ ] Replay/History log
- [ ] Login/Authentication system