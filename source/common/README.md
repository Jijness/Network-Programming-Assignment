# MODULE COMMON

> 📘 *Module Common chứa các class và interface được chia sẻ giữa Client và Server - Định nghĩa protocol và data models*

---

## 🎯 MỤC TIÊU

Module Common chịu trách nhiệm:
- Định nghĩa protocol giao tiếp giữa Client và Server (`Packet`, `PacketType`)
- Cung cấp data models để serialize qua mạng (`GameState`)
- Khai báo enums cho các constants trong game (phases, items, actions, v.v.)
- Đảm bảo Client và Server sử dụng chung cấu trúc dữ liệu

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ |
|------------|-----------|
| Ngôn ngữ | Java 23 |
| Build Tool | Maven 3.x |
| Serialization | Java Object Serialization (implement `Serializable`) |

---

## 🚀 HƯỚNG DẪN BUILD

### Cài đặt

Module common **không tự chạy độc lập**, nó được import như dependency bởi `client` và `server`.



**Build riêng module common:**
```bash
cd source/common
mvn clean install
```

Output: `target/common-1.0-SNAPSHOT.jar`

### Sử dụng

Các module khác khai báo dependency trong `pom.xml`:
```xml
<dependency>
    <groupId>buckshot.common</groupId>
    <artifactId>common</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

---

## 📦 CẤU TRÚC

```
common/
├── README.md
├── pom.xml                          # Maven configuration (không có external dependencies)
└── src/
    ├── main/
    │   └── java/
    │       └── buckshot/
    │           └── common/
    │               ├── models/
    │               │   └── GameState.java          # POJO chứa trạng thái game
    │               └── protocol/
    │                   ├── Packet.java             # Wrapper cho gói tin
    │                   ├── PacketType.java         # Enum loại gói tin
    │                   ├── GamePhase.java          # Enum các phase game
    │                   ├── ItemType.java           # Enum loại item
    │                   ├── UserAction.java         # Enum hành động người chơi
    │                   └── GunLocation.java        # Enum vị trí súng
    └── test/
        └── java/                                   # Unit tests (nếu có)
