package com.example.ec.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductCreateRequest(
        @NotBlank(message = "商品名は必須です") @Size(max = 100, message = "商品名は100文字以内で入力してください") String name,

        String description,

        @NotNull(message = "価格は必須です") @PositiveOrZero(message = "価格は0以上で入力してください") Long price) {
}