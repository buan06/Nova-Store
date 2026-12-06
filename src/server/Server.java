package server;

import web.WebApiServer;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {
    private static final int PORT = 5000;
    public static void main(String[] args) {
        KhoHang kho = new KhoHang();
        ExecutorService pool = Executors.newFixedThreadPool(20);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            kho.luuDuLieu();
            pool.shutdown();
            System.out.println("Đã lưu dữ liệu kho.");
        }));
        try {
            WebApiServer.start();
        } catch (IOException e) {
            System.err.println("Không thể khởi động giao diện web: " + e.getMessage());
            return;
        }
        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("Server bán hàng đang chạy tại cổng " + PORT);
            while (true) {
                Socket client = server.accept();
                System.out.println("Client kết nối: " + client.getRemoteSocketAddress());
                pool.execute(new ClientHandler(client, kho));
            }
        } catch (IOException e) {
            System.err.println("Không thể khởi động server: " + e.getMessage());
        }
    }
}
