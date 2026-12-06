package model;

import java.io.Serializable;

public class KetQua implements Serializable {
    private static final long serialVersionUID = 1L;
    private final boolean chapNhan;
    private final String maDon;
    private final String thongBao;
    private final double tongTien;

    public KetQua(boolean chapNhan, String maDon, String thongBao, double tongTien) {
        this.chapNhan = chapNhan;
        this.maDon = maDon;
        this.thongBao = thongBao;
        this.tongTien = tongTien;
    }
    public boolean isChapNhan() { return chapNhan; }
    public String getMaDon() { return maDon; }
    public String getThongBao() { return thongBao; }
    public double getTongTien() { return tongTien; }
}
