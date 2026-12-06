package model;

import java.io.Serializable;

public class DongHang implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String maSanPham;
    private final int soLuong;

    public DongHang(String maSanPham, int soLuong) {
        if (maSanPham == null || maSanPham.isBlank() || soLuong <= 0)
            throw new IllegalArgumentException("Mã sản phẩm và số lượng không hợp lệ.");
        this.maSanPham = maSanPham.trim().toUpperCase();
        this.soLuong = soLuong;
    }
    public String getMaSanPham() { return maSanPham; }
    public int getSoLuong() { return soLuong; }
}
