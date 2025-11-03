# BÀI TẬP LỚN: LẬP TRÌNH MẠNG

## Game Buckshot Roulette

> 📘 *Game chiến thuật may rủi multiplayer dựa trên trò chơi Buckshot Roulette, được triển khai với kiến trúc Client-Server sử dụng TCP Socket*

---

## 🧑‍💻 THÔNG TIN NHÓM

| STT | Họ và Tên | MSSV | Email | Đóng góp |
|-----|-----------|------|-------|----------|
| 1 | Nguyễn Hữu Hà | B22DCCN258 | hanh.b22cn258@stu.ptit.edu.vn | 15%      |
| 2 | Nguyễn Đăng Trường | B22DCCN881 | truongnd.b22cn881@stu.ptit.edu.vn | 50%      |
| 3 | Trương Quang Vinh | B22DCCN906 | vinhtq.b22cn906@stu.ptit.edu.vn | 35%      |

**Tên nhóm:** Nhóm 03 – Lập trình mạng  
**Chủ đề đã đăng ký:** Game Server - TCP Socket Communication

---

## 🧠 MÔ TẢ HỆ THỐNG

> Game Buckshot Roulette là một game multiplayer chiến thuật dựa trên trò chơi Russian Roulette với súng shotgun. Người chơi sẽ cạnh tranh với nhau hoặc với Bot AI trong một ván đấu đầy tính thử thách và may rủi.

**Tổng quan:**
> Hệ thống bao gồm **Client** (JavaFX Desktop Application) và **Server** (Game Server) giao tiếp qua **TCP Socket** với protocol custom.  
> Server quản lý game logic, matchmaking, và broadcast trạng thái game đến tất cả clients.  
> Client cung cấp giao diện đồ họa trực quan với JavaFX và animation.

**Cấu trúc logic tổng quát:**
```
Client (JavaFX)  <--TCP Socket-->  Server (Game Logic)  
        |                                |
        ----------Common Protocol---------
```

**Sơ đồ hệ thống:**

![System Diagram](./statics/diagram.png)

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ | Version | Ghi chú |
|------------|-----------|---------|---------|
| **Server** | Java 23 | 23 | Game Server, State Machine |
| **Client** | Java 23 + JavaFX | 22.0.1 | Desktop Application |
| **Common** | Java 23 | 23 | Shared Protocol & Models |
| **Build Tool** | Maven | 3.x | Dependency Management |
| **Giao thức** | TCP Socket + Object Serialization | - | Custom Protocol |

---

## 🚀 HƯỚNG DẪN CHẠY DỰ ÁN

### Yêu cầu hệ thống

- **Java 23** hoặc cao hơn
- **Maven 3.6+**
- **IDE Java** (khuyến nghị IntelliJ IDEA)

### 1. Clone repository

```bash
git clone https://github.com/jnp2018/mid-project-258881906.git
cd assignment-network-project-258881906
```

### 2. Build module common

```bash
cd source/common
mvn clean install
```


### 3. Chạy server

**Terminal 1:**
```bash
- Import project như Maven project
- Run file `ServerApp.java`
```

**Server khởi động tại:** `localhost:8080`

### 4. Chạy client (mở nhiều cửa sổ để test PvP)

**Terminal 2:**
```bash
cd source/client
mvn javafx:run
```


**Lặp lại Terminal 2** để mở nhiều clients cho PvP.

### 5. Kiểm thử nhanh

1. **PvE Test**: Mở 1 client → chọn "Chơi với máy (PvE)"
2. **PvP Test**: Mở 2 clients → cả 2 chọn "Tìm trận PvP"
3. Kiểm tra console server xem log kết nối

---

## 🔗 GIAO TIẾP (GIAO THỨC SỬ DỤNG)

### Giao thức: TCP Socket + Object Serialization

Hệ thống sử dụng **custom protocol** dựa trên `Packet` class:

**Cấu trúc Packet**:
```java
public class Packet implements Serializable {
    private final PacketType type;      // Loại gói tin (Enum)
    private final Serializable payload; // Dữ liệu (String, GameState, UserAction)
}
```