```

---

## 📚 TÀI LIỆU CÁC CLASS

### 🔹 Packet (Gói tin)

**Mục đích:** Wrapper cho mọi giao tiếp giữa Client và Server.

**Cấu trúc:**
```java
public class Packet implements Serializable {
    private final PacketType type;      // Loại gói tin
    private final Serializable payload; // Dữ liệu (GameState, List, String, ...)
}
```


### 🔹 PacketType (Loại gói tin)

**Mục đích:** Enum định nghĩa tất cả loại gói tin trong hệ thống.

**Danh sách:**

**Client → Server:**
- `REQUEST_MATCH_PVP`: Yêu cầu match PvP
- `REQUEST_MATCH_PVE`: Yêu cầu match PvE
- `CLIENT_PICKS_ITEMS`: Gửi 2 item đã chọn
- `CLIENT_GRABS_GUN`: Thông báo lấy súng
- `CLIENT_USES_ITEM`: Yêu cầu dùng item
- `PLAYER_ACTION`: Hành động bắn (SHOOT_SELF/SHOOT_OPPONENT)
- `REQUEST_REMATCH_PVP`: Yêu cầu rematch
- `REQUEST_LEAVE_PVP`: Rời room

**Server → Client:**
- `MATCH_FOUND`: Đã tìm thấy trận
- `WAITING_FOR_PLAYER`: Đang chờ đối thủ
- `SERVER_PRESENT_ITEM_CHOICES`: Gửi 4 item để chọn
- `SERVER_SHOWS_SHELLS`: Hiển thị danh sách đạn
- `GAME_UPDATE`: Cập nhật trạng thái game
- `SHOT_FIRED_ANIMATION`: Kích hoạt animation bắn
- `GAME_OVER`: Trận kết thúc
- `ERROR`: Lỗi từ server

---

### 🔹 GameState (Trạng thái game)

**Mục đích:** POJO chứa TOÀN BỘ trạng thái ván game, được serialize qua mạng.

**Cấu trúc:**

**Trạng thái Game:**
- `currentPhase`: Phase hiện tại (WAITING, ITEM_SELECTION, PLAYER_TURN, ...)
- `isMyTurn`: Có phải lượt của mình không
- `message`: Thông báo chính cho UI
- `itemUserMessage`: Thông báo dùng item

**Thông tin Người chơi:**
- `myHealth`, `opponentHealth`: Máu (0-4)
- `opponentName`: Tên đối thủ
- `myItems`, `opponentItems`: List 8 item của mỗi người
- `amIHandcuffed`, `isOpponentHandcuffed`: Trạng thái còng

**Thông tin Súng & Bàn:**
- `gunLocation`: CENTER / PLAYER / OPPONENT
- `isGunSawedOff`: Súng đã cưa chưa
- `spentShells`: List vỏ đạn đã bắn (hiển thị trên bàn)

**Trạng thái tạm thời:**
- `itemsToChooseFrom`: 4 item để chọn (phase ITEM_SELECTION)
- `knownShell`: Kết quả kính lúp (null / true / false)
- `shellCountForPreview`: Map số lượng đạn (true/false → count)

**Lobby cuối game:**
- `isGameOver`: Trận đã kết thúc
- `winnerName`: Tên người thắng
- `rematchVoteStatus`: Trạng thái vote rematch (VD: "(1/2)")



### 🔹 GamePhase (Phase game)

**Mục đích:** Enum định nghĩa các trạng thái của ván game.

**Danh sách:**
- `WAITING_FOR_PLAYERS`: Chờ người chơi
- `ITEM_SELECTION`: Chọn 2 item từ 4
- `SHELL_VIEW`: Xem danh sách đạn (5 giây)
- `PLAYER_TURN`: Lượt chơi (có thể dùng item hoặc lấy súng)
- `AWAITING_SHOT`: Đã cầm súng, chỉ có thể bắn
- `GAME_OVER_LOBBY`: Lobby kết thúc (rematch/quit)

---

### 🔹 ItemType (Loại item)

**Mục đích:** Enum các vật phẩm trong game.

**Danh sách:**
- `SAW`: Cưa → Tăng sát thương từ 1 → 2
- `BEER`: Bia → Bỏ qua lượt bắn (chỉ trọng next shell)
- `HANDCUFFS`: Còng tay → Khóa 1 lượt của đối thủ
- `CIGARETTE`: Thuốc lá → Hồi +1 HP
- `MAGNIFYING_GLASS`: Kính lúp → Xem next shell

**Dùng item:**
- Có thể dùng bất cứ lúc nào (khi đến lượt)
- Mỗi item chỉ dùng 1 lần/ván
- Tối đa 8 ô item

---

### 🔹 UserAction (Hành động người chơi)

**Mục đích:** Enum hành động BẮN (khác với dùng item).

**Danh sách:**
- `SHOOT_SELF`: Bắn mình
- `SHOOT_OPPONENT`: Bắn đối thủ

**Lưu ý:**
- Chỉ có thể thực hiện khi `currentPhase == AWAITING_SHOT`
- Không thể bắn khi đã cầm súng nhưng chưa dùng item

---

### 🔹 GunLocation (Vị trí súng)

**Mục đích:** Enum vị trí súng trên UI.

**Danh sách:**
- `CENTER`: Giữa bàn (phase PLAYER_TURN)
- `PLAYER`: Bên người chơi (đang ở pha bắn của mình)
- `OPPONENT`: Bên đối thủ (đang xem đối thủ bắn)

**Chuyển đổi:**
- `PLAYER_TURN` → súng ở CENTER
- Khi CLIENT_GRABS_GUN → chuyển sang PLAYER
- Khi OPPONENT_GRABS_GUN → chuyển sang OPPONENT

---

## 🔗 SERIALIZATION

Tất cả các class/enum trong common đều implement `Serializable` để có thể:
- Gửi qua TCP Socket bằng `ObjectOutputStream` / `ObjectInputStream`
- Đảm bảo Client và Server dùng cùng version của common
- Tự động serialize/deserialize nested objects (VD: GameState chứa List<ItemType>)

**Quy tắc:**
1. Tất cả class phải implement `Serializable`
2. Tất cả fields phải là `Serializable`
3. Nested collections phải là `ArrayList<>` (không dùng `LinkedList<>`, ...)
4. Nếu thay đổi cấu trúc class, cần tăng `serialVersionUID` để tránh lỗi deserialize

---

## 📝 GHI CHÚ QUAN TRỌNG

- Module common **KHÔNG có external dependencies** (chỉ Java Standard Library)
- Tất cả enum và class đều `implement Serializable`
- `GameState` là POJO thuần túy (chỉ getters/setters, không logic)
- Không có thread-safety, assume một thread serialize/deserialize tại một thời điểm
- Common phải được build **TRƯỚC** khi build client/server (hoặc dùng `mvn clean install` từ root)
- Version phải match giữa client và server (đang dùng `1.0-SNAPSHOT`)

---

## 🔄 WORKFLOW SỬ DỤNG

```
1. Build common module
   → Tạo common-1.0-SNAPSHOT.jar

2. Client/Server import common như dependency
   → Thêm vào pom.xml

3. Sử dụng các class trong common
   Client → gửi Packet(PacketType.REQUEST_MATCH_PVP, name)
   Server → nhận Packet, xử lý logic, gửi lại Packet(PacketType.GAME_UPDATE, gameState)
   Client → deserialize GameState, cập nhật UI
```

---

## 🧪 TESTING

Đề xuất unit tests:
- Test serialize/deserialize `Packet` với nhiều `PacketType` khác nhau
- Test `GameState` với đầy đủ fields
- Test nested structures (VD: `GameState` chứa `List<ItemType>`)

