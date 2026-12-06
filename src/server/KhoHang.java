package server;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import model.*;

public class KhoHang {
    private final Map<String, SanPham> sanPham = new LinkedHashMap<>();
    private final List<DonHang> donHangDaNhan = new ArrayList<>();
    private static final Path FILE_KHO = Paths.get("data", "khohang.dat");

    public KhoHang() {
        napDuLieu();
        // Them cac san pham con thieu ma khong ghi de ton kho cua du lieu cu.
        themMacDinh("SP01", "Bàn phím có dây", 180000, 20);
        themMacDinh("SP02", "Chuột không dây", 220000, 15);
        themMacDinh("SP03", "Tai nghe có dây", 350000, 10);
        themMacDinh("SP04", "USB 32GB", 150000, 25);
        themMacDinh("SP05", "Webcam Full HD 1080P", 420000, 12);
        themMacDinh("SP06", "Loa vi tính 2.0", 390000, 14);
        themMacDinh("SP07", "Củ sạc nhanh USB-C 65W", 290000, 18);
        themMacDinh("SP08", "Cáp USB-C 1 mét", 85000, 40);
        themMacDinh("SP09", "Ổ cứng SSD di động 1TB", 1250000, 8);
        themMacDinh("SP10", "Màn hình Dell 22 inch", 2890000, 6);
        themMacDinh("SP11", "Bàn phím gaming RGB", 520000, 11);
        themMacDinh("SP12", "Tai nghe Bluetooth TWS", 450000, 16);
        themMacDinh("SP13", "Giá đỡ laptop nhôm", 260000, 20);
        themMacDinh("SP14", "Router Wi-Fi băng tần kép", 690000, 9);
        themMacDinh("SP15", "Pin sạc dự phòng 10000mAh", 320000, 17);
        themMacDinh("SP16", "RAM Kingston DDR4 8GB", 490000, 13);
        themMacDinh("SP17", "Hub USB-C đa cổng", 380000, 15);
        themMacDinh("SP18", "Bàn di chuột cỡ lớn", 120000, 30);
        themMacDinh("SP19", "Micro thu âm condenser", 780000, 7);
        themMacDinh("SP20", "Card đồ họa GALAX RTX 3060", 6890000, 3);
        luuDuLieu();
    }
    private void themMacDinh(String ma, String ten, double gia, int ton) {
        sanPham.putIfAbsent(ma, new SanPham(ma, ten, gia, ton));
    }
    public synchronized List<SanPham> danhSachSanPham() {
        return sanPham.values().stream()
                .map(p -> new SanPham(p.getMa(), p.getTen(), p.getDonGia(), p.getSoLuongTon()))
                .collect(Collectors.toList());
    }
    public synchronized KetQua xuLyDonHang(DonHang don) {
        Map<String, Integer> soLuongTheoMa = new LinkedHashMap<>();
        for (DongHang dong : don.getCacDong())
            soLuongTheoMa.merge(dong.getMaSanPham(), dong.getSoLuong(), Integer::sum);

        for (var entry : soLuongTheoMa.entrySet()) {
            SanPham p = sanPham.get(entry.getKey());
            if (p == null)
                return new KetQua(false, don.getMaDon(), "Không tồn tại sản phẩm " + entry.getKey(), 0);
            if (p.getSoLuongTon() < entry.getValue())
                return new KetQua(false, don.getMaDon(),
                        "Không đủ tồn kho " + p.getTen() + ". Còn " + p.getSoLuongTon(), 0);
        }

        double tong = 0;
        for (var entry : soLuongTheoMa.entrySet()) {
            SanPham p = sanPham.get(entry.getKey());
            p.setSoLuongTon(p.getSoLuongTon() - entry.getValue());
            tong += p.getDonGia() * entry.getValue();
        }
        donHangDaNhan.add(don);
        luuDuLieu();
        return new KetQua(true, don.getMaDon(), "Đặt hàng thành công", tong);
    }
    public synchronized void luuDuLieu() {
        try {
            Files.createDirectories(FILE_KHO.getParent());
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(FILE_KHO))) {
                out.writeObject(new ArrayList<>(sanPham.values()));
            }
        } catch (IOException e) {
            System.err.println("Không thể lưu kho: " + e.getMessage());
        }
    }
    @SuppressWarnings("unchecked")
    private synchronized void napDuLieu() {
        if (!Files.exists(FILE_KHO)) return;
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(FILE_KHO))) {
            Object data = in.readObject();
            if (data instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof SanPham p) sanPham.put(p.getMa(), p);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Không thể nạp kho, dùng dữ liệu mẫu: " + e.getMessage());
            sanPham.clear();
        }
    }
}
