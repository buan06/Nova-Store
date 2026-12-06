package server;

import model.*;
import java.io.*;
import java.net.Socket;
import java.util.List;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final KhoHang kho;

    public ClientHandler(Socket socket, KhoHang kho) {
        this.socket = socket;
        this.kho = kho;
    }
    @Override public void run() {
        try (Socket s = socket;
             ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(s.getInputStream())) {
            out.flush();
            while (true) {
                Object request = in.readObject();
                if (request instanceof String command && command.equalsIgnoreCase("DANH_SACH")) {
                    out.writeObject(kho.danhSachSanPham());
                    out.flush();
                } else if (request instanceof DonHang don) {
                    KetQua result = kho.xuLyDonHang(don);
                    out.writeObject(result);
                    out.flush();
                    out.reset();
                } else if (request instanceof String command && command.equalsIgnoreCase("THOAT")) {
                    break;
                } else {
                    out.writeObject(new KetQua(false, "-", "Yêu cầu không hợp lệ", 0));
                    out.flush();
                }
            }
        } catch (EOFException e) {
            System.out.println("Client đã ngắt kết nối.");
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Lỗi xử lý client: " + e.getMessage());
        }
    }
}
