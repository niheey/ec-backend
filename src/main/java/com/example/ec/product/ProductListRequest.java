package com.example.ec.product;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ProductListRequest(
        @Min(value = 0, message = "ページは0以上で指定してください") @Max(value = 1000000, message = "ページは1000000以下で指定してください") Integer page,

        @Min(value = 1, message = "件数は1以上で指定してください") @Max(value = 100, message = "件数は100以下で指定してください") Integer size) {

    // 省略されたときの値を入れる
    public ProductListRequest {

        if (page == null) {
            page = 0;
        }
        if (size == null) {
            size = 20;
        }
    }
}