**Các loại Packet:**

| Packet Type | Direction | Payload | Mô tả |
|-------------|-----------|---------|-------|
| `REQUEST_MATCH_PVP` | C→S | `String` (playerName) | Yêu cầu match PvP |
| `REQUEST_MATCH_PVE` | C→S | `String` (playerName) | Yêu cầu match vs Bot |
| `MATCH_FOUND` | S→C | `String` | Đã tìm thấy trận |
| `WAITING_FOR_PLAYER` | S→C | `String` | Đang chờ đối thủ |
| `SERVER_PRESENT_ITEM_CHOICES` | S→C | `List<ItemType>` | Gửi 4 item để chọn |
| `SERVER_SHOWS_SHELLS` | S→C | `List<Boolean>` | Hiển thị danh sách đạn |
| `GAME_UPDATE` | S→C | `GameState` | Cập nhật trạng thái game |
| `SHOT_FIRED_ANIMATION` | S→C | `Boolean` | Trigger animation |
| `CLIENT_PICKS_ITEMS` | C→S | `List<ItemType>` | Gửi 2 item đã chọn |
| `CLIENT_GRABS_GUN` | C→S | `null` | Thông báo lấy súng |
| `CLIENT_USES_ITEM` | C→S | `ItemType` | Yêu cầu dùng item |
| `PLAYER_ACTION` | C→S | `UserAction` | Hành động bắn |
| `GAME_OVER` | S→C | `null` | Trận đấu kết thúc |
| `ERROR` | S→C | `String` | Lỗi |


## 🎮 LUẬT CHƠI

### Khái niệm cơ bản

- **Health**: Mỗi người chơi có 4 HP
- **Shells**: 2-8 viên đạn (số đạn thật + số đạn giả, shuffle ngẫu nhiên)
- **Items**: 5 loại item đặc biệt
- **Đích thắng**: Làm đối thủ hết HP trước

### Game Phases

1. **ITEM_SELECTION**: Chọn 2 item từ 4 item ngẫu nhiên
2. **SHELL_VIEW**: Xem danh sách đạn (5 giây)
3. **PLAYER_TURN**: Chờ dùng item hoặc cầm súng
4. **AWAITING_SHOT**: Đã cầm súng, chờ bắn
5. **GAME_OVER_LOBBY**: Kết thúc, chờ rematch

### Items

| Item | Effect |
|------|--------|
| 🪚 **Saw** | Tăng sát thương từ 1 → 2 |
| 🍺 **Beer** | Bỏ qua lượt bắn hiện tại (xóa next shell) |
| 🔗 **Handcuffs** | Khóa 1 lượt của đối thủ |
| 🚬 **Cigarette** | Hồi +1 HP |
| 🔍 **Magnifying Glass** | Xem next shell (thật/giả) |

### Shooting Rules

- **Bắn mình trúng đạn thật**: Mất HP → Mất lượt của mình
- **Bắn mình trúng đạn giả**: Không mất HP → Thêm lượt của mình
- **Bắn đối thủ trúng đạn thật**: Đối thủ mất HP → Thêm lượt của mình
- **Bắn đối thủ trúng đạn giả**: Đối thủ không mất HP → Mất lượt của mình

---

## 📊 KẾT QUẢ THỰC NGHIỆM

### Screenshot Demo

![Demo Result 1](./statics/result1.png)
![Demo Result 2](./statics/result2.png)
![Demo Result 3](./statics/result3.png)
![Demo Result 4](./statics/result4.png)
![Demo Result 5](./statics/result5.png)
![Demo Result 6](./statics/result6.png)
---

## 🧩 CẤU TRÚC DỰ ÁN

