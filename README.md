# BÀI TẬP LỚN: LẬP TRÌNH MẠNG  

## [GAME BUCKSHOT ROULETTE]

> 📘 *Mẫu README này là khung hướng dẫn. Sinh viên chỉ cần điền thông tin của nhóm và nội dung dự án theo từng mục.*

---

## 🧑‍💻 THÔNG TIN NHÓM

| STT | Họ và Tên | MSSV | Email | Đóng góp |
|-----|-----------|------|-------|----------|
| 1 | Nguyễn Hữu Hà | B22DCCN258 | hanh.b22cn258@stu.ptit.edu.vn | ... |
| 2 | Nguyễn Đăng Trường | B22DCCN881 | truongnd.b22cn881@stu.ptit.edu.vn | ... |
| 3 | Trương Quang Vinh | B22DCCN906 | vinhtq.b22cn906@stu.ptit.edu.vn | ... |

**Tên nhóm:** Nhóm 03 – Lập trình mạng  
**Chủ đề đã đăng ký:** (RUDP) - *Tuy nhiên, do thời gian, nhóm đã triển khai dự án game sử dụng TCP Socket để đảm bảo tính ổn định.*

---

## 🧠 MÔ TẢ HỆ THỐNG

Hệ thống mô phỏng game "Buckshot Roulette" dưới dạng một ứng dụng mạng Client-Server, cho phép người chơi tham gia các ván đấu qua mạng.

* **Server:** Là một ứng dụng Java console (headless), sử dụng `java.net.ServerSocket` để lắng nghe kết nối TCP. Server quản lý toàn bộ logic game (nạp đạn, xử lý lượt, tính máu), quản lý phòng chơi và ghép cặp (matchmaking).
* **Client:** Là một ứng dụng Desktop (GUI) sử dụng **JavaFX**. Client kết nối đến Server qua `java.net.Socket`, gửi yêu cầu (tìm trận, hành động) và nhận cập nhật trạng thái (GameState) để hiển thị lên giao diện.
* **Giao thức:** Hệ thống sử dụng giao thức TCP. Dữ liệu được truyền tải bằng cách tuần tự hóa (serialize) các đối tượng Java (POJO) thông qua `ObjectOutputStream` và `ObjectInputStream`. Đối tượng `Packet` (chung) được sử dụng để đóng gói mọi giao tiếp.

**Cấu trúc logic tổng quát:**
```
Client (JavaFX) <-- (TCP Socket / ObjectStream) --> Server (Java)
```
**Các tính năng chính:**
1.  **Chơi với máy (PvE):** Client gửi yêu cầu, Server tạo `GameRoom` giữa `ClientHandler` và `BotPlayer`.
2.  **Chơi với người (PvP):** Client gửi yêu cầu, Server `Matchmaker` đưa vào hàng đợi. Khi đủ 2 người, Server tạo `GameRoom` giữa 2 `ClientHandler`.
3.  **Hệ thống "Chơi lại" (Rematch):**
    * **PvE:** Chơi lại ngay lập tức.
    * **PvP:** Sử dụng hệ thống Vote "Chơi lại (1/2)". Khi đủ 2 vote, `GameRoom` được reset và bắt đầu ván mới.
    * **Quay lại Menu:** Client chủ động ngắt kết nối (PvE) hoặc gửi yêu cầu rời phòng (PvP).

**Sơ đồ hệ thống:**

![System Diagram](./statics/Client-Server Diagram.drawio.png)

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

> Liệt kê công nghệ, framework, thư viện chính mà nhóm sử dụng.

| Thành phần | Công nghệ | Ghi chú |
|------------|-----------|---------|
| Ngôn ngữ | **Java 17+** (Sử dụng JDK 23 trong project test) | Ngôn ngữ chính cho cả Client & Server. |
| Server | **Java Sockets** (`ServerSocket`, `Socket`) | Xử lý kết nối TCP, đa luồng (multi-threading). |
| Client | **JavaFX** (OpenJFX) | Xây dựng giao diện người dùng (GUI). |
| Giao thức | **TCP/IP** (với `ObjectStream`) | Giao thức tầng vận tải, tuần tự hóa đối tượng `Packet` để giao tiếp. |
| Build Tool | **Apache Maven** | Quản lý thư viện và build dự án (dạng Multi-module). |

---

## 🚀 HƯỚNG DẪN CHẠY DỰ ÁN

### 1. Yêu cầu
* Cài đặt **Java JDK 17** (hoặc cao hơn).
* Cài đặt **Apache Maven**.
* Một IDE Java (khuyến nghị IntelliJ IDEA).

