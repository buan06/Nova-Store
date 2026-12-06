package client;

import model.*;
import java.io.*;
import java.net.Socket;
import java.util.*;

public class Client {
    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    public static void main(String[] args) {
        try (Socket socket = new Socket(HOST, PORT);
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
             Scanner sc = new Scanner(System.in)) {
            out.flush();
            System.out.println("=== UNG DUNG BAN HANG CLIENT ===");
            boolean running = true;
            while (running) {
                System.out.println("\\n1. Xem san pham\\n2. Dat hang\\n0. Thoat");
                System.out.print("Chon: ");
                String choice = sc.nextLine().trim();
                switch (choice) {
                    case "1" -> {
                        out.writeObject("DANH_SACH"); out.flush();
                        Object response = in.readObject();
                        if (response instanceof List<?> list) {
                            System.out.printf("%-8s %-24s %12s %8s%n", "MA", "TEN", "DON GIA", "TON");
                            for (Object item : list) if (item instanceof SanPham p) System.out.println(p);
                        }
                    }
                    case "2" -> {
                        System.out.print("Ten khach hang: ");
                        String ten = sc.nextLine();
                        List<DongHang> items = new ArrayList<>();
                        while (true) {
                            System.out.print("Ma san pham (bo trong de ket thuc): ");
                            String ma = sc.nextLine().trim();
                            if (ma.isEmpty()) break;
                            System.out.print("So luong: ");
                            try { items.add(new DongHang(ma, Integer.parseInt(sc.nextLine().trim()))); }
                            catch (RuntimeException ex) { System.out.println("Du lieu khong hop le."); }
                        }
                        if (items.isEmpty()) { System.out.println("Don hang rong."); break; }
                        out.writeObject(new DonHang(ten, items)); out.flush(); out.reset();
                        Object response = in.readObject();
                        if (response instanceof KetQua k) {
                            System.out.println(k.isChapNhan() ? "CHAP NHAN" : "TU CHOI");
                            System.out.println("Ma don: " + k.getMaDon());
                            System.out.println("Thong bao: " + k.getThongBao());
                            if (k.isChapNhan()) System.out.printf("Tong tien: %,.0f VND%n", k.getTongTien());
                        }
                    }
                    case "0" -> {
                        out.writeObject("THOAT"); out.flush();
                        running = false;
                    }
                    default -> System.out.println("Lua chon khong hop le.");
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Khong ket noi duoc Server. Hay khoi dong Server truoc. " + e.getMessage());
        }
    }
}
