package com.example.B2_SS10_IT211.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserAccountDTO {

    @NotNull(message = "User ID không được để trống")
    private Long userId;

    @NotNull(message = "Số dư không được để trống")
    @Min(value = 0, message = "Số dư không được nhỏ hơn 0")
    private Double balance;
}
