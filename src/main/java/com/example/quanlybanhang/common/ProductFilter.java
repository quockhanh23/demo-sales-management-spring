package com.example.quanlybanhang.common;

/** Bộ lọc của trang quản lý sản phẩm. LOW_STOCK, OUT_OF_STOCK chỉ tính sản phẩm đang bán */
public enum ProductFilter {
    ALL, SELLING, LOW_STOCK, OUT_OF_STOCK, HIDDEN;

    /** Còn từ 1 đến ngần này sản phẩm thì coi là sắp hết hàng */
    public static final int LOW_STOCK_MAX = 5;
}
