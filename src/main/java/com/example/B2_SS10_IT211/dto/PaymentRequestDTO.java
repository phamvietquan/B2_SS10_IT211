package com.example.B2_SS10_IT211.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PaymentRequestDTO {

    @NotNull(message = "Order ID không được để trống")
    private Long orderId;

    @NotNull(message = "User ID không được để trống")
    private Long userId;

    @NotNull(message = "Số tiền thanh toán không được để trống")
    @DecimalMin(value = "0.01", message = "Số tiền thanh toán phải lớn hơn 0")
    private Double amount;
}
