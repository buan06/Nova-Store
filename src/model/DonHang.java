package model;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class DonHang implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String maDon;
    private final String tenKhach;
    private final List<DongHang> cacDong;
    private final LocalDateTime thoiGian;
    private transient String diaChiKetNoiNoiBo;
    
    public DonHang(String tenKhach, List<DongHang> cacDong) {
        if (tenKhach == null || tenKhach.isBlank() || cacDong == null || cacDong.isEmpty())
            throw new IllegalArgumentException("Thông tin đơn hàng không hợp lệ.");
        this.maDon = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.tenKhach = tenKhach.trim();
        this.cacDong = List.copyOf(cacDong);
        this.thoiGian = LocalDateTime.now();
    }
    public String getMaDon() { return maDon; }
    public String getTenKhach() { return tenKhach; }
    public List<DongHang> getCacDong() { return cacDong; }
    public LocalDateTime getThoiGian() { return thoiGian; }
    public String getDiaChiKetNoiNoiBo() { return diaChiKetNoiNoiBo; }
    public void setDiaChiKetNoiNoiBo(String value) { diaChiKetNoiNoiBo = value; }
}
