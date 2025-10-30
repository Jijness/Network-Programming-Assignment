package buckshot.server;

import buckshot.server.network.ClientHandler;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Mục đích: Điểm vào (Entry Point) chính của ứng dụng Server.
 * Khởi tạo ServerSocket, lắng nghe kết nối đến trên một cổng (port) cụ thể và tạo ClientHandler cho mỗi kết nối.
 */
public class ServerApp {
    public static final int PORT = 8080;

    public static void main(String[] args) {
        System.out.println("Server đang khởi động trên cổng " + PORT + "...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            // Vòng lặp vô tận để chấp nhận kết nối
            while (true) {
                // Lệnh này sẽ "treo" (block) cho đến khi có Client kết nối
                Socket clientSocket = serverSocket.accept();

                System.out.println("Server: Có kết nối mới từ " + clientSocket.getInetAddress());

                // Tạo một luồng (Thread) ClientHandler mới để xử lý Client này
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                clientHandler.start(); // Bắt đầu chạy luồng ClientHandler
            }
        } catch (IOException e) {
            System.err.println("Server gặp lỗi nghiêm trọng: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
