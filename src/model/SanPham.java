package model;

import java.io.Serializable;

public class SanPham implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String ma;
    private final String ten;
    private final double donGia;
    private int soLuongTon;

    public SanPham(String ma, String ten, double donGia, int soLuongTon) {
        this.ma = ma;
        this.ten = ten;
        this.donGia = donGia;
        this.soLuongTon = soLuongTon;
    }
    public String getMa() { return ma; }
    public String getTen() { return ten; }
    public double getDonGia() { return donGia; }
    public int getSoLuongTon() { return soLuongTon; }
    public void setSoLuongTon(int soLuongTon) { this.soLuongTon = soLuongTon; }
    @Override public String toString() {
        return String.format("%-8s %-24s %12.0f %8d", ma, ten, donGia, soLuongTon);
    }
}
