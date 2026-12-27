package com.example.quanlybanhang.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Lý do người mua yêu cầu trả hàng, hoặc lý do admin từ chối yêu cầu đó.
 */
@Getter
@Setter
@NoArgsConstructor
public class ReturnReasonRequest {
    private String reason;
}