### 1. Clone repository
```bash
git clone <repository-url>
cd assignment-network-project
```

### 2. Chạy server
```bash
cd source/server
# Các lệnh để khởi động server
```

### 3. Chạy client
```bash
cd source/client
# Các lệnh để khởi động client
```

### 4. Kiểm thử nhanh
```bash
# Các lệnh test
```

---

## 🔗 GIAO TIẾP (GIAO THỨC SỬ DỤNG)

Hệ thống không dùng HTTP. Giao tiếp được thực hiện qua 1 kết nối TCP duy nhất bằng cách gửi đối tượng Packet đã được tuần tự hóa.

Cấu trúc Packet:
```java
public class Packet implements Serializable {
    private final PacketType type;      // Loại gói tin (Enum)
    private final Serializable payload; // Dữ liệu (String, GameState, UserAction)
}
```

| Endpoint | Protocol | Method | Input | Output |
|----------|----------|--------|-------|--------|
| `/health` | HTTP/1.1 | GET | — | `{"status": "ok"}` |
| `/compute` | HTTP/1.1 | POST | `{"task":"sum","payload":[1,2,3]}` | `{"result":6}` |


---

## 🧩 CẤU TRÚC DỰ ÁN
```
assignment-network-project/
├── README.md              # File README chính (này)
├── INSTRUCTION.md         # Hướng dẫn của giảng viên (không đổi)
├── statics/
│   └── diagram.png        # Sơ đồ kiến trúc
└── source/                <-- GỐC CỦA PROJECT MAVEN
    ├── .gitignore
    ├── common/            # (Module Maven 1) Code dùng chung
    │   ├── pom.xml
    │   └── src/main/java/
    │       └── buckshot/common/
    │           ├── models/
    │           │   └── GameState.java
    │           └── protocol/
    │               ├── Packet.java
    │               ├── PacketType.java
    │               ├── UserAction.java
    │               └── ItemType.java
    ├── server/            # (Module Maven 2) Backend Server
    │   ├── README.md        # README riêng của Server
    │   ├── pom.xml
    │   ├── Dockerfile
    │   └── src/main/java/
    │       └── buckshot/server/
    │           ├── ServerApp.java
    │           ├── game/
    │           │   ├── IPlayer.java
    │           │   ├── BotPlayer.java
    │           │   ├── GameRoom.java
    │           │   └── Matchmaker.java
    │           └── network/
    │               └── ClientHandler.java
    └── client/            # (Module Maven 3) Frontend Client
        ├── README.md        # README riêng của Client
        ├── pom.xml
        └── src/main/
            ├── java/
            │   └── buckshot/client/
            │       ├── ClientApp.java
            │       ├── controllers/
            │       │   ├── MainMenuController.java
            │       │   └── GameRoomController.java
            │       └── network/
            │           └── ServerConnection.java
            └── resources/
                ├── buckshot/client/
                │   ├── views/
                │   │   ├── MainMenu.fxml
                │   │   └── GameRoom.fxml
                │   └── assets/
                │       ├── images/
                │       └── style.css
                └── (Các file resources khác)
```
---

## 📊 KẾT QUẢ THỰC NGHIỆM

> Đưa ảnh chụp kết quả hoặc mô tả log chạy thử.

![Demo Result](./statics/result.png)
---

## 🧩 HƯỚNG PHÁT TRIỂN THÊM

> Nêu ý tưởng mở rộng hoặc cải tiến hệ thống.

- [ ] Hoàn thiện Vật phẩm: Triển khai logic cho các vật phẩm (Cưa, Bia, Còng, Thuốc lá, Kính lúp).
- [ ] Tích hợp Database: Thay thế logic xử lý tên "chay" bằng một CSDL (MySQL/PostgreSQL) để quản lý tài khoản, mật khẩu và điểm số (elo/wins/losses).
- [ ] Logic PvP Nâng cao: Thêm cơ chế đếm ngược (countdown) 10s khi 1 người chơi rời phòng.
- [ ] Giao diện & Trải nghiệm: Bổ sung hình ảnh (súng, item), âm thanh (bắn, nạp đạn, nhạc nền) và hiệu ứng để tăng trải nghiệm người dùng.

---

## 📝 GHI CHÚ

- Repo tuân thủ đúng cấu trúc đã hướng dẫn trong `INSTRUCTION.md`.
- Đảm bảo test kỹ trước khi submit.

---

## 📚 TÀI LIỆU THAM KHẢO

> (Nếu có) Liệt kê các tài liệu, API docs, hoặc nguồn tham khảo đã sử dụng.