```
assignment-network-project/
├── README.md                    # Tài liệu này
├── INSTRUCTION.md               # Hướng dẫn của giảng viên
├── statics/                     # Hình ảnh, diagram
│   ├── diagram.png
│   ├── logo.png
│   └── result.png
└── source/                      # Mã nguồn chính
    ├── .gitignore
    ├── pom.xml                  # Root POM (multi-module)
    │
    ├── common/                  # Module Common
    │   ├── README.md
    │   ├── pom.xml
    │   └── src/main/java/buckshot/common/
    │       ├── models/
    │       │   └── GameState.java
    │       └── protocol/
    │           ├── Packet.java
    │           ├── PacketType.java
    │           ├── GamePhase.java
    │           ├── ItemType.java
    │           ├── UserAction.java
    │           └── GunLocation.java
    │
    ├── server/                  # Module Server
    │   ├── README.md
    │   ├── pom.xml
    │   └── src/main/java/buckshot/server/
    │       ├── ServerApp.java
    │       ├── network/
    │       │   └── ClientHandler.java
    │       └── game/
    │           ├── IPlayer.java
    │           ├── BotPlayer.java
    │           ├── GameRoom.java
    │           └── Matchmaker.java
    │
    └── client/                  # Module Client
        ├── README.md
        ├── pom.xml
        └── src/
            ├── main/java/buckshot/client/
            │   ├── ClientApp.java
            │   ├── controllers/
            │   │   ├── MainMenuController.java
            │   │   └── GameRoomController.java
            │   └── network/
            │       └── ServerConnection.java
            └── main/resources/buckshot/client/
                ├── views/
                │   ├── MainMenu.fxml
                │   └── GameRoom.fxml
                └── assets/
                    ├── images/  
                    ├── sounds/  
                    └── style/
                        └── style.css
```

---

## 🧩 HƯỚNG PHÁT TRIỂN THÊM

### Tính năng ngắn hạn

- [ ] Cải thiện Bot AI (sử dụng item thông minh hơn)
- [ ] Thêm settings menu (volume, theme, hotkeys)
- [ ] Spectator mode cho PvP matches

### Tính năng dài hạn

- [ ] Thêm database (Redis/SQLite) để lưu high scores
- [ ] Tournament/League system
- [ ] Replay system và History log
- [ ] Login/Authentication với leaderboard
- [ ] Mobile app hoặc web client
- [ ] Anti-cheat và rate limiting

### Tối ưu hóa

- [ ] Load balancing cho multiple servers
- [ ] WebSocket thay vì TCP (cho web client)
- [ ] Caching và batching packets
- [ ] Protocol compression

---

## 📝 GHI CHÚ

### Cấu trúc dự án

- Repo tuân thủ đúng cấu trúc đã hướng dẫn trong `INSTRUCTION.md`
- Mỗi module có `README.md` riêng với hướng dẫn chi tiết
- Maven multi-module project để quản lý dependencies

### Yêu cầu quan trọng

- **Đảm bảo module `common` được build trước** (hoặc dùng `mvn clean install` từ root)
- **Server phải chạy trước client** (kết nối `localhost:8080`)
- Version common phải match giữa server và client (`1.0-SNAPSHOT`)
- JavaFX cần runtime libraries (auto-bundled trong JAR)

### Testing

- Đã test với 2+ clients đồng thời
- PvP và PvE đều hoạt động ổn định
- Disconnect handling và cleanup hoạt động đúng
- Game logic chính xác theo luật chơi

---

## 📚 TÀI LIỆU THAM KHẢO

### Game Design

- [Buckshot Roulette Wiki](https://en.wikipedia.org/wiki/Buckshot_Roulette)
- [Original Game Demo](https://dudumi.itch.io/buckshot-roulette)

### Technical

- [Java Socket Programming](https://docs.oracle.com/javase/tutorial/networking/sockets/)
- [JavaFX Documentation](https://openjfx.io/)
- [Maven Multi-Module Projects](https://maven.apache.org/guides/mini/guide-multiple-modules.html)
- [State Machine Pattern](https://gameprogrammingpatterns.com/state.html)
- [Java Concurrency](https://docs.oracle.com/javase/tutorial/essential/concurrency/)

### Learning Resources

- [TCP/IP Networking](https://www.geeksforgeeks.org/tcp-server-client-implementation-in-c/)
- [Object Serialization in Java](https://docs.oracle.com/javase/8/docs/technotes/guides/serialization/)
- [Game Server Architecture](https://www.gamedeveloper.com/programming/game-server-architecture-patterns)

---

